package cz.dejvax.structurebuilder.core;

/** Integer geometry kept independent of Minecraft so placement rules can be tested. */
public final class Geometry {
    public static final int MAX_VOLUME = 32_768;
    public static final int MAX_SIDE = 128;
    private Geometry() {}

    public record Point(int x, int y, int z) {
        public Point add(Point other) {
            return new Point(Math.addExact(x, other.x), Math.addExact(y, other.y), Math.addExact(z, other.z));
        }
    }

    public record Size(int x, int y, int z) {
        public Size {
            if (x < 1 || y < 1 || z < 1 || x > MAX_SIDE || y > MAX_SIDE || z > MAX_SIDE
                    || (long) x * y * z > MAX_VOLUME) {
                throw new IllegalArgumentException("Structure limit: 128 blocks per side, 32768 blocks total.");
            }
        }
        public int volume() { return x * y * z; }
        public boolean contains(Point p) { return p.x >= 0 && p.y >= 0 && p.z >= 0 && p.x < x && p.y < y && p.z < z; }
        public Size rotated(int turns) { return Math.floorMod(turns, 2) == 0 ? this : new Size(z, y, x); }
    }

    public static Point rotate(Point p, Size size, int turns) {
        if (!size.contains(p)) throw new IllegalArgumentException("Block outside structure bounds.");
        return switch (Math.floorMod(turns, 4)) {
            case 0 -> p;
            case 1 -> new Point(size.z - 1 - p.z, p.y, p.x);
            case 2 -> new Point(size.x - 1 - p.x, p.y, size.z - 1 - p.z);
            default -> new Point(p.z, p.y, size.x - 1 - p.x);
        };
    }

    public static String validId(String id) {
        if (id == null || !id.matches("[a-z0-9][a-z0-9_-]{0,63}")) {
            throw new IllegalArgumentException("Use 1-64 lowercase letters, digits, _ or -.");
        }
        return id;
    }
}
