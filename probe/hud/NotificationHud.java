package nocturne.hud;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class NotificationHud {
    public static final int MAX_VISIBLE = 5;
    public static final int MAX_QUEUE = 16;
    public static final float DEFAULT_SECONDS = 3.5f;

    public static final class Notice {
        public final String id;
        public final String message;
        public final String kind;
        public final boolean failure;
        public float remaining;
        public int count;

        Notice(String id, String message, String kind, boolean failure, float remaining, int count) {
            this.id = id;
            this.message = message;
            this.kind = kind;
            this.failure = failure;
            this.remaining = remaining;
            this.count = count;
        }
    }

    private final LinkedHashMap<String, Notice> visible = new LinkedHashMap<>();
    private final LinkedHashMap<String, Notice> queue = new LinkedHashMap<>();
    private long sequence;

    public void push(String id, String message, String kind, boolean failure) {
        push(id, message, kind, failure, DEFAULT_SECONDS);
    }

    public void push(String id, String message, String kind, boolean failure, float seconds) {
        String key = id == null || id.isEmpty() ? "n" + (++sequence) : id;
        Notice prior = visible.get(key);
        if (prior != null) {
            visible.put(key, new Notice(key, message, kind, failure, Math.max(0.1f, seconds),
                prior.count + 1));
            return;
        }
        prior = queue.get(key);
        if (prior != null) {
            queue.put(key, new Notice(key, message, kind, failure, Math.max(0.1f, seconds),
                prior.count + 1));
            return;
        }
        Notice next = new Notice(key, message, kind, failure, Math.max(0.1f, seconds), 1);
        if (visible.size() < MAX_VISIBLE) {
            visible.put(key, next);
        } else if (queue.size() < MAX_QUEUE) {
            queue.put(key, next);
        } else {
            // 队列满时丢弃最旧的等待项，保证有界。
            Iterator<Map.Entry<String, Notice>> it = queue.entrySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
            queue.put(key, next);
        }
    }

    public void tick(float seconds) {
        if (seconds <= 0f) {
            return;
        }
        Iterator<Map.Entry<String, Notice>> it = visible.entrySet().iterator();
        while (it.hasNext()) {
            Notice notice = it.next().getValue();
            notice.remaining -= seconds;
            if (notice.remaining <= 0f) {
                it.remove();
            }
        }
        while (visible.size() < MAX_VISIBLE && !queue.isEmpty()) {
            Iterator<Map.Entry<String, Notice>> qit = queue.entrySet().iterator();
            Map.Entry<String, Notice> next = qit.next();
            qit.remove();
            visible.put(next.getKey(), next.getValue());
        }
    }

    public List<Notice> visible() {
        return new ArrayList<>(visible.values());
    }

    public int pending() {
        return queue.size();
    }

    public int active() {
        return visible.size() + queue.size();
    }
}
