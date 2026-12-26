package nocturne;

import nocturne.movement.Scaffold;

/** Shared Scaffold presenter; depends only on ScaffoldCapabilities and the pure Scaffold model. */
public final class ScaffoldPresenter {
    private final ScaffoldCapabilities.SettingsView settings;
    private final ScaffoldCapabilities.PlayerView player;
    private final ScaffoldCapabilities.InventoryView inventory;
    private final ScaffoldCapabilities.WorldView world;
    private final ScaffoldCapabilities.Placement placement;
    private final ScaffoldCapabilities.ScreenView screen;
    private final ScaffoldCapabilities.WindowView window;
    private final ScaffoldCapabilities.RuntimeReporter runtime;
    private final ScaffoldCapabilities.Log log;
    private final Scaffold model;
    private boolean enabled;
    private String state = "";
    private Object lastWorld;
    private int previousSlot = -1;

    public ScaffoldPresenter(ScaffoldCapabilities.Context context) {
        this.settings = context.settings();
        this.player = context.player();
        this.inventory = context.inventory();
        this.world = context.world();
        this.placement = context.placement();
        this.screen = context.screen();
        this.window = context.window();
        this.runtime = context.runtime();
        this.log = context.log();
        this.model = new Scaffold(new Scaffold.Config());
        this.enabled = settings.flag("scaffold", false);
        syncConfig();
    }

    private void syncConfig() {
        model.config().placeDelayTicks =
                settings.number("scaffoldDelay", model.config().placeDelayTicks);
    }

    private static String runtimeToken(String state) {
        if ("active".equals(state)) {
            return "active";
        }
        if ("idle".equals(state)) {
            return "idle";
        }
        if ("no_material".equals(state)) {
            return "no-material";
        }
        if ("paused:screen".equals(state)) {
            return "paused-screen";
        }
        if ("paused:inactive".equals(state)) {
            return "paused-inactive";
        }
        return null;
    }

    private void transition(String next) {
        if (!next.equals(state)) {
            state = next;
            log.info("[Nocturne] scaffold state=" + state);
            runtime.runtime("scaffold", runtimeToken(state));
        }
    }

    private void restoreSlot() {
        if (previousSlot < 0 || !player.present()) {
            previousSlot = -1;
            return;
        }
        inventory.setSelectedSlot(previousSlot);
        previousSlot = -1;
    }

    public void tick() {
        Object level = world.worldObject();
        boolean playerPresent = player.present();
        if (level != null && playerPresent && !world.singleplayer()) {
            model.cancel();
            restoreSlot();
            transition("unsupported");
            lastWorld = null;
            return;
        }
        boolean next = settings.flag("scaffold", false);
        if (next != enabled) {
            enabled = next;
            model.reset();
            restoreSlot();
            log.info("[Nocturne] scaffold enabled=" + enabled);
        }
        syncConfig();
        if (level != lastWorld) {
            lastWorld = level;
            model.reset();
            restoreSlot();
            log.info("[Nocturne] scaffold world changed");
        }
        if (!enabled) {
            transition("disabled");
            return;
        }
        if (level == null || !playerPresent) {
            model.cancel();
            transition("idle");
            return;
        }
        if (screen.screenOpen()) {
            model.cancel();
            restoreSlot();
            transition("paused:screen");
            return;
        }
        if (!window.focused()) {
            model.cancel();
            restoreSlot();
            transition("paused:inactive");
            return;
        }
        float yaw = player.yaw();
        int quarter = (int) Math.round(yaw / 90.0) & 3;
        int dx = 0;
        int dz = 0;
        int face;
        if (quarter == 0) {
            dz = 1;
            face = ScaffoldCapabilities.Placement.FACE_SOUTH;
        } else if (quarter == 1) {
            dx = -1;
            face = ScaffoldCapabilities.Placement.FACE_WEST;
        } else if (quarter == 2) {
            dz = -1;
            face = ScaffoldCapabilities.Placement.FACE_NORTH;
        } else {
            dx = 1;
            face = ScaffoldCapabilities.Placement.FACE_EAST;
        }
        int px = (int) Math.floor(player.x());
        int py = (int) Math.floor(player.y()) - 1;
        int pz = (int) Math.floor(player.z());
        int tx = px + dx;
        int tz = pz + dz;
        boolean targetAir = world.blockAir(tx, py, tz);
        boolean supportSolid = !world.blockAir(px, py, pz);
        int slot = -1;
        ScaffoldCapabilities.Slot chosen = null;
        for (int i = 0; i < ScaffoldCapabilities.InventoryView.HOTBAR_SLOTS; i++) {
            ScaffoldCapabilities.Slot candidate = inventory.slot(i);
            if (candidate.empty || candidate.count <= 0) {
                continue;
            }
            if (!candidate.blockItem) {
                continue;
            }
            if (!model.blacklisted(candidate.blockName)) {
                slot = i;
                chosen = candidate;
                break;
            }
        }
        if (slot < 0) {
            restoreSlot();
            model.step(System.currentTimeMillis(), true, false, targetAir, supportSolid, null);
            transition("no_material");
            return;
        }
        transition("active");
        long now = System.currentTimeMillis();
        Scaffold.Candidate candidate = targetAir && supportSolid
                ? new Scaffold.Candidate(tx, py, tz, px, py, pz, quarter) : null;
        Scaffold.Action action = model.step(now, true, true, targetAir, supportSolid, candidate);
        if (action == Scaffold.Action.NO_MATERIAL) {
            restoreSlot();
            transition("no_material");
            return;
        }
        if (action != Scaffold.Action.PLACE) {
            return;
        }
        int current = inventory.selectedSlot();
        if (previousSlot < 0) {
            previousSlot = current;
        }
        if (current != slot) {
            inventory.setSelectedSlot(slot);
        }
        ScaffoldCapabilities.Slot beforeSlot = inventory.slot(slot);
        int before = beforeSlot.empty ? 0 : beforeSlot.count;
        double hitX = px + 0.5
                + (face == ScaffoldCapabilities.Placement.FACE_EAST ? 0.5
                : face == ScaffoldCapabilities.Placement.FACE_WEST ? -0.5 : 0.0);
        double hitY = py + 0.5;
        double hitZ = pz + 0.5
                + (face == ScaffoldCapabilities.Placement.FACE_SOUTH ? 0.5
                : face == ScaffoldCapabilities.Placement.FACE_NORTH ? -0.5 : 0.0);
        boolean ok = placement.available()
                && placement.place(hitX, hitY, hitZ, face, px, py, pz);
        ScaffoldCapabilities.Slot afterSlot = inventory.slot(slot);
        int after = afterSlot.empty ? 0 : afterSlot.count;
        log.info("[Nocturne] scaffold place x=" + tx + " y=" + py + " z=" + tz
                + " slot=" + slot + " before=" + before + " after=" + after
                + " ok=" + ok + " placed=" + model.placedCount());
    }
}
