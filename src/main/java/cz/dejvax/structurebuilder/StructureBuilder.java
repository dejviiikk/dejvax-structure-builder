package cz.dejvax.structurebuilder;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import cz.dejvax.structurebuilder.data.Protections;
import cz.dejvax.structurebuilder.net.ViewPayload;
import cz.dejvax.structurebuilder.net.EditorAction;
import cz.dejvax.structurebuilder.placement.BuilderService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.LoggerFactory;

import java.util.*;

import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;

public final class StructureBuilder implements ModInitializer {
    public static final String MOD_ID = "dejvax_structure_builder";
    private static final Map<MinecraftServer, BuilderService> services = new IdentityHashMap<>();
    public static BuilderService service(MinecraftServer server) { return services.get(server); }
    public static void editor(ServerPlayer player,String action,String arguments) {
        LoggerFactory.getLogger(MOD_ID).debug("Editor action: {}",action);
        try {
            if(!player.isCreative() || !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                throw new IllegalArgumentException("Creative mode and operator permission (level 2) are required.");
            BuilderService service=services.get(player.level().getServer());
            if(service==null) throw new IllegalStateException("Structure data unavailable; check the server log.");
            service.editorAction(player,action,arguments);
        } catch(Exception e) {
            var message=BuilderService.message("error");message.putString("text",Objects.toString(e.getMessage(),"Editor action failed."));BuilderService.send(player,message);
            BuilderService.tell(player,Objects.toString(e.getMessage(),"Editor action failed."));
            if(!(e instanceof IllegalArgumentException)) LoggerFactory.getLogger(MOD_ID).error("Editor action failed",e);
        }
    }
    @FunctionalInterface private interface Action { void run(BuilderService service, ServerPlayer player, CommandContext<CommandSourceStack> context) throws Exception; }

    @Override public void onInitialize() {
        BuilderItems.initialize();
        PayloadTypeRegistry.clientboundPlay().register(ViewPayload.TYPE, ViewPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EditorAction.TYPE,EditorAction.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(EditorAction.TYPE,(packet,context)->editor(context.player(),packet.action(),packet.arguments()));
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            if(!player.getItemInHand(hand).is(BuilderItems.TOOL))return net.minecraft.world.InteractionResult.PASS;
            if(player instanceof ServerPlayer p) {
                var service=services.get(p.level().getServer());
                if(service!=null && !p.isShiftKeyDown() && service.picking(p)) editor(p,"pick",hit.getBlockPos().getX()+" "+hit.getBlockPos().getY()+" "+hit.getBlockPos().getZ()+" "+hit.getDirection().getName());
                else editor(p,"home","");
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            try { services.put(server, new BuilderService(server)); }
            catch (Exception e) { LoggerFactory.getLogger(MOD_ID).error("Cannot initialize structure data. Builder commands disabled.", e); }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> { BuilderService service = services.get(server); if (service != null) service.tick(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { BuilderService service = services.remove(server); if (service != null) service.shutdown(); });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { BuilderService service = services.get(server); if (service != null) service.forget(handler.player); });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var root = literal("dsb").requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
            root.executes(c -> execute(c, (s, p, ctx) -> help(p)));
            root.then(literal("help").executes(c -> execute(c, (s, p, ctx) -> help(p))));
            root.then(literal("generator").executes(c -> execute(c,(s,p,ctx)->s.generatorMenu(p))));
            root.then(literal("generate").executes(c -> execute(c,(s,p,ctx)->s.generate(p)))
                    .then(argument("parameters",StringArgumentType.greedyString()).executes(c -> execute(c,(s,p,ctx)->s.generate(p,getString(ctx,"parameters"))))));
            root.then(literal("setting").then(argument("key",StringArgumentType.word())
                    .suggests((c,b)->SharedSuggestionProvider.suggest(cz.dejvax.structurebuilder.generator.BuildingSettings.KEYS,b))
                    .then(argument("value",StringArgumentType.word()).executes(c -> execute(c,(s,p,ctx)->s.configureGenerator(p,getString(ctx,"key"),getString(ctx,"value")))))));
            root.then(literal("variant").then(argument("number",IntegerArgumentType.integer(1,3)).executes(c -> execute(c,(s,p,ctx)->s.chooseVariant(p,getInteger(ctx,"number"))))));
            root.then(literal("keep").then(argument("id",StringArgumentType.word()).then(argument("category",StringArgumentType.word())
                    .executes(c -> execute(c,(s,p,ctx)->s.keepGenerated(p,getString(ctx,"id"),getString(ctx,"category")))))));
            root.then(literal("pos1").executes(c -> execute(c, (s, p, ctx) -> s.select(p, true))));
            root.then(literal("pos2").executes(c -> execute(c, (s, p, ctx) -> s.select(p, false))));
            root.then(literal("save").then(argument("id", StringArgumentType.word()).then(argument("category", StringArgumentType.word())
                    .executes(c -> execute(c, (s, p, ctx) -> s.capture(p, getString(ctx, "id"), getString(ctx, "category")))))));
            root.then(literal("import").then(argument("file", StringArgumentType.word()).then(argument("id", StringArgumentType.word()).then(argument("category", StringArgumentType.word())
                    .executes(c -> execute(c, (s, p, ctx) -> {
                        s.catalog.importFile(p.level().getServer(), getString(ctx, "file"), getString(ctx, "id"), getString(ctx, "category"));
                        BuilderService.tell(p, "Imported " + getString(ctx, "id") + ".");
                    }))))));
            root.then(literal("catalog").executes(c -> execute(c, (s, p, ctx) -> s.catalog(p, "", "")))
                    .then(argument("query", StringArgumentType.greedyString()).executes(c -> execute(c, (s, p, ctx) -> s.catalog(p, getString(ctx, "query"), "")))));
            root.then(literal("category").then(argument("category", StringArgumentType.word()).executes(c -> execute(c, (s, p, ctx) -> s.catalog(p, "", getString(ctx, "category"))))));
            root.then(literal("materials").then(structureId().executes(c -> execute(c, (s, p, ctx) -> s.materials(p, getString(ctx, "id"))))));
            root.then(literal("preview").then(structureId().executes(c -> execute(c, (s, p, ctx) -> s.preview(p, getString(ctx, "id"))))));
            root.then(literal("rotate").executes(c -> execute(c, (s, p, ctx) -> s.rotate(p))));
            root.then(literal("move").then(argument("x", IntegerArgumentType.integer(-128, 128)).then(argument("y", IntegerArgumentType.integer(-128, 128))
                    .then(argument("z", IntegerArgumentType.integer(-128, 128)).executes(c -> execute(c, (s, p, ctx) -> s.move(p, getInteger(ctx, "x"), getInteger(ctx, "y"), getInteger(ctx, "z"))))))));
            root.then(literal("height").then(argument("delta", IntegerArgumentType.integer(-128, 128)).executes(c -> execute(c, (s, p, ctx) -> s.move(p, 0, getInteger(ctx, "delta"), 0)))));
            root.then(literal("mode").then(argument("mode", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("safe", "replace", "carve"), b))
                    .executes(c -> execute(c, (s, p, ctx) -> s.mode(p, getString(ctx, "mode"))))));
            root.then(literal("limit").then(literal("selection").executes(c -> execute(c, (s, p, ctx) -> s.setLimit(p, true))))
                    .then(literal("clear").executes(c -> execute(c, (s, p, ctx) -> s.setLimit(p, false)))));
            root.then(literal("refresh").executes(c -> execute(c, (s, p, ctx) -> s.refresh(p))));
            root.then(literal("controls").executes(c -> execute(c, (s, p, ctx) -> s.controls(p))));
            root.then(literal("confirm").then(argument("token", StringArgumentType.word()).executes(c -> execute(c, (s, p, ctx) -> s.confirm(p, getString(ctx, "token"))))));
            root.then(literal("cancel").executes(c -> execute(c, (s, p, ctx) -> s.cancel(p))));
            root.then(literal("undo").executes(c -> execute(c, (s, p, ctx) -> s.undo(p, false))));
            root.then(literal("redo").executes(c -> execute(c, (s, p, ctx) -> s.undo(p, true))));
            root.then(literal("recover").executes(c -> execute(c, (s, p, ctx) -> s.recover(p))));
            root.then(literal("protect").then(argument("id", StringArgumentType.word()).executes(c -> execute(c, (s, p, ctx) -> {
                BuilderService.Selection selection = s.selection(p);
                s.protections.add(new Protections.Area(getString(ctx, "id"), selection.dimension(), selection.min(), selection.max()));
                BuilderService.tell(p, "Protected " + getString(ctx, "id") + ".");
            }))));
            root.then(literal("unprotect").then(argument("id", StringArgumentType.word()).executes(c -> execute(c, (s, p, ctx) -> {
                s.protections.remove(getString(ctx, "id")); BuilderService.tell(p, "Protection removed.");
            }))));
            root.then(literal("protections").executes(c -> execute(c, (s, p, ctx) -> {
                if (s.protections.areas().isEmpty()) BuilderService.tell(p, "No protected regions.");
                s.protections.areas().forEach(a -> BuilderService.tell(p, a.id() + " | " + a.dimension() + " | " + a.min().toShortString() + " -> " + a.max().toShortString()));
            })));
            dispatcher.register(root);
        });
    }
    private com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> structureId() {
        return argument("id", StringArgumentType.word()).suggests((c, b) -> {
            BuilderService service = services.get(c.getSource().getServer());
            return SharedSuggestionProvider.suggest(service == null ? List.of() : service.catalog.ids(), b);
        });
    }
    private int execute(CommandContext<CommandSourceStack> context, Action action) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            if (!player.isCreative()) throw new IllegalArgumentException("BETA requires Creative mode and operator permission (level 2).");
            BuilderService service = services.get(context.getSource().getServer());
            if (service == null) throw new IllegalStateException("Builder data failed to load; check the server log.");
            action.run(service, player, context); return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("[Dejvax] " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage())));
            if (!(e instanceof IllegalArgumentException) && !(e instanceof com.mojang.brigadier.exceptions.CommandSyntaxException)) LoggerFactory.getLogger(MOD_ID).error("Builder command failed", e);
            return 0;
        }
    }
    private static void help(ServerPlayer player) {
        for (String line : List.of("Dejvax Structure Builder 0.3.0 BETA — Visual Structure Editor",
                "/dsb generator | generate [type width length floors roof windows palette entrance garage facade style seed]",
                "/dsb setting <key> <value> | variant 1|2|3 | keep <id> <category>",
                "/dsb pos1 | pos2 — select corners at your feet", "/dsb save <id> <category> | import <file.nbt> <id> <category>",
                "/dsb catalog [search] | category <category> | materials <id>", "/dsb preview <id> | controls | rotate | move <x> <y> <z> | height <delta>",
                "/dsb mode safe|replace|carve | limit selection|clear | refresh", "/dsb confirm <token> | cancel | undo | redo | recover",
                "/dsb protect <id> | unprotect <id> | protections", "Green = place, orange = replace, cyan = erase, red = blocked.")) BuilderService.tell(player, line);
    }
}
