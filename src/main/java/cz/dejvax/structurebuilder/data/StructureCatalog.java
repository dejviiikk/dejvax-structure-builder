package cz.dejvax.structurebuilder.data;

import cz.dejvax.structurebuilder.core.Geometry;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class StructureCatalog {
    private static final Logger LOGGER = LoggerFactory.getLogger("DejvaxStructureBuilder");
    public static final int MAX_ENTRIES = 256;
    private final Path directory;
    private final Map<String, CompoundTag> metadata = new TreeMap<>();
    public StructureCatalog(MinecraftServer server) throws IOException {
        directory = server.getWorldPath(LevelResource.ROOT).resolve("dejvax-structures");
        Files.createDirectories(directory.resolve("imports"));
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".nbt")).limit(MAX_ENTRIES).toList()) {
                try {
                    String id = file.getFileName().toString().replaceFirst("\\.nbt$", "");
                    CompoundTag tag = read(file);
                    StructureData data = StructureData.fromNbt(id, tag.getCompoundOrEmpty("Dejvax").getStringOr("category", "uncategorized"), tag);
                    metadata.put(id, data.metadata());
                } catch (Exception e) { LOGGER.error("Cannot load catalog entry {}", file, e); }
            }
        }
    }
    public List<CompoundTag> search(String query, String category) {
        String normalized = query.toLowerCase(Locale.ROOT);
        return metadata.values().stream().filter(t -> t.getStringOr("id", "").contains(normalized))
                .filter(t -> category.isEmpty() || t.getStringOr("category", "").equals(category)).map(CompoundTag::copy).toList();
    }
    public Set<String> ids() { return Collections.unmodifiableSet(metadata.keySet()); }
    public StructureData load(String id) throws IOException {
        Geometry.validId(id);
        if (!metadata.containsKey(id)) throw new IllegalArgumentException("Unknown structure: " + id);
        CompoundTag tag = read(directory.resolve(id + ".nbt"));
        return StructureData.fromNbt(id, tag.getCompoundOrEmpty("Dejvax").getStringOr("category", "uncategorized"), tag);
    }
    public void save(StructureData data) throws IOException {
        if (metadata.containsKey(data.id())) throw new IllegalArgumentException("This ID exists. Use a new ID to preserve the original.");
        if (metadata.size() >= MAX_ENTRIES) throw new IllegalArgumentException("Catalog limit: 256 structures.");
        atomicWrite(data.toNbt(), directory.resolve(data.id() + ".nbt"));
        metadata.put(data.id(), data.metadata());
    }
    public StructureData importFile(MinecraftServer server, String filename, String id, String category) throws IOException {
        Geometry.validId(id); Geometry.validId(category);
        if (!filename.matches("[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}\\.nbt")) throw new IllegalArgumentException("Use a plain .nbt filename in dejvax-structures/imports.");
        Path imports = directory.resolve("imports").toRealPath();
        Path file = imports.resolve(filename).toRealPath();
        if (!file.getParent().equals(imports)) throw new IllegalArgumentException("Import must stay inside the imports directory.");
        CompoundTag tag = read(file);
        tag = DataFixTypes.STRUCTURE.updateToCurrentVersion(server.getFixerUpper(), tag, NbtUtils.getDataVersion(tag, 500));
        StructureData data = StructureData.fromNbt(id, category, tag);
        save(data); return data;
    }
    public static CompoundTag read(Path path) throws IOException {
        if (Files.size(path) > 16 * 1024 * 1024) throw new IOException("NBT file exceeds 16 MiB.");
        return NbtIo.readCompressed(path, NbtAccounter.create(32L * 1024 * 1024));
    }
    public static void atomicWrite(CompoundTag tag, Path destination) throws IOException {
        if (tag.sizeInBytes() > 24L * 1024 * 1024) throw new IOException("Structure/journal exceeds the 24 MiB safety limit.");
        Files.createDirectories(destination.getParent());
        Path temp = Files.createTempFile(destination.getParent(), ".dsb-", ".tmp");
        try {
            NbtIo.writeCompressed(tag, temp);
            try { Files.move(temp, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
