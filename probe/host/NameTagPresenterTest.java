package nocturne;

import java.util.ArrayList;
import java.util.List;

/** Pure Java 8 tests for the shared name-tag presenter (fake capabilities). */
public final class NameTagPresenterTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class FakeSettings implements NameTagCapabilities.SettingsView {
        boolean names;
        int scale = 100;

        @Override
        public boolean namesEnabled() {
            return names;
        }

        @Override
        public int nameScalePercent() {
            return scale;
        }
    }

    private static final class FakeWorld implements NameTagCapabilities.WorldView {
        boolean inWorld = true;
        long generation = 1;

        @Override
        public boolean inWorld() {
            return inWorld;
        }

        @Override
        public long generation() {
            return generation;
        }
    }

    private static final class FakeCamera implements NameTagCapabilities.Camera {
        int width = 800;
        int height = 600;
        float fov = 70f;
        double eyeX;
        double eyeY;
        double eyeZ;
        float yaw;
        float pitch;
        int baseFontHeight = 16;
        int calls;

        @Override
        public int width() {
            calls++;
            return width;
        }

        @Override
        public int height() {
            calls++;
            return height;
        }

        @Override
        public float fov() {
            calls++;
            return fov;
        }

        @Override
        public double eyeX() {
            calls++;
            return eyeX;
        }

        @Override
        public double eyeY() {
            calls++;
            return eyeY;
        }

        @Override
        public double eyeZ() {
            calls++;
            return eyeZ;
        }

        @Override
        public float viewYaw() {
            calls++;
            return yaw;
        }

        @Override
        public float viewPitch() {
            calls++;
            return pitch;
        }

        @Override
        public int baseFontHeight() {
            calls++;
            return baseFontHeight;
        }
    }

    private static final class FakeEntity implements NameTagCapabilities.EntityView {
        String name;
        boolean living;
        boolean fixture;
        boolean self;
        double x;
        double y;
        double z;
        double width;
        double height;
        boolean visible;

        FakeEntity(String name, boolean living, boolean fixture, boolean self,
                double x, double y, double z, double width, double height, boolean visible) {
            this.name = name;
            this.living = living;
            this.fixture = fixture;
            this.self = self;
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.visible = visible;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean living() {
            return living;
        }

        @Override
        public boolean fixture() {
            return fixture;
        }

        @Override
        public boolean self() {
            return self;
        }

        @Override
        public double x() {
            return x;
        }

        @Override
        public double y() {
            return y;
        }

        @Override
        public double z() {
            return z;
        }

        @Override
        public double width() {
            return width;
        }

        @Override
        public double height() {
            return height;
        }

        @Override
        public boolean visible() {
            return visible;
        }
    }

    private static final class FakeEntities implements NameTagCapabilities.Entities {
        final List<FakeEntity> entities = new ArrayList<>();
        int forEachCalls;
        int visited;

        @Override
        public void forEach(float partial, NameTagCapabilities.EntityVisitor visitor) {
            forEachCalls++;
            for (FakeEntity entity : entities) {
                visited++;
                visitor.visit(entity);
            }
        }
    }

    private static final class FakeRender implements NameTagCapabilities.Render {
        final List<String> labels = new ArrayList<>();
        final List<Integer> xs = new ArrayList<>();
        final List<Integer> baselines = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();
        final List<Float> scales = new ArrayList<>();

        @Override
        public void centered(String text, int x, int baseline, int color, float scale) {
            labels.add(text);
            xs.add(x);
            baselines.add(baseline);
            colors.add(color);
            scales.add(scale);
        }
    }

    private static final class FakeRuntime implements NameTagCapabilities.Runtime {
        final List<String> ids = new ArrayList<>();
        final List<String> tokens = new ArrayList<>();

        @Override
        public void report(String id, String token) {
            ids.add(id);
            tokens.add(token);
        }
    }

    private static final class FakeLog implements NameTagCapabilities.Log {
        final List<String> lines = new ArrayList<>();

        @Override
        public void line(String message) {
            lines.add(message);
        }
    }

    private static final class FakeContext implements NameTagCapabilities.Context {
        final FakeSettings settings = new FakeSettings();
        final FakeWorld world = new FakeWorld();
        final FakeCamera camera = new FakeCamera();
        final FakeEntities entities = new FakeEntities();
        final FakeRender render = new FakeRender();
        final FakeRuntime runtime = new FakeRuntime();
        final FakeLog log = new FakeLog();

        @Override
        public NameTagCapabilities.SettingsView settings() {
            return settings;
        }

        @Override
        public NameTagCapabilities.WorldView world() {
            return world;
        }

        @Override
        public NameTagCapabilities.Camera camera() {
            return camera;
        }

        @Override
        public NameTagCapabilities.Entities entities() {
            return entities;
        }

        @Override
        public NameTagCapabilities.Render render() {
            return render;
        }

        @Override
        public NameTagCapabilities.Runtime runtime() {
            return runtime;
        }

        @Override
        public NameTagCapabilities.Log log() {
            return log;
        }
    }

    private static FakeContext visibleContext() {
        FakeContext context = new FakeContext();
        context.settings.names = false;
        context.entities.entities.add(new FakeEntity("Alex", true, false, false,
                0, 0, 10, 1, 2, true));
        context.entities.entities.add(new FakeEntity("P10:Fixed", false, true, false,
                2, 0, 10, 1, 2, true));
        context.entities.entities.add(new FakeEntity("", true, false, false,
                -2, 0, 10, 1, 2, true));
        context.entities.entities.add(new FakeEntity("Self", true, false, true,
                0, 0, 8, 1, 2, true));
        context.entities.entities.add(new FakeEntity("Hidden", true, false, false,
                0, 0, 10, 1, 2, false));
        context.entities.entities.add(new FakeEntity("Item", false, false, false,
                0, 0, 10, 1, 1, true));
        return context;
    }

    private static void disabledEarlyExit() {
        FakeContext context = new FakeContext();
        context.settings.names = false;
        NameTagPresenter presenter = new NameTagPresenter(context);
        presenter.update(true, 1);
        presenter.update(true, 1);
        presenter.update(true, 1);
        presenter.render(true, 1, 0f);
        presenter.render(true, 1, 0f);
        check(context.runtime.tokens.size() == 1 && context.runtime.tokens.get(0) == null,
                "disabled reports runtime null once");
        check(context.runtime.ids.get(0).equals("names"), "disabled runtime id names");
        check(context.entities.forEachCalls == 0, "disabled never queries entities");
        check(context.entities.visited == 0, "disabled never visits entities");
        check(context.render.labels.isEmpty(), "disabled never renders");
        check(context.camera.calls == 0, "disabled exits before camera access");
        check(context.log.lines.isEmpty(), "disabled does not log");
        check(presenter.drawn() == 0, "disabled drawn count zero");
        check(!presenter.shouldCancelVanillaName(true, "Alex"), "disabled never cancels vanilla");
    }

    private static void worldCancelGate() {
        FakeContext context = visibleContext();
        NameTagPresenter presenter = new NameTagPresenter(context);
        context.settings.names = true;
        presenter.update(true, 1);
        check(presenter.isEnabled(), "in-world enabled for cancel");
        check(presenter.shouldCancelVanillaName(true, "Alex"), "in-world cancels living");
        check(presenter.shouldCancelVanillaName(false, "P10:Fixed"), "in-world cancels fixture");
        presenter.update(false, 1);
        check(!presenter.isEnabled(), "out-of-world not enabled for cancel");
        check(!presenter.shouldCancelVanillaName(true, "Alex"), "out-of-world never cancels living");
        check(!presenter.shouldCancelVanillaName(false, "P10:Fixed"),
                "out-of-world never cancels fixture");
        presenter.update(true, 1);
        check(presenter.isEnabled(), "re-enter enabled for cancel");
        check(presenter.shouldCancelVanillaName(true, "Alex"), "re-enter cancels living");
    }

    private static void visibleProjectionAndCoordinates() {
        FakeContext context = visibleContext();
        NameTagPresenter presenter = new NameTagPresenter(context);
        context.settings.names = true;
        presenter.render(true, 1, 0.5f);
        check(context.entities.forEachCalls == 1, "enabled queries entities once per frame");
        check(context.render.labels.size() == 3, "self/invisible/nonliving filtered");
        check(context.render.labels.get(0).equals("Alex"), "living label");
        check(context.render.labels.get(1).equals("Fixed"), "fixture prefix stripped");
        check(context.render.labels.get(2).equals("Entity"), "empty name normalized");
        check(context.render.colors.get(0) == nocturne.world.NameTagStyle.DEFAULT_COLOR,
                "default color");
        check(context.render.scales.get(0) == 1f, "100 percent scale explicit");
        check(presenter.lastFontHeight() == 16, "100 percent font height");
        double[] expected = ReferenceProjection.bounds(800, 600, 70f, 0, 0, 0, 0f, 0f,
                0, 0, 10, 0.5, 2, 16, new double[6]);
        check(expected != null, "expected projection valid");
        int expectedX = (int) Math.round(expected[4]);
        int expectedBaseline = (int) Math.round(expected[5]) + 16;
        check(context.render.xs.get(0) == expectedX, "label x matches existing projection");
        check(context.render.baselines.get(0) == expectedBaseline,
                "baseline is round(labelTop) + fontHeight");
        check(context.runtime.tokens.size() == 1 && "active".equals(context.runtime.tokens.get(0)),
                "enabled reports active once");
        check(context.log.lines.size() == 1
                && context.log.lines.get(0).equals("[Nocturne] world feature names=true"),
                "off->on logs once");
        check(presenter.shouldCancelVanillaName(true, "Alex"), "cancel living name");
        check(presenter.shouldCancelVanillaName(false, "P10:Fixed"), "cancel fixture name");
        check(!presenter.shouldCancelVanillaName(false, "Alex"), "keep nonliving nonfixture");
        context.settings.names = false;
        presenter.update(true, 1);
        check(!presenter.shouldCancelVanillaName(true, "Alex"), "disabled no cancel");
    }

    private static void scaleCases() {
        int[] inputs = {50, 100, 200, 10, 999, 0, -5};
        int[] clamped = {50, 100, 200, 50, 200, 50, 50};
        for (int i = 0; i < inputs.length; i++) {
            FakeContext context = visibleContext();
            context.settings.names = true;
            context.settings.scale = inputs[i];
            NameTagPresenter presenter = new NameTagPresenter(context);
            presenter.render(true, 1, 0f);
            float expectedScale = clamped[i] / 100f;
            int expectedFont = Math.max(1, Math.round(16 * expectedScale));
            check(presenter.lastScale() == expectedScale, "scale clamp " + inputs[i]);
            check(presenter.lastFontHeight() == expectedFont, "fontHeight clamp " + inputs[i]);
            check(context.render.scales.get(0) == expectedScale,
                    "render receives explicit scale " + inputs[i]);
            check(context.render.labels.size() == 3, "scale case renders visible entities");
        }
    }

    private static void leaveWorldAndGeneration() {
        FakeContext context = visibleContext();
        context.settings.names = true;
        NameTagPresenter presenter = new NameTagPresenter(context);
        presenter.render(true, 1, 0f);
        check(context.runtime.tokens.size() == 1 && "active".equals(context.runtime.tokens.get(0)),
                "active before leave");
        int entityCalls = context.entities.forEachCalls;
        int renderCalls = context.render.labels.size();
        presenter.update(false, 1);
        check(context.runtime.tokens.size() == 2 && context.runtime.tokens.get(1) == null,
                "leave world reports runtime null once");
        check(presenter.drawn() == 0, "leave world clears state");
        presenter.update(false, 1);
        presenter.render(false, 1, 0f);
        check(context.runtime.tokens.size() == 2, "leave world does not spam runtime");
        check(context.entities.forEachCalls == entityCalls, "left world never queries entities");
        check(context.render.labels.size() == renderCalls, "left world never renders");
        presenter.update(true, 1);
        check("active".equals(context.runtime.tokens.get(2)), "re-enter active");
        presenter.render(true, 1, 0f);
        int beforeGeneration = context.runtime.tokens.size();
        presenter.update(true, 2);
        check(context.runtime.tokens.size() == beforeGeneration + 2,
                "generation change reports null then active");
        check(context.runtime.tokens.get(beforeGeneration) == null,
                "generation change writes runtime null");
        check("active".equals(context.runtime.tokens.get(beforeGeneration + 1)),
                "generation change active after reset");
        check(presenter.drawn() == 0, "generation change clears drawn state");
        presenter.update(true, 2);
        check(context.runtime.tokens.size() == beforeGeneration + 2,
                "same generation does not repeat runtime writes");
    }

    private static void runtimeLogDedup() {
        FakeContext context = new FakeContext();
        context.settings.names = false;
        NameTagPresenter presenter = new NameTagPresenter(context);
        presenter.update(true, 1);
        presenter.update(true, 1);
        check(context.runtime.tokens.size() == 1 && context.runtime.tokens.get(0) == null,
                "disabled initial runtime null once");
        check(context.log.lines.isEmpty(), "initial disabled no switch log");
        context.settings.names = true;
        presenter.update(true, 1);
        presenter.update(true, 1);
        check(context.runtime.tokens.size() == 2 && "active".equals(context.runtime.tokens.get(1)),
                "enable runtime active once");
        check(context.log.lines.size() == 1
                && context.log.lines.get(0).equals("[Nocturne] world feature names=true"),
                "enable logs once");
        context.settings.names = false;
        presenter.update(true, 1);
        presenter.update(true, 1);
        check(context.runtime.tokens.size() == 3 && context.runtime.tokens.get(2) == null,
                "disable runtime null once");
        check(context.log.lines.size() == 2
                && context.log.lines.get(1).equals("[Nocturne] world feature names=false"),
                "disable logs once");
    }

    public static void main(String[] args) {
        disabledEarlyExit();
        worldCancelGate();
        visibleProjectionAndCoordinates();
        scaleCases();
        leaveWorldAndGeneration();
        runtimeLogDedup();
        System.out.println("NameTagPresenterTest passed: " + checks + " checks");
    }
}
