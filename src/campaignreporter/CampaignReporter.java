package campaignreporter;

import arc.struct.ObjectMap;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.ctype.ContentType;
import mindustry.ctype.UnlockableContent;
import mindustry.gen.Groups;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.Sector;
import mindustry.type.SectorPreset;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Comparator;
import mindustry.io.SaveIO;
import mindustry.io.SaveVersion;

public class CampaignReporter {
    private static void trimBuilderEOL(StringBuilder builder) {
        if (builder.length() == 0) { return; }
        builder.setLength(builder.length() - 1);
    }

    private static void skipRegion(DataInputStream stream) throws IOException {
        int remaining = stream.readInt();
        byte[] buffer = new byte[8192];

        while (remaining > 0) {
            int read = stream.read(buffer, 0, Math.min(buffer.length, remaining));
            if (read < 0) { throw new IOException("Unexpected end of save file"); }

            remaining -= read;
        }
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

    private final SaveInspectionWorld inspectionWorld = new SaveInspectionWorld();

    private Seq<LandingPadData> getLandingPads(Sector sector) {
        var result = new Seq<LandingPadData>();

        var currentSector = Vars.state.getSector();

        // get landing pads in current sector by iterating over Groups.build; produce LandingPadData instances
        if (sector == null || sector == currentSector) {
            Groups.build.each(build -> {
                var data = LandingPadData.fromBuilding(build, currentSector);
                if (data == null) return;
                result.add(data);
            });
        }

        // get landing pads in the non-current sectors by loading them into a custom world; produce LandingPadData
        // instances
        if (sector == null || sector != currentSector) {
            var savedSectors = sector == null ? currentSector.planet.sectors : Seq.with(sector);

            savedSectors.each(s -> {
                if (s == currentSector) return;
                if (!s.hasBase() || s.save == null) return;

                var realWorld = Vars.world;
                Vars.world = inspectionWorld;
                var context = inspectionWorld.makeSectorContext(s);

                try (var stream = SaveIO.getStream(s.save.file)) {
                    SaveIO.readHeader(stream);

                    int version = stream.readInt();
                    SaveVersion saveVersion = SaveIO.versions.get(version);

                    if (saveVersion == null) { throw new IOException("Unknown save version: " + version); }

                    // Skip meta region.
                    skipRegion(stream);

                    // Save versions >= 12 have a data-patches region.
                    if (version >= 12) { skipRegion(stream); }

                    // Read the content mapping. This is required because block IDs in
                    // the save are mapped through the names stored in this region.
                    int contentLength = stream.readInt();
                    byte[] contentData = new byte[contentLength];
                    stream.readFully(contentData);

                    saveVersion.readContentHeader(new DataInputStream(new ByteArrayInputStream(contentData)));

                    // Read the map region into memory, then let SaveVersion deserialize it.
                    int mapLength = stream.readInt();
                    byte[] mapData = new byte[mapLength];
                    stream.readFully(mapData);

                    saveVersion.readMap(new DataInputStream(new ByteArrayInputStream(mapData)), context);

                    // The save has now populated inspectionWorld with its buildings.
                    inspectionWorld.tiles.each((x, y) -> {
                        var tile = inspectionWorld.tile(x, y);

                        if (!tile.isCenter()) return;
                        var data = LandingPadData.fromBuilding(tile.build, s);
                        if (data == null) return;
                        result.add(data);
                    });

                } catch (IOException e) {
                    throw new RuntimeException("Failed to inspect sector save: " + s, e);
                } finally { Vars.world = realWorld; }
            });
        }

        return result;
    }

    public String landingPads(Sector sector) {
        var landingPads = getLandingPads(sector);
        if (landingPads.isEmpty()) { return "No landing pads."; }

        ObjectMap<Sector, ObjectMap<Item, Seq<LandingPadData>>> groupedWithItem = new ObjectMap<>();
        // when grouping pads by item we can't have a grouping by null, for when the pad has no item set
        // we need a separate object map for that
        ObjectMap<Sector, Seq<LandingPadData>> groupedWithoutItem = new ObjectMap<>();

        for (var pad : landingPads) {
            if (pad.item == null) {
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
            var destGroup = byItem.get(pad.item);
            if (destGroup == null) {
                destGroup = new Seq<>();
                byItem.put(pad.item, destGroup);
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

                // when there are multiple landing pads requesting the same resource, they will all be receiving from
                // all the sources configured to launch to the sector of the landing pads. we only need to look at the
                // first pad for a given item to generate the sources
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
        // TODO this finds by internal name; handle also localized names
        SectorPreset preset = Vars.content.getByName(ContentType.sector, sectorName);
        if (preset == null) { throw new IllegalArgumentException("Unknown sector: " + sectorName); }
        return landingPads(preset.sector);
    }

    public String landingPads() {
        return landingPads((Sector)null);
    }

    public void dashboard() {
        // open ui
    }
}
