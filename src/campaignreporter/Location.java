package campaignreporter;

import java.util.Objects;
import mindustry.type.Sector;

public abstract class Location {
    final Sector sector;
    final int x;
    final int y;

    protected Location(Sector sector, int x, int y) {
        this.sector = Objects.requireNonNull(sector);
        this.x = x;
        this.y = y;
    }
}
