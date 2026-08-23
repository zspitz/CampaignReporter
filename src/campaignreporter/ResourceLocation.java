package campaignreporter;

import java.util.Objects;
import mindustry.type.Sector;

@Deprecated
public abstract class ResourceLocation<T> {
    final T resource;
    final Sector sector;
    final int x;
    final int y;
    final float amount;
    final Unit unit;

    public ResourceLocation(T resource, Sector sector, int x, int y, float amount, Unit unit) {
        this.resource = Objects.requireNonNull(resource, "resource");
        this.sector = Objects.requireNonNull(sector, "sector");

        if (x <= 0) throw new IllegalArgumentException("x must be greater than 0");
        if (y <= 0) throw new IllegalArgumentException("y must be greater than 0");
        if (amount <= 0) throw new IllegalArgumentException("amount must be greater than 0");

        this.x = x;
        this.y = y;
        this.amount = amount;
        this.unit = Objects.requireNonNull(unit);
    }

    public abstract String statusText();
}
