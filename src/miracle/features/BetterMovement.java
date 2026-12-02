package miracle.features;
import arc.Events;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.game.EventType.Trigger;
import mindustry.input.Binding;
import miracle.settings.MiracleSettings;
public class BetterMovement {
    private static float oldAccel=-1f;
    private static float oldStrafe=-1f;
    private BetterMovement() {}
    public static void init() {
        Events.run(Trigger.update, () -> {
            if(Vars.state==null||!Vars.state.isGame()||Vars.state.isMenu()||Vars.player==null||Vars.player.dead()) return;
            var unit=Vars.player.unit();
            if(unit==null||unit.type==null) return;
            if(MiracleSettings.bool("move-snap",false)) {
                float x=arc.Core.input.axis(Binding.moveX),y=arc.Core.input.axis(Binding.moveY);
                if(x!=0f||y!=0f) unit.rotation=Mathf.round(Mathf.angle(x,y)/90f)*90f;
            }
            if(MiracleSettings.bool("move-instant-stop",false)) {
                if(oldAccel<0f) { oldAccel=unit.type.accel; oldStrafe=unit.type.strafePenalty; }
                unit.type.accel=9999f;
                unit.type.strafePenalty=1f;
                if(arc.Core.input.axis(Binding.moveX)==0f&&arc.Core.input.axis(Binding.moveY)==0f) unit.vel.setZero();
            } else if(oldAccel>=0f) {
                unit.type.accel=oldAccel;
                unit.type.strafePenalty=oldStrafe;
                oldAccel=-1f;
                oldStrafe=-1f;
            }
        });
    }
}
