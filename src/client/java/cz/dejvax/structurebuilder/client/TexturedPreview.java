package cz.dejvax.structurebuilder.client;

import com.mojang.blaze3d.vertex.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import java.util.*;

/** Immutable extracted model geometry only. Never installs fake blocks into ClientLevel. */
public final class TexturedPreview {
    private record Ghost(BlockPos pos,List<BakedQuad> quads,int tint,int[] colors){}
    private static final RenderStateDataKey<List<Ghost>> FRAME=RenderStateDataKey.create(()->"dejvax_structure_preview");
    private static final Map<BlockState,List<BakedQuad>> MODELS=new HashMap<>();
    private static Object modelSet;
    public static long renderedFrames;
    public static int lastGhostCount;
    public static void initialize(){
        LevelExtractionEvents.END_EXTRACTION.register(TexturedPreview::extract);
        LevelRenderEvents.COLLECT_SUBMITS.register(TexturedPreview::submit);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,cz.dejvax.structurebuilder.BuilderItems.id("editor_hud"),(g,d)->{
            var mc=Minecraft.getInstance();if(mc.level==null)return;
            String mode=StructureBuilderClient.pickMode;var preview=StructureBuilderClient.preview;
            if(mode.isEmpty()&&preview==null)return;
            if(mc.gui.screen()!=null)return;
            var lines=new ArrayList<Component>();
            lines.add(StructureBuilderClient.tr(mode.isEmpty()?"easy_world_preview":"easy_world_pick"));
            if(mode.isEmpty()){
                lines.add(StructureBuilderClient.tr("easy_world_move",StructureBuilderClient.leftKey.getTranslatedKeyMessage(),StructureBuilderClient.rightKey.getTranslatedKeyMessage(),StructureBuilderClient.forwardKey.getTranslatedKeyMessage(),StructureBuilderClient.backKey.getTranslatedKeyMessage(),StructureBuilderClient.upKey.getTranslatedKeyMessage(),StructureBuilderClient.downKey.getTranslatedKeyMessage()));
                lines.add(StructureBuilderClient.tr("easy_world_actions",StructureBuilderClient.rotateKey.getTranslatedKeyMessage(),StructureBuilderClient.confirmKey.getTranslatedKeyMessage(),StructureBuilderClient.cancelKey.getTranslatedKeyMessage()));
            }else lines.add(StructureBuilderClient.tr("easy_world_pick_back",StructureBuilderClient.cancelKey.getTranslatedKeyMessage()));
            if(preview!=null&&mode.isEmpty())lines.add(StructureBuilderClient.tr("summary",preview.changes(),preview.blockers()));
            int width=Math.min(560,g.guiWidth()-16);var wrapped=new ArrayList<net.minecraft.util.FormattedCharSequence>();
            for(var line:lines)wrapped.addAll(mc.font.split(line,width-16));
            int y=g.guiHeight()-65-wrapped.size()*11,left=(g.guiWidth()-width)/2;
            g.fill(left,y-5,left+width,y+wrapped.size()*11+2,0xd0101c23);
            for(var line:wrapped){g.text(mc.font,line,left+8,y,0xffe6fff6);y+=11;}
        });
    }
    private static List<BakedQuad> model(BlockState state){
        return MODELS.computeIfAbsent(state,s->{
            BlockStateModel model=Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s);
            List<BlockStateModelPart> parts=new ArrayList<>();model.collectParts(RandomSource.create(42),parts);
            List<BakedQuad> quads=new ArrayList<>();for(var part:parts){quads.addAll(part.getQuads(null));for(var direction:Direction.values())quads.addAll(part.getQuads(direction));}
            return List.copyOf(quads);
        });
    }
    private static void extract(LevelExtractionContext context){
        var mc=Minecraft.getInstance();Object current=mc.getModelManager().getBlockStateModelSet();if(current!=modelSet){modelSet=current;MODELS.clear();}
        var preview=StructureBuilderClient.preview;List<Ghost> ghosts=new ArrayList<>();
        if(preview!=null&&preview.ready()&&System.currentTimeMillis()<=preview.expires()&&context.level().dimension().identifier().toString().equals(preview.dimension())){
            var camera=context.levelState().cameraRenderState;
            for(var voxel:preview.voxels()){
                if(voxel.state().isAir()||voxel.pos().distToCenterSqr(camera.pos)>96*96||!camera.cullFrustum.isVisible(new AABB(voxel.pos())))continue;
                int tint=voxel.status()==2?0xff7777:voxel.status()==1?0xffcc88:voxel.status()==4?0x99ccff:0xffffff;
                int[] colors=mc.getBlockColors().getTintSources(voxel.state()).stream().mapToInt(t->t.color(voxel.state())).toArray();
                ghosts.add(new Ghost(voxel.pos(),model(voxel.state()),tint,colors));
            }
        }
        context.levelState().setData(FRAME,List.copyOf(ghosts));lastGhostCount=ghosts.size();
    }
    private static void submit(LevelRenderContext context){
        var ghosts=context.levelState().getDataOrDefault(FRAME,List.of());if(ghosts.isEmpty())return;renderedFrames++;
        var camera=context.levelState().cameraRenderState.pos;var pose=context.poseStack();
        for(var ghost:ghosts){
            pose.pushPose();pose.translate(ghost.pos.getX()-camera.x,ghost.pos.getY()-camera.y,ghost.pos.getZ()-camera.z);
            pose.translate(-0.002,-0.002,-0.002);pose.scale(1.004f,1.004f,1.004f);
            if(ghost.quads.isEmpty())context.submitNodeCollector().submitShapeOutline(pose,Shapes.block(),RenderTypes.linesTranslucentNoDepthWrite(),0xff58e4b7,1.0f,true);
            else context.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.translucentMovingBlock(),(matrix,buffer)->draw(matrix,buffer,ghost));
            pose.popPose();
        }
    }
    private static void draw(PoseStack.Pose pose,VertexConsumer buffer,Ghost ghost){
        QuadInstance instance=new QuadInstance();instance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
        for(var quad:ghost.quads){
            int index=quad.materialInfo().tintIndex(),tint=index>=0&&index<ghost.colors.length?ghost.colors[index]:0xffffff;
            int r=((tint>>16)&255)*((ghost.tint>>16)&255)/255,g=((tint>>8)&255)*((ghost.tint>>8)&255)/255,b=(tint&255)*(ghost.tint&255)/255;
            instance.setColor((150<<24)|(r<<16)|(g<<8)|b);buffer.putBakedQuad(pose,quad,instance);
        }
    }
    private TexturedPreview(){}
}
