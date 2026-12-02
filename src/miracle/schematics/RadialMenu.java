package miracle.schematics;
import arc.Core;
import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.scene.event.Touchable;
import arc.scene.ui.Image;
import arc.scene.ui.Label;
import arc.scene.ui.TextButton;
import arc.scene.ui.layout.Table;
import arc.util.Align;
import mindustry.Vars;
import mindustry.game.EventType.Trigger;
import mindustry.gen.Icon;
import mindustry.ui.dialogs.SchematicsDialog;
import miracle.settings.MiracleSettings;
public class RadialMenu {
    private static Table layer;
    private static boolean open;
    private static int selected=-1;
    private static float cx,cy;
    private static SchematicPanel.Slot active;
    private RadialMenu() {}
    public static void init() {
        if(Vars.headless) return;
        Vars.ui.hudGroup.fill(t->{
            layer=t;
            t.visible(()->open);
            t.touchable=Touchable.enabled;
            t.update(()->{
                if(!open||active==null) return;
                int count=Math.max(2,Math.min(48,active.sections));
                float angle=Angles.angle(cx,cy,Core.input.mouseX(),Core.input.mouseY());
                selected=((int)Math.floor((angle+180f/count)/(360f/count))+count)%count;
                t.clearChildren();
                for(int i=0;i<count;i++) {
                    float a=i*360f/count;
                    float radius=MiracleSettings.number("radial-size",250f)*0.58f;float x=cx+Angles.trnsx(a,radius),y=cy+Angles.trnsy(a,radius);
                    final int index=i;
                    if(i<active.entries.size){TextButton button=t.button(active.entries.get(i).name,()->choose(index)).size(84f,38f).get();button.setPosition(x,y,Align.center);}
                }
            });
            t.clicked(()->{if(open)choose(selected);});
        });
        Events.run(Trigger.update,()->{
            if(open&&(Core.input.keyTap(arc.input.KeyCode.escape)||Core.input.keyTap(arc.input.KeyCode.mouseRight))) close();
        });
    }
    public static void show(SchematicPanel.Slot slot,float x,float y) {
        if(slot==null||slot.entries.isEmpty()) return;
        active=slot;
        cx=Math.max(160f,Math.min(Core.graphics.getWidth()-160f,x));
        cy=Math.max(160f,Math.min(Core.graphics.getHeight()-160f,y));
        selected=-1;
        open=true;
        if(layer!=null) layer.toFront();
    }
    private static void choose(int index) {
        if(active!=null&&index>=0&&index<active.entries.size) {
            var entry=active.entries.get(index);
            if(entry.schematic!=null) Vars.control.input.useSchematic(entry.schematic);
        }
        close();
    }
    private static void close() {
        open=false;
        active=null;
        selected=-1;
        if(layer!=null) layer.clearChildren();
    }
}
