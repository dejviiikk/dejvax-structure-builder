package cz.dejvax.structurebuilder.client;

import com.mojang.blaze3d.platform.InputConstants;
import cz.dejvax.structurebuilder.data.Protections;
import cz.dejvax.structurebuilder.net.ViewPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;


import java.util.*;

public final class StructureBuilderClient implements ClientModInitializer {
    public record Voxel(BlockPos pos, int status, net.minecraft.world.level.block.state.BlockState state) {}
    public record Preview(String id, String token, String dimension, BlockPos min, BlockPos max,
                          String mode, int rotation, int changes, int blockers, long expires, List<Voxel> voxels, boolean ready) {
        public boolean valid() { return ready && changes > 0 && blockers == 0 && System.currentTimeMillis() <= expires; }
    }
    public static volatile Preview preview;
    public static boolean generatedPreview;
    public static int selectedVariant;
    public static String editorError="",pickMode="";
    private static List<CompoundTag> entries = List.of();
    private KeyMapping open;
    public static KeyMapping rotateKey,leftKey,rightKey,forwardKey,backKey,upKey,downKey,confirmKey,cancelKey;

    @Override public void onInitializeClient() {
        ClientUpdateChecker.initialize();
        TexturedPreview.initialize();
        open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.dejvax_structure_builder.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_B,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("dejvax_structure_builder", "builder"))));
        var category=open.getCategory();
        rotateKey=key("rotate",InputConstants.KEY_R,category);leftKey=key("left",InputConstants.KEY_LEFT,category);rightKey=key("right",InputConstants.KEY_RIGHT,category);
        forwardKey=key("forward",InputConstants.KEY_UP,category);backKey=key("back",InputConstants.KEY_DOWN,category);upKey=key("up",InputConstants.KEY_PAGEUP,category);downKey=key("down",InputConstants.KEY_PAGEDOWN,category);
        confirmKey=key("confirm",InputConstants.KEY_RETURN,category);cancelKey=key("cancel",InputConstants.KEY_BACKSPACE,category);
        ClientPlayNetworking.registerGlobalReceiver(ViewPayload.TYPE, (payload, context) -> context.client().execute(() -> receive(payload.data())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { preview = null; generatedPreview=false; selectedVariant=0; entries = List.of();pickMode="";EasyBuildScreen.reset();EditorNavigation.reset(); });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) if (client.player != null && client.gui.screen() == null) {
                if(EasyBuildScreen.active){if(!pickMode.isEmpty())EasyBuildScreen.returnToDraft();else EasyBuildScreen.controls();}else request("home");
            }
            boolean world=client.player!=null&&client.gui.screen()==null&&preview!=null&&pickMode.isEmpty();
            consume(rotateKey,world,"rotate");consume(leftKey,world,"move -1 0 0");consume(rightKey,world,"move 1 0 0");consume(forwardKey,world,"move 0 0 -1");consume(backKey,world,"move 0 0 1");consume(upKey,world,"move 0 1 0");consume(downKey,world,"move 0 -1 0");
            while(confirmKey.consumeClick())if(world)EasyBuildScreen.confirm();
            while(cancelKey.consumeClick())if(client.gui.screen()==null&&(preview!=null||!pickMode.isEmpty())){EasyBuildScreen.active=false;EasyBuildScreen.awaitingPreview=false;request("cancel");}
        });
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Preview snapshot = preview;
            if (snapshot == null || System.currentTimeMillis() > snapshot.expires) return;
            // Only immutable packet data crosses into the render phase.
            try (var ignored = context.levelRenderer().collectPerFrameRenderThreadGizmos()) {
                for (Voxel voxel : snapshot.voxels) {
                    if(voxel.status==0||voxel.status==4)continue;
                    int color = switch (voxel.status) { case 1 -> 0xffffb347; case 2 -> 0xffff5d73; case 3 -> 0xff65c9ff; default -> 0xff58e4b7; };
                    Gizmos.cuboid(new AABB(voxel.pos).deflate(0.012), GizmoStyle.strokeAndFill(color, 1.5f, (color & 0x00ffffff) | 0x20000000));
                }
                Gizmos.cuboid(new AABB(snapshot.min.getX(), snapshot.min.getY(), snapshot.min.getZ(), snapshot.max.getX() + 1, snapshot.max.getY() + 1, snapshot.max.getZ() + 1), GizmoStyle.stroke(snapshot.blockers == 0 ? 0xff58e4b7 : 0xffff5d73, 2.5f));
            }
        });
        // Clear dimension-specific data on the main client thread before drawing the next frame.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            Preview snapshot = preview;
            if (snapshot != null && (client.level == null || !client.level.dimension().identifier().toString().equals(snapshot.dimension))) preview = null;
        });
    }
    private static void receive(CompoundTag tag) {
        Minecraft client = Minecraft.getInstance();
        switch (tag.getStringOr("type", "")) {
            case "home" -> {pickMode=tag.getStringOr("picking","");EditorNavigation.reset();client.gui.setScreen(new EditorScreens.Home(tag));}
            case "history" -> client.gui.setScreen(new EditorScreens.History(tag));
            case "error" -> {editorError=tag.getStringOr("text","");EasyBuildScreen.afterError();}
            case "picking" -> {pickMode=tag.getStringOr("mode","");client.gui.setScreen(null);}
            case "generator" -> client.gui.setScreen(new GeneratorScreen(tag));
            case "catalog" -> {
                ListTag list = tag.getListOrEmpty("entries"); List<CompoundTag> result = new ArrayList<>();
                for (int i = 0; i < Math.min(256, list.size()); i++) result.add(list.getCompoundOrEmpty(i));
                entries = List.copyOf(result); client.gui.setScreen(new BuilderScreens.Catalog(entries));
            }
            case "materials" -> client.gui.setScreen(new BuilderScreens.Materials(tag.getCompoundOrEmpty("entry"), client.gui.screen()));
            case "preview" -> {
                generatedPreview=tag.getBooleanOr("generated",false);selectedVariant=tag.getIntOr("variant",0);
                preview = new Preview(tag.getStringOr("id", ""), tag.getStringOr("token", ""), tag.getStringOr("dimension", ""),
                        Protections.readPos(tag, "min"), Protections.readPos(tag, "max"), tag.getStringOr("mode", "safe"),
                        tag.getIntOr("rotation", 0), tag.getIntOr("changes", 0), tag.getIntOr("blockers", 0),
                        System.currentTimeMillis() + 60_000, List.of(), false);
            }
            case "voxels" -> {
                Preview old = preview;
                if (old == null || !old.token.equals(tag.getStringOr("token", ""))) return;
                int[] values = tag.getIntArray("values").orElse(new int[0]);
                if (values.length % 5 != 0 || values.length > 5120 || old.voxels.size() + values.length / 5 > 32_768) return;
                List<Voxel> voxels = new ArrayList<>(old.voxels);
                for (int i = 0; i < values.length; i += 5) voxels.add(new Voxel(new BlockPos(values[i], values[i + 1], values[i + 2]), values[i + 3], net.minecraft.world.level.block.Block.stateById(values[i+4])));
                preview = new Preview(old.id, old.token, old.dimension, old.min, old.max, old.mode, old.rotation, old.changes, old.blockers, old.expires, List.copyOf(voxels), false);
            }
            case "ready" -> {
                Preview old = preview;
                if (old != null && old.token.equals(tag.getStringOr("token", ""))) preview = new Preview(old.id, old.token, old.dimension, old.min, old.max, old.mode, old.rotation, old.changes, old.blockers, old.expires, old.voxels, true);
                if(preview!=null&&preview.ready())EasyBuildScreen.afterReady();
            }
            case "controls" -> {pickMode=""; if (preview != null){if(EasyBuildScreen.active)EasyBuildScreen.controls();else client.gui.setScreen(new BuilderScreens.Controls());} }
            case "clear" -> preview = null;
            default -> { }
        }
    }
    public static void request(String operation) {
        editorError="";
        if(!ClientPlayNetworking.canSend(cz.dejvax.structurebuilder.net.EditorAction.TYPE)){editorError="Structure Builder is not available on this server.";return;}
        int split=operation.indexOf(' ');
        ClientPlayNetworking.send(new cz.dejvax.structurebuilder.net.EditorAction(split<0?operation:operation.substring(0,split),split<0?"":operation.substring(split+1)));
    }
    public static Component tr(String key, Object... args) { return Component.translatable("ui.dejvax_structure_builder." + key, args); }
    private static KeyMapping key(String name,int code,KeyMapping.Category category){return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.dejvax_structure_builder."+name,InputConstants.Type.KEYBOARD,code,category));}
    private static void consume(KeyMapping key,boolean active,String action){while(key.consumeClick())if(active)request(action);}
}
