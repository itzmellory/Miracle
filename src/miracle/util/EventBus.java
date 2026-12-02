package miracle.util;
import arc.struct.Seq;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
public final class EventBus {
    public static final String SCHEMATIC_SELECTION_PRESSED = "schematic-selection-pressed";
    public static final String SCHEMATIC_SELECTION_ENDED = "schematic-selection-ended";
    private static final Map<String, Seq<Consumer<Object[]>>> listeners = new HashMap<>();
    private EventBus() {}
    public static void on(String event, Consumer<Object[]> listener) {
        if (event == null || listener == null) throw new IllegalArgumentException("Event and listener are required");
        listeners.computeIfAbsent(event, key -> new Seq<>()).add(listener);
    }
    public static void once(String event, Consumer<Object[]> listener) {
        Consumer<Object[]>[] wrapper = new Consumer[1];
        wrapper[0] = args -> {
            off(event, wrapper[0]);
            listener.accept(args);
        };
        on(event, wrapper[0]);
    }
    public static void off(String event, Consumer<Object[]> listener) {
        Seq<Consumer<Object[]>> values = listeners.get(event);
        if (values != null) values.remove(listener);
    }
    public static void emit(String event, Object... args) {
        Seq<Consumer<Object[]>> values = listeners.get(event);
        if (values == null) return;
        for (Consumer<Object[]> listener : values.copy()) listener.accept(args);
    }
}
