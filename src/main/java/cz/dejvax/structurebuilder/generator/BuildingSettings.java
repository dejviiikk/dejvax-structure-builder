package cz.dejvax.structurebuilder.generator;

import cz.dejvax.structurebuilder.core.Geometry;
import java.util.*;

/** Validated before any block arrays are allocated. Dimensions include the entrance apron. */
public record BuildingSettings(Type type, int width, int length, int floors, Roof roof, int windows,
                               Palette palette, Entrance entrance, Garage garage, Facade facade, Style style, long seed) {
    public enum Type { HOUSE, APARTMENTS, SUPERMARKET, SHOP, WAREHOUSE, HALL }
    public enum Roof { FLAT, GABLE, HIP }
    public enum Palette { LIGHT, WARM, DARK, BRICK }
    public enum Entrance { FRONT, BACK, LEFT, RIGHT }
    public enum Garage { NONE, LEFT, RIGHT }
    public enum Facade { PLAIN, BANDS, PILLARS }
    public enum Style { MODERN, TRADITIONAL }
    public BuildingSettings {
        Objects.requireNonNull(type); Objects.requireNonNull(roof); Objects.requireNonNull(palette);
        Objects.requireNonNull(entrance); Objects.requireNonNull(garage); Objects.requireNonNull(facade); Objects.requireNonNull(style);
        if (width < 9 || width > 32 || length < 9 || length > 32) throw new IllegalArgumentException("Width/length: 9–32 blocks including the one-block apron.");
        if (floors < 1 || floors > 5) throw new IllegalArgumentException("Floors: 1–5.");
        if (windows < 1 || windows > 3) throw new IllegalArgumentException("Window width: 1–3 blocks.");
        if (garage != Garage.NONE && width < 13) throw new IllegalArgumentException("Garage requires a width of at least 13 blocks.");
        if (garage != Garage.NONE && (entrance == Entrance.LEFT || entrance == Entrance.RIGHT)) throw new IllegalArgumentException("Garage requires a front or back pedestrian entrance.");
        if ((type == Type.WAREHOUSE || type == Type.HALL) && floors != 1) throw new IllegalArgumentException("Warehouses and industrial halls use one tall floor.");
        if ((type == Type.SHOP || type == Type.SUPERMARKET) && floors > 2) throw new IllegalArgumentException("Shops/supermarkets support 1–2 floors.");
        new Geometry.Size(width, heightFor(type, floors, roof, width, length), length);
    }
    public int storeyHeight() { return type == Type.HALL || type == Type.WAREHOUSE ? 6 : 4; }
    public int roofBase() { return 1 + floors * storeyHeight(); }
    public Geometry.Size size() { return new Geometry.Size(width, heightFor(type, floors, roof, width, length), length); }
    private static int heightFor(Type type, int floors, Roof roof, int width, int length) {
        int base = 1 + floors * (type == Type.HALL || type == Type.WAREHOUSE ? 6 : 4);
        int rise = switch (roof) { case FLAT -> 0; case GABLE -> (width - 3) / 2; case HIP -> (Math.min(width, length) - 3) / 2; };
        return base + rise + 1;
    }
    public static BuildingSettings defaults() { return new BuildingSettings(Type.HOUSE, 13, 13, 2, Roof.GABLE, 2, Palette.LIGHT, Entrance.FRONT, Garage.NONE, Facade.BANDS, Style.MODERN, 18); }
    public static BuildingSettings parse(String arguments) {
        String[] v=arguments.trim().split("\\s+");
        if(v.length!=12) throw new IllegalArgumentException("Expected: type width length floors roof windows palette entrance garage facade style seed.");
        try { return new BuildingSettings(option(Type.class,v[0]),Integer.parseInt(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]),option(Roof.class,v[4]),Integer.parseInt(v[5]),option(Palette.class,v[6]),option(Entrance.class,v[7]),option(Garage.class,v[8]),option(Facade.class,v[9]),option(Style.class,v[10]),Long.parseLong(v[11])); }
        catch(NumberFormatException e){throw new IllegalArgumentException("Width, length, floors, windows and seed must be integers.");}
    }
    public static <E extends Enum<E>> E option(Class<E> type, String value) {
        try { return Enum.valueOf(type, value.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Expected " + Arrays.toString(type.getEnumConstants()) + ", got: " + value); }
    }
    public BuildingSettings with(String key, String value) {
        try {
            return new BuildingSettings(key.equals("type") ? option(Type.class, value) : type,
                    key.equals("width") ? Integer.parseInt(value) : width, key.equals("length") ? Integer.parseInt(value) : length,
                    key.equals("floors") ? Integer.parseInt(value) : floors, key.equals("roof") ? option(Roof.class, value) : roof,
                    key.equals("windows") ? Integer.parseInt(value) : windows, key.equals("palette") ? option(Palette.class, value) : palette,
                    key.equals("entrance") ? option(Entrance.class, value) : entrance, key.equals("garage") ? option(Garage.class, value) : garage,
                    key.equals("facade") ? option(Facade.class, value) : facade, key.equals("style") ? option(Style.class, value) : style,
                    key.equals("seed") ? Long.parseLong(value) : seed);
        } catch (NumberFormatException e) { throw new IllegalArgumentException("Expected an integer for " + key + "."); }
    }
    public static final List<String> KEYS = List.of("type", "width", "length", "floors", "roof", "windows", "palette", "entrance", "garage", "facade", "style", "seed");
    public String value(String key) {
        return switch (key) {
            case "type" -> type.name().toLowerCase(Locale.ROOT); case "width" -> "" + width; case "length" -> "" + length;
            case "floors" -> "" + floors; case "roof" -> roof.name().toLowerCase(Locale.ROOT); case "windows" -> "" + windows;
            case "palette" -> palette.name().toLowerCase(Locale.ROOT); case "entrance" -> entrance.name().toLowerCase(Locale.ROOT);
            case "garage" -> garage.name().toLowerCase(Locale.ROOT); case "facade" -> facade.name().toLowerCase(Locale.ROOT);
            case "style" -> style.name().toLowerCase(Locale.ROOT); case "seed" -> "" + seed;
            default -> throw new IllegalArgumentException("Unknown generator setting: " + key);
        };
    }
}
