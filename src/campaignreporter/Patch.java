package campaignreporter;

import mindustry.type.Sector;

public class Patch extends LocatedResource {
    // TODO instead of "uncovered", what we're really interested in is "undrilled/unpumped": tiles without a drill or
    // mine on them, depending on the resource type
    int tileCount;
    int uncoveredTileCount;

    public Patch(Sector sector, int x, int y, Resource resource) {
        super(sector, x, y, resource);
        this.tileCount = 0;
        this.uncoveredTileCount = 0;
    }
}
