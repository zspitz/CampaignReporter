package campaignreporter;

import mindustry.type.Item;
import mindustry.type.Sector;

public class Launchable extends LocatedResource {
    final int capacity;
    final int count;
    final float launchCounter;

    public Launchable(Sector sector, int x, int y, Item item, int capacity, int count, float launchCounter) {
        super(sector, x, y, item);
        this.capacity = capacity;
        this.count = count;
        this.launchCounter = launchCounter;
    }
}
