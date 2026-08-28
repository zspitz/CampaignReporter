package campaignreporter;

import arc.struct.Seq;
import mindustry.type.Sector;

// This cannot be a record because core must be mutable
public class SectorResourceGroup {
    public final Sector sector;
    public final Resource resource;
    public final Seq<Launchable> launchable;
    public final Seq<Stored> stored;
    public Stored core;
    public final Seq<Patch> patches;

    public SectorResourceGroup(Sector sector, Resource resource) {
        this.sector = sector;
        this.resource = resource;
        this.launchable = new Seq<>();
        this.stored = new Seq<>();
        this.core = null;
        this.patches = new Seq<>();
    }
}
