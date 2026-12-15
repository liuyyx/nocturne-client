package nocturne.hud;

public final class TargetHud {
    public static final class Target {
        public final String id;
        public final String name;
        public final String avatar;
        public final float health;
        public final float maxHealth;

        public Target(String id, String name, String avatar, float health, float maxHealth) {
            this.id = id;
            this.name = name;
            this.avatar = avatar;
            this.health = Math.max(0f, health);
            this.maxHealth = Math.max(1f, maxHealth);
        }

        public float shownHealth() {
            return Math.min(health, maxHealth);
        }
    }

    private String worldId = "";
    private Target current;
    private float alpha;
    private float emptyAlpha;
    private long transitions;

    public void setWorld(String world) {
        String next = world == null ? "" : world;
        if (!next.equals(worldId)) {
            worldId = next;
            current = null;
            alpha = 0f;
            emptyAlpha = 0f;
            transitions++;
        }
    }

    public void setTarget(Target target) {
        if (target == null) {
            if (current != null) {
                transitions++;
                current = null;
                alpha = 0f;
                emptyAlpha = 1f;
            }
            return;
        }
        if (current != null && current.id.equals(target.id)
                && current.name.equals(target.name) && current.avatar.equals(target.avatar)
                && current.health == target.health && current.maxHealth == target.maxHealth) {
            return;
        }
        if (current == null || !current.id.equals(target.id)) {
            transitions++;
        }
        current = target;
        alpha = 0f;
        emptyAlpha = 0f;
    }

    public void update(float dt) {
        float step = Math.max(0f, dt);
        if (current != null) {
            alpha = Math.min(1f, alpha + step * 6f);
            emptyAlpha = 0f;
        } else {
            emptyAlpha = Math.max(0f, emptyAlpha - step * 4f);
        }
    }

    public Target current() {
        return current;
    }

    public float alpha() {
        return alpha;
    }

    public float emptyAlpha() {
        return emptyAlpha;
    }

    public long transitions() {
        return transitions;
    }

    public boolean isShowingTarget() {
        return current != null && alpha > 0f;
    }

    public boolean isShowingEmpty() {
        return current == null && emptyAlpha > 0f;
    }
}
