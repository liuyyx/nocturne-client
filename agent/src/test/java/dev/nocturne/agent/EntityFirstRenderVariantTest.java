package dev.nocturne.agent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.mapping.Mapping;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 1.21.5–1.21.8 的 entity-first 重载必须能从 state 映射推导出来。 */
class EntityFirstRenderVariantTest {
    @Test void insertsPartialTickAndUsesRuntimeEntityNames() {
        Set<String> out = new LinkedHashSet<String>();
        NocturneAgent.addEntityFirstRenderVariants(mapping(), "(Lhec;DDDLfld;Lgrn;I)V", out);

        assertTrue(out.contains("(Lbxe;DDDFLfld;Lgrn;I)V"));
        assertTrue(out.contains("(Lnet/minecraft/world/entity/Entity;DDDFLfld;Lgrn;I)V"));
        assertFalse(out.contains("(Lbxe;DDDLfld;Lgrn;I)V"), "entity-first 重载必须带 partial tick");
    }

    @Test void doesNotInsertPartialTickTwice() {
        Set<String> out = new LinkedHashSet<String>();
        NocturneAgent.addEntityFirstRenderVariants(mapping(), "(Lhec;DDDFLfld;Lgrn;I)V", out);
        assertTrue(out.contains("(Lbxe;DDDFLfld;Lgrn;I)V"));
        assertFalse(out.contains("(Lbxe;DDDFFLfld;Lgrn;I)V"));
    }

    private static Mapping mapping() {
        return new Mapping() {
            @Override public String describe() { return "test"; }
            @Override public String className(ClassType type) {
                return type == ClassType.ENTITY ? "bxe" : type.canonicalName();
            }
            @Override public List<String> classNameCandidates(ClassType type) {
                return type == ClassType.ENTITY
                        ? Arrays.asList("bxe", "net.minecraft.world.entity.Entity")
                        : Collections.singletonList(type.canonicalName());
            }
            @Override public String methodName(ClassType owner, String canonicalName, String descriptor) {
                return canonicalName;
            }
            @Override public String fieldName(ClassType owner, String canonicalName) {
                return canonicalName;
            }
            @Override public boolean isIdentity() { return false; }
        };
    }
}
