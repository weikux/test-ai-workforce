"""Provision isolated MySQL and exercise the real release in a temporary deployment."""

import base64
import contextlib
import functools
import http.client
import http.server
import json
import os
import secrets
import subprocess
import sys
import tarfile
import tempfile
import threading
import time
from pathlib import Path
from typing import Iterator
from urllib.error import URLError
from urllib.request import urlopen

from release import ARCHIVE, notice, require


def db_command(container: str, password: str, sql: str) -> str:
    result = subprocess.run(
        ["docker", "exec", "-i", "-e", "MYSQL_PWD", container, "mysql", "--protocol=TCP", "-h127.0.0.1", "-uroot", "-N", "-B"],
        env={**os.environ, "MYSQL_PWD": password}, text=True, input=sql,
        capture_output=True, check=True)
    return result.stdout.strip()


def wait_for_mysql(container: str, password: str) -> None:
    for _ in range(90):
        try:
            if db_command(container, password, "SELECT 1;") == "1":
                return
        except subprocess.CalledProcessError:
            # The server socket is unavailable during initial database creation.
            if subprocess.check_output(["docker", "inspect", "-f", "{{.State.Running}}",
                                        container], text=True).strip() != "true":
                raise
        time.sleep(1)
    raise TimeoutError("MySQL did not start in 90 seconds")


def configure_db(container: str, password: str) -> dict:
    wait_for_mysql(container, password)
    migration, runtime = secrets.token_hex(24), secrets.token_hex(24)
    db_command(container, password, f"""
        CREATE DATABASE ledger CHARACTER SET utf8mb4;
        CREATE DATABASE audit CHARACTER SET utf8mb4;
        CREATE USER 'migration'@'%' IDENTIFIED BY '{migration}';
        CREATE USER 'app'@'%' IDENTIFIED BY '{runtime}';
        GRANT ALL ON ledger.* TO 'migration'@'%';
        GRANT ALL ON audit.* TO 'migration'@'%';
        GRANT SELECT,INSERT,UPDATE,DELETE ON ledger.* TO 'app'@'%';
        GRANT SELECT,INSERT ON audit.* TO 'app'@'%';
    """)
    port = subprocess.check_output(["docker", "port", container, "3306/tcp"],
                                   text=True).strip().split(":")[-1]
    url = f"jdbc:mysql://127.0.0.1:{int(port)}/ledger?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    return {
        "spring.datasource.url": url,
        "spring.datasource.username": "app",
        "spring.datasource.password": runtime,
        "spring.datasource.driver-class-name": "com.mysql.cj.jdbc.Driver",
        "spring.liquibase.url": url,
        "spring.liquibase.user": "migration",
        "spring.liquibase.password": migration,
        "authentication.signing-key": base64.b64encode(secrets.token_bytes(32)).decode(),
    }


@contextlib.contextmanager
def mysql() -> Iterator[dict]:
    password = secrets.token_hex(24)
    container = subprocess.check_output(
        ["docker", "run", "--detach", "-e", "MYSQL_ROOT_PASSWORD", "-p", "127.0.0.1::3306",
         "mysql:8.0"], env={**os.environ, "MYSQL_ROOT_PASSWORD": password}, text=True).strip()
    try:
        settings = configure_db(container, password)
        yield {**os.environ, "SPRING_APPLICATION_JSON": json.dumps(settings)}
        migrated = db_command(container, password, "SELECT COUNT(*) FROM ledger.DATABASECHANGELOG;")
        require(int(migrated) > 0, "No Liquibase changesets applied to MySQL")
    finally:
        subprocess.run(["docker", "rm", "-f", container], check=True, stdout=subprocess.DEVNULL)


class Frontend(http.server.SimpleHTTPRequestHandler):
    """Serve the Vite bundle and proxy API requests to the local Spring process."""

    def do_GET(self) -> None:
        if not self.path.startswith("/api/"):
            return super().do_GET()
        with contextlib.closing(http.client.HTTPConnection("127.0.0.1", 18080, timeout=5)) as api:
            api.request("GET", self.path)
            response = api.getresponse()
            self.send_response(response.status)
            self.send_header("X-Backend-Version", response.getheader("Server", ""))
            self.end_headers()
            self.wfile.write(response.read())


def probe(process: subprocess.Popen, port: int, sha: str) -> None:
    for _ in range(120):
        if process.poll() is not None:
            raise RuntimeError("Application exited during deployment")
        try:
            with urlopen("http://127.0.0.1:18080/api/health/liveness", timeout=5) as response:
                require(response.status == 200, "Backend did not start")
                break
        except URLError as unavailable:
            if not isinstance(unavailable.reason, ConnectionRefusedError):
                raise
            time.sleep(1)
    else:
        raise TimeoutError("Backend did not start within the probe window")
    origin = f"http://127.0.0.1:{port}"
    with urlopen(origin + "/", timeout=5) as response:
        require(b'id="root"' in response.read(), "Missing frontend entry point")
    with urlopen(origin + "/release.txt", timeout=5) as response:
        require(response.read().decode() == sha, "Frontend SHA mismatch")
    with urlopen(origin + "/api/health/liveness", timeout=5) as response:
        require(json.load(response)["status"] == "UP", "Unexpected health result")
        require(response.headers["X-Backend-Version"] == f"ai4se-{sha}", "Backend SHA mismatch")
    notice(f"HTTP 200 · frontend and backend both served {sha}. MySQL connected.")


def deploy(environment: dict, sha: str) -> None:
    with tempfile.TemporaryDirectory() as root:
        with tarfile.open(ARCHIVE) as archive:
            archive.extractall(root, filter="data")
        handler = functools.partial(Frontend, directory=Path(root) / "web")
        with http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler) as server:
            with subprocess.Popen([
                "java", "-jar", "app.jar", "--server.address=127.0.0.1", "--server.port=18080",
                "--spring.cloud.config.enabled=false",
                "--spring.config.additional-location=classpath:/ai4se-release.properties",
            ], cwd=root, env=environment) as app:
                threading.Thread(target=server.serve_forever, daemon=True).start()
                try:
                    probe(app, server.server_port, sha)
                finally:
                    server.shutdown()
                    app.terminate()
                    try:
                        app.wait(timeout=15)
                    except subprocess.TimeoutExpired:
                        app.kill()
                        app.wait()


if __name__ == "__main__":
    with mysql() as env:
        if sys.argv[1] == "test":
            subprocess.run(["./gradlew", "mysqlTest"], env=env, cwd="backend", check=True)
        elif sys.argv[1] == "deploy":
            deploy(env, os.environ["GITHUB_SHA"])
        else:
            raise ValueError("Expected test or deploy")
