package campaignreporter;

import mindustry.type.Sector;

public class Patch extends LocatedResource {
    int tileCount;
    int uncoveredTileCount;

    public Patch(Sector sector, int x, int y, Resource resource) {
        super(sector, x, y, resource);
        this.tileCount = 0;
        this.uncoveredTileCount = 0;
    }
}
