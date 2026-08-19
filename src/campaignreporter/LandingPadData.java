package campaignreporter;

import java.util.Objects;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.type.Sector;
import mindustry.world.blocks.campaign.LandingPad;

public class LandingPadData {
    public static final LandingPadData fromBuilding(Building building, Sector parentSector) {
        if (!(building instanceof LandingPad.LandingPadBuild pad)) return null;
        if (pad.config == null) return null;
        if (pad.team != Vars.state.rules.defaultTeam) return null;
        if (pad.isFake()) return null;

        var sources = new Seq<Sector>();
        float rate = 0;

        for (var source : parentSector.planet.sectors) {
            if (source == parentSector) continue;
            if (!source.hasBase()) continue;
            if (source.info.destination != parentSector) continue;
            if (!source.info.hasExport(pad.config)) continue;

            sources.add(source);
            rate += source.info.getExport(pad.config) * 60f;
        }

        // Only report pads that actually have at least one source.
        if (sources.isEmpty()) return null;

        return new LandingPadData(parentSector, pad.tileX(), pad.tileY(), pad.config, sources, rate);
    }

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
