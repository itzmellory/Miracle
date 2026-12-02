package miracle.features;
import arc.Core;
import arc.Events;
import arc.math.Mathf;
import mindustry.Vars;
import mindustry.game.EventType.Trigger;
import mindustry.input.Binding;
import miracle.settings.MiracleSettings;
import java.lang.reflect.Field;
public class BetterMovement{
    private BetterMovement(){}
    public static void init(){
        Events.run(Trigger.update,()->{
            if(!gameReady())return;
            var unit=Vars.player.unit();
            if(MiracleSettings.bool("euvi-move-instastop",false)){
                unit.type.strafePenalty=1f;
                unit.type.accel=9999f;
            }
            if(MiracleSettings.bool("euvi-move-nocoll",false))disablePlayerCollision(unit);
            if(MiracleSettings.bool("euvi-move-snap",false)){
                float x=Core.input.axis(Binding.moveX);
                float y=Core.input.axis(Binding.moveY);
                if(x!=0f||y!=0f)unit.rotation=snap90(Mathf.angle(x,y));
            }
        });
        Events.run(Trigger.afterGameUpdate,()->{
            if(!gameReady()||!MiracleSettings.bool("euvi-move-instastop",false))return;
            var unit=Vars.player.unit();
            if(unit==null)return;
            if(Core.input.axis(Binding.moveX)==0f&&Core.input.axis(Binding.moveY)==0f)unit.vel.setZero();
        });
    }
    private static boolean gameReady(){
        return Vars.state!=null&&Vars.state.isGame()&&!Vars.state.isMenu()&&Vars.player!=null&&!Vars.player.dead()&&Vars.player.unit()!=null&&Vars.player.unit().type!=null;
    }
    private static float snap90(float angle){
        float snapped=Math.round(angle/90f)*90f;
        if(snapped>=360f)snapped-=360f;
        if(snapped<0f)snapped+=360f;
        return snapped;
    }
    private static Field findField(Object object,String name){
        Class<?> type=object.getClass();
        while(type!=null){
            try{
                Field field=type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }catch(ReflectiveOperationException ignored){type=type.getSuperclass();}
        }
        return null;
    }
    private static void disablePlayerCollision(mindustry.gen.Unit unit){
        try{
            unit.type.physics=false;
            Object physics=Vars.unitPhysics;
            if(physics==null)return;
            Field refsField=findField(physics,"refs");
            Field physicsField=findField(physics,"physics");
            if(refsField==null||physicsField==null)return;
            Object refsObject=refsField.get(physics);
            if(!(refsObject instanceof arc.struct.Seq<?> refs))return;
            Object layers=physicsField.get(physics);
            for(int i=0;i<refs.size;i++){
                Object ref=refs.get(i);
                if(ref==null)continue;
                try{
                    Field entityField=ref.getClass().getField("entity");
                    if(entityField.get(ref)!=unit)continue;
                    Object body=ref.getClass().getField("body").get(ref);
                    int lastLayer=ref.getClass().getField("lastLayer").getInt(ref);
                    if(layers!=null&&layers.getClass().isArray()&&lastLayer>=0&&lastLayer<java.lang.reflect.Array.getLength(layers)){
                        Object layer=java.lang.reflect.Array.get(layers,lastLayer);
                        if(layer instanceof arc.struct.Seq<?> seq)((arc.struct.Seq)seq).remove(body);
                        else if(layer!=null)layer.getClass().getMethod("remove",Object.class).invoke(layer,body);
                    }
                    refs.remove(i);
                    Field hasRef=findField(unit,"hasPhysicsRef");
                    if(hasRef!=null)hasRef.setBoolean(unit,false);
                    return;
                }catch(Throwable ignored){}
            }
        }catch(Throwable ignored){}
    }
}
