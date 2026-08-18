package campaignreporter;

import java.util.Objects;
import arc.struct.Seq;
import mindustry.type.Item;
import mindustry.type.Sector;

public class LandingPadData {
    final Sector sector;
    final int x;
    final int y;
    final Item item;
    final Seq<Sector> sources;
    final float rate;

    public LandingPadData(Sector sector, int x, int y, Item item, Seq<Sector> sources, float rate) {
        this.sector = Objects.requireNonNull(sector, "sector");
        this.x = x;
        this.y = y;
        this.item = Objects.requireNonNull(item, "item");
        this.sources = new Seq<>(Objects.requireNonNull(sources, "sources"));
        this.rate = rate;
    }
}
