package com.mintmachine.claimward;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hook counter: a hook that landed is a call from the target's own code into a claimward$ handler. */
class HooksTest {
    private static ClassNode target(int callsFromTarget) {
        ClassNode c = new ClassNode();
        c.name = "x/Target";
        MethodNode own = new MethodNode(Opcodes.ACC_STATIC, "isReachable", "()Z", null, null);
        for (int i = 0; i < callsFromTarget; i++) {
            own.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "x/Target",
                    "handler$zza000$claimward$notInClaims", "()V", false));
        }
        own.instructions.add(new InsnNode(Opcodes.ICONST_1));
        c.methods.add(own);
        // the merged handler itself, which calls into Claims: not a hook
        MethodNode handler = new MethodNode(Opcodes.ACC_STATIC, "handler$zza000$claimward$notInClaims", "()V",
                null, null);
        handler.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/mintmachine/claimward/Claims",
                "claimward$fake", "()Z", false));
        c.methods.add(handler);
        return c;
    }

    @Test
    void countsHooksAndNamesTheMissingOnes() {
        int before = Hooks.count();
        Hooks.record("com.mintmachine.claimward.mixin.FibreGrowthMixin", Hooks.countIn(target(1)));
        Hooks.record("com.mintmachine.claimward.mixin.TaintSproutingMixin", Hooks.countIn(target(0)));
        Hooks.record("com.mintmachine.claimward.mixin.TaintBiomeManagerMixin", Hooks.countIn(target(2)));
        assertEquals(before + 3, Hooks.count());
        String missing = Hooks.missing();
        assertTrue(missing.contains("TaintSproutingMixin (0/1)"), missing);
        assertTrue(!missing.contains("FibreGrowthMixin") && !missing.contains("TaintBiomeManagerMixin"), missing);
        assertEquals(7, Hooks.EXPECTED_HOOKS);
    }

    @Test
    void expectedTargetsMatchTheMixins() throws IOException {
        for (Map.Entry<String, Hooks.Expected> e : Hooks.EXPECTED.entrySet()) {
            String path = "com/mintmachine/claimward/mixin/" + e.getKey() + ".class";
            try (InputStream in = HooksTest.class.getClassLoader().getResourceAsStream(path)) {
                assertNotNull(in, path);
                ClassNode node = new ClassNode();
                new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
                assertEquals(List.of(e.getValue().target()), mixinTargets(node), e.getKey());
            }
        }
    }

    @Test
    void namesTheTargetsThatCantBeLoaded() {
        // Thaumaturge isn't on the test class path, so none of its classes load
        List<String> notFound = Hooks.loadTargets(HooksTest.class.getClassLoader());
        assertEquals(Hooks.EXPECTED.size(), notFound.size());
        assertTrue(notFound.contains("TaintSprouting"), notFound.toString());
    }

    /** The {@code targets} of a class's {@code @Mixin} annotation (class-retention, so read from the bytes). */
    private static List<?> mixinTargets(ClassNode node) {
        for (AnnotationNode a : node.invisibleAnnotations) {
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                for (int i = 0; i < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("targets")) {
                        return (List<?>) a.values.get(i + 1);
                    }
                }
            }
        }
        return List.of();
    }
}
