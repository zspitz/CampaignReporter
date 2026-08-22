package campaignreporter;

import arc.struct.ObjectMap;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.ctype.ContentType;
import mindustry.ctype.UnlockableContent;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.Sector;
import mindustry.type.SectorPreset;
import java.util.Comparator;
import java.util.Objects;

public class CampaignReporter {
    private static void trimBuilderEOL(StringBuilder builder) {
        if (builder.length() == 0) { return; }
        builder.setLength(builder.length() - 1);
    }

    private static Sector findByName(String sectorName) {
        Objects.requireNonNull(sectorName);

        // TODO this finds by internal name; handle also localized names
        SectorPreset preset = Vars.content.getByName(ContentType.sector, sectorName);
        if (preset == null) { throw new IllegalArgumentException("Unknown sector: " + sectorName); }
        return preset.sector;
    }

    private Seq<ResourceLocation<?>> getResourceLocations(UnlockableContent content, Sector sector) {
        if (!(content instanceof Item) && !(content instanceof Liquid)) {
            throw new IllegalArgumentException("Resource must be an Item or Liquid");
        }

        // TODO complete implementation
        // TODO handle other sectors from game saves
        // TODO Tiles has an internal puddles array, useful for finding water locations?

        // A sector can only be inspected directly when it is the currently
        // loaded world. Vars.world contains the currently loaded sector.
        Sector current = Vars.state.getSector();

        if (current == null) { throw new IllegalStateException("No sector is currently loaded"); }

        if (sector != null && sector != current) {
            throw new IllegalArgumentException("The requested sector is not currently loaded");
        }

        Sector target = current;
        Seq<ResourceLocation<?>> result = new Seq<>();

        // if (content instanceof Item item) {
        //     // --- Cores and launch pads ---

        //     for (CoreBuild core : Vars.state.teams().get(Vars.state.rules().defaultTeam).cores) {
        //         float amount = core.items.get(item);

        //         if (amount > 0) {
        //             result.add(new CollectedItemLocation(item, target, core.tileX(), core.tileY(),
        //             ResourceStatus.CORE,
        //                                                  amount));
        //         }
        //     }

        //     // --- Other buildings that can contain the item ---
        //     //
        //     // Launch pads are buildings, so inspect them separately rather
        //     // than treating every ItemModule as a resource location.

        //     for (Building build : Vars.state.teams().get(Vars.state.rules().defaultTeam).buildings) {
        //         if (build instanceof LaunchPad.LaunchPadBuild pad) {
        //             float amount = pad.items.get(item);

        //             if (amount > 0) {
        //                 result.add(new CollectedItemLocation(item, target, pad.tileX(), pad.tileY(),
        //                                                      ResourceStatus.LAUNCH_PAD, amount));
        //             }
        //         }
        //     }

        //     // --- Uncollected ore ---

        //     for (int x = 0; x < Vars.world.width(); x++) {
        //         for (int y = 0; y < Vars.world.height(); y++) {
        //             Tile tile = Vars.world.tile(x, y);

        //             if (tile == null) continue;

        //             if (tile.drop() == item) { result.add(new UncollectedItemLocation(item, target, x, y, 1)); }
        //         }
        //     }

        // } else {
        //     Liquid liquid = (Liquid)content;

        //     // --- Pumpable liquid ---

        //     for (int x = 0; x < Vars.world.width(); x++) {
        //         for (int y = 0; y < Vars.world.height(); y++) {
        //             Tile tile = Vars.world.tile(x, y);

        //             if (tile == null) continue;

        //             if (tile.floor().liquidDrop == liquid) { result.add(new LiquidLocation(liquid, target, x, y, 1));
        //             }
        //         }
        //     }
        // }

        return result;
    }

    // formatting method for outputting to console
    String formattedLocations(UnlockableContent content, Sector sector) {
        var locations = getResourceLocations(content, sector);
        if (locations.isEmpty()) { return "No locations found."; }

        var firstSector = locations.first().sector;
        boolean singleSector = sector != null || locations.find(location -> location.sector != firstSector) == null;

        var builder = new StringBuilder();

        if (singleSector) {
            // TODO location.amount means different things:
            //  - for collected items, it's the amount in launchpad or core
            //  - for uncollected items, it's the number of tiles
            return locations.toString(
                "\n",
                location
                -> "%d, %d : %s, %d".formatted(location.x, location.y, location.statusText(), location.amount));
        }

        var bySector = new ObjectMap<Sector, Seq<ResourceLocation<?>>>();

        for (var location : locations) {
            var group = bySector.get(location.sector);

            if (group == null) {
                group = new Seq<>();
                bySector.put(location.sector, group);
            }

            group.add(location);
        }

        builder.append("%-30s %12s %12s %16s%n".formatted("Sector", "Launchable", "Core", "Unprocessed"));

        for (var entry : bySector) {
            var locationSector = entry.key;
            var group = entry.value;

            int launchable = 0;
            int core = 0;
            int uncollected = 0;

            // TODO what about in vaults/containers or liquid containers/tanks?
            for (var location : group) {
                if (!(location instanceof CollectedItemLocation collected)) {
                    uncollected += location.amount;
                } else if (collected.status == ResourceStatus.LAUNCH_PAD) {
                    launchable += collected.amount;
                } else if (collected.status == ResourceStatus.CORE) {
                    core += collected.amount;
                }
            }

            builder.append("%-30s %12d %12d %16d%n".formatted(locationSector.name(), launchable, core, uncollected));
        }

        trimBuilderEOL(builder);
        return builder.toString();
    }

    // the whereis overloads return string values; they are intended for use in the
    // console
    public String whereis(Item item, Sector sector) {
        return formattedLocations(item, sector);
    }

    public String whereis(Liquid liquid, Sector sector) {
        return formattedLocations(liquid, sector);
    }

    public String whereis(String name, Sector sector) {
        // TODO this finds by internal name; handle also localized names
        Item item = Vars.content.getByName(ContentType.item, name);
        if (item != null) { return whereis(item, sector); }
        Liquid liquid = Vars.content.getByName(ContentType.liquid, name);
        if (liquid != null) return whereis(liquid, sector);
        throw new IllegalArgumentException("Unknown item or liquid: " + name);
    }

    private Seq<LandingPadData> getLandingPads(Sector sector) {
        return ScanPlanet.byBuilding(sector, LandingPadData::fromBuilding);
    }

    public String landingPads(Sector sector) {
        var landingPads = getLandingPads(sector);
        if (landingPads.isEmpty()) { return "No landing pads."; }

        ObjectMap<Sector, ObjectMap<Item, Seq<LandingPadData>>> groupedWithItem = new ObjectMap<>();
        // when grouping pads by item we can't have a grouping by null, for when the pad has no item set
        // we need a separate object map for that
        ObjectMap<Sector, Seq<LandingPadData>> groupedWithoutItem = new ObjectMap<>();

        for (var pad : landingPads) {
            if (pad.receivedItem == null) {
                var destGroup = groupedWithoutItem.get(pad.sector);
                if (destGroup == null) {
                    destGroup = new Seq<>();
                    groupedWithoutItem.put(pad.sector, destGroup);
                }
                destGroup.add(pad);
                continue;
            }

            var byItem = groupedWithItem.get(pad.sector);
            if (byItem == null) {
                byItem = new ObjectMap<>();
                groupedWithItem.put(pad.sector, byItem);
            }
            var destGroup = byItem.get(pad.receivedItem);
            if (destGroup == null) {
                destGroup = new Seq<>();
                byItem.put(pad.receivedItem, destGroup);
            }
            destGroup.add(pad);
        }

        Seq<String> output = new Seq<>();
        Seq<Sector> sectorKeys = groupedWithItem.keys().toSeq();
        for (var sectorKey : groupedWithoutItem.keys()) { sectorKeys.addUnique(sectorKey); }

        sectorKeys.sort(Comparator.comparing((Sector s) -> s.name()));

        for (var sectorKey : sectorKeys) {
            var withoutItem = groupedWithoutItem.get(sectorKey);
            if (withoutItem != null) {
                var coordinates = withoutItem.toString("; ", pad -> "%d,%d".formatted(pad.x, pad.y));
                output.add("%s (%s)".formatted(sectorKey.name(), coordinates));
            }

            var byItem = groupedWithItem.get(sectorKey);
            if (byItem == null) { continue; }
            Seq<Item> items = byItem.keys().toSeq();
            items.sort(Comparator.comparing(item -> item == null ? "" : item.localizedName));

            for (var item : items) {
                var pads = byItem.get(item);
                pads.sort(Comparator.comparingInt((LandingPadData pad) -> pad.x).thenComparingInt(pad -> pad.y));
                var coordinates = pads.toString("; ", pad -> "%d,%d".formatted(pad.x, pad.y));

                // when there are multiple landing pads in a single sector requesting the same resource, they will all
                // be receiving from all the sources configured to launch to the sector of the landing pads, and they
                // will all have the same cumulative rate. we only need to look at the first pad for a given item to
                // generate the sources and get the rate
                var first = pads.first();
                var sources =
                    first.sources.isEmpty() ? "" : " <- " + first.sources.toString(", ", source -> source.name());
                var rate = first.rate > 0 ? " @ %.0f/m".formatted(first.rate) : "";

                // sector: item @ rate (coords) <- sources
                output.add(
                    "%s: %s%s (%s)%s".formatted(sectorKey.name(), item.localizedName, rate, coordinates, sources));
            }
        }

        return output.toString("\n");
    }

    public String landingPads(String sectorName) {
        return landingPads(findByName(sectorName));
    }

    public String landingPads() {
        return landingPads((Sector)null);
    }

    private Seq<LaunchpadData> getLaunchpads(Sector sector) {
        return ScanPlanet.byBuilding(sector, LaunchpadData::fromBuilding);
    }

    public String launchpads(Sector sector) {
        var launchpads = getLaunchpads(sector);
        if (launchpads.isEmpty()) { return "No launch pads."; }

        ObjectMap<Sector, ObjectMap<Item, Seq<LaunchpadData>>> groupedWithItem = new ObjectMap<>();
        ObjectMap<Sector, Seq<LaunchpadData>> groupedWithoutItem = new ObjectMap<>();

        for (var pad : launchpads) {
            if (pad.launchItem == null) {
                var destGroup = groupedWithoutItem.get(pad.sector);
                if (destGroup == null) {
                    destGroup = new Seq<>();
                    groupedWithoutItem.put(pad.sector, destGroup);
                }
                destGroup.add(pad);
                continue;
            }

            var byItem = groupedWithItem.get(pad.sector);
            if (byItem == null) {
                byItem = new ObjectMap<>();
                groupedWithItem.put(pad.sector, byItem);
            }

            var destGroup = byItem.get(pad.launchItem);
            if (destGroup == null) {
                destGroup = new Seq<>();
                byItem.put(pad.launchItem, destGroup);
            }
            destGroup.add(pad);
        }

        Seq<String> output = new Seq<>();
        Seq<Sector> sectorKeys = groupedWithItem.keys().toSeq();
        for (var sectorKey : groupedWithoutItem.keys()) { sectorKeys.addUnique(sectorKey); }

        sectorKeys.sort(Comparator.comparing(Sector::name));

        for (var sectorKey : sectorKeys) {
            var withoutItem = groupedWithoutItem.get(sectorKey);
            if (withoutItem != null) {
                withoutItem.sort(Comparator.comparingInt((LaunchpadData pad) -> pad.x).thenComparingInt(pad -> pad.y));

                var coordinates = withoutItem.toString("; ", pad -> "%d,%d".formatted(pad.x, pad.y));
                output.add("%s (%s)".formatted(sectorKey.name(), coordinates));
            }

            var byItem = groupedWithItem.get(sectorKey);
            if (byItem == null) { continue; }

            Seq<Item> items = byItem.keys().toSeq();
            items.sort(Comparator.comparing(item -> item.localizedName));

            for (var item : items) {
                var pads = byItem.get(item);
                pads.sort(Comparator.comparingInt((LaunchpadData pad) -> pad.x).thenComparingInt(pad -> pad.y));

                var coordinates = pads.toString("; ", pad -> "%d,%d".formatted(pad.x, pad.y));

                output.add("%s: %s (%s)".formatted(sectorKey.name(), item.localizedName, coordinates));
            }
        }

        return output.toString("\n");
    }

    public String launchpads(String sectorName) {
        return launchpads(findByName(sectorName));
    }

    public String launchpads() {
        return launchpads((Sector)null);
    }

    public void dashboard() {
        // open ui
    }
}
