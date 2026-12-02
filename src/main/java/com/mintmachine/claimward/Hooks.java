package com.mintmachine.claimward;

import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts the hooks that actually landed. Every injector is optional ({@code defaultRequire: 0}), so a Thaumaturge
 * update that renames a method skips that hook instead of stopping the game; this finds out which ones are missing
 * so the log can say so. Filled in by {@link WardPlugin} as each mixin is applied.
 */
public final class Hooks {
    private static final String THAUMATURGE = "com.leclowndu93150.thaumaturge.content.";

    /** A mixin's target class, as in its {@code @Mixin(targets = ...)}, and its hooks when every method is found. */
    record Expected(String target, int hooks) {}

    /** Per mixin, for Thaumaturge 1.1.1. */
    static final Map<String, Expected> EXPECTED = new TreeMap<>(Map.of(
            "FibreGrowthMixin", new Expected(THAUMATURGE + "taint.spread.FibreGrowth", 1),
            "TaintSproutingMixin", new Expected(THAUMATURGE + "taint.spread.TaintSprouting", 1),
            "TaintGrazeGoalMixin", new Expected(THAUMATURGE + "taint.entity.TaintGrazeGoal", 1),
            "TaintSplosionMixin", new Expected(THAUMATURGE + "taint.spread.TaintSplosion", 1),
            "TaintBiomeManagerMixin", new Expected(THAUMATURGE + "taint.ecology.TaintBiomeManager", 2),
            "BlockEntityNodeMixin", new Expected(THAUMATURGE + "aura.node.BlockEntityNode", 1)));
    public static final int EXPECTED_HOOKS = EXPECTED.values().stream().mapToInt(Expected::hooks).sum();
    private static final Map<String, Integer> FOUND = new ConcurrentHashMap<>();

    private Hooks() {}

    /** A hook that landed is a call from the target's own code into one of our handlers (named claimward$...). */
    public static int countIn(ClassNode target) {
        int calls = 0;
        for (MethodNode m : target.methods) {
            if (m.name.contains("claimward$")) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode call && call.name.contains("claimward$")) {
                    calls++;
                }
            }
        }
        return calls;
    }

    public static void record(String mixinClassName, int hooks) {
        FOUND.merge(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1), hooks, Integer::sum);
    }

    /**
     * A mixin is applied when its target class is loaded, and most of Thaumaturge's taint classes aren't loaded until
     * taint first does something. Loads every target now, without running its static initialiser, so all the hooks
     * are in place and can be counted.
     *
     * @return the simple names of the targets that couldn't be loaded (renamed or removed by a Thaumaturge update)
     */
    public static List<String> loadTargets(ClassLoader loader) {
        List<String> notFound = new ArrayList<>();
        for (Expected e : EXPECTED.values()) {
            try {
                Class.forName(e.target(), false, loader);
            } catch (ClassNotFoundException | LinkageError ex) {
                notFound.add(e.target().substring(e.target().lastIndexOf('.') + 1));
            }
        }
        return notFound;
    }

    /** Hooks in place so far. */
    public static int count() {
        return FOUND.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** "Mixin (found/expected)" for every mixin short of its hooks. */
    public static String missing() {
        StringBuilder b = new StringBuilder();
        EXPECTED.forEach((name, expected) -> {
            int got = FOUND.getOrDefault(name, 0);
            if (got < expected.hooks()) {
                b.append(b.isEmpty() ? "" : ", ").append(name).append(" (").append(got).append('/')
                        .append(expected.hooks()).append(')');
            }
        });
        return b.toString();
    }
}
