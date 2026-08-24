package campaignreporter;

import arc.struct.Seq;
import mindustry.type.Sector;

public record SectorResouceGroup(Sector sector, Resource resource, Seq<Launchable> launchable, Seq<Stored> stored,
                                 Stored core, Seq<Patch> patches) {}
