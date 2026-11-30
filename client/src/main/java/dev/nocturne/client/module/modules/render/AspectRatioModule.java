package dev.nocturne.client.module.modules.render;

import dev.nocturne.client.module.Category;
import dev.nocturne.client.module.GameModule;
import dev.nocturne.client.value.NumberValue;

import java.lang.reflect.Field;

/**
 * 宽高比覆写：在游戏透视投影矩阵返回前按目标比例缩放 X 轴。
 *
 * <p>唯一真实入口是 26.1+ 的 {@code Projection#getMatrix(Matrix4f)}。该版本每次返回前都会把
 * 内部矩阵复制到调用方实例，所以只改返回值即可：开启时当帧生效，关闭后下一次返回自然恢复，
 * 不需要保存/还原游戏字段。旧版本没有这个类，注入器会把能力标记为不可用，覆盖层也不会
 * 单独改投影，避免 ESP 与真实世界错位。
 */
public final class AspectRatioModule extends GameModule {
    private final NumberValue ratio = add(new NumberValue("Ratio", 1.78, 0.1, 8.0, 0.1));
    /** 投影/矩阵类的反射句柄；类不变时复用，不在每帧重复查找。 */
    private volatile ProjectionAccess access;

    public AspectRatioModule() {
        super("Aspect Ratio", Category.RENDER);
    }

    /** @return 用户设定的覆盖层宽高比 */
    public float ratio() {
        return ratio.asFloat();
    }

    /**
     * 游戏投影矩阵返回前调用。只有透视投影、有效宽高和有效目标比例才改写。
     *
     * @param projection 游戏 {@code Projection} 实例
     * @param matrix     即将返回的 JOML {@code Matrix4f}
     */
    public void applyProjection(Object projection, Object matrix) {
        if (projection == null || matrix == null) {
            return;
        }
        ProjectionAccess fields = access;
        if (fields == null || fields.projectionClass != projection.getClass()
                || fields.matrixClass != matrix.getClass()) {
            fields = ProjectionAccess.resolve(projection.getClass(), matrix.getClass());
            if (fields == null) {
                return;
            }
            access = fields;
        }
        try {
            float width = fields.width.getFloat(projection);
            float height = fields.height.getFloat(projection);
            Object type = fields.projectionType.get(projection);
            float target = ratio.asFloat();
            if (width <= 0f || height <= 0f || target <= 0f
                    || type == null || !"PERSPECTIVE".equals(type.toString())) {
                return;
            }
            float scale = width / height / target;
            if (Math.abs(scale - 1f) < 0.0001f) {
                return;
            }
            float m00 = fields.m00.getFloat(matrix);
            fields.m00.setFloat(matrix, m00 * scale);
        } catch (Throwable ignored) {
            // 反射失败时保持原矩阵；调用方（GameplayEvents）会做一次性告警，不能每帧刷屏。
        }
    }

    /** 一次解析、逐帧复用；字段缺失时返回 null（不做逐帧反射探测）。 */
    private static final class ProjectionAccess {
        final Class<?> projectionClass;
        final Class<?> matrixClass;
        final Field projectionType;
        final Field width;
        final Field height;
        final Field m00;

        private ProjectionAccess(Class<?> projectionClass, Class<?> matrixClass,
                                 Field projectionType, Field width, Field height, Field m00) {
            this.projectionClass = projectionClass;
            this.matrixClass = matrixClass;
            this.projectionType = projectionType;
            this.width = width;
            this.height = height;
            this.m00 = m00;
        }

        static ProjectionAccess resolve(Class<?> projectionClass, Class<?> matrixClass) {
            Field type = field(projectionClass, "projectionType");
            Field width = field(projectionClass, "width");
            Field height = field(projectionClass, "height");
            Field m00 = field(matrixClass, "m00");
            if (type == null || width == null || height == null || m00 == null) {
                return null;
            }
            return new ProjectionAccess(projectionClass, matrixClass, type, width, height, m00);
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
