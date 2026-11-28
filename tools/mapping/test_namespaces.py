#!/usr/bin/env python3
"""intermediary 名称与描述符配对回归。"""

import unittest

from namespaces import AnchorResolver, AnchorTable, Intermediary, ModernResolver


class AbsentReasonTest(unittest.TestCase):
    def resolver(self, index):
        resolver = ModernResolver.__new__(ModernResolver)
        resolver.index = index
        resolver._supers = {}
        resolver.to_obf = {"example/Type": "example/RuntimeType"}
        resolver.mojmap = type("MojmapStub", (), {
            "methods": {}, "fields": {}, "from_obf": {},
            "class_of": lambda self, key: "example/RuntimeType" if key == "example/Type" else None,
        })()
        return resolver

    def test_missing_class_without_jar_is_not_verified(self):
        self.assertEqual("unverified", self.resolver(None).absent_reason(
            "example/Missing", "class", None))

    def test_jar_hit_for_missing_class_is_ambiguous(self):
        index = type("Index", (), {"exists": lambda self, name: True})()
        self.assertEqual("ambiguous", self.resolver(index).absent_reason(
            "example/Missing", "class", None))

    def test_member_absence_is_checked_against_runtime_owner(self):
        index = type("Index", (), {
            "reachable": lambda self, owner, kind, name, signature=None: kind == "method",
            "class_info": lambda self, name: None,
        })()
        resolver = self.resolver(index)
        self.assertEqual("ambiguous", resolver.absent_reason("example/Type", "method", "tick"))
        self.assertEqual("verified", resolver.absent_reason("example/Type", "field", "missing"))


class IntermediaryTest(unittest.TestCase):
    def test_descriptor_miss_does_not_borrow_overload_name(self):
        intermediary = Intermediary(
            "v1\tofficial\tintermediary\n"
            "CLASS\tvg\tnet/minecraft/class_1297\n"
            "METHOD\tvg\t(DDD)D\td\tmethod_5649\n"
        )

        self.assertEqual("method_5649", intermediary.method("vg", "d", "(DDD)D"))
        self.assertIsNone(intermediary.method("vg", "d", "()Lbhe;"),
                          "position 不得借用 distanceToSqr 的 intermediary ID")
        self.assertEqual("method_5649", intermediary.method("vg", "d", None),
                         "只有显式无描述符查询才允许按名字回退")


class ModernResolverFabricTest(unittest.TestCase):
    def resolver(self, tiny):
        resolver = ModernResolver.__new__(ModernResolver)
        resolver.index = None
        resolver._supers = {}
        resolver.to_obf = {"example/Level": "cmm", "example/LevelReader": "cls"}
        resolver.to_fabric = {}
        resolver.to_forge = {}
        resolver.has_forge = False
        resolver.has_neoforge = False
        resolver.intermediary = Intermediary(tiny)
        resolver.mojmap = type("MojmapStub", (), {
            "methods": {("example/Level", "getBlockState"): {("a", "()V")}},
            "fields": {},
            "from_obf": {},
            "class_of": lambda self, key: "cmm" if key == "example/Level" else None,
        })()
        resolver._ancestors = lambda canonical: (
            ["example/Level", "example/LevelReader"] if canonical == "example/Level" else [canonical])
        return resolver

    def test_intermediary_id_is_found_on_the_declaring_ancestor(self):
        resolver = self.resolver(
            "v1\tofficial\tintermediary\n"
            "CLASS\tcmm\tnet/minecraft/class_1\n"
            "CLASS\tcls\tnet/minecraft/class_2\n"
            "METHOD\tcls\t()V\ta\tmethod_8320\n")
        answer = resolver.resolve_method("example/Level", "getBlockState", None)
        self.assertEqual("method_8320", answer["fabric"][0])

    def test_unresolved_intermediary_does_not_fabricate_a_canonical_fabric_name(self):
        resolver = self.resolver("v1\tofficial\tintermediary\n")
        answer = resolver.resolve_method("example/Level", "getBlockState", None)
        self.assertEqual("a", answer["vanilla"][0])
        self.assertNotIn("fabric", answer,
                         "Fabric 运行期不存在规范名，查不到时应省略该命名空间")

    def test_anchor_recovers_a_member_missing_from_mojmap(self):
        resolver = self.resolver(
            "v1\tofficial\tintermediary\n"
            "CLASS\tcmm\tnet/minecraft/class_1\n"
            "CLASS\tcls\tnet/minecraft/class_2\n"
            "METHOD\tcls\t()V\ta\tmethod_8320\n")
        resolver.mojmap.methods = {}
        anchor = AnchorTable({"classes": {"example/Level": {
            "names": {"fabric": "net.minecraft.class_2"},
            "methods": {"getBlockState": {
                "names": {"fabric": "method_8320"}, "signatures": {"fabric": "()V"}}},
        }}})
        resolver.anchor_resolver = AnchorResolver("1.16.5", anchor, resolver.intermediary, None)

        answer = resolver.resolve_method("example/Level", "getBlockState", None)
        self.assertEqual("a", answer["vanilla"][0])
        self.assertEqual("method_8320", answer["fabric"][0])

    def test_anchor_candidate_missing_from_current_jar_is_rejected(self):
        resolver = self.resolver(
            "v1\tofficial\tintermediary\n"
            "CLASS\tcmm\tnet/minecraft/class_1\n"
            "CLASS\tcls\tnet/minecraft/class_2\n"
            "METHOD\tcls\t()V\ta\tmethod_8320\n")
        resolver.mojmap.methods = {}
        resolver.index = type("Index", (), {
            "reachable": lambda self, owner, kind, name, signature=None: False,
        })()
        anchor = AnchorTable({"classes": {"example/Level": {
            "names": {"fabric": "net.minecraft.class_2"},
            "methods": {"getBlockState": {
                "names": {"fabric": "method_8320"}, "signatures": {"fabric": "()V"}}},
        }}})
        resolver.anchor_resolver = AnchorResolver("1.16.5", anchor, resolver.intermediary, None)

        self.assertIsNone(resolver.resolve_method("example/Level", "getBlockState", None),
                          "旧锚点不能覆盖本版 jar 的反证")


if __name__ == "__main__":
    unittest.main()
