package campaignreporter;

import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.Sector;

public abstract class LocatedResource extends Location {
    final Resource resource;

    protected LocatedResource(Sector sector, int x, int y, Item item) {
        this(sector, x, y, item, null);
    }

    protected LocatedResource(Sector sector, int x, int y, Liquid liquid) {
        this(sector, x, y, null, liquid);
    }
    private LocatedResource(Sector sector, int x, int y, Item item, Liquid liquid) {
        this(sector, x, y, Resource.of(item, liquid));
    }

    protected LocatedResource(Sector sector, int x, int y, Resource resource) {
        super(sector, x, y);
        this.resource = resource;
    }
}
