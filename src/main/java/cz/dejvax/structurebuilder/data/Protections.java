package cz.dejvax.structurebuilder.data;

import cz.dejvax.structurebuilder.core.Geometry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class Protections {
    public record Area(String id, String dimension, BlockPos min, BlockPos max) {
        public boolean contains(String dimension, BlockPos pos) {
            return this.dimension.equals(dimension) && pos.getX() >= min.getX() && pos.getX() <= max.getX()
                    && pos.getY() >= min.getY() && pos.getY() <= max.getY() && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
        }
    }
    private final Path path;
    private final Map<String, Area> areas = new TreeMap<>();
    public Protections(Path path) throws IOException {
        this.path = path;
        if (Files.exists(path)) {
            ListTag list = StructureCatalog.read(path).getListOrEmpty("areas");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag tag = list.getCompound(i).orElseThrow();
                String id = Geometry.validId(tag.getString("id").orElseThrow());
                areas.put(id, new Area(id, tag.getString("dimension").orElseThrow(), readPos(tag, "min"), readPos(tag, "max")));
            }
        }
    }
    public boolean contains(String dimension, BlockPos pos) { return areas.values().stream().anyMatch(a -> a.contains(dimension, pos)); }
    public Collection<Area> areas() { return List.copyOf(areas.values()); }
    public void add(Area area) throws IOException {
        Geometry.validId(area.id());
        if (areas.containsKey(area.id())) throw new IllegalArgumentException("Protection ID already exists.");
        if (areas.size() >= 128) throw new IllegalArgumentException("Protection limit: 128 regions.");
        areas.put(area.id(), area);
        try { save(); } catch (IOException e) { areas.remove(area.id()); throw e; }
    }
    public void remove(String id) throws IOException {
        Area old = areas.remove(id);
        if (old == null) throw new IllegalArgumentException("Unknown protection.");
        try { save(); } catch (IOException e) { areas.put(id, old); throw e; }
    }
    private void save() throws IOException {
        CompoundTag root = new CompoundTag(); ListTag list = new ListTag();
        for (Area area : areas.values()) {
            CompoundTag tag = new CompoundTag(); tag.putString("id", area.id); tag.putString("dimension", area.dimension);
            putPos(tag, "min", area.min); putPos(tag, "max", area.max); list.add(tag);
        }
        root.put("areas", list); StructureCatalog.atomicWrite(root, path);
    }
    public static void putPos(CompoundTag tag, String key, BlockPos pos) { tag.put(key, StructureData.ints(pos.getX(), pos.getY(), pos.getZ())); }
    public static BlockPos readPos(CompoundTag tag, String key) {
        ListTag list = tag.getList(key).orElseThrow();
        if (list.size() != 3) throw new IllegalArgumentException("Invalid coordinates.");
        return new BlockPos(list.getInt(0).orElseThrow(), list.getInt(1).orElseThrow(), list.getInt(2).orElseThrow());
    }
}
