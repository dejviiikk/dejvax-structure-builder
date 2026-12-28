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
            super.init();int w=panelWidth-24;
            String[] keys={"easy_build","easy_templates","easy_history","easy_settings"};
            Runnable[] actions={EasyBuildScreen::open,()->EditorNavigation.open(new Templates()),()->{EditorNavigation.remember(this);request("history");},()->EditorNavigation.open(new Settings(data))};
            int step=Math.min(50,(panelHeight-64)/4);
            for(int i=0;i<keys.length;i++){
                button(tr(keys[i]),left+12,top+48+i*step,w,actions[i]).setHeight(Math.min(36,step-6));
            }
        }
        @Override public void onClose(){minecraft.gui.setScreen(null);}
    }
    public static final class Templates extends BuilderScreens.Panel {
        public Templates(){super("easy_templates");}
        @Override protected void init(){super.init();
            button(tr("catalog"),left+12,top+48,panelWidth-24,()->{EditorNavigation.remember(this);request("catalog");});
            button(tr("archive"),left+12,top+78,panelWidth-24,()->EditorNavigation.open(new Archive()));
            button(tr("corner1"),left+12,top+108,(panelWidth-30)/2,()->{EditorNavigation.remember(this);request("arm pos1");});
            button(tr("corner2"),left+18+(panelWidth-30)/2,top+108,(panelWidth-30)/2,()->{EditorNavigation.remember(this);request("arm pos2");});
            button(tr("back"),left+12,top+panelHeight-34,panelWidth-24,this::onClose);
        }
    }
    public static final class Settings extends BuilderScreens.Panel {
        private final CompoundTag data;
        public Settings(CompoundTag data){super("easy_settings");this.data=data;}
        @Override protected void init(){super.init();
            button(tr("updates"),left+12,top+48,panelWidth-24,()->minecraft.gui.setScreen(new UpdateScreen(this,ClientUpdateChecker.INSTANCE)));
            button(tr("easy_advanced_generator"),left+12,top+78,panelWidth-24,()->{EditorNavigation.remember(this);request("generator");});
            button(tr("placement"),left+12,top+108,panelWidth-24,()->{EditorNavigation.remember(this);request("controls");}).active=data.getBooleanOr("preview",false);
            button(tr("area"),left+12,top+138,panelWidth-24,()->request("limit "+(data.getBooleanOr("limited",false)?"clear":"selection")));
            button(tr("back"),left+12,top+panelHeight-34,panelWidth-24,this::onClose);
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
            button(tr("back"),left+12,top+panelHeight-34,panelWidth-24,this::onClose);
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
            button(tr("back"),left+24+w*2,top+panelHeight-34,w,this::onClose);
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
