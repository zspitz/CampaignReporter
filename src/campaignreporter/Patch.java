package campaignreporter;

import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.Sector;

public class Patch extends LocatedResource {
    final int tileCount;
    final int uncoveredTileCount;

    public Patch(Sector sector, int x, int y, Item item, int tileCount, int uncoveredTileCount) {
        super(sector, x, y, item);
        this.tileCount = tileCount;
        this.uncoveredTileCount = uncoveredTileCount;
    }

    public Patch(Sector sector, int x, int y, Liquid liquid, int tileCount, int uncoveredTileCount) {
        super(sector, x, y, liquid);
        this.tileCount = tileCount;
        this.uncoveredTileCount = uncoveredTileCount;
    }
}
