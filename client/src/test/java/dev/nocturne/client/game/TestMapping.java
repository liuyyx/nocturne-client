package dev.nocturne.client.game;

import dev.nocturne.client.mapping.ClassType;
import dev.nocturne.client.mapping.Mapping;

/**
 * 测试用映射表：默认只替换 Minecraft 和通用组件类，其余按规范名透传。
 *
 * <p>这样 {@link GameBridge#resolve()} 能在测试 classpath 上解析出替身「游戏类」，
 * 默认不提供描述符，{@code callMapped} 走实参推导；需要精确绑定的用例可显式声明描述符。
 */
public final class TestMapping implements Mapping {

    private final Class<?> minecraftClass;
    /** {@code Component} 的替身类；默认 {@link FakeComponent}。 */
    private final Class<?> componentClass;
    /** {@code TextComponent} 的替身类；null 表示该版本没有可构造实现（走其它回退）。 */
    private final Class<?> textComponentClass;

    public TestMapping(Class<?> minecraftClass) {
        this(minecraftClass, FakeComponent.class, FakeTextComponent.class);
    }

    /** 26.x 形态的 HUD 宿主（聊天挂在它自己身上）。 */
    private Class<?> hudChatClass;
    /** 26.x 的聊天框实现。 */
    private Class<?> chatHudClass;
    /** 明确标记为 absent 的成员，元素形如 {@code "HUD#getChatGUI"}。 */
    private java.util.Set<String> absentMembers = java.util.Collections.emptySet();
    /** 指定映射类型命中的替身类（覆盖默认的规范名透传）。 */
    private final java.util.Map<ClassType, Class<?>> classOverrides =
            new java.util.EnumMap<ClassType, Class<?>>(ClassType.class);
    /** 规范方法名 → 运行期混淆名；键形如 {@code PACKET#handle}。 */
    private final java.util.Map<String, String> methodOverrides =
            new java.util.HashMap<String, String>();
    private final java.util.Map<String, String> methodDescriptors =
            new java.util.HashMap<String, String>();

    /** 为特定方法声明测试运行期描述符。 */
    public TestMapping methodDescriptorOverride(ClassType owner, String canonicalName, String descriptor) {
        methodDescriptors.put(owner.name() + "#" + canonicalName, descriptor);
        return this;
    }

    /** 指定一个方法名映射，用于覆盖混淆运行期的方法查找。 */
    public TestMapping methodOverride(ClassType owner, String canonicalName, String runtimeName) {
        methodOverrides.put(owner.name() + "#" + canonicalName, runtimeName);
        return this;
    }

    /** 让某个映射类型解析到替身类，用于验证需要构造/类型检查的分支。 */
    public TestMapping classOverride(ClassType type, Class<?> replacement) {
        classOverrides.put(type, replacement);
        return this;
    }

    public TestMapping(Class<?> minecraftClass, Class<?> componentClass, Class<?> textComponentClass) {
        this.minecraftClass = minecraftClass;
        this.componentClass = componentClass;
        this.textComponentClass = textComponentClass;
    }

    /** 26.x 形态：额外指定 Hud 与 ChatComponent 的替身类。 */
    public TestMapping hudAndChat(Class<?> hud, Class<?> chat) {
        this.hudChatClass = hud;
        this.chatHudClass = chat;
        return this;
    }

    /** 标记若干成员为 absent（用于验证"不重复尝试不存在的入口"）。 */
    public TestMapping absent(java.util.Set<String> members) {
        this.absentMembers = members == null ? java.util.Collections.<String>emptySet() : members;
        return this;
    }

    @Override
    public boolean isMemberAbsent(ClassType owner, String canonicalName) {
        return absentMembers.contains(owner.name() + "#" + canonicalName);
    }

    @Override
    public String describe() {
        return "test-mapping";
    }

    @Override
    public String className(ClassType type) {
        Class<?> replacement = classOverrides.get(type);
        if (replacement != null) {
            return replacement.getName();
        }
        if (type == ClassType.MINECRAFT) {
            return minecraftClass.getName();
        }
        if (type == ClassType.COMPONENT) {
            return componentClass.getName();
        }
        if (type == ClassType.TEXT_COMPONENT) {
            return textComponentClass == null ? type.canonicalName() : textComponentClass.getName();
        }
        if (type == ClassType.SERVERBOUND_CHAT) {
            return FakeChatPacket.class.getName();
        }
        if (type == ClassType.HUD_CHAT) {
            return hudChatClass == null ? type.canonicalName() : hudChatClass.getName();
        }
        if (type == ClassType.CHAT_HUD) {
            return chatHudClass == null ? type.canonicalName() : chatHudClass.getName();
        }
        return type.canonicalName();
    }

    @Override
    public String methodName(ClassType owner, String canonicalName, String descriptor) {
        String mapped = methodOverrides.get(owner.name() + "#" + canonicalName);
        return mapped == null ? canonicalName : mapped;
    }

    @Override
    public String methodDescriptor(ClassType owner, String canonicalName) {
        return methodDescriptors.get(owner.name() + "#" + canonicalName);
    }

    @Override
    public String fieldName(ClassType owner, String canonicalName) {
        return canonicalName;
    }

    @Override
    public boolean isIdentity() {
        return false;
    }
}
