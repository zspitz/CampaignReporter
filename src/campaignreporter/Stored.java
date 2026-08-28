package campaignreporter;

import mindustry.type.Item;
import mindustry.type.Sector;

public class Stored extends LocatedResource {
    int amount;

    public Stored(Sector sector, int x, int y, Item item) {
        this(sector, x, y, item, 0);
    }

    public Stored(Sector sector, int x, int y, Item item, int amount) {
        super(sector, x, y, item);
        this.amount = amount;
    }
}
