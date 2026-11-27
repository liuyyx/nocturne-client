package dev.nocturne.ui.render;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link DrawPlan} 的几何降级与提交重写规则。
 *
 * <p>这些断言钉住的是「上层写一份、后端只认三原语」这条契约：圆角必须变成确定的填充序列，
 * 提交前必须剔除裁剪外命令并合并相邻同色矩形。
 */
final class DrawPlanTest {

    /** 记录 {@link DrawSink} 收到的原始调用。 */
    private static final class RecordingSink implements DrawSink {
        final List<float[]> fills = new ArrayList<>();
        final List<float[]> scissors = new ArrayList<>();
        final List<Integer> textures = new ArrayList<>();
        float[] quad;
        int tint;

        @Override
        public void fill(float x1, float y1, float x2, float y2, Color color) {
            fills.add(new float[]{x1, y1, x2, y2, color.packed()});
        }

        @Override
        public void blit(int texture, float x, float y, float width, float height,
                         float u0, float v0, float u1, float v1, Color tint) {
            textures.add(texture);
            quad = new float[]{x, y, width, height, u0, v0, u1, v1};
            this.tint = tint.packed();
        }

        @Override
        public void scissor(float x, float y, float width, float height) {
            scissors.add(new float[]{x, y, width, height});
        }
    }

    private static final Color RED = Color.argb(255, 255, 0, 0);

    @Test
    void zeroRadiusDegeneratesToSingleRect() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.roundedRect(10f, 10f, 100f, 40f, 0f, RED);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(1, sink.fills.size(), "半径 0 应退化为一条填充");
        assertEquals(10f, sink.fills.get(0)[0], 0.001f);
        assertEquals(110f, sink.fills.get(0)[2], 0.001f);
    }

    @Test
    void roundedRectWidensTowardTheCenterAndMirrorsItsCorners() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.roundedRect(0f, 0f, 100f, 40f, 8f, RED);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertTrue(covers(sink, 50f, 0.25f), "顶边中心必须着色");
        assertTrue(covers(sink, 50f, 39.75f), "底边中心必须着色");
        assertFalse(covers(sink, 3f, 0.25f), "左上角必须向内收");
        assertFalse(covers(sink, 97f, 0.25f), "右上角必须向内收");
        assertFalse(covers(sink, 3f, 39.75f), "左下角必须向内收");
        assertFalse(covers(sink, 97f, 39.75f), "右下角必须向内收");
        assertTrue(covers(sink, 3f, 4.25f), "弧边朝中央展宽");
        assertTrue(covers(sink, 97f, 35.75f), "底部弧边也朝中央展宽");
        assertTrue(covers(sink, 0.25f, 20f), "中央区域必须覆盖整宽");
        assertTrue(covers(sink, 99.75f, 20f), "中央区域必须覆盖整宽");
    }

    private static boolean covers(RecordingSink sink, float x, float y) {
        return sink.fills.stream().anyMatch(f -> x >= f[0] && x < f[2] && y >= f[1] && y < f[3]);
    }

    @Test
    void clippedTextureKeepsItsQuadAndUvWhileOutsideTextureIsCulled() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.pushClip(10f, 10f, 10f, 10f);
        plan.texturedQuad(11, 0f, 0f, 4f, 4f, 0f, 0f, 1f, 1f, RED.packed());
        int tint = 0x8045ACFE;
        plan.texturedQuad(22, 8f, 12f, 5f, 6f, 0.25f, 0.125f, 0.75f, 0.875f, tint);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(java.util.Collections.singletonList(22), sink.textures);
        assertArrayEquals(new float[]{8f, 12f, 5f, 6f, 0.25f, 0.125f, 0.75f, 0.875f}, sink.quad, 0.001f);
        assertEquals(tint, sink.tint);
    }

    @Test
    void outlineEmitsFourFills() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.outline(0f, 0f, 100f, 50f, 2f, RED);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(4, sink.fills.size(), "描边 = 上/下/左/右四条填充");
    }

    @Test
    void transparentAndEmptyRectanglesAreDropped() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.rect(0f, 0f, 10f, 10f, Color.TRANSPARENT);
        plan.rect(0f, 0f, 0f, 10f, RED);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(0, sink.fills.size());
    }

    @Test
    void cullsCommandsOutsideClip() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.pushClip(0f, 0f, 10f, 10f);
        plan.rect(0f, 0f, 5f, 5f, RED);
        plan.rect(100f, 100f, 5f, 5f, RED);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(1, sink.scissors.size(), "pushClip 产生一条裁剪命令");
        assertEquals(1, sink.fills.size(), "裁剪外的矩形应被剔除");
    }

    @Test
    void mergesAdjacentSameColorRectangles() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.rect(0f, 0f, 10f, 10f, RED);
        plan.rect(10f, 0f, 10f, 10f, RED);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(1, sink.fills.size(), "相邻同色同高矩形应合并");
        assertEquals(0f, sink.fills.get(0)[0], 0.001f);
        assertEquals(20f, sink.fills.get(0)[2], 0.001f);
    }

    @Test
    void nestedClipIntersectsParent() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.pushClip(0f, 0f, 100f, 100f);
        plan.pushClip(50f, 50f, 100f, 100f);

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(2, sink.scissors.size());
        float[] inner = sink.scissors.get(1);
        assertEquals(50f, inner[0], 0.001f);
        assertEquals(50f, inner[1], 0.001f);
        assertEquals(50f, inner[2], 0.001f, "子裁剪应与父裁剪求交");
        assertEquals(50f, inner[3], 0.001f);
    }

    @Test
    void popClipRestoresParentScissor() {
        DrawPlan plan = new DrawPlan(null);
        plan.begin();
        plan.pushClip(0f, 0f, 100f, 100f);
        plan.pushClip(10f, 10f, 20f, 20f);
        plan.popClip();

        RecordingSink sink = new RecordingSink();
        plan.flush(sink);

        assertEquals(3, sink.scissors.size(), "push/push/pop 各一条");
        float[] restored = sink.scissors.get(2);
        assertEquals(0f, restored[0], 0.001f);
        assertEquals(100f, restored[2], 0.001f, "pop 后应恢复父裁剪");
    }
}
