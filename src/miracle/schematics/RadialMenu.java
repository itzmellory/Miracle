package miracle.schematics;
import arc.Core;
import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.scene.Element;
import arc.scene.event.Touchable;
import arc.scene.ui.Image;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Align;
import mindustry.Vars;
import mindustry.game.EventType.Trigger;
import mindustry.input.Binding;
import mindustry.gen.Icon;
import mindustry.graphics.Pal;
import mindustry.ui.dialogs.SchematicsDialog;
import miracle.settings.MiracleSettings;
public class RadialMenu{
    private static Table layer;
    private static Element radialShape;
    private static boolean open;
    private static int selected=-1;
    private static float cx,cy;
    private static SchematicPanel.Slot active;
    private static int lastRendered=-2;
    private RadialMenu(){}
    public static void init(){
        if(Vars.headless)return;
        radialShape=new Element(){
            @Override
            public void draw(){
                if(!open||active==null)return;
                int count=sections();
                float section=360f/count;
                float radius=MiracleSettings.number("euvi-radial-size",250f);
                for(int i=0;i<count;i++){
                    Draw.color(i==selected?Pal.accent:Pal.darkerGray,i==selected?0.9f:0.6f);
                    Fill.arc(cx,cy,radius,section/360f,i*section-section/2f);
                }
                Draw.color(Pal.accent,0.9f);
                Lines.stroke(3f);
                for(int i=0;i<count;i++){
                    float angle=i*section+section/2f;
                    Lines.line(cx,cy,cx+Angles.trnsx(angle,radius),cy+Angles.trnsy(angle,radius));
                }
                Lines.circle(cx,cy,radius);
                Draw.reset();
            }
        };
        Vars.ui.hudGroup.fill(t->{
            layer=t;
            t.visible(()->open);
            t.touchable=Touchable.enabled;
            t.addChild(radialShape);
            t.update(()->{
                if(!open||active==null)return;
                int count=sections();
                float section=360f/count;
                float angle=Angles.angle(cx,cy,Core.input.mouseX(),Core.input.mouseY());
                int next=(int)Math.floor(((angle+section/2f)%360f+360f)%360f/section);
                if(next!=selected){selected=next;render();if(!Vars.mobile&&MiracleSettings.bool("euvi-hover-selection",false)&&selected>=0&&selected<active.entries.size){SchematicPanel.Entry entry=active.entries.get(selected);if(entry!=null&&entry.schematic!=null)Vars.control.input.useSchematic(entry.schematic);}}
            });
            t.clicked(()->{if(open)choose(selected);});
        });
        Events.run(Trigger.update,()->{
            if(open&&(Core.input.keyTap(Binding.deselect)||Core.input.keyTap(arc.input.KeyCode.escape)||Core.input.keyTap(arc.input.KeyCode.mouseRight)))close();
        });
    }
    private static int sections(){return Math.max(2,Math.min(48,active==null?6:active.sections));}
    public static void show(SchematicPanel.Slot slot,float x,float y){
        if(slot==null||!slot.multi||slot.entries.isEmpty())return;
        active=slot;
        float radius=MiracleSettings.number("euvi-radial-size",250f);
        cx=Math.max(radius,Math.min(Core.graphics.getWidth()-radius,x));
        cy=Math.max(radius,Math.min(Core.graphics.getHeight()-radius,y));
        selected=-1;
        open=true;
        if(layer!=null)layer.toFront();
        render();
    }
    private static void render(){
        if(layer==null||active==null)return;
        layer.clearChildren();
        layer.addChild(radialShape);
        int count=sections();
        float section=360f/count;
        float radius=MiracleSettings.number("euvi-radial-size",250f);
        float scale=radius/250f;
        float iconSize=Math.max(10f,Math.min(60f,500f/count))*scale;
        for(int i=0;i<count;i++){
            if(i>=active.entries.size)continue;
            SchematicPanel.Entry entry=active.entries.get(i);
            if(entry==null||(entry.schematic==null&&entry.iconName.isEmpty()))continue;
            float x=cx+Angles.trnsx(i*section,160f*scale);
            float y=cy+Angles.trnsy(i*section,160f*scale);
            Table item=new Table();
            arc.scene.style.Drawable drawable=SchematicPanel.iconDrawable(entry.iconType,entry.iconName);
            if(!MiracleSettings.bool("euvi-icon-mode",false)&&entry.schematic!=null)item.add(new SchematicsDialog.SchematicImage(entry.schematic)).size(iconSize);
            else if(drawable!=null)item.add(new Image(drawable)).size(iconSize);
            else if(entry.schematic!=null)item.add(new SchematicsDialog.SchematicImage(entry.schematic)).size(iconSize);
            item.setPosition(x,y,Align.center);
            layer.addChild(item);
        }
        if(selected>=0&&selected<active.entries.size){
            SchematicPanel.Entry entry=active.entries.get(selected);
            if(entry!=null){
                Table center=new Table();
                arc.scene.style.Drawable drawable=SchematicPanel.iconDrawable(entry.iconType,entry.iconName);
                if(!MiracleSettings.bool("euvi-icon-mode",false)&&entry.schematic!=null)center.add(new SchematicsDialog.SchematicImage(entry.schematic)).size(120f*scale);
                else if(drawable!=null)center.add(new Image(drawable)).size(120f*scale);
                else if(entry.schematic!=null)center.add(new SchematicsDialog.SchematicImage(entry.schematic)).size(120f*scale);
                else center.add(new Image(Icon.paste)).size(120f*scale);
                center.setPosition(cx,cy,Align.center);
                layer.addChild(center);
                Label label=new Label(entry.name.isEmpty()&&entry.schematic!=null?entry.schematic.name():entry.name);
                label.setFontScale(scale);
                label.setPosition(cx,cy-80f*scale,Align.center);
                layer.addChild(label);
            }
        }
    }
    private static void choose(int index){
        if(active!=null&&index>=0&&index<active.entries.size){
            var entry=active.entries.get(index);
            if(entry!=null&&entry.schematic!=null)Vars.control.input.useSchematic(entry.schematic);
        }
        close();
    }
    private static void close(){
        open=false;
        active=null;
        selected=-1;
        if(layer!=null)layer.clearChildren();
    }
}
