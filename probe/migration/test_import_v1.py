import hashlib
import io
import json
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

from import_v1 import main

SAMPLE = Path(__file__).with_name("legacy-v1.json")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


class ImportV1Test(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.root = Path(self.directory.name)
        self.state = self.root / "state"
        self.state.mkdir()

    def invoke(self, *args):
        import sys

        out, err = io.StringIO(), io.StringIO()
        saved = sys.argv
        sys.argv = ["import_v1.py", *args]
        try:
            with redirect_stdout(out), redirect_stderr(err):
                code = main()
        finally:
            sys.argv = saved
        return code, out.getvalue(), err.getvalue()

    def test_preview_apply_and_repeat(self):
        settings = self.state / "settings"
        settings.write_text("1\nnames false\nnameScale 125\n")
        before = digest(settings)
        sample_before = digest(SAMPLE)
        code, out, _ = self.invoke(str(SAMPLE), str(self.state))
        self.assertEqual(0, code)
        self.assertIn("names: false -> true", out)
        self.assertIn("nameScale: 125 -> 150", out)
        self.assertIn("not migrated: modules.NameTags.bind=82", out)
        self.assertIn("rainbow", out)
        self.assertEqual(before, digest(settings), "preview must not write")

        code, out, _ = self.invoke(str(SAMPLE), str(self.state), "--apply")
        self.assertEqual(0, code)
        self.assertEqual("1\nnames true\nnameScale 150\n", settings.read_text())
        self.assertEqual(sample_before, digest(SAMPLE), "legacy sample must stay unchanged")
        after = digest(settings)

        code, out, _ = self.invoke(str(SAMPLE), str(self.state), "--apply")
        self.assertEqual(0, code)
        self.assertIn("no changes", out)
        self.assertEqual(after, digest(settings), "second import must be idempotent")

    def test_apply_creates_config_from_defaults(self):
        code, out, _ = self.invoke(str(SAMPLE), str(self.state), "--apply")
        self.assertEqual(0, code)
        self.assertEqual("1\nnames true\nnameScale 150\n", (self.state / "settings").read_text())

    def test_future_target_config_is_read_only(self):
        settings = self.state / "settings"
        settings.write_text("2\nnames false\n")
        before = digest(settings)
        code, _, err = self.invoke(str(SAMPLE), str(self.state), "--apply")
        self.assertEqual(1, code)
        self.assertIn("Unsupported target configuration version: 2", err)
        self.assertEqual(before, digest(settings))

    def test_future_or_invalid_legacy_rejected(self):
        bad = self.root / "bad.json"
        for version in (2, 0, "1"):
            bad.write_text(json.dumps({"version": version, "modules": {}}))
            code, _, err = self.invoke(str(bad), str(self.state), "--apply")
            self.assertEqual(1, code)
            self.assertIn("Unsupported legacy version", err)
            self.assertFalse((self.state / "settings").exists())

    def test_scale_range_and_clamp(self):
        sample = json.loads(SAMPLE.read_text())

        def write_scale(value):
            data = json.loads(json.dumps(sample))
            data["modules"]["NameTags"]["values"]["scale"] = value
            bad = self.root / "scale.json"
            bad.write_text(json.dumps(data))
            return bad

        for value in (-1, 0.1, 2.1, "1.5", True):
            code, _, err = self.invoke(str(write_scale(value)), str(self.state), "--apply")
            self.assertEqual(1, code, value)
            self.assertFalse((self.state / "settings").exists())

        code, out, _ = self.invoke(str(write_scale(0.25)), str(self.state), "--apply")
        self.assertEqual(0, code)
        self.assertIn("clamped to 50%", out)
        self.assertEqual(50, int((self.state / "settings").read_text().split("nameScale ")[1]))

    def test_invalid_target_rejected(self):
        settings = self.state / "settings"
        for text in ("1\nnames true\nnames false\n", "1\naccent 10\n", "1\nnameScale -5\n"):
            settings.write_text(text)
            before = digest(settings)
            code, _, err = self.invoke(str(SAMPLE), str(self.state), "--apply")
            self.assertEqual(1, code, text)
            self.assertEqual(before, digest(settings))


if __name__ == "__main__":
    unittest.main()
