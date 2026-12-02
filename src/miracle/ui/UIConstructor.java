package miracle.ui;
import arc.Core;
import arc.scene.Element;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.ui.dialogs.BaseDialog;
public class UIConstructor {
    private static boolean editing;
    private static final Seq<Element> targets=new Seq<>();
    private UIConstructor() {}
    public static void open() {
        BaseDialog dialog=new BaseDialog("UI Constructor");
        dialog.addCloseButton();
        dialog.cont.add("Drag top-level HUD elements to reposition them.").left().row();
        dialog.cont.button("Enable drag mode",()->start()).size(220f,44f).row();
        dialog.cont.button("Save positions",()->stop(true)).size(220f,44f).row();
        dialog.cont.button("Cancel",()->stop(false)).size(220f,44f).row();
        dialog.cont.button("Reset positions",()->reset()).size(220f,44f);
        dialog.show();
    }
    private static void start() {
        if(editing||Vars.headless||Vars.ui.hudGroup==null) return;
        editing=true;targets.clear();
        int index=0;
        for(Element element:Vars.ui.hudGroup.getChildren()) {
            final int id=index++;
            targets.add(element);
            element.addListener(new InputListener() {
                float lastX,lastY;
                @Override
                public boolean touchDown(InputEvent event,float x,float y,int pointer,arc.input.KeyCode button) {
                    if(!editing||pointer!=0) return false;
                    lastX=x;lastY=y;return true;
                }
                @Override
                public void touchDragged(InputEvent event,float x,float y,int pointer) {
                    if(!editing||pointer!=0) return;
                    element.moveBy(x-lastX,y-lastY);
                }
            });
            float sx=Core.settings.getFloat("miracle.ui."+id+".x",Float.NaN);
            float sy=Core.settings.getFloat("miracle.ui."+id+".y",Float.NaN);
            if(!Float.isNaN(sx)&&!Float.isNaN(sy)) element.setPosition(sx,sy);
        }
    }
    private static void stop(boolean save) {
        if(!editing) return;
        if(save) {
            for(int i=0;i<targets.size;i++) {
                Element element=targets.get(i);
                Core.settings.put("miracle.ui."+i+".x",element.x);
                Core.settings.put("miracle.ui."+i+".y",element.y);
            }
            Core.settings.forceSave();
        }
        editing=false;targets.clear();
    }
    public static void reset() {
        for(int i=0;i<500;i++) {
            Core.settings.remove("miracle.ui."+i+".x");
            Core.settings.remove("miracle.ui."+i+".y");
        }
        Core.settings.forceSave();
    }
}
