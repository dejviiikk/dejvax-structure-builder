package cz.dejvax.structurebuilder.placement;

import cz.dejvax.structurebuilder.core.Geometry;
import cz.dejvax.structurebuilder.data.*;
import cz.dejvax.structurebuilder.generator.*;
import cz.dejvax.structurebuilder.net.ViewPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class BuilderService {
    public static final int BATCH_SIZE = 256;
    public static final int PREVIEW_TTL = 1200;
    private final MinecraftServer server;
    public final StructureCatalog catalog;
    public final Protections protections;
    private final Path journalDirectory;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final LinkedHashMap<UUID, History> histories = new LinkedHashMap<>();
    private Job job;

    public record Selection(String dimension, BlockPos first, BlockPos second) {
        public BlockPos min() { return new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()), Math.min(first.getZ(), second.getZ())); }
        public BlockPos max() { return new BlockPos(Math.max(first.getX(), second.getX()), Math.max(first.getY(), second.getY()), Math.max(first.getZ(), second.getZ())); }
        public Geometry.Size size() { return new Geometry.Size(max().getX() - min().getX() + 1, max().getY() - min().getY() + 1, max().getZ() - min().getZ() + 1); }
        public boolean contains(BlockPos pos) { return pos.getX() >= min().getX() && pos.getX() <= max().getX() && pos.getY() >= min().getY() && pos.getY() <= max().getY() && pos.getZ() >= min().getZ() && pos.getZ() <= max().getZ(); }
    }
    public static final class Session {
        public BlockPos first, second;
        public String selectionDimension;
        public Selection limit;
        public StructureData structure;
        public BlockPos origin;
        public String dimension;
        public int turns;
        public String mode = "safe";
        public Plan plan;
        public BuildingSettings generatorSettings = BuildingSettings.defaults();
        public List<BuildingGenerator.Building> variants = List.of();
        public int selectedVariant;
        private int lastGeneration = -100;
        public String pickMode="";
        private int requestTick=-1, requestCount;
        private boolean editorDriven;
        private int lastPreview = -100;
    }
    public record Plan(String dimension, List<Change> changes, List<Change> clearance, int blockers, String token, int expires) {}
    private record Edit(String dimension, List<Change> changes) {}
    private static final class History { final Deque<Edit> undo = new ArrayDeque<>(), redo = new ArrayDeque<>(); }
    private static final class Job {
        final UUID owner; final ServerLevel level; final List<Change> changes; final String kind; final Edit edit;
        List<Change> clearance = List.of(); int clearanceCursor, finalClearanceCursor;
        final List<Change> applied = new ArrayList<>(); int cursor;
        Job(UUID owner, ServerLevel level, List<Change> changes, String kind, Edit edit) {
            this.owner = owner; this.level = level; this.changes = changes; this.kind = kind; this.edit = edit;
        }
    }

    public BuilderService(MinecraftServer server) throws IOException {
        this.server = server;
        catalog = new StructureCatalog(server);
        Path root = server.getWorldPath(LevelResource.ROOT).resolve("dejvax-structures");
        protections = new Protections(root.resolve("protections.dat"));
        journalDirectory = root.resolve("recovery"); Files.createDirectories(journalDirectory);
    }
    public static String dimension(ServerLevel level) { return level.dimension().identifier().toString(); }
    public Session session(ServerPlayer player) { return sessions.computeIfAbsent(player.getUUID(), id -> new Session()); }
    public boolean picking(ServerPlayer player) { return !session(player).pickMode.isEmpty(); }
    public void editorAction(ServerPlayer player,String action,String arguments) throws Exception {
        Session s=session(player);
        if(s.requestTick!=server.getTickCount()){s.requestTick=server.getTickCount();s.requestCount=0;}
        if(++s.requestCount>8)throw new IllegalArgumentException("Too many editor requests. Please wait.");
        String[] parts=arguments.isBlank()?new String[0]:arguments.trim().split("\\s+");
        s.editorDriven=true;
        try {switch(action) {
            case "home" -> open(player);
            case "unarm" -> s.pickMode="";
            case "catalog" -> catalog(player,arguments,"");
            case "generator" -> generatorMenu(player);
            case "generate" -> {if(arguments.isBlank())generate(player);else generate(player,arguments);}
            case "preview" -> {require(parts,1);preview(player,parts[0]);}
            case "materials" -> {require(parts,1);materials(player,parts[0]);}
            case "variant" -> {require(parts,1);chooseVariant(player,Integer.parseInt(parts[0]));}
            case "keep" -> {require(parts,2);keepGenerated(player,parts[0],parts[1]);open(player);}
            case "save" -> {require(parts,2);capture(player,parts[0],parts[1]);open(player);}
            case "import" -> {require(parts,3);idle();catalog.importFile(server,parts[0],parts[1],parts[2]);catalog(player,"","");}
            case "rotate" -> rotate(player);
            case "move" -> {require(parts,3);int x=Integer.parseInt(parts[0]),y=Integer.parseInt(parts[1]),z=Integer.parseInt(parts[2]);if(Math.abs((long)x)>128||Math.abs((long)y)>128||Math.abs((long)z)>128)throw new IllegalArgumentException("Move limit: 128 blocks per axis.");move(player,x,y,z);}
            case "position" -> {require(parts,3);position(player,new BlockPos(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2])));}
            case "height" -> {require(parts,1);move(player,0,Integer.parseInt(parts[0]),0);}
            case "mode" -> mode(player,arguments);
            case "refresh" -> refresh(player);
            case "controls" -> controls(player);
            case "confirm" -> {require(parts,1);confirm(player,parts[0]);}
            case "cancel" -> {cancel(player);s.pickMode="";open(player);}
            case "undo" -> {undo(player,false);historyMenu(player);}
            case "redo" -> {undo(player,true);historyMenu(player);}
            case "recover" -> {recover(player);historyMenu(player);}
            case "history" -> historyMenu(player);
            case "limit" -> {if(!Set.of("selection","clear").contains(arguments))throw new IllegalArgumentException("Invalid area mode.");setLimit(player,arguments.equals("selection"));open(player);}
            case "arm" -> {
                idle();if(!Set.of("position","pos1","pos2").contains(arguments))throw new IllegalArgumentException("Invalid selection mode.");
                if(arguments.equals("position"))previewSession(player);
                s.pickMode=arguments;var tag=message("picking");tag.putString("mode",arguments);send(player,tag);
            }
            case "pick" -> {
                require(parts,4);
                if(s.pickMode.isEmpty() || !player.getMainHandItem().is(cz.dejvax.structurebuilder.BuilderItems.TOOL) && !player.getOffhandItem().is(cz.dejvax.structurebuilder.BuilderItems.TOOL))throw new IllegalArgumentException("Select with Structure Builder Tool.");
                BlockPos hit=new BlockPos(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
                if(hit.distToCenterSqr(player.getEyePosition())>64)throw new IllegalArgumentException("Selected block is out of reach.");
                var ray=player.pick(8,0,false);
                if(!(ray instanceof net.minecraft.world.phys.BlockHitResult actual)||!actual.getBlockPos().equals(hit)||!actual.getDirection().getName().equals(parts[3]))throw new IllegalArgumentException("Select a visible block.");
                String mode=s.pickMode;
                if(mode.equals("position")){position(player,hit.relative(actual.getDirection()));s.pickMode="";controls(player);}
                else {
                    String dim=dimension(player.level());if(!dim.equals(s.selectionDimension)){s.first=null;s.second=null;}
                    s.selectionDimension=dim;
                    if(mode.equals("pos1"))s.first=hit.immutable();else s.second=hit.immutable();
                    s.pickMode="";open(player);
                }
            }
            default -> throw new IllegalArgumentException("Unknown editor operation.");
        }}finally{s.editorDriven=false;}
    }
    private static void require(String[] args,int count){if(args.length!=count)throw new IllegalArgumentException("Invalid editor parameters.");}
    public void open(ServerPlayer player) {
        Session s=session(player);var tag=message("home");tag.putBoolean("preview",s.structure!=null&&dimension(player.level()).equals(s.dimension));
        tag.putInt("variants",s.variants.size());tag.putString("pos1",s.first==null?"—":s.first.toShortString());tag.putString("pos2",s.second==null?"—":s.second.toShortString());
        tag.putBoolean("limited",s.limit!=null);tag.putString("picking",s.pickMode);send(player,tag);
    }
    public void position(ServerPlayer player,BlockPos origin) {
        idle();Session s=previewSession(player);checkPreviewRate(s);
        if(Math.abs((long)origin.getX())>29_999_000||Math.abs((long)origin.getZ())>29_999_000||!player.level().isInsideBuildHeight(origin))throw new IllegalArgumentException("Position outside world bounds.");
        s.origin=origin.immutable();refresh(player);
    }
    public void historyMenu(ServerPlayer player) {
        var h=history(player.getUUID());var tag=message("history");var undo=new ListTag();var redo=new ListTag();
        for(Edit edit:h.undo){var entry=new CompoundTag();entry.putString("dimension",edit.dimension);entry.putInt("blocks",edit.changes.size());undo.add(entry);}
        for(Edit edit:h.redo){var entry=new CompoundTag();entry.putString("dimension",edit.dimension);entry.putInt("blocks",edit.changes.size());redo.add(entry);}
        tag.put("undo",undo);tag.put("redo",redo);tag.putBoolean("busy",job!=null);
        tag.putBoolean("recovery",Files.exists(journal(player.getUUID()))||Files.exists(lastJournal(player.getUUID())));send(player,tag);
    }
    public void forget(ServerPlayer player) {
        sessions.remove(player.getUUID());
        // A running batch stops on the next tick and retains a recovery journal.
    }
    private History history(UUID id) {
        History result = histories.computeIfAbsent(id, key -> new History());
        while (histories.size() > 16) histories.remove(histories.keySet().iterator().next());
        return result;
    }
    public void select(ServerPlayer player, boolean first) {
        Session session = session(player); String dim = dimension(player.level());
        if (!dim.equals(session.selectionDimension)) { session.first = null; session.second = null; }
        session.selectionDimension = dim;
        if (first) session.first = player.blockPosition().immutable(); else session.second = player.blockPosition().immutable();
        tell(player, (first ? "Position 1: " : "Position 2: ") + player.blockPosition().toShortString());
    }
    public Selection selection(ServerPlayer player) {
        Session session = session(player);
        if (session.first == null || session.second == null || !dimension(player.level()).equals(session.selectionDimension)) {
            throw new IllegalArgumentException("Select both corners in this dimension with /dsb pos1 and /dsb pos2.");
        }
        return new Selection(session.selectionDimension, session.first, session.second);
    }
    public void capture(ServerPlayer player, String id, String category) throws IOException {
        idle(); Selection selection = selection(player); Geometry.Size size = selection.size();
        ServerLevel level = player.level(); List<StructureData.Entry> entries = new ArrayList<>();
        for (BlockPos mutable : BlockPos.betweenClosed(selection.min(), selection.max())) {
            BlockPos pos = mutable.immutable(); ensureLoaded(level, pos);
            Snapshot snapshot = Snapshot.capture(level, pos);
            BlockPos relative = pos.subtract(selection.min());
            entries.add(new StructureData.Entry(new Geometry.Point(relative.getX(), relative.getY(), relative.getZ()), snapshot.state(), snapshot.nbt()));
        }
        StructureData data = new StructureData(id, category, size, entries); catalog.save(data);
        tell(player, "Saved " + id + " (" + size.x() + " x " + size.y() + " x " + size.z() + ").");
    }
    public void catalog(ServerPlayer player, String query, String category) {
        ListTag entries = new ListTag(); catalog.search(query, category).forEach(entry -> { entry.remove("materials"); entries.add(entry); });
        CompoundTag tag = message("catalog"); tag.put("entries", entries); send(player, tag);
        hint(player, "Catalog: " + entries.size() + " structures. /dsb preview <id> or use the catalog window.");
    }
    public void materials(ServerPlayer player, String id) throws IOException {
        StructureData data = catalog.load(id);
        CompoundTag tag = message("materials"); tag.put("entry", data.metadata()); send(player, tag);
        tell(player, data.id() + ": " + data.materials().size() + " block types, " + data.materials().values().stream().mapToInt(Integer::intValue).sum() + " non-air blocks.");
        tell(player, "Counts describe block states, not crafting ingredients (doors, slabs and fluids may differ).");
    }
    public void preview(ServerPlayer player, String id) throws IOException {
        idle(); Session s = session(player);
        checkPreviewRate(s);
        s.structure = catalog.load(id); s.origin = player.blockPosition().immutable();
        s.selectedVariant=0;
        s.dimension = dimension(player.level()); s.turns = 0; s.mode = "safe";
        refresh(player);
    }
    public void generatorMenu(ServerPlayer player) {
        Session s=session(player); CompoundTag tag=message("generator");
        for(String key:BuildingSettings.KEYS) tag.putString(key.equals("type")?"buildingType":key,s.generatorSettings.value(key));
        tag.putInt("variants",s.variants.size()); tag.putInt("selected",s.selectedVariant); send(player,tag);
    }
    public void configureGenerator(ServerPlayer player,String key,String value) {
        idle(); Session s=session(player);
        if(!BuildingSettings.KEYS.contains(key)) throw new IllegalArgumentException("Settings: "+BuildingSettings.KEYS);
        s.generatorSettings=s.generatorSettings.with(key,value); s.variants=List.of();s.selectedVariant=0;
        tell(player,"Generator "+key+" = "+s.generatorSettings.value(key)); generatorMenu(player);
    }
    public void generate(ServerPlayer player) {
        idle(); Session s=session(player); checkPreviewRate(s);
        if(server.getTickCount()-s.lastGeneration<20) throw new IllegalArgumentException("Wait one second before generating new variants.");
        s.lastGeneration=server.getTickCount();
        List<BuildingGenerator.Building> generated=new ArrayList<>(3);
        for(int variant=1;variant<=3;variant++) generated.add(BuildingGenerator.generate(s.generatorSettings,variant));
        s.variants=List.copyOf(generated); s.selectedVariant=0;
        chooseVariant(player,1);
        hint(player,"Generated 3 validated variants. /dsb variant 1|2|3 to compare, /dsb keep <id> <category> to save.");
    }
    public void generate(ServerPlayer player,String arguments) {
        idle(); BuildingSettings settings=BuildingSettings.parse(arguments);
        checkPreviewRate(session(player)); session(player).generatorSettings=settings; generate(player);
    }
    public void chooseVariant(ServerPlayer player,int variant) {
        idle(); Session s=session(player); checkPreviewRate(s);
        if(variant<1||variant>s.variants.size()) throw new IllegalArgumentException("Generate variants first with /dsb generate.");
        boolean keepPosition=s.selectedVariant>0 && dimension(player.level()).equals(s.dimension);
        s.structure=s.variants.get(variant-1).structure();s.selectedVariant=variant;
        if(!keepPosition) {s.origin=s.limit!=null&&s.limit.dimension.equals(dimension(player.level()))?s.limit.min():player.blockPosition().immutable();s.turns=0;s.mode="safe";}
        s.dimension=dimension(player.level()); refresh(player);
    }
    public void keepGenerated(ServerPlayer player,String id,String category) throws IOException {
        idle(); Session s=previewSession(player);
        if(!s.structure.properties().contains("generator")) throw new IllegalArgumentException("The active preview is not a generated building.");
        catalog.save(new StructureData(id,category,s.structure.size(),s.structure.blocks(),s.structure.properties()));
        tell(player,"Saved generated variant as "+id+"; its parameters and seed are included in NBT.");
    }
    private Session previewSession(ServerPlayer player) {
        Session s = session(player);
        if (s.structure == null || !dimension(player.level()).equals(s.dimension)) throw new IllegalArgumentException("Start a preview in this dimension with /dsb preview <id>.");
        return s;
    }
    public void move(ServerPlayer player, int x, int y, int z) {
        idle(); Session s = previewSession(player); checkPreviewRate(s);
        Geometry.Point next = new Geometry.Point(s.origin.getX(), s.origin.getY(), s.origin.getZ()).add(new Geometry.Point(x, y, z));
        if (Math.abs((long) next.x()) > 29_999_000 || Math.abs((long) next.z()) > 29_999_000 || Math.abs((long) next.y()) > 30_000_000) throw new IllegalArgumentException("Coordinates outside supported bounds.");
        s.origin = StructureData.pos(next); refresh(player);
    }
    public void rotate(ServerPlayer player) { idle(); Session s = previewSession(player); checkPreviewRate(s); s.turns = (s.turns + 1) % 4; refresh(player); }
    public void mode(ServerPlayer player, String mode) {
        idle(); if (!Set.of("safe", "replace", "carve").contains(mode)) throw new IllegalArgumentException("Modes: safe, replace, carve.");
        Session s = previewSession(player); checkPreviewRate(s); s.mode = mode; refresh(player);
    }
    public void setLimit(ServerPlayer player, boolean enabled) {
        idle(); Session s = session(player); checkPreviewRate(s); s.limit = enabled ? selection(player) : null;
        s.plan = null; if (s.structure != null && dimension(player.level()).equals(s.dimension)) refresh(player);
        tell(player, enabled ? "Build area limited to the selection." : "Build area limit cleared.");
    }
    public void refresh(ServerPlayer player) {
        idle(); Session s = previewSession(player); checkPreviewRate(s); s.plan = null;
        send(player, message("clear"));
        s.lastPreview = server.getTickCount();
        ServerLevel level = player.level(); List<Change> changes = new ArrayList<>(), clearance = new ArrayList<>();
        boolean generated=s.structure.properties().contains("generator");
        List<int[]> markers = new ArrayList<>(); int blockers = 0;
        Rotation rotation = Rotation.values()[s.turns];
        Geometry.Size rotated = s.structure.size().rotated(s.turns);
        BlockPos max = s.origin.offset(rotated.x() - 1, rotated.y() - 1, rotated.z() - 1);
        boolean fits = level.isInsideBuildHeight(s.origin) && level.isInsideBuildHeight(max)
                && level.getWorldBorder().isWithinBounds(s.origin) && level.getWorldBorder().isWithinBounds(max)
                && (s.limit == null || s.limit.dimension.equals(s.dimension) && s.limit.contains(s.origin) && s.limit.contains(max));
        if (!fits) blockers++;
        for (StructureData.Entry entry : s.structure.blocks()) {
            if (entry.state().is(Blocks.STRUCTURE_VOID) || entry.state().isAir() && !s.mode.equals("carve") && !generated) continue;
            BlockPos pos = s.origin.offset(StructureData.pos(Geometry.rotate(entry.pos(), s.structure.size(), s.turns)));
            if (!level.isInsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)) {
                blockers++; markers.add(new int[]{pos.getX(), pos.getY(), pos.getZ(), 2, Block.getId(entry.state().rotate(rotation))}); continue;
            }
            Snapshot before = Snapshot.capture(level, pos);
            if(generated && entry.state().isAir() && !s.mode.equals("carve")) {
                // Generated empty space is a requirement, not permission to silently carve the world.
                clearance.add(new Change(pos,before,before));
                if(!before.state().isAir() || protections.contains(s.dimension,pos)) {blockers++;markers.add(new int[]{pos.getX(),pos.getY(),pos.getZ(),2,0});}
                continue;
            }
            Snapshot after = new Snapshot(entry.state().rotate(rotation), entry.nbt()).at(pos);
            if (before.equals(after)) { if(!after.state().isAir())markers.add(new int[]{pos.getX(),pos.getY(),pos.getZ(),4,Block.getId(after.state())}); continue; }
            boolean invalidEntity = false;
            if (after.nbt() != null) {
                BlockEntity entity = BlockEntity.loadStatic(pos, after.state(), after.nbt(), level.registryAccess());
                invalidEntity = entity == null || !entity.isValidBlockState(after.state());
            }
            boolean collision = !before.state().isAir() && !before.state().canBeReplaced();
            boolean protectedBlock = protections.contains(s.dimension, pos) || valuable(level, pos, before);
            boolean blocked = !fits || invalidEntity || protectedBlock || collision && s.mode.equals("safe");
            if (blocked) blockers++;
            changes.add(new Change(pos, before, after));
            markers.add(new int[]{pos.getX(), pos.getY(), pos.getZ(), blocked ? 2 : collision ? 1 : after.state().isAir() ? 3 : 0, Block.getId(after.state())});
        }
        String token = UUID.randomUUID().toString().substring(0, 8);
        s.plan = new Plan(s.dimension, List.copyOf(changes), List.copyOf(clearance), blockers, token, server.getTickCount() + PREVIEW_TTL);
        CompoundTag start = message("preview"); start.putString("id", s.structure.id()); start.putString("dimension", s.dimension);
        start.putString("token", token); start.putInt("changes", changes.size()); start.putInt("blockers", blockers);
        start.putString("mode", s.mode); start.putInt("rotation", s.turns * 90);
        start.putBoolean("generated",generated); start.putInt("variant",generated?s.selectedVariant:0);
        Protections.putPos(start, "min", s.origin); Protections.putPos(start, "max", max); send(player, start);
        for (int offset = 0; offset < markers.size(); offset += 1024) {
            CompoundTag chunk = message("voxels"); chunk.putString("token", token);
            int count = Math.min(1024, markers.size() - offset); int[] values = new int[count * 5];
            for (int i = 0; i < count; i++) System.arraycopy(markers.get(offset + i), 0, values, i * 5, 5);
            chunk.putIntArray("values", values); send(player, chunk);
        }
        CompoundTag ready = message("ready"); ready.putString("token", token); send(player, ready);
        hint(player, s.structure.id() + ": " + changes.size() + " changes, " + blockers + " blockers. Rotation " + s.turns * 90 + "°, mode " + s.mode + ".");
        hint(player, "Confirm within 60 seconds: /dsb confirm " + token + " | /dsb controls | /dsb cancel");
    }
    private void checkPreviewRate(Session s) {
        if (server.getTickCount() - s.lastPreview < 2) throw new IllegalArgumentException("Wait a moment before updating the preview.");
    }
    private static boolean valuable(ServerLevel level, BlockPos pos, Snapshot before) {
        String id = BuiltInRegistries.BLOCK.getKey(before.state().getBlock()).toString();
        return before.nbt() != null || before.state().getDestroySpeed(level, pos) < 0
                || Set.of("minecraft:diamond_block", "minecraft:emerald_block", "minecraft:netherite_block", "minecraft:gold_block", "minecraft:ancient_debris", "minecraft:beacon").contains(id);
    }
    public void confirm(ServerPlayer player, String token) throws IOException {
        idle(); Session s = previewSession(player); Plan plan = s.plan;
        if (plan == null || !plan.token.equals(token) || server.getTickCount() > plan.expires) throw new IllegalArgumentException("Preview changed or expired. Use /dsb refresh and confirm the new token.");
        if (plan.blockers > 0) throw new IllegalArgumentException("Placement blocked. Resolve collisions/protections or move the preview.");
        if (plan.changes.isEmpty()) throw new IllegalArgumentException("No blocks would change.");
        validate(player.level(), plan.changes);
        validate(player.level(), plan.clearance);
        start(player, player.level(), plan.changes, "place", new Edit(plan.dimension, plan.changes));
        job.clearance=plan.clearance;
        s.plan = null; clearPreview(player);
    }
    private void idle() { if (job != null) throw new IllegalArgumentException("Another batch is running. Wait for it to finish or /dsb cancel."); }
    public void controls(ServerPlayer player) { previewSession(player); send(player, message("controls")); }
    public void undo(ServerPlayer player, boolean redo) throws IOException {
        idle(); History history = history(player.getUUID()); Deque<Edit> stack = redo ? history.redo : history.undo;
        if (stack.isEmpty()) throw new IllegalArgumentException(redo ? "Nothing to redo." : "Nothing to undo.");
        Edit edit = stack.peek();
        if (!edit.dimension.equals(dimension(player.level()))) throw new IllegalArgumentException("Return to the dimension where this edit was made.");
        List<Change> changes = redo ? edit.changes : reverse(edit.changes);
        validate(player.level(), changes); start(player, player.level(), changes, redo ? "redo" : "undo", edit);
    }
    private static List<Change> reverse(List<Change> changes) {
        List<Change> result = new ArrayList<>(changes.size());
        for (int i = changes.size() - 1; i >= 0; i--) result.add(changes.get(i).reversed()); return List.copyOf(result);
    }
    private void validate(ServerLevel level, List<Change> changes) {
        for (Change change : changes) {
            ensureLoaded(level, change.pos());
            if (!level.getWorldBorder().isWithinBounds(change.pos()) || protections.contains(dimension(level), change.pos())) throw new IllegalArgumentException("Protected area or world border changed. No blocks were changed.");
            if (!change.before().matches(level, change.pos())) throw new IllegalArgumentException("World changed at " + change.pos().toShortString() + ". Refresh the preview or resolve the history conflict.");
        }
    }
    private void start(ServerPlayer player, ServerLevel level, List<Change> changes, String kind, Edit edit) throws IOException {
        Path path = journal(player.getUUID());
        if (Files.exists(path)) throw new IllegalArgumentException("A recovery journal exists. Use /dsb recover first.");
        CompoundTag tag = new CompoundTag(); tag.putString("dimension", dimension(level)); ListTag list = new ListTag();
        changes.forEach(c -> list.add(c.toNbt())); tag.put("changes", list);
        StructureCatalog.atomicWrite(tag, path);
        job = new Job(player.getUUID(), level, changes, kind, edit);
        tell(player, "Started " + kind + ": up to 256 blocks/tick, 4 ms/tick budget. Recovery journal saved.");
    }
    public void tick() {
        if (job == null) return;
        Job current = job; ServerPlayer player = server.getPlayerList().getPlayer(current.owner);
        if (player == null || !dimension(player.level()).equals(dimension(current.level)) || !player.isCreative()
                || !player.createCommandSourceStack().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
            stop("Batch stopped because its owner disconnected, changed dimension or lost permission."); return;
        }
        long deadline = System.nanoTime() + 4_000_000; int count = 0;
        try {
            // Check empty-space requirements incrementally within the same tick budget.
            // A complete final pass is required before the edit is recorded as finished.
            int checked=0;
            boolean finalPass=current.cursor==current.changes.size();
            while(!current.clearance.isEmpty() && checked++<BATCH_SIZE && System.nanoTime()<deadline) {
                if(finalPass && current.finalClearanceCursor>=current.clearance.size()) break;
                int index=finalPass?current.finalClearanceCursor++:current.clearanceCursor++%current.clearance.size();
                Change guard=current.clearance.get(index);
                if(!current.level.hasChunkAt(guard.pos()) || !guard.before().matches(current.level,guard.pos()) || protections.contains(dimension(current.level),guard.pos())) {
                    stop("Generated building clearance changed at "+guard.pos().toShortString()+". Use /dsb recover."); return;
                }
            }
            while (current.cursor < current.changes.size() && count++ < BATCH_SIZE && System.nanoTime() < deadline) {
                Change change = current.changes.get(current.cursor);
                if (!current.level.hasChunkAt(change.pos()) || !current.level.getWorldBorder().isWithinBounds(change.pos())
                        || protections.contains(dimension(current.level), change.pos()) || !change.before().matches(current.level, change.pos())) {
                    stop("World changed during the batch at " + change.pos().toShortString() + ". Use /dsb recover to revert applied blocks."); return;
                }
                change.after().apply(current.level, change.pos());
                current.applied.add(change); current.cursor++;
            }
            player.sendSystemMessage(Component.literal("DSB " + current.kind + ": " + current.cursor + "/" + current.changes.size()), true);
            if (current.cursor == current.changes.size() && current.finalClearanceCursor>=current.clearance.size()) finish(player);
        } catch (Exception e) {
            LoggerFactory.getLogger("DejvaxStructureBuilder").error("Structure batch failed; journal retained", e);
            stop("Batch stopped: " + e.getMessage() + ". Use /dsb recover.");
        }
    }
    private void finish(ServerPlayer player) throws IOException {
        Job completed = job;
        // Retain the last completed journal too. Never force a world-wide synchronous
        // chunk save on the tick thread merely to remove the recovery record.
        if (completed.kind.equals("recover")) {
            Files.deleteIfExists(journal(completed.owner));
            Files.deleteIfExists(lastJournal(completed.owner));
        } else {
            Files.move(journal(completed.owner), lastJournal(completed.owner), StandardCopyOption.REPLACE_EXISTING);
        }
        History history = history(completed.owner);
        switch (completed.kind) {
            case "place" -> { history.undo.push(completed.edit); history.redo.clear(); }
            case "undo" -> { history.undo.pop(); history.redo.push(completed.edit); }
            case "redo" -> { history.redo.pop(); history.undo.push(completed.edit); }
            case "recover" -> { history.undo.clear(); history.redo.clear(); }
            default -> throw new IllegalStateException("Unknown edit kind.");
        }
        while (history.undo.size() > 4) history.undo.removeLast();
        job = null; tell(player, "Completed " + completed.kind + ": " + completed.changes.size() + " blocks.");
    }
    private void stop(String reason) {
        LoggerFactory.getLogger("DejvaxStructureBuilder").warn("{} Owner: {}. Recovery journal retained.", reason, job.owner);
        ServerPlayer owner = server.getPlayerList().getPlayer(job.owner);
        if (owner != null) tell(owner, reason + " Recovery journal retained.");
        job = null;
    }
    public void cancel(ServerPlayer player) {
        if (job != null) {
            if (!job.owner.equals(player.getUUID())) throw new IllegalArgumentException("Only the batch owner may cancel it.");
            stop("Batch cancelled. Use /dsb recover to revert applied blocks.");
        }
        Session s = session(player); s.structure = null; s.plan = null;s.pickMode=""; clearPreview(player); tell(player, "Preview cancelled.");
    }
    public void recover(ServerPlayer player) throws IOException {
        idle(); Path path = journal(player.getUUID());
        if (!Files.exists(path)) path = lastJournal(player.getUUID());
        if (!Files.exists(path)) throw new IllegalArgumentException("No recovery journal exists.");
        CompoundTag root = StructureCatalog.read(path);
        if (!root.getStringOr("dimension", "").equals(dimension(player.level()))) throw new IllegalArgumentException("Return to the journal's dimension: " + root.getStringOr("dimension", ""));
        ListTag list = root.getListOrEmpty("changes");
        if (list.size() > Geometry.MAX_VOLUME) throw new IllegalArgumentException("Oversized recovery journal.");
        List<Change> inverse = new ArrayList<>();
        for (int i = list.size() - 1; i >= 0; i--) {
            Change change = Change.fromNbt(list.getCompound(i).orElseThrow()); ensureLoaded(player.level(), change.pos());
            if (change.before().matches(player.level(), change.pos())) continue;
            if (!change.after().matches(player.level(), change.pos())) throw new IllegalArgumentException("Recovery conflict at " + change.pos().toShortString() + ". Journal kept; restore this block to its expected state first.");
            inverse.add(change.reversed());
        }
        validate(player.level(), inverse);
        if (inverse.isEmpty()) { Files.delete(path); tell(player, "Recovery checked: all original blocks are present."); return; }
        // Keep the original journal throughout recovery so interrupted recovery is repeatable.
        job = new Job(player.getUUID(), player.level(), List.copyOf(inverse), "recover", null);
        tell(player, "Recovering " + inverse.size() + " blocks from the journal.");
    }
    public void shutdown() { if (job != null) stop("Server stopping; use /dsb recover after restart."); sessions.clear(); }
    private Path journal(UUID owner) { return journalDirectory.resolve(owner + ".nbt"); }
    private Path lastJournal(UUID owner) { return journalDirectory.resolve(owner + ".last.nbt"); }
    public static void ensureLoaded(ServerLevel level, BlockPos pos) {
        if (!level.isInsideBuildHeight(pos) || !level.hasChunkAt(pos)) throw new IllegalArgumentException("Outside build height or chunk not loaded at " + pos.toShortString());
    }
    private void clearPreview(ServerPlayer player) { send(player, message("clear")); }
    public static CompoundTag message(String type) { CompoundTag tag = new CompoundTag(); tag.putString("type", type); return tag; }
    public static void send(ServerPlayer player, CompoundTag tag) { if (ServerPlayNetworking.canSend(player, ViewPayload.TYPE)) ServerPlayNetworking.send(player, new ViewPayload(tag)); }
    public static void tell(ServerPlayer player, String text) { player.sendSystemMessage(Component.literal("[Dejvax] " + text)); }
    private void hint(ServerPlayer player,String text){if(!session(player).editorDriven)tell(player,text);}
}
