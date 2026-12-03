package miracle.ui;
import arc.Core;
import arc.scene.Element;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.ui.dialogs.BaseDialog;
import java.util.HashMap;
import java.util.Map;
public final class UIConstructor{
    private static final String prefix="miracle.ui.position.";
    private static final String legacyPrefix="miracle.ui.";
    private static final Seq<Target> targets=new Seq<>();
    private static boolean editing;
    private UIConstructor(){}
    private static final class Target{
        final Element element;
        final String key;
        final float initialX;
        final float initialY;
        InputListener listener;
        Target(Element element,String key){
            this.element=element;
            this.key=key;
            initialX=element.translation.x;
            initialY=element.translation.y;
        }
    }
    public static void init(){
        if(Vars.headless)return;
        Core.app.post(UIConstructor::applySavedPositions);
    }
    public static void applySavedPositions(){
        if(Vars.headless||Vars.ui==null||Vars.ui.hudGroup==null)return;
        Map<String,Integer> occurrences=new HashMap<>();
        int index=0;
        for(Element element:Vars.ui.hudGroup.getChildren()){
            String type=element.getClass().getName().replaceAll("[^A-Za-z0-9_.-]","_");
            int occurrence=occurrences.getOrDefault(type,0);
            occurrences.put(type,occurrence+1);
            String key=prefix+type+"."+occurrence;
            float savedX=Core.settings.getFloat(key+".x",Float.NaN);
            float savedY=Core.settings.getFloat(key+".y",Float.NaN);
            if(Float.isNaN(savedX)||Float.isNaN(savedY)){
                savedX=Core.settings.getFloat(legacyPrefix+index+".x",Float.NaN);
                savedY=Core.settings.getFloat(legacyPrefix+index+".y",Float.NaN);
            }
            if(!Float.isNaN(savedX)&&!Float.isNaN(savedY))element.translation.set(savedX,savedY);
            index++;
        }
    }
    public static void open(){
        applySavedPositions();
        BaseDialog dialog=new BaseDialog("UI Constructor");
        dialog.addCloseButton();
        dialog.cont.add("Drag HUD elements to reposition them. Positions are saved when you release an element.").wrap().width(420f).left().pad(8f).row();
        if(editing){
            dialog.cont.button("Finish and save",()->{stop(true);dialog.hide();}).size(220f,44f).row();
            dialog.cont.button("Cancel changes",()->{stop(false);dialog.hide();}).size(220f,44f).row();
        }else{
            dialog.cont.button("Enable drag mode",()->{dialog.hide();start();}).size(220f,44f).row();
        }
        dialog.cont.button("Reset positions",()->{reset();dialog.hide();}).size(220f,44f);
        dialog.show();
    }
    private static void start(){
        if(editing||Vars.headless||Vars.ui==null||Vars.ui.hudGroup==null)return;
        applySavedPositions();
        editing=true;
        targets.clear();
        Map<String,Integer> occurrences=new HashMap<>();
        for(Element element:Vars.ui.hudGroup.getChildren()){
            String type=element.getClass().getName().replaceAll("[^A-Za-z0-9_.-]","_");
            int occurrence=occurrences.getOrDefault(type,0);
            occurrences.put(type,occurrence+1);
            String key=prefix+type+"."+occurrence;
            Target target=new Target(element,key);
            targets.add(target);
            target.listener=new InputListener(){
                float lastX;
                float lastY;
                boolean dragging;
                @Override
                public boolean touchDown(InputEvent event,float x,float y,int pointer,arc.input.KeyCode button){
                    if(!editing||pointer!=0)return false;
                    lastX=event.stageX;
                    lastY=event.stageY;
                    dragging=true;
                    return true;
                }
                @Override
                public void touchDragged(InputEvent event,float x,float y,int pointer){
                    if(!editing||!dragging||pointer!=0)return;
                    float dx=event.stageX-lastX;
                    float dy=event.stageY-lastY;
                    target.element.translation.x+=dx;
                    target.element.translation.y+=dy;
                    lastX=event.stageX;
                    lastY=event.stageY;
                }
                @Override
                public void touchUp(InputEvent event,float x,float y,int pointer,arc.input.KeyCode button){
                    if(!dragging)return;
                    dragging=false;
                    save(target);
                }
            };
            element.addListener(target.listener);
        }
    }
    private static void save(Target target){
        Core.settings.put(target.key+".x",Float.valueOf(target.element.translation.x));
        Core.settings.put(target.key+".y",Float.valueOf(target.element.translation.y));
        Core.settings.forceSave();
    }
    private static void stop(boolean save){
        if(!editing)return;
        for(Target target:targets){
            if(save)save(target);
            else target.element.translation.set(target.initialX,target.initialY);
            if(target.listener!=null)target.element.removeListener(target.listener);
        }
        editing=false;
        targets.clear();
    }
    public static void reset(){
        if(editing){
            for(Target target:targets){
                target.element.translation.set(0f,0f);
                if(target.listener!=null)target.element.removeListener(target.listener);
            }
            editing=false;
            targets.clear();
        }else if(!Vars.headless&&Vars.ui!=null&&Vars.ui.hudGroup!=null){
            for(Element element:Vars.ui.hudGroup.getChildren())element.translation.set(0f,0f);
        }
        Seq<String> remove=new Seq<>();
        for(Object raw:Core.settings.keys()){
            String key=String.valueOf(raw);
            if(key.startsWith(prefix)||(key.startsWith(legacyPrefix)&&key.matches("miracle\\.ui\\.\\d+\\.[xy]")))remove.add(key);
        }
        for(String key:remove)Core.settings.remove(key);
        Core.settings.forceSave();
    }
}
