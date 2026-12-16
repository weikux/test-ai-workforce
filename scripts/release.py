"""Pin and verify one release archive per merge SHA using GitHub commit statuses."""

import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import zipfile
from pathlib import Path

ARCHIVE = Path("release.tar.gz")
STAGES = ("package", "dev", "sit", "uat")
WORKFLOW = ".github/workflows/promote-artifact.yml"


def digest(path: Path) -> str:
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def package(sha: str) -> None:
    """Bake version probes into both payloads before hashing the archive."""
    with tempfile.TemporaryDirectory() as directory:
        root = Path(directory)
        shutil.copytree("frontend/dist", root / "web")
        (root / "web/release.txt").write_text(sha)
        jar = root / "app.jar"
        shutil.copyfile("backend/build/libs/fake-h2-demo.jar", jar)
        with zipfile.ZipFile(jar, "a") as app:
            app.writestr("BOOT-INF/classes/ai4se-release.properties",
                         f"server.server-header=ai4se-{sha}\n")
        with tarfile.open(ARCHIVE, "x:gz", compresslevel=1) as tar:
            tar.add(jar, "app.jar")
            tar.add(root / "web", "web")


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def verify_archive(archive: Path, expected: str) -> None:
    require(digest(archive) == expected, "Release archive SHA-256 mismatch")


def first_receipt(statuses: list[dict], stage: str) -> dict | None:
    records = (row for row in statuses if row["context"] == f"ai4se/{stage}"
               and row["state"] == "success"
               and row["creator"]["login"] == "github-actions[bot]")
    return min(records, key=lambda row: row["id"], default=None)


def can_build(receipt: dict | None, existing: int) -> bool:
    if receipt:
        return False
    require(existing == 0, "Unpinned package already exists. Refusing to replace it.")
    return True


def verify_source(run: dict, stage: str, sha: str, branch: str) -> None:
    require(run["head_sha"] == sha and run["head_branch"] == branch
            and run["path"] == WORKFLOW
            and run["event"] == ("push" if stage == "package" else "workflow_dispatch"),
            f"Unexpected {stage} source run")
    require(run["conclusion"] == "success", f"{stage} run has not succeeded")


def require_previous(statuses: list[dict], target: str, identity: str) -> list[dict]:
    require(target in STAGES[1:], "Unsupported target")
    previous = []
    for stage in STAGES[:STAGES.index(target)]:
        receipt = first_receipt(statuses, stage)
        require(receipt is not None and receipt["description"] == identity,
                f"Missing matching {stage} receipt")
        previous.append(receipt)
    return previous


def notice(line: str) -> None:
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as output:
        output.write(line + "\n\n")


class Release:
    def __init__(self) -> None:
        self.repo = os.environ["GITHUB_REPOSITORY"]
        self.sha = os.environ["GITHUB_SHA"]
        self.branch = os.environ["GITHUB_REF_NAME"]
        require(os.environ["GITHUB_REF"].startswith("refs/heads/release/"), "Release branch required")
        self.name = f"ai4se-{self.sha}"
        self.runs = f'{os.environ["GITHUB_SERVER_URL"]}/{self.repo}/actions/runs/'
        self.run_link = self.runs + os.environ["GITHUB_RUN_ID"] + "/attempts/" + os.environ["GITHUB_RUN_ATTEMPT"]
        pages = self.api(f"commits/{self.sha}/statuses?per_page=100", "--paginate", "--slurp")
        self.statuses = [entry for page in pages for entry in page]
        self.original = first_receipt(self.statuses, "package")

    def api(self, path: str, *args: str) -> dict | list:
        return json.loads(subprocess.check_output(["gh", "api", f"repos/{self.repo}/{path}", *args]))

    def artifact(self, artifact_id: int, run_id: int) -> None:
        record = self.api(f"actions/artifacts/{artifact_id}")
        require(not record["expired"] and record["name"] == self.name
                and record["id"] == artifact_id and record["workflow_run"]["id"] == run_id
                and record["workflow_run"]["head_sha"] == self.sha,
                "Package expired or its origin differs from the pinned build")

    def lookup(self) -> None:
        existing = self.api(f"actions/artifacts?name={self.name}")["total_count"]
        if can_build(self.original, existing):
            with open(os.environ["GITHUB_OUTPUT"], "a") as output:
                output.write("build=true\n")
        else:
            with open(os.environ["GITHUB_OUTPUT"], "a") as output:
                output.write("build=false\n")
            notice("Reused the verified original archive without rebuilding.")

    def record(self, stage: str, artifact_id: int) -> None:
        require(stage in STAGES, "Unsupported stage")
        identity = f"{artifact_id} {digest(ARCHIVE)}"
        if stage == "package":
            require(self.original is None, "SHA already pinned")
            self.artifact(artifact_id, int(os.environ["GITHUB_RUN_ID"]))
        else:
            require_previous(self.statuses, stage, identity)
        self.api(f"statuses/{self.sha}", "-f", "state=success", "-f", f"context=ai4se/{stage}",
                 "-f", f"description={identity}", "-f", f"target_url={self.run_link}")
        notice(f"{stage} · artifact ID and SHA-256 `{identity}` · {self.sha} · {self.run_link}")

    def fetch(self, target: str) -> None:
        require(self.original is not None, "No package pinned to this commit")
        identity = self.original["description"]
        require(bool(re.fullmatch(r"[1-9]\d* [a-f0-9]{64}", identity)), "Malformed package pin")
        artifact_id, expected = identity.split()
        notice(f"Source {self.original['target_url']} · artifact ID and SHA-256 `{identity}`")
        previous = require_previous(self.statuses, target, identity)
        for stage, receipt in zip(STAGES, previous):
            match = re.fullmatch(re.escape(self.runs) + r"(\d+)/attempts/(\d+)", receipt["target_url"])
            require(match is not None, f"Invalid {stage} run link")
            run_id, attempt = match.groups()
            run = self.api(f"actions/runs/{run_id}/attempts/{attempt}")
            verify_source(run, stage, self.sha, self.branch)
            if stage == "package":
                self.artifact(int(artifact_id), int(run_id))

        with tempfile.TemporaryFile() as output:
            subprocess.run(["gh", "api", f"repos/{self.repo}/actions/artifacts/{artifact_id}/zip"],
                           stdout=output, check=True)
            with zipfile.ZipFile(output) as wrapper:
                require(wrapper.namelist() == [ARCHIVE.name], "Unexpected artifact contents")
                with wrapper.open(ARCHIVE.name) as src, ARCHIVE.open("xb") as dest:
                    shutil.copyfileobj(src, dest)
        verify_archive(ARCHIVE, expected)


if __name__ == "__main__":
    command, *args = sys.argv[1:]
    if command == "pack":
        package(os.environ["GITHUB_SHA"])
    else:
        release = Release()
        if command == "lookup":
            release.lookup()
        elif command == "pin":
            release.record("package", int(args[0]))
        elif command == "fetch":
            release.fetch(args[0])
        elif command == "record":
            require(args[0] in STAGES[1:], "Unsupported deployment")
            release.record(args[0], int(release.original["description"].split()[0]))
        else:
            raise ValueError("Unsupported release operation")
