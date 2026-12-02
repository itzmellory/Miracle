package miracle.util;
import java.util.HashMap;
import java.util.Map;
public final class RelativeValue {
    private static final Map<String, Double> resources = new HashMap<>();
    private static final Map<String, Double> units = new HashMap<>();
    static {
        resources.put("copper", 1d / 2.90d);
        resources.put("lead", 1d / 2.90d);
        resources.put("sand", 1d / 3.42d);
        resources.put("coal", 1d / 2.52d);
        resources.put("titanium", 1d / 2.23d);
        resources.put("thorium", 1d / 1.99d);
        double energy = resources.get("coal") / 120d;
        resources.put("energy", energy);
        resources.put("water", energy * 3d);
        resources.put("oil", energy * 12d + resources.get("water") * 0.6d + resources.get("sand") / 15d);
        resources.put("cryo", energy * 5d + resources.get("water") + resources.get("titanium") / 24d);
        resources.put("graphite", resources.get("coal") * 1.7d);
        resources.put("silicon", resources.get("sand") * 2d + resources.get("coal") + energy * 20d);
        resources.put("metaglass", resources.get("sand") + resources.get("lead") + energy * 30d);
        resources.put("plastanium", resources.get("titanium") * 2d + energy * 180d + resources.get("oil") * 15d);
        resources.put("phase-fabric", resources.get("sand") * 10d + resources.get("thorium") * 4d + energy * 600d);
        resources.put("surge-alloy", resources.get("silicon") * 3d + resources.get("titanium") * 2d + resources.get("copper") * 7d + energy * 192d);
        double second = resources.get("silicon") * 40d + resources.get("graphite") * 40d + energy * 1800d;
        double third = second + resources.get("silicon") * 130d + resources.get("titanium") * 80d + resources.get("metaglass") * 40d + energy * 10800d;
        double fourth = third + resources.get("silicon") * 850d + resources.get("titanium") * 750d + resources.get("plastanium") * 650d + resources.get("cryo") * 5400d + energy * 70200d;
        double fifth = fourth + resources.get("silicon") * 1000d + resources.get("plastanium") * 600d + resources.get("surge-alloy") * 500d + resources.get("phase-fabric") * 350d + resources.get("cryo") * 43200d + energy * 360000d;
        addUnit("alpha", 1); addUnit("beta", 2); addUnit("gamma", 3);
        addUnit("dagger", cost("silicon",10)+cost("lead",10)+energy*1080);
        addUnit("nova", cost("silicon",30)+cost("lead",20)+cost("titanium",20)+energy*2880);
        addUnit("crawler", cost("coal",20)+cost("silicon",10)+energy*864);
        addUnit("flare", cost("silicon",15)+energy*1080);
        addUnit("mono", cost("silicon",30)+cost("lead",15)+energy*2520);
        addUnit("risso", cost("silicon",20)+cost("metaglass",35)+energy*3240);
        addUnit("retusa", cost("silicon",15)+cost("metaglass",25)+cost("titanium",20)+energy*3600);
        String[] bases = {"dagger","dagger","dagger","dagger","nova","nova","nova","nova","crawler","crawler","crawler","crawler","flare","flare","flare","flare","mono","mono","mono","mono","risso","risso","risso","risso","retusa","retusa","retusa","retusa"};
        String[] names = {"mace","fortress","scepter","reign","pulsar","quasar","vela","corvus","atrax","spiroct","arkyid","toxopid","horizon","zenith","antumbra","eclipse","poly","mega","quad","oct","minke","bryde","sei","omura","oxynoe","cyerce","aegires","navanax"};
        double[] tiers = {second,third,fourth,fifth,second,third,fourth,fifth,second,third,fourth,fifth,second,third,fourth,fifth,second,third,fourth,fifth,second,third,fourth,fifth,second,third,fourth,fifth};
        for (int i=0;i<names.length;i++) units.put(names[i], units.getOrDefault(bases[i],0d)+tiers[i]);
    }
    private RelativeValue() {}
    private static double cost(String name, double amount) { return resources.getOrDefault(name,0d)*amount; }
    private static void addUnit(String name,double value) { units.put(name,value); }
    public static double getResourceValue(String name) { return resources.getOrDefault(name,0d); }
    public static double getUnitValue(String name) { return units.getOrDefault(name,0d); }
          }
