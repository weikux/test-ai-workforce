"""Reject empty, partial, skipped and failed JUnit runs, including the MySQL suite."""

from __future__ import annotations

import html
import os
import re
import xml.etree.ElementTree as ET
from pathlib import Path

MYSQL = {
    "test_update_is_rejected_when_connected_as_runtime_account",
    "test_delete_is_rejected_when_connected_as_runtime_account",
    "test_audit_is_append_only_when_using_runtime_account",
    "test_period_writes_are_serialized_when_close_races_with_create",
    "test_only_one_close_succeeds_when_two_users_confirm",
}
JAVA = re.compile(r"@Test\b[^{};]*?\bvoid\s+(\w+)\s*\(")
BROWSER = re.compile(r"""^\s*(?:it|test)\s*\(\s*["'](test_\w+)["']""", re.MULTILINE)


def inventory(paths: list[Path], pattern: re.Pattern) -> dict[str, set[str]]:
    return {p.stem if p.suffix == ".java" else p.name: set(pattern.findall(p.read_text()))
            for p in paths}


def java_inventory(root: Path, task: str) -> dict[str, set[str]]:
    source = root / ("test" if task == "test" else "functional-test")
    tests = list(source.rglob("*Test.java"))
    if task == "test":
        return inventory(tests, JAVA)
    mysql = {p for p in tests if re.search(r'@Tag\(\s*"mysql"\s*\)', p.read_text())}
    if task == "functionalTest":
        return inventory([p for p in tests if p not in mysql], JAVA)
    required = inventory(sorted(mysql), JAVA)
    required.setdefault("MySqlFoundationTest", set()).update(MYSQL)
    return required


def reports(group: str, paths: list[Path], expected: dict[str, set[str]]) -> tuple[list[str], list[str]]:
    errors, ran = [], []
    observed: dict[str, set[str]] = {}
    for path in paths:
        if not path.is_file():
            errors.append(f"{group} missing {path}")
            continue
        root = ET.parse(path).getroot()
        for suite in root.iter("testsuite"):
            cases = suite.findall("testcase")
            if not cases or len(cases) != int(suite.get("tests", "-1")):
                errors.append(f"{group} incomplete {suite.get('name')}")
            if any(int(suite.get(stat, "0")) for stat in ("errors", "failures", "skipped", "disabled")):
                errors.append(f"{group} non-passing suite {suite.get('name')}")
            for case in cases:
                owner = case.get("classname", suite.get("name", ""))
                owner = Path(owner).name if "/" in owner or owner.endswith(".ts") else owner.split(".")[-1]
                name = re.split(r" [›>] ", case.get("name", ""))[-1].split("(")[0]
                # JUnit parameterized cases often use an input-only display name.
                label = name if re.fullmatch(r"test_\w+", name) else "case"
                key = f"{group} · {owner} · {label}"
                observed.setdefault(owner, set()).add(name)
                ran.append(key)
                for result in case:
                    if result.tag in {"error", "failure", "skipped"}:
                        errors.append(f"{key} {result.tag}")
                if case.get("status") in {"notrun", "disabled", "skipped"}:
                    errors.append(f"{key} {case.get('status')}")
    if not ran:
        errors.append(f"{group} no test results")
    for owner, names in expected.items():
        if owner not in observed:
            errors.append(f"{group} missing test suite {owner}")
        for missing in sorted(names - observed.get(owner, set())):
            errors.append(f"{group} missing {owner}.{missing}")
    return ran, errors


def check() -> None:
    java = Path("backend/src")
    frontend = Path("frontend")
    groups = []
    for task in ("test", "functionalTest", "mysqlTest"):
        paths = sorted(Path("backend/build/test-results", task).glob("TEST-*.xml"))
        groups.append((task, paths, java_inventory(java, task)))
    groups.extend([
        ("vitest", [frontend / "vitest.xml"], inventory(list((frontend / "src").rglob("*.test.ts*")), BROWSER)),
        ("playwright", [frontend / "e2e.xml"], inventory(list((frontend / "e2e").rglob("*.spec.ts")), BROWSER)),
    ])
    failures, results, lines = [], [], []
    for group, paths, required in groups:
        ran, errors = reports(group, paths, required)
        results.extend(ran)
        failures.extend(errors)
        lines.append(f"{group} · {len(ran)} cases · {'FAILED' if errors else 'passed'}")
    Path("test-results.txt").write_text("\n".join(lines + failures + results) + "\n")
    if "GITHUB_STEP_SUMMARY" in os.environ:
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as summary:
            for text in lines + failures:
                summary.write(f"- {html.escape(text)}\n")
    if failures:
        raise SystemExit("\n".join(failures))


if __name__ == "__main__":
    check()
