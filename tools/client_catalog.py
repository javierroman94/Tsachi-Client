#!/usr/bin/env python3
"""Generate an internal preview inventory; never publish or install artifacts."""
import argparse
import hashlib
import json
import re
import zipfile
from pathlib import Path

MC = re.compile(r"[0-9]+(?:\.[0-9]+){1,2}")
VERSION = re.compile(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?")
LEGACY = ("1.7.10", "1.8.9", "1.12.2")


def mod_version(properties):
    versions = [line.split("=", 1)[1].strip() for line in properties.read_text().splitlines()
                if line.startswith("mod_version=")]
    if len(versions) != 1 or not VERSION.fullmatch(versions[0]):
        raise ValueError(f"invalid mod_version in {properties}")
    return versions[0]


def expected_versions(root):
    expected = {}
    for family, matrix, properties in (
        ("fabric", root / "versions.json", root / "gradle.properties"),
        ("fabric-26", root / "mj26/versions.json", root / "mj26/gradle.properties"),
        ("legacy-fabric", None, root / "legacy/gradle.properties"),
    ):
        version = mod_version(properties)
        rows = json.loads(matrix.read_text())["include"] if matrix else [
            {"mc": mc, "java": 8} for mc in LEGACY
        ]
        for row in rows:
            mc = row["mc"]
            if not MC.fullmatch(mc) or mc in expected:
                raise ValueError(f"invalid or duplicate Minecraft version: {mc}")
            java = 25 if family == "fabric-26" else row["java"]
            expected[mc] = (version, family, java)
    if len({row[0] for row in expected.values()}) != 1:
        raise ValueError("client mod_version differs across build families")
    return expected


def sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def inspect_jar(path, mc, version, family, java):
    if path.is_symlink() or not path.is_file():
        raise ValueError(f"not a regular JAR: {path.name}")
    with zipfile.ZipFile(path) as jar:
        entries = [i for i in jar.infolist() if i.filename == "fabric.mod.json"]
        if len(entries) != 1 or entries[0].file_size > 64 * 1024:
            raise ValueError(f"missing, duplicate or oversized metadata: {path.name}")
        metadata = json.loads(jar.read(entries[0]))
    expected_range = mc if family == "legacy-fabric" else "~" + mc
    expected_version = f"{version}+mc{mc}"
    depends = metadata.get("depends", {})
    if (metadata.get("id") != "nova_client" or
            metadata.get("name") != "TSÁCHI Client" or
            metadata.get("version") != expected_version or
            metadata.get("environment") != "client" or
            depends.get("minecraft") != expected_range or
            not metadata.get("entrypoints", {}).get("client")):
        raise ValueError(f"unexpected client identity or compatibility: {path.name}")
    if family != "legacy-fabric" and depends.get("java") != f">={java}":
        raise ValueError(f"unexpected Java requirement: {path.name}")
    loader = depends.get("fabricloader")
    if not isinstance(loader, str) or not loader:
        raise ValueError(f"missing Fabric Loader requirement: {path.name}")
    return {
        "minecraft": mc, "family": family, "java": java,
        "loader_requirement": loader, "mod_id": metadata["id"],
        "mod_version": expected_version, "filename": path.name,
        "bytes": path.stat().st_size, "sha256": sha256(path),
    }


def generate(root, jars, commit):
    if not re.fullmatch(r"[0-9a-f]{40}", commit):
        raise ValueError("source commit must be a full Git SHA")
    expected = expected_versions(root)
    filenames = {
        f"nova-client-{version}+mc{mc}.jar": (mc, version, family, java)
        for mc, (version, family, java) in expected.items()
    }
    actual = {p.name: p for p in jars.glob("*.jar")}
    missing = sorted(filenames.keys() - actual.keys())
    unexpected = sorted(actual.keys() - filenames.keys())
    if missing or unexpected:
        raise ValueError(f"JAR inventory mismatch; missing={missing}; unexpected={unexpected}")
    artifacts = [inspect_jar(actual[name], *values)
                 for name, values in sorted(filenames.items())]
    return {
        "schema": 1, "channel": "internal-preview", "source_commit": commit,
        "signed": False, "runtime_verified": False, "artifacts": artifacts,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jars", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--commit", required=True)
    parser.add_argument("--repo-root", type=Path, default=Path(__file__).resolve().parents[1])
    args = parser.parse_args()
    try:
        catalog = generate(args.repo_root, args.jars, args.commit)
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(catalog, indent=2, ensure_ascii=False) + "\n")
    except (OSError, ValueError, KeyError, TypeError, AttributeError, zipfile.BadZipFile) as exc:
        parser.exit(1, f"Catalog rejected: {exc}\n")
    print(f"Validated {len(catalog['artifacts'])} internal preview JARs")


if __name__ == "__main__":
    main()
