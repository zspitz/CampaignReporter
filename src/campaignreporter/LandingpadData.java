package campaignreporter;

import java.util.Objects;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.type.Sector;
import mindustry.world.blocks.campaign.LandingPad;

public class LandingpadData extends Location {
    public static final LandingpadData fromBuilding(Building building, Sector parentSector) {
        if (!(building instanceof LandingPad.LandingPadBuild pad)) return null;
        if (pad.team != Vars.state.rules.defaultTeam) return null;
        if (pad.isFake()) return null;

        var sources = new Seq<Sector>();
        float rate = 0;

        if (pad.config != null) {
            for (var source : parentSector.planet.sectors) {
                if (source == parentSector) continue;
                if (!source.hasBase()) continue;
                if (source.info.destination != parentSector) continue;
                if (!source.info.hasExport(pad.config)) continue;

                sources.add(source);
                rate += source.info.getExport(pad.config) * 60f;
            }
        }

        return new LandingpadData(parentSector, pad.tileX(), pad.tileY(), pad.config, sources, rate);
    }

    final Item receivedItem;
    final Seq<Sector> sources;
    final float rate;

    public LandingpadData(Sector parentSector, int x, int y, Item receivedItem, Seq<Sector> sources, float rate) {
        super(parentSector, x, y);
        this.receivedItem = receivedItem;
        this.sources = new Seq<>(Objects.requireNonNull(sources, "sources"));
        this.rate = rate;
    }
}
