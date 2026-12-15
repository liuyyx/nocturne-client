package nocturne.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

public final class PotionHud {
    public static final class Effect {
        public final String id;
        public final String name;
        public final int amplifier;
        public final int durationTicks;
        public final boolean infinite;

        public Effect(String id, String name, int amplifier, int durationTicks, boolean infinite) {
            this.id = id;
            this.name = name;
            this.amplifier = Math.max(0, amplifier);
            this.durationTicks = Math.max(0, durationTicks);
            this.infinite = infinite;
        }

        public String level() {
            if (amplifier <= 0) {
                return "";
            }
            if (amplifier == 1) {
                return " II";
            }
            if (amplifier == 2) {
                return " III";
            }
            return " " + (amplifier + 1);
        }

        public String durationText() {
            if (infinite) {
                return "∞";
            }
            int seconds = (durationTicks + 19) / 20;
            return String.format("%d:%02d", seconds / 60, seconds % 60);
        }
    }

    private final LinkedHashMap<String, Effect> effects = new LinkedHashMap<>();

    public void add(String id, String name, int amplifier, int durationTicks, boolean infinite) {
        Effect prior = effects.get(id);
        int amp = prior == null ? amplifier : Math.max(prior.amplifier, amplifier);
        int duration = infinite ? 0 : Math.max(0, durationTicks);
        if (prior != null && !prior.infinite && !infinite) {
            duration = Math.max(prior.durationTicks, duration);
        }
        effects.put(id, new Effect(id, name, amp, duration, infinite || (prior != null && prior.infinite)));
    }

    public void refresh(String id, int durationTicks) {
        Effect prior = effects.get(id);
        if (prior == null) {
            return;
        }
        effects.put(id, new Effect(id, prior.name, prior.amplifier,
            prior.infinite ? 0 : Math.max(0, durationTicks), prior.infinite));
    }

    public void upgrade(String id, int amplifier) {
        Effect prior = effects.get(id);
        if (prior == null) {
            return;
        }
        effects.put(id, new Effect(id, prior.name, Math.max(prior.amplifier, amplifier),
            prior.durationTicks, prior.infinite));
    }

    public void tick(int deltaTicks) {
        if (deltaTicks <= 0) {
            return;
        }
        List<String> expired = new ArrayList<>();
        for (Effect effect : effects.values()) {
            if (effect.infinite) {
                continue;
            }
            int left = effect.durationTicks - deltaTicks;
            if (left <= 0) {
                expired.add(effect.id);
            } else {
                effects.put(effect.id, new Effect(effect.id, effect.name, effect.amplifier,
                    left, false));
            }
        }
        for (String id : expired) {
            effects.remove(id);
        }
    }

    public void clear() {
        effects.clear();
    }

    public List<Effect> effects() {
        List<Effect> list = new ArrayList<>(effects.values());
        Collections.sort(list, new Comparator<Effect>() {
            @Override
            public int compare(Effect a, Effect b) {
                return a.name.compareTo(b.name);
            }
        });
        return list;
    }

    public int size() {
        return effects.size();
    }
}
