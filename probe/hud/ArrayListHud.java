package nocturne.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ArrayListHud {
    public interface Width {
        int width(String text);
    }

    public static final class Entry {
        public final String id;
        public final String en;
        public final String zh;
        public final boolean enabled;

        public Entry(String id, String en, String zh, boolean enabled) {
            this.id = id;
            this.en = en;
            this.zh = zh;
            this.enabled = enabled;
        }

        public String text(boolean chinese) {
            return chinese ? zh : en;
        }
    }

    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>();
    private boolean chinese;

    public void setEntries(List<Entry> source) {
        entries.clear();
        for (Entry entry : source) {
            entries.put(entry.id, entry);
        }
    }

    public void setEnabled(String id, boolean enabled) {
        Entry entry = entries.get(id);
        if (entry != null) {
            entries.put(id, new Entry(entry.id, entry.en, entry.zh, enabled));
        }
    }

    public void setChinese(boolean value) {
        chinese = value;
    }

    public boolean chinese() {
        return chinese;
    }

    public List<String> ordered(final Width width) {
        List<Entry> list = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.enabled) {
                list.add(entry);
            }
        }
        final boolean zh = chinese;
        final Width measure = width != null ? width : new Width() {
            @Override
            public int width(String text) {
                return text == null ? 0 : text.length() * 6;
            }
        };
        Collections.sort(list, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                int wa = measure.width(a.text(zh));
                int wb = measure.width(b.text(zh));
                if (wa != wb) {
                    return wa > wb ? -1 : 1;
                }
                return a.id.compareTo(b.id);
            }
        });
        List<String> out = new ArrayList<>();
        for (Entry entry : list) {
            out.add(entry.text(zh));
        }
        return out;
    }

    public int activeCount() {
        int count = 0;
        for (Entry entry : entries.values()) {
            if (entry.enabled) {
                count++;
            }
        }
        return count;
    }
}
