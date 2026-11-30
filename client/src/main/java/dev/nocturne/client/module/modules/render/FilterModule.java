package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.bootstrap.GameplayHook;
import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.render.OverlayDraw;
import dev.nocturne.client.render.RenderSupport;
import dev.nocturne.client.render.WorldOverlay;
import dev.nocturne.client.render.WorldProjection;
import dev.nocturne.client.value.ColorValue;
import dev.nocturne.client.value.ModeValue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 全屏色调。{@code Shader} 模式用与上游相同的 alpha 混合近似后处理着色器；
 * {@code LightMap} 模式在 26.1+ 直接清空游戏光照纹理为设定颜色并取消原渲染，
 * 没有该钩子的版本回退为屏幕色调，并明确记录降级。
 */
public final class FilterModule extends GameModule implements WorldOverlay {
    private final ModeValue mode = add(new ModeValue("Mode", "Shader", "Shader", "LightMap"));
    private final ColorValue color = add(new ColorValue("Base Color", 0x32464696));
    private volatile LightmapAccess lightmapAccess;
    private volatile boolean lightmapFailed;
    private boolean warned;
    private boolean lightmapNotice;

    public FilterModule() { super("Filter", Category.RENDER); }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (!draw.reliableAlphaBlend()) {
            if (!warned) {
                warned = true;
                System.out.println("[nocturne] Filter: full-screen alpha blend unavailable on this backend");
            }
            return;
        }
        if (mode.is("LightMap") && GameplayHook.isWired("filterLightmap") && !lightmapFailed) {
            // 光照纹理已由 filterLightmap 清成目标色；再叠一层屏幕色会重复着色。
            return;
        }
        if (mode.is("LightMap") && !lightmapNotice) {
            lightmapNotice = true;
            String reason = GameplayHook.unavailableReason("filterLightmap");
            if (reason == null || !reason.startsWith("registered; waiting")) {
                System.out.println("[nocturne] Filter: LightMap hook unavailable"
                        + (reason == null ? "" : " (" + reason + ")")
                        + "; using screen tint fallback");
            }
        }
        int tint = mode.is("LightMap") ? RenderSupport.withAlpha(color.argb(), .6f) : color.argb();
        draw.rect(0, 0, draw.width(), draw.height(), tint);
    }

    /**
     * 游戏 {@code Lightmap#render} 头部调用。
     *
     * @param lightmap 游戏光照图对象
     * @return true 表示不接管、让原版继续；false 表示已清空纹理并取消原渲染
     */
    public boolean filterLightmap(Object lightmap) {
        if (!mode.is("LightMap") || lightmap == null) {
            return true;
        }
        LightmapAccess access = lightmapAccess;
        if (access == null || access.owner != lightmap.getClass()) {
            access = LightmapAccess.resolve(lightmap.getClass());
            if (access == null) {
                lightmapFailed = true;
                warnLightmap("lightmap fields/API unavailable; using screen tint");
                return true;
            }
            lightmapAccess = access;
        }
        try {
            Object texture = access.texture.get(lightmap);
            Object device = access.getDevice.invoke(null);
            Object encoder = access.createEncoder.invoke(device);
            int argb = color.argb();
            access.setColor((argb >>> 16 & 255) / 255f, (argb >>> 8 & 255) / 255f,
                    (argb & 255) / 255f, 1f);
            access.clear.invoke(encoder, texture, access.vector);
            lightmapFailed = false;
            return false;
        } catch (Throwable t) {
            lightmapFailed = true;
            warnLightmap("lightmap clear failed; using screen tint: " + t);
            return true;
        }
    }

    private void warnLightmap(String message) {
        if (!warned) {
            warned = true;
            System.out.println("[nocturne] Filter: " + message);
        }
    }

    /** 26.x 光照图的反射句柄；类不变时复用。 */
    private static final class LightmapAccess {
        final Class<?> owner;
        final Field texture;
        final Method getDevice;
        final Method createEncoder;
        final Method clear;
        final Object vector;
        final Field x, y, z, w;

        private LightmapAccess(Class<?> owner, Field texture, Method getDevice, Method createEncoder,
                               Method clear, Object vector, Field x, Field y, Field z, Field w) {
            this.owner = owner;
            this.texture = texture;
            this.getDevice = getDevice;
            this.createEncoder = createEncoder;
            this.clear = clear;
            this.vector = vector;
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
        }

        static LightmapAccess resolve(Class<?> owner) {
            try {
                ClassLoader loader = owner.getClassLoader();
                Field texture = field(owner, "texture");
                Class<?> renderSystem = Class.forName("com.mojang.blaze3d.systems.RenderSystem",
                        false, loader);
                Method getDevice = renderSystem.getMethod("getDevice");
                Method createEncoder = getDevice.getReturnType().getMethod("createCommandEncoder");
                Method clear = null;
                for (Method candidate : createEncoder.getReturnType().getMethods()) {
                    if ("clearColorTexture".equals(candidate.getName())
                            && candidate.getParameterTypes().length == 2) {
                        clear = candidate;
                        break;
                    }
                }
                Class<?> vectorClass = Class.forName("org.joml.Vector4f", false, loader);
                Constructor<?> constructor = vectorClass.getConstructor(
                        float.class, float.class, float.class, float.class);
                Object vector = constructor.newInstance(0f, 0f, 0f, 1f);
                Field x = vectorClass.getField("x");
                Field y = vectorClass.getField("y");
                Field z = vectorClass.getField("z");
                Field w = vectorClass.getField("w");
                if (texture == null || clear == null) return null;
                return new LightmapAccess(owner, texture, getDevice, createEncoder, clear,
                        vector, x, y, z, w);
            } catch (Throwable ignored) {
                return null;
            }
        }

        void setColor(float red, float green, float blue, float alpha) throws Exception {
            x.setFloat(vector, red);
            y.setFloat(vector, green);
            z.setFloat(vector, blue);
            w.setFloat(vector, alpha);
        }

        private static Field field(Class<?> owner, String name) {
            for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException ignored) {
                    // 继续查父类。
                } catch (Throwable ignored) {
                    return null;
                }
            }
            return null;
        }
    }
}
