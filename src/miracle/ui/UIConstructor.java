package miracle.ui;
import arc.Core;
import arc.graphics.g2d.Batch;
import arc.scene.Element;
import arc.scene.Group;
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
    private static final Seq<Preview> previews=new Seq<>();
    private static boolean editing;
    private static float scale=1f;
    private static BaseDialog dialog;
    private static final class Preview extends Element{
        final Element source;
        final String key;
        final float sourceX;
        final float sourceY;
        final float sourceWidth;
        final float sourceHeight;
        final float sourceScaleX;
        final float sourceScaleY;
        final float initialTranslationX;
        final float initialTranslationY;
        final boolean wasVisible;
        float offsetX;
        float offsetY;
        float previewTranslationX;
        float previewTranslationY;
        Preview(Element source,String key,float scale){
            this.source=source;
            this.key=key;
            sourceX=source.getX();
            sourceY=source.getY();
            sourceWidth=source.getWidth();
            sourceHeight=source.getHeight();
            sourceScaleX=source.getScaleX();
            sourceScaleY=source.getScaleY();
            initialTranslationX=source.translation.x;
            initialTranslationY=source.translation.y;
            previewTranslationX=initialTranslationX*scale;
            previewTranslationY=initialTranslationY*scale;
            wasVisible=source.isVisible();
            setPosition(sourceX*scale,sourceY*scale);
            setSize(Math.max(18f,sourceWidth*scale),Math.max(18f,sourceHeight*scale));
            source.setVisible(false);
            addListener(new InputListener(){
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
                    if(!dragging||pointer!=0)return;
                    float dx=(event.stageX-lastX);
                    float dy=(event.stageY-lastY);
                    moveBy(dx,dy);
                    previewTranslationX+=dx;
                    previewTranslationY+=dy;
                    lastX=event.stageX;
                    lastY=event.stageY;
                }
                @Override
                public void touchUp(InputEvent event,float x,float y,int pointer,arc.input.KeyCode button){
                    dragging=false;
                }
            });
        }
        @Override
        public void draw(Batch batch,float parentAlpha){
            if(!editing||!wasVisible)return;
            float oldX=source.getX();
            float oldY=source.getY();
            float oldScaleX=source.getScaleX();
            float oldScaleY=source.getScaleY();
            float oldTranslationX=source.translation.x;
            float oldTranslationY=source.translation.y;
            source.setPosition(getX(),getY());
            source.setScale(oldScaleX*scale,oldScaleY*scale);
            source.translation.set(previewTranslationX,previewTranslationY);
            source.draw(batch,parentAlpha);
            source.setPosition(oldX,oldY);
            source.setScale(oldScaleX,oldScaleY);
            source.translation.set(oldTranslationX,oldTranslationY);
        }
        void restore(){
            source.setVisible(wasVisible);
        }
    }
    private UIConstructor(){}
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
        if(editing||Vars.headless||Vars.ui==null||Vars.ui.hudGroup==null)return;
        applySavedPositions();
        scale=Math.min(760f/Math.max(1f,Core.graphics.getWidth()),420f/Math.max(1f,Core.graphics.getHeight()));
        editing=true;
        previews.clear();
        Group workspace=new Group();
        workspace.setSize(Core.graphics.getWidth()*scale,Core.graphics.getHeight()*scale);
        Map<String,Integer> occurrences=new HashMap<>();
        for(Element element:Vars.ui.hudGroup.getChildren()){
            if(element==null)continue;
            String type=element.getClass().getName().replaceAll("[^A-Za-z0-9_.-]","_");
            int occurrence=occurrences.getOrDefault(type,0);
            occurrences.put(type,occurrence+1);
            Preview preview=new Preview(element,prefix+type+"."+occurrence,scale);
            previews.add(preview);
            workspace.addChild(preview);
        }
        dialog=new BaseDialog("UI Constructor");
        dialog.cont.add("Перетаскивай элементы в рабочей области. Изменения применятся только после сохранения.").wrap().width(760f).pad(6f).row();
        dialog.cont.add(workspace).size(workspace.getWidth(),workspace.getHeight()).pad(6f).row();
        dialog.cont.button("Сохранить",()->{finish(true);dialog.hide();}).size(180f,44f).pad(5f);
        dialog.cont.button("Отмена",()->{finish(false);dialog.hide();}).size(180f,44f).pad(5f);
        dialog.hidden(()->{if(editing)finish(false);});
        dialog.show();
    }
    private static void finish(boolean save){
        if(!editing)return;
        for(Preview preview:previews){
            if(save){
                float x=preview.previewTranslationX/scale;
                float y=preview.previewTranslationY/scale;
                preview.source.translation.set(x,y);
                Core.settings.put(preview.key+".x",Float.valueOf(x));
                Core.settings.put(preview.key+".y",Float.valueOf(y));
            }
            preview.restore();
        }
        if(save)Core.settings.forceSave();
        editing=false;
        previews.clear();
    }
    public static void reset(){
        if(editing)finish(false);
        if(Vars.headless||Vars.ui==null||Vars.ui.hudGroup==null)return;
        for(Element element:Vars.ui.hudGroup.getChildren())element.translation.set(0f,0f);
        Seq<String> remove=new Seq<>();
        for(Object raw:Core.settings.keys()){
            String key=String.valueOf(raw);
            if(key.startsWith(prefix)||(key.startsWith(legacyPrefix)&&key.matches("miracle\\.ui\\.\\d+\\.[xy]")))remove.add(key);
        }
        for(String key:remove)Core.settings.remove(key);
        Core.settings.forceSave();
    }
}
