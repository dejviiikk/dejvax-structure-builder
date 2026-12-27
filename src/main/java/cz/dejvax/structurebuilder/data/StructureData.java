package cz.dejvax.structurebuilder.data;

import cz.dejvax.structurebuilder.core.Geometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public record StructureData(String id, String category, Geometry.Size size, List<Entry> blocks, CompoundTag properties) {
    public StructureData(String id, String category, Geometry.Size size, List<Entry> blocks) { this(id, category, size, blocks, new CompoundTag()); }
    public record Entry(Geometry.Point pos, BlockState state, CompoundTag nbt) {}
    public StructureData {
        Geometry.validId(id);
        Geometry.validId(category);
        blocks = List.copyOf(blocks);
        properties = properties.copy();
        if(properties.sizeInBytes()>4096) throw new IllegalArgumentException("Structure properties exceed 4 KiB.");
        if (blocks.size() > size.volume()) throw new IllegalArgumentException("Too many structure blocks.");
        Set<Geometry.Point> seen = new HashSet<>();
        for (Entry entry : blocks) {
            if (!size.contains(entry.pos) || !seen.add(entry.pos)) throw new IllegalArgumentException("Invalid or duplicate block position.");
        }
    }

    public Map<String, Integer> materials() {
        Map<String, Integer> result = new TreeMap<>();
        for (Entry entry : blocks) {
            if (!entry.state.isAir()) result.merge(BuiltInRegistries.BLOCK.getKey(entry.state.getBlock()).toString(), 1, Integer::sum);
        }
        return result;
    }

    public CompoundTag metadata() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id); tag.putString("category", category);
        tag.putInt("x", size.x()); tag.putInt("y", size.y()); tag.putInt("z", size.z());
        tag.putInt("blocks", blocks.size());
        CompoundTag materials = new CompoundTag();
        materials().forEach(materials::putInt);
        tag.put("materials", materials);
        tag.putBoolean("blockEntities", blocks.stream().anyMatch(b -> b.nbt != null));
        tag.put("properties", properties.copy());
        return tag;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.put("size", ints(size.x(), size.y(), size.z()));
        ListTag palette = new ListTag(), blockList = new ListTag();
        Map<BlockState, Integer> indices = new LinkedHashMap<>();
        for (Entry entry : blocks) {
            int index = indices.computeIfAbsent(entry.state, state -> { palette.add(NbtUtils.writeBlockState(state)); return indices.size(); });
            CompoundTag b = new CompoundTag();
            b.put("pos", ints(entry.pos.x(), entry.pos.y(), entry.pos.z())); b.putInt("state", index);
            if (entry.nbt != null) b.put("nbt", entry.nbt.copy());
            blockList.add(b);
        }
        tag.put("palette", palette); tag.put("blocks", blockList); tag.put("entities", new ListTag());
        tag.put("Dejvax", metadata());
        NbtUtils.addCurrentDataVersion(tag);
        return tag;
    }

    public static StructureData fromNbt(String id, String category, CompoundTag tag) {
        ListTag dimensions = tag.getList("size").orElseThrow(() -> new IllegalArgumentException("Missing NBT size."));
        if (dimensions.size() != 3) throw new IllegalArgumentException("Expected three dimensions.");
        Geometry.Size size = new Geometry.Size(dimensions.getInt(0).orElseThrow(), dimensions.getInt(1).orElseThrow(), dimensions.getInt(2).orElseThrow());
        ListTag paletteTag = tag.getList("palette").orElseGet(() -> tag.getListOrEmpty("palettes").getListOrEmpty(0));
        if (paletteTag.isEmpty() || paletteTag.size() > Geometry.MAX_VOLUME) throw new IllegalArgumentException("Missing/oversized NBT palette.");
        List<BlockState> palette = new ArrayList<>();
        for (int i = 0; i < paletteTag.size(); i++) {
            CompoundTag stateTag = paletteTag.getCompound(i).orElseThrow();
            // Legacy structure-block files use Name/Properties. 26.x uses lowercase.
            String name = stateTag.getString("id").or(() -> stateTag.getString("Name")).orElse("");
            Identifier key = Identifier.tryParse(name);
            if (key == null || !BuiltInRegistries.BLOCK.containsKey(key)) throw new IllegalArgumentException("Unknown block: " + name);
            CompoundTag normalized = stateTag.copy();
            normalized.putString("id", name);
            if (stateTag.contains("Properties")) normalized.put("properties", stateTag.getCompoundOrEmpty("Properties"));
            var definition = BuiltInRegistries.BLOCK.getValue(key).getStateDefinition();
            CompoundTag properties = normalized.getCompoundOrEmpty("properties");
            for (String propertyName : properties.keySet()) {
                var property = definition.getProperty(propertyName);
                String value = properties.getString(propertyName).orElse("");
                if (property == null || property.getValue(value).isEmpty()) {
                    throw new IllegalArgumentException("Invalid block property: " + name + "[" + propertyName + "=" + value + "]");
                }
            }
            BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, normalized);
            if (state.is(Blocks.STRUCTURE_VOID)) { palette.add(state); continue; }
            palette.add(state);
        }
        ListTag blockTags = tag.getList("blocks").orElseThrow(() -> new IllegalArgumentException("Missing NBT blocks."));
        if (blockTags.size() > size.volume()) throw new IllegalArgumentException("Too many NBT blocks.");
        List<Entry> blocks = new ArrayList<>();
        for (int i = 0; i < blockTags.size(); i++) {
            CompoundTag b = blockTags.getCompound(i).orElseThrow();
            ListTag p = b.getListOrEmpty("pos");
            if (p.size() != 3) throw new IllegalArgumentException("Invalid block position.");
            int index = b.getInt("state").orElseThrow();
            if (index < 0 || index >= palette.size()) throw new IllegalArgumentException("Invalid palette index.");
            blocks.add(new Entry(new Geometry.Point(p.getInt(0).orElseThrow(), p.getInt(1).orElseThrow(), p.getInt(2).orElseThrow()), palette.get(index), b.getCompound("nbt").map(CompoundTag::copy).orElse(null)));
        }
        if (!tag.getListOrEmpty("entities").isEmpty()) throw new IllegalArgumentException("ALPHA imports blocks and block entities only; remove entities from the NBT first.");
        return new StructureData(id, category, size, blocks, tag.getCompoundOrEmpty("Dejvax").getCompoundOrEmpty("properties"));
    }

    public static ListTag ints(int... values) {
        ListTag list = new ListTag(); for (int value : values) list.add(IntTag.valueOf(value)); return list;
    }
    public static BlockPos pos(Geometry.Point p) { return new BlockPos(p.x(), p.y(), p.z()); }
}
