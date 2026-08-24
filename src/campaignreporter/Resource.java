package campaignreporter;

import java.util.Objects;
import mindustry.type.Item;
import mindustry.type.Liquid;

public record Resource(Item item, Liquid liquid) {
    public static final Resource NONE = new Resource(null, null);

    public static Resource of(Item item) {
        return new Resource(Objects.requireNonNull(item), null);
    }

    public static Resource of(Liquid liquid) {
        return new Resource(null, Objects.requireNonNull(liquid));
    }

    public static Resource of(Item item, Liquid liquid) {
        if ((item == null) == (liquid == null)) {
            throw new IllegalArgumentException("Exactly one of item or liquid must be specified");
        }
        return new Resource(item, liquid);
    }

    public Resource {
        if (item != null && liquid != null) {
            throw new IllegalArgumentException("Resource cannot contain both Item and Liquid");
        }
    }

    public String localizedName() {
        return item != null ? item.localizedName : liquid != null ? liquid.localizedName : "(NONE)";
    }
}
