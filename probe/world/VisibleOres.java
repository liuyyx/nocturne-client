package nocturne.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Per-frame visible ore marks; update replaces the whole set, clear drops old world marks. */
public final class VisibleOres {
    public static final class Mark {
        public final int x;
        public final int y;
        public final int z;
        public final OreCatalog.Ore ore;

        public Mark(int x, int y, int z, OreCatalog.Ore ore) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.ore = ore;
        }
    }

    public interface View {
        int blockId(int x, int y, int z);

        boolean exposed(int x, int y, int z);

        /** True only when the camera can actually see this block through non-occluding space. */
        boolean rayVisible(int x, int y, int z);
    }

    private final Set<Long> marks = new LinkedHashSet<>();

    public static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38)
                | ((long) (y & 0xFFF) << 26)
                | (long) (z & 0x3FFFFFF);
    }

    public List<Mark> update(View view, Set<OreCatalog.Ore> allowed,
                             int centerX, int centerY, int centerZ, int radius) {
        marks.clear();
        List<Mark> out = new ArrayList<>();
        if (view == null || allowed == null || allowed.isEmpty()) {
            return out;
        }
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int y = centerY - radius; y <= centerY + radius; y++) {
                for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                    int id = view.blockId(x, y, z);
                    OreCatalog.Ore ore = OreCatalog.ore(id);
                    if (ore == null || !allowed.contains(ore)) {
                        continue;
                    }
                    if (!view.exposed(x, y, z) || !view.rayVisible(x, y, z)) {
                        continue;
                    }
                    if (marks.add(key(x, y, z))) {
                        out.add(new Mark(x, y, z, ore));
                    }
                }
            }
        }
        out.sort(new Comparator<Mark>() {
            @Override
            public int compare(Mark a, Mark b) {
                int c = Integer.compare(a.x, b.x);
                if (c != 0) return c;
                c = Integer.compare(a.y, b.y);
                if (c != 0) return c;
                c = Integer.compare(a.z, b.z);
                if (c != 0) return c;
                return a.ore.id.compareTo(b.ore.id);
            }
        });
        return out;
    }

    public void clear() {
        marks.clear();
    }

    public int size() {
        return marks.size();
    }
}
