#!/usr/bin/env python3
"""Offline tests for the R0 target manifest and probe/targets.py."""
import copy
import importlib.util
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TARGETS_PY = ROOT / "probe/targets.py"
MANIFEST = ROOT / "probe/targets.json"
SPEC = importlib.util.spec_from_file_location("nocturne_targets", TARGETS_PY)
targets_mod = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(targets_mod)

WORLD_PRESENTER_TARGETS = {
    "forge:1.8.9",
    "fabric:1.14", "fabric:1.14.1", "fabric:1.14.2", "fabric:1.14.3", "fabric:1.14.4",
    "fabric:1.15.2", "fabric:1.16.2", "fabric:1.16.3", "fabric:1.16.4", "fabric:1.16.5",
    "fabric:1.17", "fabric:1.17.1", "fabric:1.18", "fabric:1.18.1", "fabric:1.18.2",
    "fabric:1.19", "fabric:1.19.1", "fabric:1.19.2", "fabric:1.19.3", "fabric:1.19.4",
    "fabric:1.20", "fabric:1.20.1", "fabric:1.20.2", "fabric:1.20.3", "fabric:1.20.4",
    "fabric:1.20.5", "fabric:1.20.6", "fabric:1.21", "fabric:1.21.1", "fabric:1.21.10",
    "fabric:1.21.11", "fabric:1.21.2", "fabric:1.21.3", "fabric:1.21.4", "fabric:1.21.5",
    "fabric:1.21.6", "fabric:1.21.7", "fabric:1.21.8", "fabric:1.21.9", "fabric:26.3",
    "fabric:26.4",
}
HOST_1211_TARGETS = {
    "fabric:1.21", "fabric:1.21.1", "fabric:1.21.2", "fabric:1.21.3",
    "fabric:1.21.4", "fabric:1.21.5",
}
R4_MIGRATED_TARGETS = {
    "fabric:1.14", "fabric:1.14.1", "fabric:1.14.2", "fabric:1.14.3",
    "fabric:1.14.4", "fabric:1.15.2",
    "fabric:1.17", "fabric:1.17.1", "fabric:1.18", "fabric:1.18.1",
    "fabric:1.18.2", "fabric:1.19",
    "fabric:1.19.1", "fabric:1.19.2", "fabric:1.19.3", "fabric:1.19.4",
    "fabric:1.20", "fabric:1.20.1", "fabric:1.20.2", "fabric:1.20.3",
    "fabric:1.20.4", "fabric:1.20.5", "fabric:1.20.6",
    "fabric:1.21.6", "fabric:1.21.7", "fabric:1.21.8", "fabric:1.21.9",
    "fabric:1.21.10",
}


class TargetsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data = targets_mod.load_manifest(MANIFEST)

    def test_manifest_validates(self):
        self.assertEqual(targets_mod.validate_manifest(self.data, ROOT), [])
        result = subprocess.run(
            [sys.executable, "-B", str(TARGETS_PY), "validate", "--all"],
            cwd=ROOT, capture_output=True, text=True,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("valid: 103", result.stdout)

    def test_fabric_and_forge_counts(self):
        targets = self.data["targets"]
        fabric = [key for key in targets if key.startswith("fabric:")]
        forge = [key for key in targets if key.startswith("forge:")]
        self.assertEqual(len(fabric), 49)
        self.assertEqual(len(forge), 54)
        ready_fabric = sorted(k for k in fabric if targets[k]["status"] == "ready")
        self.assertEqual(len(ready_fabric), 13)
        self.assertEqual(targets["forge:1.8.9"]["status"], "ready")
        self.assertEqual(
            set(ready_fabric),
            {
                "fabric:1.14.4", "fabric:1.15.2", "fabric:1.16.5", "fabric:1.18.1",
                "fabric:1.19.2", "fabric:1.19.4", "fabric:1.20.6", "fabric:1.21.1",
                "fabric:1.21.2", "fabric:1.21.6", "fabric:1.21.11", "fabric:26.3",
                "fabric:26.4",
            },
        )

    def test_1213_1214_1215_direct_resolution_and_adapters(self):
        for version in ("1.21.3", "1.21.4", "1.21.5"):
            key = f"fabric:{version}"
            resolved = targets_mod.resolve_target(self.data, key, ROOT)
            self.assertEqual(resolved["implementation"], "fabric:1.21.1")
            self.assertEqual(resolved["entry"], "probe/fabric/1.21.1/Host.java")
            self.assertEqual(resolved["bindings_dir"], "probe/fabric/1.21.1")
            self.assertIn("probe/fabric/1.21.1/Host.java", resolved["sources"])
            self.assertEqual(len(resolved["bindings"]), 6)
            for source in resolved["sources"]:
                self.assertTrue((ROOT / source).is_file(), source)
            adapter = (ROOT / f"probe/fabric/{version}/adapter").read_text(encoding="utf8").strip()
            self.assertEqual(adapter, "1.21.1")

    def test_264_and_1212_bindings_reuse(self):
        r264 = targets_mod.resolve_target(self.data, "fabric:26.4", ROOT)
        self.assertEqual(r264["entry"], "probe/fabric/26.4/Host.java")
        self.assertEqual(r264["bindings_dir"], "probe/fabric/26.3")
        self.assertTrue(all(b.startswith("probe/fabric/26.3/") for b in r264["bindings"]))
        self.assertTrue(all(b in r264["sources"] for b in r264["bindings"]))
        r1212 = targets_mod.resolve_target(self.data, "fabric:1.21.2", ROOT)
        self.assertEqual(r1212["entry"], "probe/fabric/1.21.1/Host.java")
        self.assertEqual(r1212["bindings_dir"], "probe/fabric/1.21.1")
        self.assertTrue(all(b.startswith("probe/fabric/1.21.1/") for b in r1212["bindings"]))
        self.assertTrue(all(b in r1212["sources"] for b in r1212["bindings"]))
        # All targets use a direct implementation root (no alias chains).
        targets = self.data["targets"]
        for key, target in targets.items():
            impl = target["resolution"]["implementation"]
            self.assertIn(impl, targets)
            if impl != key:
                self.assertEqual(targets[impl]["resolution"]["implementation"], impl, key)

    def test_reasons_and_unverified_notes(self):
        targets = self.data["targets"]
        for key, target in targets.items():
            if target["status"] in ("probe_only", "blocked", "inventory_only"):
                self.assertTrue(target.get("reason"), key)
            if not target["real_device"]["verified"]:
                self.assertTrue(target["real_device"]["notes"].strip(), key)
        inventory = [k for k, t in targets.items() if t["status"] == "inventory_only"]
        self.assertTrue(inventory)
        self.assertTrue(all(k.startswith("forge:") for k in inventory))

    def test_rejects_missing_file(self):
        data = copy.deepcopy(self.data)
        data["targets"]["fabric:1.21.1"]["entry"] = "probe/fabric/1.21.1/MissingHost.java"
        errors = targets_mod.validate_manifest(data, ROOT)
        self.assertTrue(any("missing entry file" in error for error in errors), errors)

    def test_rejects_duplicate_provider(self):
        data = copy.deepcopy(self.data)
        data["targets"]["fabric:1.14"]["version_dir"] = "probe/fabric/1.14.4"
        errors = targets_mod.validate_manifest(data, ROOT)
        self.assertTrue(any("duplicate provider" in error for error in errors), errors)
        # Duplicate JSON target keys are rejected while loading.
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "targets.json"
            path.write_text(
                '{"schema_version":1,"schema":"x","source_groups":{},"targets":'
                '{"fabric:1.14":{"x":1},"fabric:1.14":{"x":2}}}',
                encoding="utf8",
            )
            with self.assertRaises(targets_mod.TargetError):
                targets_mod.load_manifest(path)

    def test_rejects_alias_chain_and_cycle(self):
        chain = copy.deepcopy(self.data)
        chain["targets"]["fabric:1.21.3"]["resolution"]["implementation"] = "fabric:1.21.2"
        errors = targets_mod.validate_manifest(chain, ROOT)
        self.assertTrue(any("alias chain/cycle" in error for error in errors), errors)
        cycle = copy.deepcopy(self.data)
        cycle["targets"]["fabric:1.21.1"]["resolution"]["implementation"] = "fabric:1.21.2"
        errors = targets_mod.validate_manifest(cycle, ROOT)
        self.assertTrue(any("alias chain/cycle" in error for error in errors), errors)

    def test_rejects_unknown_target_invalid_status_and_missing_reason(self):
        with self.assertRaises(targets_mod.TargetError):
            targets_mod.resolve_target(self.data, "fabric:9.9", ROOT)
        result = subprocess.run(
            [sys.executable, "-B", str(TARGETS_PY), "resolve", "fabric:9.9"],
            cwd=ROOT, capture_output=True, text=True,
        )
        self.assertNotEqual(result.returncode, 0)
        bad_status = copy.deepcopy(self.data)
        bad_status["targets"]["fabric:1.21.1"]["status"] = "bogus"
        errors = targets_mod.validate_manifest(bad_status, ROOT)
        self.assertTrue(any("invalid status" in error for error in errors), errors)
        no_reason = copy.deepcopy(self.data)
        no_reason["targets"]["forge:1.14.3"]["reason"] = None
        errors = targets_mod.validate_manifest(no_reason, ROOT)
        self.assertTrue(any("requires non-empty reason" in error for error in errors), errors)
        # blocked/inventory targets may omit source files when reason is present.
        blocked = copy.deepcopy(self.data)
        blocked["targets"]["forge:99.9"] = {
            "loader": "forge",
            "version_dir": "probe/forgeMissing",
            "resolution": {"implementation": "forge:99.9"},
            "status": "blocked",
            "entry": "probe/forgeMissing/Probe.java",
            "bindings_dir": None,
            "modules": [],
            "source_groups": [],
            "extra_sources": [],
            "jdk": 8,
            "release": 8,
            "version_data": {
                "minecraft": "99.9", "forge": "99.9", "intermediary": None,
                "mapped_jar": None, "mixins": None, "adapter": None, "fabric_api": None,
            },
            "modes": [],
            "requires": [],
            "cache_inputs": [],
            "real_device": {"verified": False, "notes": "blocked inventory fixture"},
            "reason": "no implementation source exists for fixture target",
        }
        self.assertEqual(targets_mod.validate_manifest(blocked, ROOT, "forge:99.9"), [])

    def test_affected_sets(self):
        world = set(targets_mod.affected_targets(self.data, "probe/host/WorldPresenter.java", ROOT))
        self.assertEqual(world, WORLD_PRESENTER_TARGETS)
        host = set(targets_mod.affected_targets(self.data, "probe/fabric/1.21.1/Host.java", ROOT))
        self.assertEqual(host, HOST_1211_TARGETS)
        forge = set(targets_mod.affected_targets(self.data, "probe/forge189/Probe.java", ROOT))
        self.assertEqual(forge, {"forge:1.8.9"})
        directory = set(targets_mod.affected_targets(self.data, "probe/fabric/1.21.1", ROOT))
        self.assertEqual(directory, HOST_1211_TARGETS)
        nametag = set(targets_mod.affected_targets(
            self.data, "probe/host/NameTagPresenter.java", ROOT))
        self.assertEqual(nametag, HOST_1211_TARGETS | R4_MIGRATED_TARGETS | {
            "forge:1.8.9", "fabric:1.16.2", "fabric:1.16.3", "fabric:1.16.4",
            "fabric:1.16.5", "fabric:1.21.11", "fabric:26.3", "fabric:26.4",
        })

    def test_rejects_duplicate_source_providers(self):
        duplicate_group_file = copy.deepcopy(self.data)
        duplicate_group_file["source_groups"]["core"].append("probe/Markers.java")
        errors = targets_mod.validate_manifest(duplicate_group_file, ROOT)
        self.assertTrue(any("duplicate file" in error for error in errors), errors)
        duplicate_group_name = copy.deepcopy(self.data)
        duplicate_group_name["targets"]["fabric:1.21.1"]["source_groups"].append("core")
        errors = targets_mod.validate_manifest(duplicate_group_name, ROOT)
        self.assertTrue(any("duplicate source_group" in error for error in errors), errors)
        duplicate_across_groups = copy.deepcopy(self.data)
        duplicate_across_groups["source_groups"]["hud"].append("probe/Markers.java")
        errors = targets_mod.validate_manifest(duplicate_across_groups, ROOT)
        self.assertTrue(any("duplicate source provider" in error for error in errors), errors)

    def test_r3_killaura_source_scope(self):
        inputs = targets_mod.build_input(self.data, "forge:1.8.9", ROOT)
        for source in (
            "probe/forge189/KillAuraBindings.java",
            "probe/host/KillAuraCapabilities.java",
            "probe/host/KillAuraPresenter.java",
        ):
            self.assertIn(source, inputs["sources"])
        affected = set(targets_mod.affected_targets(
            self.data, "probe/forge189/KillAuraBindings.java", ROOT))
        self.assertEqual(affected, {"forge:1.8.9"})
        for key in HOST_1211_TARGETS:
            fabric_inputs = targets_mod.build_input(self.data, key, ROOT)
            self.assertIn("probe/host/KillAuraCapabilities.java", fabric_inputs["sources"], key)
            self.assertIn("probe/host/KillAuraPresenter.java", fabric_inputs["sources"], key)

    def test_r4_bindings_source_scope(self):
        for key in ("fabric:1.16.2", "fabric:1.16.3", "fabric:1.16.4", "fabric:1.16.5"):
            resolved = targets_mod.resolve_target(self.data, key, ROOT)
            self.assertEqual(resolved["bindings_dir"], "probe/fabric/1.16.5")
            inputs = targets_mod.build_input(self.data, key, ROOT)
            for source in (
                "probe/host/NameTagCapabilities.java",
                "probe/host/NameTagPresenter.java",
                "probe/host/InventoryCapabilities.java",
                "probe/host/InventoryRuntime.java",
                "probe/host/InventoryTickRunner.java",
                "probe/fabric/1.16.5/NameTagBindings.java",
                "probe/fabric/1.16.5/InventoryBindings.java",
                "probe/fabric/1.16.5/KillAuraBindings.java",
            ):
                self.assertEqual(inputs["sources"].count(source), 1, (key, source))
            self.assertEqual(len(inputs["sources"]), len(set(inputs["sources"])), key)
        for key in ("fabric:26.3", "fabric:26.4"):
            resolved = targets_mod.resolve_target(self.data, key, ROOT)
            self.assertEqual(resolved["bindings_dir"], "probe/fabric/26.3")
            inputs = targets_mod.build_input(self.data, key, ROOT)
            for source in (
                "probe/host/NameTagCapabilities.java",
                "probe/host/NameTagPresenter.java",
                "probe/host/InventoryCapabilities.java",
                "probe/host/InventoryRuntime.java",
                "probe/host/InventoryTickRunner.java",
                "probe/fabric/26.3/NameTagBindings.java",
                "probe/fabric/26.3/InventoryBindings.java",
                "probe/fabric/26.3/KillAuraBindings.java",
            ):
                self.assertEqual(inputs["sources"].count(source), 1, (key, source))
            self.assertEqual(len(inputs["sources"]), len(set(inputs["sources"])), key)
        inputs = targets_mod.build_input(self.data, "fabric:1.21.11", ROOT)
        for source in (
            "probe/host/ModuleRuntime.java",
            "probe/host/NameTagCapabilities.java",
            "probe/host/NameTagPresenter.java",
            "probe/host/InventoryCapabilities.java",
            "probe/host/InventoryRuntime.java",
            "probe/host/InventoryTickRunner.java",
            "probe/fabric/1.21.11/NameTagBindings.java",
            "probe/fabric/1.21.11/InventoryBindings.java",
        ):
            self.assertEqual(inputs["sources"].count(source), 1, source)
        self.assertEqual(len(inputs["sources"]), len(set(inputs["sources"])), "fabric:1.21.11")
        forge = targets_mod.build_input(self.data, "forge:1.8.9", ROOT)
        for source in (
            "probe/host/ModuleRuntime.java",
            "probe/forge189/ForgeModules.java",
        ):
            self.assertEqual(forge["sources"].count(source), 1, source)

    def test_r1_nametag_source_scope(self):
        for key in sorted(HOST_1211_TARGETS):
            inputs = targets_mod.build_input(self.data, key, ROOT)
            self.assertIn("probe/host/NameTagCapabilities.java", inputs["sources"], key)
            self.assertIn("probe/host/NameTagPresenter.java", inputs["sources"], key)
            self.assertIn("probe/fabric/1.21.1/NameTagBindings.java", inputs["sources"], key)
        for key in ("fabric:1.14.4", "fabric:1.15.2", "fabric:1.18.1",
                "fabric:1.19.2", "fabric:1.19.4", "fabric:1.20.6",
                "fabric:1.21.6", "fabric:1.21.10"):
            inputs = targets_mod.build_input(self.data, key, ROOT)
            self.assertIn("probe/host/NameTagPresenter.java", inputs["sources"], key)
            self.assertIn("probe/host/InventoryRuntime.java", inputs["sources"], key)
            self.assertIn("probe/host/ModuleCatalog.java", inputs["sources"], key)
            self.assertEqual(len(inputs["sources"]), len(set(inputs["sources"])), key)
        forge = targets_mod.build_input(self.data, "forge:1.8.9", ROOT)
        self.assertIn("probe/host/NameTagCapabilities.java", forge["sources"])
        self.assertIn("probe/host/NameTagPresenter.java", forge["sources"])
        forge_probe = [
            target for key, target in self.data["targets"].items()
            if key.startswith("forge:") and target["status"] == "probe_only"
        ]
        self.assertEqual(len(forge_probe), 28)
        self.assertTrue(all(target["source_groups"] == ["core"] for target in forge_probe))
        for key, target in self.data["targets"].items():
            if key.startswith("forge:") and target["status"] == "probe_only":
                inputs = targets_mod.build_input(self.data, key, ROOT)
                self.assertIn("probe/Markers.java", inputs["sources"], key)
                self.assertIn("probe/forge189/Settings.java", inputs["sources"], key)

    def test_build_input_ready_sources_exist(self):
        ready = [
            key for key, target in self.data["targets"].items()
            if target["status"] in ("ready", "product")
        ]
        self.assertEqual(len(ready), 14)
        for key in ready:
            inputs = targets_mod.build_input(self.data, key, ROOT)
            self.assertTrue(inputs["buildable"], key)
            self.assertTrue(inputs["sources"], key)
            for source in inputs["sources"]:
                self.assertTrue((ROOT / source).is_file(), f"{key}: {source}")
            self.assertTrue((ROOT / inputs["entry"]).is_file(), key)
            self.assertEqual(len(inputs["bindings"]), 6, key)
            for binding in inputs["bindings"]:
                self.assertTrue((ROOT / binding).is_file(), f"{key}: {binding}")
            if key.startswith("fabric:"):
                self.assertIsNotNone(inputs["fabric_api"], key)
                self.assertIsNotNone(inputs["jdk_bin"], key)
                self.assertGreater(inputs["release"], 0, key)
        with self.assertRaises(targets_mod.TargetError):
            targets_mod.build_input(self.data, "forge:1.14.3", ROOT)


if __name__ == "__main__":
    unittest.main()
