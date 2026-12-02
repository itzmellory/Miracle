package miracle.util;
import arc.struct.Seq;
import java.util.function.Consumer;
public final class IterationTools {
    private IterationTools() {}
    public static <T> void iterate(Seq<T> values, Consumer<T> action) {
        if (values == null || action == null) return;
        for (T value : values) action.accept(value);
    }
}
