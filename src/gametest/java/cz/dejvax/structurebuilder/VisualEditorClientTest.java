package cz.dejvax.structurebuilder;

import cz.dejvax.structurebuilder.client.*;
import cz.dejvax.structurebuilder.generator.*;
import cz.dejvax.structurebuilder.data.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.InteractionHand;
import java.util.*;

/** Real client, GPU, packets, native widgets and integrated server. No command dispatch. */
public final class VisualEditorClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try(var world=c.worldBuilder().create()){
            save=world.getWorldSave();var connection=world.getConnection();connection.waitForChunksRender();
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.setGameMode(GameType.CREATIVE);server.getPlayerList().op(p.nameAndId(),Optional.of(LevelBasedPermissionSet.GAMEMASTER),Optional.empty());
                for(int x=-8;x<40;x++)for(int z=-12;z<40;z++){
                    p.level().setBlock(new BlockPos(x,63,z),Blocks.STONE.defaultBlockState(),2);
                    for(int y=64;y<100;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
                }
                p.setItemInHand(InteractionHand.MAIN_HAND,BuilderItems.TOOL.getDefaultInstance());p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(7,72,23,180,25);
            });
            c.waitFor(mc->mc.player!=null&&mc.player.isCreative()&&mc.player.getMainHandItem().is(BuilderItems.TOOL),300);
            c.runOnClient(mc->{
                var screen=new CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false);mc.gui.setScreen(screen);
                screen.setSelectedTab(BuilderItems.TAB);
                if(!BuilderItems.TAB.getDisplayItems().stream().map(ItemStack::getItem).toList().equals(List.of(BuilderItems.TOOL)))throw new AssertionError("Custom item missing or duplicated");
                for(var tab:CreativeModeTabs.allTabs())if(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).getNamespace().equals("minecraft")&&tab.getType()==CreativeModeTab.Type.CATEGORY&&tab.getDisplayItems().stream().anyMatch(s->s.is(BuilderItems.TOOL)))throw new AssertionError("Tool leaked into vanilla category");
                if(CreativeModeTabs.searchTab().getDisplayItems().stream().noneMatch(s->s.is(BuilderItems.TOOL)))throw new AssertionError("Tool missing from search");
            });
            c.waitTicks(4);c.takeScreenshot("030-creative-category");
            c.runOnClient(mc->((CreativeModeInventoryScreen)mc.gui.screen()).setSelectedTab(CreativeModeTabs.searchTab()));c.getInput().typeChars("dejvax_structure_builder:");c.waitTicks(4);c.takeScreenshot("030-creative-search");
            c.runOnClient(mc->mc.gui.setScreen(null));c.getInput().pressKey(o->o.keyUse);c.waitForScreen(EditorScreens.Home.class);c.takeScreenshot("030-tool-home");
            click(c,"easy_settings");c.waitForScreen(EditorScreens.Settings.class);click(c,"easy_advanced_generator");c.waitTicks(10);c.takeScreenshot("030-after-generator-click");c.waitForScreen(GeneratorScreen.class);c.takeScreenshot("030-generator");click(c,"generate");
            c.waitFor(mc->StructureBuilderClient.preview!=null&&StructureBuilderClient.preview.ready(),400);
            c.runOnClient(mc->StructureBuilderClient.request("controls"));c.waitForScreen(BuilderScreens.Controls.class);
            click(c,"pick_position");c.waitFor(mc->!StructureBuilderClient.pickMode.isEmpty(),100);
            world.getServer().runOnServer(server->connection.getServerPlayer().connection.teleport(0.5,65,-2.5,0,45));
            c.waitTicks(5);c.getInput().lookAt(new BlockPos(0,63,0));c.waitTicks(3);c.getInput().pressKey(o->o.keyUse);
            c.waitFor(mc->StructureBuilderClient.preview!=null&&StructureBuilderClient.preview.min().equals(new BlockPos(0,64,0)),200);
            c.waitForScreen(BuilderScreens.Controls.class);c.takeScreenshot("030-world-position-picked");
            world.getServer().runOnServer(server->connection.getServerPlayer().connection.teleport(7,72,23,180,25));c.waitTicks(4);
            click(c,"exact_position");c.waitForScreen(EditorScreens.Position.class);setFields(c,"0","64","0");click(c,"apply_position");
            c.waitFor(mc->StructureBuilderClient.preview!=null&&StructureBuilderClient.preview.ready()&&StructureBuilderClient.preview.min().equals(new BlockPos(0,64,0)),300);
            click(c,"back");c.waitForScreen(BuilderScreens.Controls.class);click(c,"view_world");c.waitFor(mc->mc.gui.screen()==null,100);c.waitFor(mc->TexturedPreview.renderedFrames>0&&TexturedPreview.lastGhostCount>0,300);c.waitTicks(10);c.takeScreenshot("030-textured-preview");
            world.getServer().runOnServer(server->{if(!connection.getServerPlayer().level().getBlockState(new BlockPos(0,64,0)).isAir())throw new AssertionError("Preview changed world");});
            // Confirm genuine variant changes through native buttons and packets.
            c.runOnClient(mc->StructureBuilderClient.request("controls"));c.waitForScreen(BuilderScreens.Controls.class);click(c,"variants");c.waitForScreen(GeneratorScreen.Variants.class);
            c.clickScreenButton(net.minecraft.network.chat.Component.translatable("ui.dejvax_structure_builder.variant_button",2).getString());
            c.waitFor(mc->StructureBuilderClient.selectedVariant==2&&StructureBuilderClient.preview.ready(),300);
            c.runOnClient(mc->StructureBuilderClient.request("home"));c.waitForScreen(EditorScreens.Home.class);click(c,"easy_templates");c.waitForScreen(EditorScreens.Templates.class);click(c,"archive");c.waitForScreen(EditorScreens.Archive.class);setFields(c,"client_template","client_test","unused.nbt");click(c,"keep");c.waitForScreen(EditorScreens.Home.class);
            // A real obstruction blocks the build and remains visibly red in the textured preview.
            world.getServer().runOnServer(server->connection.getServerPlayer().level().setBlock(new BlockPos(6,66,6),Blocks.STONE.defaultBlockState(),2));
            c.runOnClient(mc->StructureBuilderClient.request("refresh"));c.waitFor(mc->StructureBuilderClient.preview!=null&&StructureBuilderClient.preview.ready()&&StructureBuilderClient.preview.blockers()>0,300);
            c.runOnClient(mc->mc.gui.setScreen(null));c.waitTicks(8);c.takeScreenshot("030-collision-preview");
            world.getServer().runOnServer(server->connection.getServerPlayer().level().setBlock(new BlockPos(6,66,6),Blocks.AIR.defaultBlockState(),2));
            c.runOnClient(mc->StructureBuilderClient.request("refresh"));c.waitFor(mc->StructureBuilderClient.preview!=null&&StructureBuilderClient.preview.valid(),300);
            c.runOnClient(mc->StructureBuilderClient.request("controls"));c.waitForScreen(BuilderScreens.Controls.class);click(c,"confirm");c.waitForScreen(ConfirmScreen.class);c.takeScreenshot("030-confirm-build");c.clickScreenButton("gui.yes");
            c.waitFor(mc->mc.level.getBlockState(new BlockPos(0,64,0)).is(Blocks.STONE_BRICKS),400);c.waitTicks(80);c.takeScreenshot("030-built-house");
            world.getServer().runOnServer(server->{
                var building=StructureBuilder.service(server).session(connection.getServerPlayer()).structure;
                if(!building.properties().getStringOr("verticalAccess","").equals("stairs"))throw new AssertionError("Default building did not use stairs");
                for(var e:building.blocks())if(!connection.getServerPlayer().level().getBlockState(new BlockPos(e.pos().x(),64+e.pos().y(),e.pos().z())).equals(e.state()))throw new AssertionError("Built model mismatch at "+e.pos());
            });
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.getAbilities().flying=false;p.onUpdateAbilities();p.connection.teleport(2.5,66,10.5,180,0);});
            c.waitTicks(5);c.getInput().lookAt(180,0);c.getInput().holdKeyFor(o->o.keyUp,35);
            c.runOnClient(mc->{if(mc.player.getY()<69.5)throw new AssertionError("Player could not walk up the generated staircase: "+mc.player.position());});
            c.takeScreenshot("030-walked-upstairs");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(7,72,23,180,25);});c.waitTicks(5);
            c.runOnClient(mc->StructureBuilderClient.request("history"));c.waitForScreen(EditorScreens.History.class);click(c,"undo");c.waitFor(mc->mc.level.getBlockState(new BlockPos(0,64,0)).isAir(),400);c.waitTicks(60);
            click(c,"refresh");c.waitTicks(5);click(c,"redo");c.waitFor(mc->mc.level.getBlockState(new BlockPos(0,64,0)).is(Blocks.STONE_BRICKS),400);c.waitTicks(60);c.takeScreenshot("030-history-redo");
            c.runOnClient(mc->StructureBuilderClient.request("catalog"));c.waitForScreen(BuilderScreens.Catalog.class);c.takeScreenshot("030-saved-catalog");
            // Cancel a reloaded archive preview without touching already built blocks.
            c.runOnClient(mc->StructureBuilderClient.request("preview client_template"));c.waitFor(mc->StructureBuilderClient.preview!=null&&StructureBuilderClient.preview.ready(),300);
            c.runOnClient(mc->StructureBuilderClient.request("cancel"));c.waitFor(mc->StructureBuilderClient.preview==null,300);
        }
        try(var reopened=save.open()){
            reopened.getConnection().waitForChunksRender();
            reopened.getServer().runOnServer(server->{try{
                var p=reopened.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);server.getPlayerList().op(p.nameAndId(),Optional.of(LevelBasedPermissionSet.GAMEMASTER),Optional.empty());
                var stored=new StructureCatalog(server).load("client_template");if(!stored.properties().contains("generator"))throw new AssertionError("Archive lost generator metadata");
            }catch(Exception e){throw new RuntimeException(e);}});
            c.runOnClient(mc->StructureBuilderClient.request("catalog"));c.waitForScreen(BuilderScreens.Catalog.class);c.takeScreenshot("030-archive-reopened");
        }
    }
    private static void click(ClientGameTestContext c,String key){c.clickScreenButton("ui.dejvax_structure_builder."+key);c.waitTicks(3);}
    private static void setFields(ClientGameTestContext c,String... values){c.runOnClient(mc->{var fields=mc.gui.screen().children().stream().filter(e->e instanceof EditBox).map(e->(EditBox)e).toList();for(int i=0;i<values.length;i++)fields.get(i).setValue(values[i]);});}
}
