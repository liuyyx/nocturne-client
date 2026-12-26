package nocturne;

/** Host-independent Scaffold capabilities and pure data transfer objects. */
public final class ScaffoldCapabilities {
    private ScaffoldCapabilities() {
    }

    public interface Context {
        SettingsView settings();

        PlayerView player();

        InventoryView inventory();

        WorldView world();

        Placement placement();

        ScreenView screen();

        WindowView window();

        RuntimeReporter runtime();

        Log log();
    }

    public interface SettingsView {
        boolean flag(String id, boolean fallback);

        int number(String id, int fallback);
    }

    public interface PlayerView {
        boolean present();

        float yaw();

        double x();

        double y();

        double z();
    }

    public interface InventoryView {
        int HOTBAR_SLOTS = 9;

        Slot slot(int index);

        int selectedSlot();

        void setSelectedSlot(int slot);
    }

    public static final class Slot {
        public final boolean empty;
        public final int count;
        public final boolean blockItem;
        public final String blockName;

        public Slot(boolean empty, int count, boolean blockItem, String blockName) {
            this.empty = empty;
            this.count = count;
            this.blockItem = blockItem;
            this.blockName = blockName == null ? "" : blockName;
        }
    }

    public interface WorldView {
        Object worldObject();

        boolean singleplayer();

        boolean blockAir(int x, int y, int z);
    }

    public interface Placement {
        int FACE_SOUTH = 0;
        int FACE_WEST = 1;
        int FACE_NORTH = 2;
        int FACE_EAST = 3;

        boolean available();

        boolean place(double hitX, double hitY, double hitZ, int face,
                int supportX, int supportY, int supportZ);
    }

    public interface ScreenView {
        boolean screenOpen();
    }

    public interface WindowView {
        boolean focused();
    }

    public interface RuntimeReporter {
        void runtime(String id, String token);
    }

    public interface Log {
        void info(String message);
    }
}
