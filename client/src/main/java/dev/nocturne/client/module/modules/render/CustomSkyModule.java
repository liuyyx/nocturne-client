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
import dev.nocturne.client.value.NumberValue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

/**
 * 天空着色。26.1+ 在 {@code SkyRenderer#extractRenderState} 返回后替换
 * {@code SkyRenderState.skyColor}（以及日出/日落色），真正改变天空盘颜色；
 * 没有该钩子的版本保留顶部色带降级，并记录降级原因。
 *
 * <p>上游的自定义几何/纹理着色器没有对应绘制通道，本实现只保证颜色与脉冲/交替相位
 * 落在真实天空上，不伪造不存在的纹理模式。
 */
public final class CustomSkyModule extends GameModule implements WorldOverlay {
    private final ModeValue shader = add(new ModeValue("Shader", "Cine", "Cine", "Euabe", "Local"));
    private final NumberValue speed = add(new NumberValue("Speed", 4, 0, 20, .1));
    private final ColorValue color = add(new ColorValue("Color", 0xC8FFFFFF));
    private final ColorValue background = add(new ColorValue("Background Color", 0xFF000000));
    private volatile double phase;
    private volatile SkyAccess skyAccess;
    private volatile boolean skyFailed;
    private boolean warned;
    private boolean skyNotice;

    public CustomSkyModule() { super("CustomSky", Category.RENDER); }

    @Override public void onTick() { phase = (phase + speed.get() * .025) % (Math.PI * 2); }

    @Override public void drawWorldOverlay(OverlayDraw draw, WorldProjection projection) {
        if (GameplayHook.isWired("customSky") && !skyFailed) {
            // 真实天空颜色已替换；不要再用屏幕色带重复覆盖。
            return;
        }
        if (!skyNotice) {
            skyNotice = true;
            String reason = GameplayHook.unavailableReason("customSky");
            if (reason == null || !reason.startsWith("registered; waiting")) {
                System.out.println("[nocturne] CustomSky: real sky hook unavailable"
                        + (reason == null ? "" : " (" + reason + ")")
                        + "; using top-band fallback");
            }
        }
        if (!draw.reliableAlphaBlend()) {
            if (!warned) {
                warned = true;
                System.out.println("[nocturne] CustomSky: alpha blend unavailable on this backend");
            }
            return;
        }
        float w = draw.width(), h = draw.height() * .3f;
        if (w <= 0 || h <= 0) return;
        int base = color.argb();
        if (shader.is("Cine")) {
            float pulse = (float) (.65 + .35 * Math.sin(phase));
            for (int i = 0; i < 12; i++) {
                float factor = pulse * (1f - .7f * i / 11f);
                int shade = RenderSupport.blend(base & 0xFF000000, base, factor);
                draw.rect(0, h * i / 12f, w, h * (i + 1) / 12f - h * i / 12f + .5f, shade);
            }
        } else if (shader.is("Euabe")) {
            int alternate = RenderSupport.blend(base, 0xFF463A96, .55f);
            int shift = (int) (phase * 12 / (Math.PI * 2));
            for (int i = 0; i < 12; i++) {
                draw.rect(0, h * i / 12f, w, h / 12f + .5f, ((i + shift) & 1) == 0 ? base : alternate);
            }
        } else {
            draw.rect(0, 0, w, h, background.argb());
            float spacing = 48f, shift = (float) (phase / (Math.PI * 2) * spacing);
            for (float x = -h - spacing + shift; x < w; x += spacing) {
                float topLeft = Math.max(0f, x), topRight = Math.min(w, x + 12f);
                float bottomLeft = Math.max(0f, x + h), bottomRight = Math.min(w, x + h + 12f);
                if (topLeft < w && bottomRight > 0f) {
                    draw.quad(Math.min(w, topLeft), 0, Math.max(0f, topRight), 0,
                            Math.max(0f, bottomRight), h, Math.min(w, bottomLeft), h, base);
                }
            }
        }
    }

    /**
     * 游戏天空状态返回点调用；返回 true 表示已替换为自定义颜色。
     *
     * @param state 游戏 {@code SkyRenderState}
     */
    public boolean applySkyState(Object state) {
        if (state == null) return false;
        SkyAccess access = skyAccess;
        if (access == null || access.owner != state.getClass()) {
            access = SkyAccess.resolve(state.getClass());
            if (access == null) {
                skyFailed = true;
                return false;
            }
            skyAccess = access;
        }
        try {
            int argb = shader.is("Local") ? background.argb() : color.argb();
            float red = (argb >>> 16 & 255) / 255f;
            float green = (argb >>> 8 & 255) / 255f;
            float blue = (argb & 255) / 255f;
            if (shader.is("Cine")) {
                float factor = (float) (.65 + .35 * Math.sin(phase));
                red *= factor;
                green *= factor;
                blue *= factor;
            } else if (shader.is("Euabe")) {
                float blend = (float) (.5 + .5 * Math.sin(phase));
                int alternate = background.argb();
                red = red + ((alternate >>> 16 & 255) / 255f - red) * blend;
                green = green + ((alternate >>> 8 & 255) / 255f - green) * blend;
                blue = blue + ((alternate & 255) / 255f - blue) * blend;
            }
            access.set(red, green, blue, 1f);
            access.skyColor.set(state, access.vector3);
            if (access.sunrise != null) {
                access.sunrise.set(state, access.vector4);
            }
            skyFailed = false;
            return true;
        } catch (Throwable t) {
            skyFailed = true;
            if (!skyNotice) {
                skyNotice = true;
                System.out.println("[nocturne] CustomSky: sky color replacement failed; using fallback: " + t);
            }
            return false;
        }
    }

    /** 26.x 天空状态的反射句柄；类不变时复用。 */
    private static final class SkyAccess {
        final Class<?> owner;
        final Field skyColor;
        final Field sunrise;
        final Object vector3, vector4;
        final Field r3, g3, b3, r4, g4, b4, a4;

        private SkyAccess(Class<?> owner, Field skyColor, Field sunrise,
                          Object vector3, Object vector4,
                          Field r3, Field g3, Field b3,
                          Field r4, Field g4, Field b4, Field a4) {
            this.owner = owner;
            this.skyColor = skyColor;
            this.sunrise = sunrise;
            this.vector3 = vector3;
            this.vector4 = vector4;
            this.r3 = r3;
            this.g3 = g3;
            this.b3 = b3;
            this.r4 = r4;
            this.g4 = g4;
            this.b4 = b4;
            this.a4 = a4;
        }

        static SkyAccess resolve(Class<?> owner) {
            try {
                ClassLoader loader = owner.getClassLoader();
                Field skyColor = owner.getField("skyColor");
                skyColor.setAccessible(true);
                Field sunrise = null;
                try {
                    sunrise = owner.getField("sunriseAndSunsetColor");
                    sunrise.setAccessible(true);
                } catch (NoSuchFieldException ignored) {
                    // 未来版本没有该字段时只改天空盘。
                }
                Class<?> v3 = Class.forName("org.joml.Vector3f", false, loader);
                Object vector3 = v3.getConstructor(float.class, float.class, float.class)
                        .newInstance(0f, 0f, 0f);
                Field r3 = v3.getField("x"), g3 = v3.getField("y"), b3 = v3.getField("z");
                Class<?> v4 = Class.forName("org.joml.Vector4f", false, loader);
                Constructor<?> constructor4 = v4.getConstructor(
                        float.class, float.class, float.class, float.class);
                Object vector4 = constructor4.newInstance(0f, 0f, 0f, 1f);
                Field r4 = v4.getField("x"), g4 = v4.getField("y"), b4 = v4.getField("z"), a4 = v4.getField("w");
                return new SkyAccess(owner, skyColor, sunrise, vector3, vector4,
                        r3, g3, b3, r4, g4, b4, a4);
            } catch (Throwable ignored) {
                return null;
            }
        }

        void set(float red, float green, float blue, float alpha) throws Exception {
            r3.setFloat(vector3, red);
            g3.setFloat(vector3, green);
            b3.setFloat(vector3, blue);
            r4.setFloat(vector4, red);
            g4.setFloat(vector4, green);
            b4.setFloat(vector4, blue);
            a4.setFloat(vector4, alpha);
        }
    }
}
