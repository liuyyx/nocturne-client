package dev.nocturne.client.game;

import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.mapping.IdentityMapping;
import dev.nocturne.client.mapping.Mapping;
import dev.nocturne.client.mapping.ObfuscatedMapping;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link GameBridge} 的单元测试：验证反射桥按映射表生成候选类名、类路径上没有游戏类时
 * 降级为「未解析」而不抛异常、字段读取严格走映射表，以及恒等映射下带参调用按实参推导形参。
 */
class GameBridgeTest {

    /**
     * 字段名重命名映射：把 {@code player} 映射成 {@code localPlayer}。
     *
     * <p>用于证明字段读取确实经过映射表——硬编码 {@code "player"} 的实现会读到诱饵字段的值。
     */
    static final class RenamingMapping implements Mapping {
        @Override
        public String describe() {
            return "renaming";
        }

        @Override
        public String className(ClassType type) {
            return type.canonicalName();
        }

        @Override
        public String methodName(ClassType owner, String canonicalName, String descriptor) {
            return canonicalName;
        }

        @Override
        public String fieldName(ClassType owner, String canonicalName) {
            return "player".equals(canonicalName) ? "localPlayer" : canonicalName;
        }

        @Override
        public boolean isIdentity() {
            return false;
        }
    }

    /** 同时持有诱饵字段 {@code player} 与真实映射字段 {@code localPlayer} 的宿主 */
    static final class Holder {
        @SuppressWarnings("unused")
        private final String player = "hardcoded-decoy";
        @SuppressWarnings("unused")
        private final String localPlayer = "mapped-value";
    }

    static final class ConstructorTarget {
        final String selected;

        ConstructorTarget(CharSequence value) {
            selected = "char-sequence";
        }

        ConstructorTarget(Object value) {
            selected = "object";
        }

        ConstructorTarget(String value) {
            selected = "exact";
        }
    }

    /** 带多个同名重载的宿主，用于验证恒等映射下按实参推导形参 */
    static final class Overloaded {
        @SuppressWarnings("unused")
        String pick() {
            return "none";
        }

        @SuppressWarnings("unused")
        String pick(int value) {
            return "int:" + value;
        }

        @SuppressWarnings("unused")
        String pick(String value) {
            return "str:" + value;
        }

        @SuppressWarnings("unused")
        String respawnPlayer(int times) {
            return "respawn:" + times;
        }
    }

    static final class EyeVector {
        final double y;

        EyeVector(double y) {
            this.y = y;
        }
    }

    static final class EyePositionEntity {
        EyeVector getEyePosition() {
            return new EyeVector(-48.38);
        }

        EyeVector position() {
            return new EyeVector(-50.0);
        }
    }

    @Test
    void eyeHeightIsRelativeToFeetRatherThanWorldOrigin() {
        GameBridge bridge = new GameBridge(null, new IdentityMapping());
        assertEquals(1.62, bridge.entityEyeHeight(new EyePositionEntity()), 1.0e-6);
    }

    static final class EntityEventPacket {
        private final int entityId = 42;
        byte getEventId() { return 35; }
    }

    @Test
    void entityEventUsesPacketIdFieldRatherThanNonexistentGetter() {
        TestMapping mapping = new TestMapping(FakeMinecraft.class)
                .classOverride(ClassType.CLIENTBOUND_ENTITY_EVENT, EntityEventPacket.class);
        GameBridge bridge = new GameBridge(null, mapping);
        assertArrayEquals(new int[]{35, 42}, bridge.entityEventData(new EntityEventPacket()));
    }

    static final class PlayersWorld {
        public java.util.List<Object> players() {
            return java.util.Arrays.<Object>asList("one", null, "two");
        }
    }

    @Test
    void reusablePlayerListReplacesOldValuesAndClearsWithoutWorld() {
        FakeMinecraft.reset();
        try {
            FakeMinecraft.instance.level = new PlayersWorld();
            GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class));
            java.util.List<Object> players = new java.util.ArrayList<Object>();
            players.add("stale");
            bridge.worldPlayers(players);
            assertEquals(java.util.Arrays.asList("one", "two"), players);
            FakeMinecraft.instance.level = null;
            bridge.worldPlayers(players);
            assertTrue(players.isEmpty());
        } finally {
            FakeMinecraft.reset();
        }
    }

    /**
     * 验证混淆映射下候选类名把映射名排在首位、规范名压尾：四套加载器命名空间按
     * {@code vanilla → fabric → forge → neoforge} 展开（1.8.9 无 NeoForge），
     * 规范名作为最后的兜底，保证不同加载方式下的客户端都能命中。
     */
    @Test
    void obfuscatedCandidatesPreferTheMappedName() {
        GameBridge bridge = new GameBridge(null, ObfuscatedMapping.load("/mappings-1.8.9.json"));
        assertArrayEquals(
                new String[]{"ave", "net.minecraft.class_310", "net.minecraft.client.Minecraft"},
                bridge.minecraftClassCandidates());
    }

    /** 验证恒等映射下候选类名只有规范名一个（无混淆名可试）。 */
    @Test
    void identityCandidatesAreJustTheCanonicalName() {
        GameBridge bridge = new GameBridge(null, new IdentityMapping());
        assertArrayEquals(
                new String[]{"net.minecraft.client.Minecraft"},
                bridge.minecraftClassCandidates());
    }

    /** 验证解析不到游戏类时的降级契约：isResolved/resolve 为假，各访问器返回 null 而非抛异常。 */
    @Test
    void unresolvedBridgeDegradesToNullInsteadOfThrowing() {
        GameBridge bridge = new GameBridge(null, new IdentityMapping());
        assertFalse(bridge.isResolved());
        assertFalse(bridge.resolve(), "no game on this classpath");
        assertNull(bridge.minecraft());
        assertNull(bridge.player());
        assertFalse(bridge.inWorld());
        assertNull(bridge.readField(null, ClassType.MINECRAFT, "player"));
    }

    /**
     * L-08 回归：字段名必须真正来自映射表。
     *
     * <p>宿主同时有 {@code player}（诱饵）与 {@code localPlayer}（映射目标）；若实现硬编码
     * {@code "player"}，读到的就是诱饵值，本用例必失败。
     */
    @Test
    void readsFieldsThroughTheMappingNotByHardcodedName() {
        GameBridge bridge = new GameBridge(null, new RenamingMapping());
        Object value = bridge.readField(new Holder(), ClassType.MINECRAFT, "player");
        assertEquals("mapped-value", value, "field lookup must honour the mapping table");
        assertNull(bridge.readField(new Holder(), ClassType.MINECRAFT, "nothing"));
    }

    /**
     * H-10 回归：恒等映射（无描述符）下带参 {@code callMapped} 必须按实参推导形参，
     * 命中带参重载；硬编码零参查找会让所有带参调用返回 null。
     */
    @Test
    void identityMappingInfersParametersFromArguments() {
        GameBridge bridge = new GameBridge(null, new IdentityMapping());
        Overloaded target = new Overloaded();

        assertEquals("int:5", bridge.callMapped(target, ClassType.LOCAL_PLAYER, "pick", 5));
        assertEquals("str:x", bridge.callMapped(target, ClassType.LOCAL_PLAYER, "pick", "x"));
        assertEquals("none", bridge.callMapped(target, ClassType.LOCAL_PLAYER, "pick"));
        assertEquals("respawn:3", bridge.callMapped(target, ClassType.LOCAL_PLAYER, "respawnPlayer", 3));
    }

    /** 把 {@code pick} 记成"零参"描述符的映射：钉住描述符 arity 与实参不符时的降级。 */
    static final class ZeroArityDescriptorMapping implements Mapping {
        @Override
        public String describe() {
            return "zero-arity-descriptor";
        }

        @Override
        public String className(ClassType type) {
            return type.canonicalName();
        }

        @Override
        public String methodName(ClassType owner, String canonicalName, String descriptor) {
            return canonicalName;
        }

        @Override
        public String fieldName(ClassType owner, String canonicalName) {
            return canonicalName;
        }

        @Override
        public String methodDescriptor(ClassType owner, String canonicalName) {
            return "pick".equals(canonicalName) ? "()Ljava/lang/String;" : null;
        }

        @Override
        public boolean isIdentity() {
            return false;
        }
    }

    /** 仿 {@code Component}：取文本入口是无参的 {@code getString()}。 */
    public static final class FakeComponent {
        private final String text;

        FakeComponent(String text) {
            this.text = text;
        }

        /** 与真实 {@code Component#getString()} 同名同形（无参、返回 String）。 */
        public String getString() {
            return text;
        }
    }

    /**
     * 回归（High-8）：{@code Entity#getName} 返回的是聊天组件而不是字符串，必须经映射表读出文本。
     *
     * <p>原实现用 {@code instanceof String} 判定，于是 NameTags / ItemEsp / Esp 在任何版本都判为
     * "读不到名字"——标签一个字符都画不出来，而计数器照常增长（看起来像渲染坏了）。
     */
    @Test
    void readsChatComponentsAsPlainText() {
        GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class));

        assertEquals("Steve", bridge.componentText(new FakeComponent("Steve")),
                "a component must be read through its text accessor");
        assertEquals("plain", bridge.componentText("plain"),
                "a plain String passes through unchanged (unobfuscated builds)");
        assertNull(bridge.componentText(null));
        assertNull(bridge.componentText(new Object()),
                "an object without the component shape must yield null, not a bogus name");
    }

    /**
     * 回归（High-3）：表里记的描述符只覆盖该规范方法的一种签名。本次实参个数与它不符时，必须退化为
     * 按实参推断——否则会找一个 arity 不匹配的重载、调用失败后静默返回 {@code null}。
     *
     * <p>真机症状：{@code Entity#getEyePosition} 在 1.8.9–1.16.5 的签名是 {@code (F)}，调用方若按
     * 26.x 的零参形态调用，世界覆盖层就整帧不画，日志里只有一句"读不到 getEyePosition"。
     */
    @Test
    void fallsBackToArgumentInferenceWhenStoredDescriptorArityDiffers() {
        GameBridge bridge = new GameBridge(null, new ZeroArityDescriptorMapping());
        Overloaded target = new Overloaded();

        assertEquals("none", bridge.callMapped(target, ClassType.LOCAL_PLAYER, "pick"),
                "a zero-arg call still matches the stored zero-arg descriptor");
        assertEquals("int:5", bridge.callMapped(target, ClassType.LOCAL_PLAYER, "pick", 5),
                "arity mismatch must fall back to argument inference instead of returning null");
    }

    /** 恒等映射下无法推导（名字不存在）时返回 null，而不是抛异常 */
    @Test
    void identityMappingReturnsNullForUnknownMethods() {
        GameBridge bridge = new GameBridge(null, new IdentityMapping());
        assertNull(bridge.callMapped(new Overloaded(), ClassType.LOCAL_PLAYER, "doesNotExist"));
        assertNull(bridge.callMapped(null, ClassType.LOCAL_PLAYER, "pick", 1));
    }

    static final class LegacyEntity {
        @SuppressWarnings("unused")
        private double motionX = 0.25;
        @SuppressWarnings("unused")
        private double motionY = -0.5;
        @SuppressWarnings("unused")
        private double motionZ = 0.75;

        boolean isUsingItem() {
            return true;
        }
    }

    @Test
    void legacyVelocityFallsBackToMotionFields() {
        GameBridge bridge = new GameBridge(null, new IdentityMapping());
        assertArrayEquals(new double[]{0.25, -0.5, 0.75}, bridge.entityVelocity(new LegacyEntity()));
        double[] reused = {9.0, 9.0, 9.0};
        bridge.entityVelocity(new LegacyEntity(), reused);
        assertArrayEquals(new double[]{0.25, -0.5, 0.75}, reused);
        bridge.entityVelocity(new Object(), reused);
        assertArrayEquals(new double[]{0.0, 0.0, 0.0}, reused);
    }

    @Test
    void playerItemUseFallsBackToPlayerOwner() {
        Mapping mapping = new Mapping() {
            @Override
            public String describe() {
                return "legacy-player-item-use";
            }

            @Override
            public String className(ClassType type) {
                return type.canonicalName();
            }

            @Override
            public String methodName(ClassType owner, String canonicalName, String descriptor) {
                return owner == ClassType.LIVING_ENTITY && "isUsingItem".equals(canonicalName)
                        ? "missingOnLivingEntity" : canonicalName;
            }

            @Override
            public String fieldName(ClassType owner, String canonicalName) {
                return canonicalName;
            }

            @Override
            public boolean isIdentity() {
                return false;
            }
        };
        GameBridge bridge = new GameBridge(null, mapping);
        assertTrue(bridge.usingItem(new LegacyEntity()));
    }

    /**
     * 26.x 的 PoseStack 只有 {@code rotate(Quaternionfc)}：变换必须走 rotate，
     * 否则 HandView/TotemAnimation 的旋转会被静默丢掉。
     */
    @Test
    void transformPoseUsesRotateWhenTheVersionDroppedMulPose() {
        RotatingPose pose = new RotatingPose();
        new GameBridge(null, new IdentityMapping())
                .transformPose(pose, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0, 0.0, 20.0, 0.0);
        assertEquals(1, pose.rotates, "the quaternion rotation must be applied via rotate");
    }

    /** 旧版只有 {@code mulPose(Quaternionf)}：回退路径必须仍然生效。 */
    @Test
    void transformPoseFallsBackToMulPoseOnLegacyVersions() {
        LegacyPose pose = new LegacyPose();
        new GameBridge(null, new IdentityMapping())
                .transformPose(pose, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0, 10.0, 0.0, 0.0);
        assertEquals(1, pose.mulPoses, "the quaternion rotation must fall back to mulPose");
    }

    /** 26.x 形态：只有 rotate(Quaternionfc)。 */
    static final class RotatingPose {
        int rotates;

        @SuppressWarnings("unused")
        void translate(float x, float y, float z) {
        }

        @SuppressWarnings("unused")
        void scale(float x, float y, float z) {
        }

        @SuppressWarnings("unused")
        void rotate(org.joml.Quaternionfc quaternion) {
            rotates++;
        }
    }

    /** 旧版形态：只有 mulPose(Quaternionf)。 */
    static final class LegacyPose {
        int mulPoses;

        @SuppressWarnings("unused")
        void translate(float x, float y, float z) {
        }

        @SuppressWarnings("unused")
        void scale(float x, float y, float z) {
        }

        @SuppressWarnings("unused")
        void mulPose(org.joml.Quaternionf quaternion) {
            mulPoses++;
        }
    }

    @Test
    void exactConstructorWinsEvenAfterMultipleCompatibleCandidates() throws Exception {
        java.lang.reflect.Constructor<?> charSequence =
                ConstructorTarget.class.getDeclaredConstructor(CharSequence.class);
        java.lang.reflect.Constructor<?> object =
                ConstructorTarget.class.getDeclaredConstructor(Object.class);
        java.lang.reflect.Constructor<?> exact =
                ConstructorTarget.class.getDeclaredConstructor(String.class);

        java.lang.reflect.Constructor<?> selected = GameBridge.selectConstructor(
                new java.lang.reflect.Constructor<?>[] {charSequence, object, exact},
                new Object[] {"value"});

        assertSame(exact, selected);
        assertEquals("exact", ((ConstructorTarget) selected.newInstance("value")).selected);
        assertNull(GameBridge.selectConstructor(
                new java.lang.reflect.Constructor<?>[] {charSequence, object},
                new Object[] {"value"}), "没有精确匹配时仍必须拒绝兼容歧义");
    }

    @Test
    void resolvesAgainstAFakeGameClassAndReadsItsFields() {
        ClassLoader saved = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(getClass().getClassLoader());
        try {
            FakeMinecraft.reset();
            FakePlayer player = new FakePlayer();
            FakeMinecraft.instance.player = player;
            GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class));

            assertTrue(bridge.resolve(), "fake Minecraft must resolve");
            assertTrue(bridge.isResolved());
            assertEquals(FakeMinecraft.class, bridge.minecraftClass());
            assertEquals(player, bridge.player());
            assertTrue(bridge.inWorld());

            player.isDead = true;
            assertEquals(Boolean.TRUE, bridge.readField(player, ClassType.ENTITY, "isDead"));
        } finally {
            Thread.currentThread().setContextClassLoader(saved);
        }
    }

    @Test
    void contextClassResolutionDoesNotScanInstrumentation() {
        ClassLoader saved = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(getClass().getClassLoader());
        try {
            FakeMinecraft.reset();
            final int[] scans = {0};
            java.lang.instrument.Instrumentation instrumentation =
                    (java.lang.instrument.Instrumentation) java.lang.reflect.Proxy.newProxyInstance(
                            getClass().getClassLoader(),
                            new Class<?>[] {java.lang.instrument.Instrumentation.class},
                            (proxy, method, args) -> {
                                if ("getAllLoadedClasses".equals(method.getName())) {
                                    scans[0]++;
                                    return new Class<?>[0];
                                }
                                if (method.getReturnType() == boolean.class) {
                                    return false;
                                }
                                if (method.getReturnType() == int.class) {
                                    return 0;
                                }
                                if (method.getReturnType() == long.class) {
                                    return 0L;
                                }
                                return null;
                            });
            GameBridge bridge = new GameBridge(instrumentation, new TestMapping(FakeMinecraft.class));

            assertTrue(bridge.resolve());
            assertTrue(bridge.resolve(), "已解析快速路径也不得扫描全 JVM");
            assertEquals(0, scans[0], "上下文加载器命中时不得调用 getAllLoadedClasses");
        } finally {
            Thread.currentThread().setContextClassLoader(saved);
        }
    }

    @Test
    void resolvesReplacementClassFromTheCurrentGameLoader() throws Exception {
        ClassLoader saved = Thread.currentThread().getContextClassLoader();
        byte[] bytes;
        try (java.io.InputStream input = GameBridgeTest.class.getClassLoader().getResourceAsStream(
                FakeMinecraft.class.getName().replace('.', '/') + ".class")) {
            bytes = readAll(input);
        }
        CopyLoader firstLoader = new CopyLoader(saved, FakeMinecraft.class.getName(), bytes);
        CopyLoader secondLoader = new CopyLoader(saved, FakeMinecraft.class.getName(), bytes);
        try {
            Thread.currentThread().setContextClassLoader(firstLoader);
            GameBridge bridge = new GameBridge(null, new TestMapping(FakeMinecraft.class));
            assertTrue(bridge.resolve());
            Class<?> first = bridge.minecraftClass();
            assertSame(firstLoader, first.getClassLoader());
            bridge.type(ClassType.ENTITY);

            Thread.currentThread().setContextClassLoader(secondLoader);
            assertTrue(bridge.resolve(), "同名主类被替换后必须重新解析");
            assertSame(secondLoader, bridge.minecraftClass().getClassLoader());
            assertNotSame(first, bridge.minecraftClass());
            Field types = GameBridge.class.getDeclaredField("typeCache");
            types.setAccessible(true);
            assertTrue(((java.util.Map<?, ?>) types.get(bridge)).isEmpty(),
                    "失效必须清除旧 ClassLoader 的类型缓存");
        } finally {
            Thread.currentThread().setContextClassLoader(saved);
        }
    }

    private static final class CopyLoader extends ClassLoader {
        private final String name;
        private final byte[] bytes;

        CopyLoader(ClassLoader parent, String name, byte[] bytes) {
            super(parent);
            this.name = name;
            this.bytes = bytes;
        }

        @Override
        protected Class<?> loadClass(String requested, boolean resolve) throws ClassNotFoundException {
            if (name.equals(requested)) {
                synchronized (getClassLoadingLock(requested)) {
                    Class<?> loaded = findLoadedClass(requested);
                    if (loaded == null) {
                        loaded = findClass(requested);
                    }
                    if (resolve) {
                        resolveClass(loaded);
                    }
                    return loaded;
                }
            }
            return super.loadClass(requested, resolve);
        }

        @Override
        protected Class<?> findClass(String requested) throws ClassNotFoundException {
            if (name.equals(requested)) {
                return defineClass(requested, bytes, 0, bytes.length);
            }
            return super.findClass(requested);
        }
    }

    private static byte[] readAll(java.io.InputStream input) throws java.io.IOException {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }
}
