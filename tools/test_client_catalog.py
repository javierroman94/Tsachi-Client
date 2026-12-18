import hashlib
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from client_catalog import expected_versions, generate

COMMIT = "a" * 40


class CatalogTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        for directory in (self.root, self.root / "mj26", self.root / "legacy"):
            directory.mkdir(exist_ok=True)
            (directory / "gradle.properties").write_text("mod_version=0.10.0\n")
        (self.root / "versions.json").write_text(json.dumps({"include": [{"mc": "1.21.1", "java": 21}]}))
        (self.root / "mj26/versions.json").write_text(json.dumps({"include": [{"mc": "26.3"}]}))
        self.jars = self.root / "jars"
        self.jars.mkdir()
        for mc, (v, family, java) in expected_versions(self.root).items():
            self.jar(mc, v, family, java)

    def jar(self, mc, version, family, java, **changes):
        path = self.jars / f"nova-client-{version}+mc{mc}.jar"
        metadata = {
            "id": "nova_client", "name": "TSÁCHI Client",
            "version": f"{version}+mc{mc}", "environment": "client",
            "entrypoints": {"client": ["test.Entry"]},
            "depends": {"minecraft": mc if family == "legacy-fabric" else "~" + mc,
                        "fabricloader": ">=0.14.0", "java": f">={java}"},
        }
        metadata.update(changes)
        with zipfile.ZipFile(path, "w") as z:
            z.writestr("fabric.mod.json", json.dumps(metadata))
        return path

    def test_valid_catalog(self):
        catalog = generate(self.root, self.jars, COMMIT)
        self.assertEqual(len(catalog["artifacts"]), 5)
        self.assertEqual(catalog["source_commit"], COMMIT)
        self.assertFalse(catalog["signed"])
        self.assertFalse(catalog["runtime_verified"])
        for item in catalog["artifacts"]:
            data = (self.jars / item["filename"]).read_bytes()
            self.assertEqual(item["sha256"], hashlib.sha256(data).hexdigest())
            self.assertEqual(item["bytes"], len(data))

    def test_missing_artifact(self):
        (self.jars / "nova-client-0.10.0+mc26.3.jar").unlink()
        with self.assertRaisesRegex(ValueError, "missing="):
            generate(self.root, self.jars, COMMIT)

    def test_unexpected_artifact(self):
        (self.jars / "other.jar").touch()
        with self.assertRaisesRegex(ValueError, "unexpected="):
            generate(self.root, self.jars, COMMIT)

    def test_wrong_metadata(self):
        self.jar("1.21.1", "0.10.0", "fabric", 21, id="other_mod")
        with self.assertRaisesRegex(ValueError, "identity"):
            generate(self.root, self.jars, COMMIT)

    def test_wrong_java(self):
        self.jar("26.3", "0.10.0", "fabric-26", 21)
        with self.assertRaisesRegex(ValueError, "Java"):
            generate(self.root, self.jars, COMMIT)

    def test_inconsistent_version(self):
        (self.root / "legacy/gradle.properties").write_text("mod_version=0.11.0\n")
        with self.assertRaisesRegex(ValueError, "differs"):
            generate(self.root, self.jars, COMMIT)

    def test_invalid_commit(self):
        with self.assertRaisesRegex(ValueError, "Git SHA"):
            generate(self.root, self.jars, "a1")

    def test_wrong_minecraft(self):
        self.jar("1.21.1", "0.10.0", "fabric", 21,
                 depends={"minecraft": "~1.21.2", "java": ">=21", "fabricloader": ">=0.14.0"})
        with self.assertRaisesRegex(ValueError, "compatibility"):
            generate(self.root, self.jars, COMMIT)
