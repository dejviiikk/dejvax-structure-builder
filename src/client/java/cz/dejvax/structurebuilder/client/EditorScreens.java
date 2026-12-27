package cz.dejvax.structurebuilder.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.nbt.CompoundTag;
import static cz.dejvax.structurebuilder.client.StructureBuilderClient.*;

public final class EditorScreens {
    public static final class Home extends BuilderScreens.Panel {
        private final CompoundTag data;
        public Home(CompoundTag data){super("home");this.data=data;}
        @Override protected void init(){
            super.init();int w=(panelWidth-30)/2;
            String[] keys={"catalog","generator","placement","pick_position","corner1","corner2","archive","history","variants","area","updates","close"};
            Runnable[] actions={()->request("catalog"),()->request("generator"),()->request("controls"),()->request("arm position"),()->request("arm pos1"),()->request("arm pos2"),()->minecraft.gui.setScreen(new Archive()),()->request("history"),()->minecraft.gui.setScreen(new GeneratorScreen.Variants()),()->request("limit "+(data.getBooleanOr("limited",false)?"clear":"selection")),()->minecraft.gui.setScreen(new UpdateScreen(this,ClientUpdateChecker.INSTANCE)),this::onClose};
            int step=Math.min(32,(panelHeight-68)/6);
            for(int i=0;i<keys.length;i++){
                Button b=button(tr(keys[i]),left+12+(i%2)*(w+6),top+44+(i/2)*step,w,actions[i]);
                if(i==2||i==3)b.active=data.getBooleanOr("preview",false);
                if(i==8)b.active=data.getIntOr("variants",0)>0;
                if(i==4||i==5)b.setTooltip(Tooltip.create(net.minecraft.network.chat.Component.literal(data.getStringOr(i==4?"pos1":"pos2","—"))));
                if(i==9)b.setTooltip(Tooltip.create(tr(data.getBooleanOr("limited",false)?"area_on":"area_off")));
            }
        }
    }
    public static final class Position extends BuilderScreens.Panel {
        private EditBox x,y,z;
        public Position(){super("exact_position");}
        @Override protected void init(){
            super.init();var p=preview;if(p==null)return;int w=(panelWidth-36)/3;
            x=field("X",left+12,top+64,w,""+p.min().getX());y=field("Y",left+18+w,top+64,w,""+p.min().getY());z=field("Z",left+24+w*2,top+64,w,""+p.min().getZ());
            button(tr("apply_position"),left+12,top+102,panelWidth-24,()->{try{Integer.parseInt(x.getValue());Integer.parseInt(y.getValue());Integer.parseInt(z.getValue());request("position "+x.getValue()+" "+y.getValue()+" "+z.getValue());}catch(NumberFormatException e){editorError=tr("integer_required").getString();}});
            button(tr("back"),left+12,top+panelHeight-34,panelWidth-24,()->minecraft.gui.setScreen(new BuilderScreens.Controls()));
        }
        private EditBox field(String label,int x,int y,int w,String value){var box=new EditBox(font,x,y,w,20,net.minecraft.network.chat.Component.literal(label));box.setMaxLength(12);box.setValue(value);addRenderableWidget(box);return box;}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);g.text(font,"X                         Y                         Z",left+12,top+50,0xffa7bbc6);}
    }
    public static final class Archive extends BuilderScreens.Panel {
        private EditBox id,category,file;
        public Archive(){super("archive");}
        @Override protected void init(){
            super.init();int w=(panelWidth-30)/2;
            id=new EditBox(font,left+12,top+55,w,20,tr("save_name"));id.setMaxLength(64);id.setHint(tr("save_name"));addRenderableWidget(id);
            category=new EditBox(font,left+18+w,top+55,w,20,tr("category"));category.setMaxLength(64);category.setValue("buildings");addRenderableWidget(category);
            button(tr("capture_selection"),left+12,top+82,w,()->save(false));
            button(tr("keep"),left+18+w,top+82,w,()->save(true)).active=generatedPreview&&preview!=null;
            file=new EditBox(font,left+12,top+122,panelWidth-24,20,tr("nbt_file"));file.setMaxLength(128);file.setHint(tr("nbt_file"));addRenderableWidget(file);
            button(tr("import_nbt"),left+12,top+148,panelWidth-24,()->{if(valid())request("import "+file.getValue()+" "+id.getValue()+" "+category.getValue());});
            button(tr("home"),left+12,top+panelHeight-34,panelWidth-24,()->request("home"));
        }
        private boolean valid(){try{cz.dejvax.structurebuilder.core.Geometry.validId(id.getValue());cz.dejvax.structurebuilder.core.Geometry.validId(category.getValue());return true;}catch(IllegalArgumentException e){editorError=e.getMessage();return false;}}
        private void save(boolean generated){if(valid())request((generated?"keep ":"save ")+id.getValue()+" "+category.getValue());}
    }
    public static final class History extends BuilderScreens.Panel {
        private final CompoundTag data;
        public History(CompoundTag data){super("history");this.data=data;}
        @Override protected void init(){
            super.init();int w=(panelWidth-36)/3;boolean idle=!data.getBooleanOr("busy",false);
            button(tr("undo"),left+12,top+58,w,()->request("undo")).active=idle&&!data.getListOrEmpty("undo").isEmpty();
            button(tr("redo"),left+18+w,top+58,w,()->request("redo")).active=idle&&!data.getListOrEmpty("redo").isEmpty();
            button(tr("recover"),left+24+w*2,top+58,w,()->request("recover")).active=idle&&data.getBooleanOr("recovery",false);
            button(tr("refresh"),left+12,top+panelHeight-34,w,()->request("history"));
            button(tr("home"),left+24+w*2,top+panelHeight-34,w,()->request("home"));
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            super.extractRenderState(g,mx,my,dt);var list=data.getListOrEmpty("undo");
            g.text(font,tr("history_summary",list.size(),data.getListOrEmpty("redo").size()),left+12,top+42,0xffa7bbc6);
            for(int i=0;i<list.size()&&i<4;i++){var e=list.getCompoundOrEmpty(i);g.text(font,(i+1)+". "+e.getIntOr("blocks",0)+" / "+e.getStringOr("dimension",""),left+12,top+92+i*18,0xffeeeeee);}
            if(data.getBooleanOr("busy",false))g.text(font,tr("batch_running"),left+12,top+panelHeight-54,0xffffb347);
        }
    }
    private EditorScreens(){}
}
