package campaignreporter;

import java.util.function.Supplier;
import arc.struct.ObjectMap;

public final class Util {
    public static <K, V> V getOrPut(ObjectMap<K, V> map, K key, Supplier<V> factory) {
        var value = map.get(key);
        if (value == null) {
            value = factory.get();
            map.put(key, value);
        }
        return value;
    }
}
