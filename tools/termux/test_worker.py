"""Host integration test. Run after resolving the sample dependencies explicitly."""
import hashlib
from pathlib import Path
import tempfile
import unittest
import uuid
import zipfile
import worker


class WorkerTest(unittest.TestCase):
    def run_source(self, data):
        job = str(uuid.uuid4())
        folder = Path(self.temp.name)
        (folder / (job + ".running")).touch()
        (folder / (job + ".kt")).write_bytes(data)
        worker.build(folder, job, "Host test")
        self.log = (folder / (job + ".log")).read_text()
        print(self.log, flush=True)
        self.assertFalse((folder / (job + ".kt")).exists())
        return folder / job

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)

    def test_valid(self):
        job = self.run_source((worker.PROJECT / worker.SOURCE).read_bytes())
        self.assertTrue(job.with_suffix(".ok").is_file(), self.log)
        apk = job.with_suffix(".apk")
        self.assertEqual(job.with_suffix(".ok").read_text(), hashlib.sha256(apk.read_bytes()).hexdigest())
        with zipfile.ZipFile(apk) as archive:
            self.assertIn(b"Compiled from Kotlin", archive.read("classes.dex"))
            self.assertIn("resources.arsc", archive.namelist())

    def test_invalid(self):
        job = self.run_source(b"package dev.builderapp.pocket\nclass MainActivity { val broken = }")
        self.assertTrue(job.with_suffix(".error").is_file())
        self.assertIn("MainActivity.kt", self.log)
        self.assertFalse(job.with_suffix(".apk").exists())


if __name__ == "__main__":
    unittest.main()
