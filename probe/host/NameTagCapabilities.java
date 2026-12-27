package nocturne;

/**
 * Host-independent name-tag capabilities. Pure Java 8, no MC types or Settings import.
 */
public final class NameTagCapabilities {
    private NameTagCapabilities() {
    }

    public interface Context {
        SettingsView settings();

        WorldView world();

        Camera camera();

        Entities entities();

        Render render();

        Runtime runtime();

        Log log();
    }

    public interface SettingsView {
        boolean namesEnabled();

        int nameScalePercent();
    }

    public interface WorldView {
        boolean inWorld();

        long generation();
    }

    public interface Camera {
        int width();

        int height();

        float fov();

        double eyeX();

        double eyeY();

        double eyeZ();

        float viewYaw();

        float viewPitch();

        int baseFontHeight();
    }

    /** Read-only entity view; adapters may reuse one instance per callback. */
    public interface EntityView {
        String id();

        String name();

        boolean living();

        boolean fixture();

        boolean self();

        double x();

        double y();

        double z();

        double width();

        double height();

        boolean visible();
    }

    public interface EntityVisitor {
        void visit(EntityView entity);
    }

    public interface Entities {
        void forEach(float partial, EntityVisitor visitor);
    }

    public interface Render {
        /** Draw centered text with an explicit scale; adapters must not re-read nameScale. */
        void centered(String text, int x, int baseline, int color, float scale);
    }

    public interface Runtime {
        void report(String id, String token);
    }

    public interface Log {
        void line(String message);
    }
}
