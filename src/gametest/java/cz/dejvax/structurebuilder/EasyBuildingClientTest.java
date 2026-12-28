package cz.dejvax.structurebuilder;

import cz.dejvax.structurebuilder.client.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Real input and native UI across both languages and GUI scales 2/3. */
public final class EasyBuildingClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){
        c.getInput().resizeWindow(1280,800);
        for(String language:List.of("en_us","cs_cz"))for(int scale:List.of(2,3))run(c,language,scale);
        c.runOnClient(mc->{mc.getLanguageManager().setSelected("en_us");mc.options.languageCode="en_us";mc.reloadResourcePacks();mc.options.guiScale().set(2);mc.resizeGui();});c.waitTicks(40);
    }
    private void run(ClientGameTestContext c,String language,int scale){
        c.runOnClient(mc->{mc.getLanguageManager().setSelected(language);mc.options.languageCode=language;mc.reloadResourcePacks();mc.options.guiScale().set(scale);mc.resizeGui();});
        c.waitFor(mc->mc.gui.overlay()==null,600);c.waitTicks(5);
        try(var world=c.worldBuilder().create()){
            var connection=world.getConnection();connection.waitForChunksRender();
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.setGameMode(GameType.CREATIVE);server.getPlayerList().op(p.nameAndId(),Optional.of(LevelBasedPermissionSet.GAMEMASTER),Optional.empty());
                for(int x=-5;x<=26;x++)for(int z=-7;z<=27;z++){
                    p.level().setBlock(new BlockPos(x,63,z),Blocks.STONE.defaultBlockState(),2);
                    for(int y=64;y<=90;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
                }
                p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(0.5,65,-2.5,0,45);
            });
            c.waitFor(mc->mc.player!=null&&mc.player.isCreative(),300);
            c.runOnClient(mc->{var screen=new CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false);mc.gui.setScreen(screen);screen.setSelectedTab(BuilderItems.TAB);});
            c.waitTicks(3);
            // Click the registered item in its creative slot, then place it in the first hotbar slot.
            c.runOnClient(mc->{
                var screen=(CreativeModeInventoryScreen)mc.gui.screen();
                var slot=screen.getMenu().slots.stream().filter(s->s.hasItem()&&s.getItem().is(BuilderItems.TOOL)).findFirst().orElseThrow();
                // Native Creative inventory slot clicks are protected; the test input below uses the real coordinates.
                toolSlotX=screen.width/2-195/2+slot.x+8;toolSlotY=screen.height/2-136/2+slot.y+8;
                hotbarX=screen.width/2-195/2+9+8;hotbarY=screen.height/2-136/2+112+8;
            });
            clickAt(c,toolSlotX,toolSlotY);clickAt(c,hotbarX,hotbarY);
            c.runOnClient(mc->mc.gui.setScreen(null));
            c.waitFor(mc->mc.player.getMainHandItem().is(BuilderItems.TOOL),200);
            c.getInput().pressKey(o->o.keyUse);c.waitForScreen(EditorScreens.Home.class);
            c.runOnClient(mc->{long count=mc.gui.screen().children().stream().filter(e->e instanceof Button).count();if(count!=4)throw new AssertionError("Main menu should have exactly four choices");assertVisible(mc);});
            shot(c,language,scale,"home");click(c,"easy_build");c.waitForScreen(EasyBuildScreen.class);shot(c,language,scale,"types");
            // Select a visual type card, then choose the medium size by its visible localized text.
            c.clickScreenButton("ui.dejvax_structure_builder.option_type_house");click(c,"next");c.clickScreenButton("ui.dejvax_structure_builder.easy_size_medium");
            c.runOnClient(mc->{var s=(EasyBuildScreen)mc.gui.screen();if(s.settings().width()!=15||s.settings().length()!=17)throw new AssertionError("Wrong medium footprint");assertVisible(mc);});
            shot(c,language,scale,"sizes");click(c,"next");
            c.clickScreenButton(Component.translatable("ui.dejvax_structure_builder.easy_option",Component.translatable("ui.dejvax_structure_builder.setting_style"),Component.translatable("ui.dejvax_structure_builder.option_style_modern")).getString());
            click(c,"easy_advanced");c.runOnClient(EasyBuildingClientTest::assertVisible);shot(c,language,scale,"advanced");
            c.clickScreenButton(Component.translatable("ui.dejvax_structure_builder.easy_option",Component.translatable("ui.dejvax_structure_builder.setting_roof"),Component.translatable("ui.dejvax_structure_builder.option_roof_gable")).getString());
            click(c,"back");
            c.runOnClient(mc->{if(((EasyBuildScreen)mc.gui.screen()).step()!=EasyBuildScreen.Step.SIZE)throw new AssertionError("Back skipped size step");});
            click(c,"next");c.runOnClient(mc->{var s=(EasyBuildScreen)mc.gui.screen();if(s.settings().style()!=cz.dejvax.structurebuilder.generator.BuildingSettings.Style.TRADITIONAL)throw new AssertionError("Back lost style draft");});
            shot(c,language,scale,"style");click(c,"easy_choose_position");c.waitFor(mc->StructureBuilderClient.pickMode.equals("position"),500);
            c.getInput().lookAt(new BlockPos(0,63,0));c.waitTicks(3);shot(c,language,scale,"picking");c.getInput().pressKey(o->o.keyUse);
            c.waitForScreen(EasyBuildScreen.Review.class);c.runOnClient(EasyBuildingClientTest::assertVisible);shot(c,language,scale,"review");
            click(c,"back");c.waitFor(mc->StructureBuilderClient.pickMode.equals("position"),200);
            c.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_B);c.waitForScreen(EasyBuildScreen.class);
            c.runOnClient(mc->{var s=(EasyBuildScreen)mc.gui.screen();if(s.step()!=EasyBuildScreen.Step.STYLE||s.settings().roof()!=cz.dejvax.structurebuilder.generator.BuildingSettings.Roof.HIP)throw new AssertionError("Position Back lost draft");});
            c.waitTicks(25); // Preserve the production server's one-second generation rate limit.
            click(c,"easy_choose_position");c.waitFor(mc->StructureBuilderClient.pickMode.equals("position"),500);
            c.getInput().lookAt(new BlockPos(0,63,0));c.waitTicks(3);c.getInput().pressKey(o->o.keyUse);c.waitForScreen(EasyBuildScreen.Review.class);
            click(c,"view_world");c.waitFor(mc->TexturedPreview.lastGhostCount>0,200);
            c.getInput().pressKey(StructureBuilderClient.rotateKey);c.waitTicks(3);c.getInput().pressKey(StructureBuilderClient.rightKey);c.waitTicks(3);c.getInput().pressKey(StructureBuilderClient.leftKey);c.waitTicks(3);
            // Rotate back so all four cases use the same footprint and require no terrain changes.
            for(int i=0;i<3;i++){c.getInput().pressKey(StructureBuilderClient.rotateKey);c.waitTicks(3);}
            shot(c,language,scale,"world-hud");
            world.getServer().runOnServer(server->{if(!connection.getServerPlayer().level().getBlockState(new BlockPos(0,64,0)).isAir())throw new AssertionError("Preview wrote a block");});
            c.getInput().pressKey(StructureBuilderClient.confirmKey);c.waitForScreen(ConfirmScreen.class);c.clickScreenButton("gui.yes");
            c.waitFor(mc->mc.level.getBlockState(new BlockPos(0,64,0)).is(Blocks.STONE_BRICKS),400);c.waitTicks(80);shot(c,language,scale,"built");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var data=StructureBuilder.service(server).session(p).structure;for(var entry:data.blocks())if(!p.level().getBlockState(new BlockPos(entry.pos().x(),64+entry.pos().y(),entry.pos().z())).equals(entry.state()))throw new AssertionError("Completed building mismatch");});
            c.getInput().pressKey(o->o.keyUse);c.waitForScreen(EditorScreens.Home.class);click(c,"easy_history");c.waitForScreen(EditorScreens.History.class);click(c,"back");c.waitForScreen(EditorScreens.Home.class);
        }
    }
    private static volatile int toolSlotX,toolSlotY,hotbarX,hotbarY;
    private static void clickAt(ClientGameTestContext c,int x,int y){c.runOnClient(mc->{double sx=(double)mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),sy=(double)mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();screenX=x*sx;screenY=y*sy;});c.getInput().setCursorPos(screenX,screenY);c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);c.waitTicks(3);}
    private static double screenX,screenY;
    private static void click(ClientGameTestContext c,String key){c.clickScreenButton("ui.dejvax_structure_builder."+key);c.waitTicks(3);}
    private static void shot(ClientGameTestContext c,String language,int scale,String name){c.takeScreenshot("031-"+language+"-scale"+scale+"-"+name);}
    private static void assertVisible(net.minecraft.client.Minecraft mc){for(var child:mc.gui.screen().children())if(child instanceof AbstractWidget w&&(w.getY()<0||w.getY()+w.getHeight()>mc.gui.screen().height||w.getX()<0||w.getX()+w.getWidth()>mc.gui.screen().width))throw new AssertionError("Widget outside screen: "+w.getMessage().getString());}
}
