package cz.dejvax.structurebuilder.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.util.ArrayDeque;

/** Actual screen instances keep drafts, filter text and pagination on Back. */
final class EditorNavigation {
    private static final ArrayDeque<Screen> parents=new ArrayDeque<>();
    static void open(Screen next){remember(Minecraft.getInstance().gui.screen());Minecraft.getInstance().gui.setScreen(next);}
    static void remember(Screen screen){if(screen!=null&&(parents.isEmpty()||parents.peek()!=screen))parents.push(screen);}
    static void back(){Minecraft.getInstance().gui.setScreen(parents.isEmpty()?null:parents.pop());}
    static void reset(){parents.clear();}
    private EditorNavigation(){}
}
