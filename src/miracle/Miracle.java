package miracle;
import mindustry.mod.Mod;
import miracle.settings.MiracleSettings;
import miracle.schematics.SchematicPanel;
import miracle.schematics.RadialMenu;
import miracle.features.BetterMovement;
import miracle.ui.UIConstructor;
public class Miracle extends Mod{
    @Override
    public void init(){
        MiracleSettings.init();
        SchematicPanel.init();
        RadialMenu.init();
        BetterMovement.init();
        UIConstructor.init();
    }
}
