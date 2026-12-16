import tempfile
import unittest
from pathlib import Path

from check_reports import MYSQL, java_inventory, reports
from release import can_build, first_receipt, require_previous, verify_archive, verify_source


def receipt(stage: str, identity: str, index: int = 1) -> dict:
    return {"id": index, "state": "success", "creator": {"login": "github-actions[bot]"},
            "context": f"ai4se/{stage}", "description": identity}


class ReleasePipelineTests(unittest.TestCase):
    def test_rejects_changed_archive_when_digest_does_not_match(self):
        with tempfile.TemporaryDirectory() as directory:
            archive = Path(directory) / "release.tar.gz"
            archive.write_bytes(b"immutable")
            with self.assertRaises(ValueError):
                verify_archive(archive, "0" * 64)

    def test_allows_first_package_when_no_pin_exists(self):
        self.assertTrue(can_build(None, 0))

    def test_rejects_replacement_when_artifact_already_exists(self):
        with self.assertRaises(ValueError):
            can_build(None, 1)

    def test_skips_rebuild_when_commit_is_pinned(self):
        self.assertFalse(can_build(receipt("package", "123"), 1))

    def test_keeps_original_when_second_receipt_exists(self):
        records = [receipt("package", "new", 9), receipt("package", "old", 3)]
        self.assertEqual(first_receipt(records, "package")["description"], "old")

    def test_rejects_uat_when_sit_missing(self):
        records = [receipt("package", "123"), receipt("dev", "123")]
        with self.assertRaisesRegex(ValueError, "sit"):
            require_previous(records, "uat", "123")

    def test_rejects_sit_when_dev_has_other_artifact(self):
        records = [receipt("package", "123"), receipt("dev", "456")]
        with self.assertRaisesRegex(ValueError, "dev"):
            require_previous(records, "sit", "123")

    def test_rejects_promotion_when_source_run_failed(self):
        run = {"head_sha": "a", "head_branch": "b", "event": "push",
               "path": ".github/workflows/promote-artifact.yml", "conclusion": "failure"}
        with self.assertRaisesRegex(ValueError, "succeeded"):
            verify_source(run, "package", "a", "b")

    def test_includes_extra_mysql_cases_when_tagged_suite_grows(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            suite = root / "functional-test/MySqlFoundationTest.java"
            suite.parent.mkdir()
            suite.write_text('@Tag("mysql") class MySqlFoundationTest { @Test void test_new() {} }')

            required = java_inventory(root, "mysqlTest")

            self.assertEqual(required["MySqlFoundationTest"], MYSQL | {"test_new"})

    def test_rejects_mysql_when_reports_missing(self):
        _, failures = reports("mysqlTest", [], {"MySqlFoundationTest": MYSQL})
        self.assertIn("mysqlTest no test results", failures)

    def test_rejects_report_when_case_skipped(self):
        with tempfile.TemporaryDirectory() as directory:
            xml = Path(directory) / "report.xml"
            xml.write_text('<testsuite tests="1" name="a"><testcase name="test_it"><skipped/></testcase></testsuite>')
            _, failures = reports("vitest", [xml], {})
            self.assertIn("vitest · a · test_it skipped", failures)

    def test_rejects_report_when_expected_test_not_run(self):
        with tempfile.TemporaryDirectory() as directory:
            xml = Path(directory) / "report.xml"
            xml.write_text('<testsuite tests="1" name="a"><testcase name="test_a"/></testsuite>')
            _, failures = reports("test", [xml], {"a": {"test_a", "test_b"}})
            self.assertIn("test missing a.test_b", failures)


if __name__ == "__main__":
    unittest.main()
