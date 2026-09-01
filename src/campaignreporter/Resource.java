package campaignreporter;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import mindustry.type.Item;
import mindustry.type.Liquid;

public final class Resource {
    public static final Resource NONE = new Resource(null, null);

    public static Resource of(Item item) {
        return Resource.of(Objects.requireNonNull(item), null);
    }
    public static Resource ofOrNone(Item item) {
        if (item == null) { return Resource.NONE; }
        return new Resource(item, null);
    }

    public static Resource of(Liquid liquid) {
        return new Resource(null, Objects.requireNonNull(liquid));
    }
    public static Resource ofOrNone(Liquid liquid) {
        if (liquid == null) { return Resource.NONE; }
        return new Resource(null, liquid);
    }

    public static Resource of(Item item, Liquid liquid) {
        if ((item == null) == (liquid == null)) {
            throw new IllegalArgumentException("Exactly one of item or liquid must be specified");
        }
        return new Resource(item, liquid);
    }

    public final Item item;
    public final Liquid liquid;

    private Resource(Item item, Liquid liquid) {
        if (item != null && liquid != null) {
            throw new IllegalArgumentException("Resource cannot contain both Item and Liquid");
        }
        this.item = item;
        this.liquid = liquid;
    }

    public String localizedName() {
        return match(item -> item.localizedName, liquid -> liquid.localizedName, () -> "(NONE)");
    }

    public <T> T match(Function<Item, T> ifItem, Function<Liquid, T> ifLiquid, Supplier<T> defaultVal) {
        if (item != null && ifItem != null) { return ifItem.apply(item); }
        if (liquid != null && ifLiquid != null) { return ifLiquid.apply(liquid); }
        if (defaultVal != null) { return defaultVal.get(); }
        return null;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Resource other)) return false;

        return item == other.item && liquid == other.liquid;
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, liquid);
    }
}
