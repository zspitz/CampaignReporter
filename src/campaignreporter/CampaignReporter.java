package campaignreporter;

import arc.struct.ObjectMap;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.ctype.ContentType;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.Sector;
import mindustry.type.SectorPreset;
import mindustry.world.Tile;
import mindustry.world.blocks.campaign.LaunchPad.LaunchPadBuild;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;
import mindustry.world.blocks.storage.StorageBlock.StorageBuild;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public class CampaignReporter {
    // private static void trimBuilderEOL(StringBuilder builder) {
    //     if (builder.length() == 0) { return; }
    //     builder.setLength(builder.length() - 1);
    // }

    private static Sector findByName(String sectorName) {
        Objects.requireNonNull(sectorName);
        if (sectorName.isEmpty() || sectorName.isBlank()) {
            throw new IllegalArgumentException("Can't find sector with an empty or whitespace string");
        }

        // internal name
        SectorPreset preset = Vars.content.getByName(ContentType.sector, sectorName);
        if (preset != null) { return preset.sector; }

        // localized name
        for (SectorPreset candidate : Vars.content.sectors()) {
            if (candidate.localizedName.equalsIgnoreCase(sectorName)) { return candidate.sector; }
        }

        throw new IllegalArgumentException("Unknown sector: " + sectorName);
    }

    private static final int[][] adjacentDeltas = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    // TODO consider separating the sector iteration from the tile iteration
    private ObjectMap<Sector, ObjectMap<Resource, SectorResourceGroup>> getSectorResourceGroups(Sector sector) {
        ObjectMap<Sector, ObjectMap<Resource, SectorResourceGroup>> bySector = new ObjectMap<>();

        Vars.state.getPlanet().sectors.forEach(s -> {
            if (sector != null & s != sector) { return; }

            // TODO does it make more sense to have the tile as the key of the outer ObjectMap?
            ObjectMap<Resource, ObjectMap<Tile, Patch>> visited = new ObjectMap<>();

            ObjectSet<Tile> covered = new ObjectSet<>();
            ScanPlanet.forEachBuilding(s, (build, parentSector) -> {
                build.block.iterateTaken(build.tileX(), build.tileY(), (x, y) -> {
                    var tile = Vars.world.tile(x, y);
                    if (tile != null) { covered.add(tile); }
                });
            });

            ScanPlanet.forEachTile(s, (tile, parentSector) -> {
                var byResource = Util.getOrPut(bySector, parentSector, ObjectMap::new);

                Function<Resource, SectorResourceGroup> resourceToGroup = resource
                    -> Util.getOrPut(byResource, resource, () -> new SectorResourceGroup(parentSector, resource));
                Function<Item, SectorResourceGroup> itemToGroup =
                    item -> resourceToGroup.apply(Resource.ofOrNone(item));
                Function<Liquid, SectorResourceGroup> liquidToGroup =
                    liquid -> resourceToGroup.apply(Resource.ofOrNone(liquid));

                Consumer<Resource> parseResourcePatch = resource -> {
                    if (resource == Resource.NONE) { return; }

                    var visitedByResource = Util.getOrPut(visited, resource, ObjectMap::new);
                    if (visitedByResource.containsKey(tile)) { return; }

                    var patch = new Patch(parentSector, tile.x, tile.y, resource);
                    var queue = new Seq<Tile>();
                    queue.add(tile);

                    while (!queue.isEmpty()) {
                        var current = queue.pop();
                        if (visitedByResource.containsKey(current)) { continue; }

                        boolean matches = resource.match(item
                                                         -> current.drop() == item,
                                                         liquid -> current.floor().liquidDrop == liquid, () -> false);

                        visitedByResource.put(current, matches ? patch : null);

                        if (!matches) { continue; }

                        patch.tileCount++;

                        for (var direction : adjacentDeltas) {
                            var adjacent = current.nearby(direction[0], direction[1]);
                            if (adjacent != null && !visitedByResource.containsKey(adjacent)) { queue.add(adjacent); }
                        }

                        if (!covered.contains(current)) { patch.uncoveredTileCount++; }
                    }

                    resourceToGroup.apply(resource).patches.add(patch);
                };

                var build = tile.build;
                if (tile.isCenter() && build != null && build.team == Vars.state.rules.defaultTeam) {
                    // how much launchable in this tile? Single resource
                    if (build instanceof LaunchPadBuild pad && pad.items.total() > 0) {
                        var item = pad.items.first();
                        var group = itemToGroup.apply(item);
                        group.launchable.add(new Launchable(parentSector, tile.x, tile.y, item, pad.block.itemCapacity,
                                                            pad.items.total(), pad.launchCounter));
                    }

                    if (build.items != null && (build instanceof CoreBuild || build instanceof StorageBuild)) {
                        var core = build instanceof CoreBuild core1        ? core1
                                   : build instanceof StorageBuild storage ? storage.linkedCore
                                                                           : null;
                        build.items.each((item, amount) -> {
                            if (amount <= 0) { return; }
                            var group = itemToGroup.apply(item);
                            if (core != null) {
                                if (group.core == null) {
                                    group.core = new Stored(parentSector, core.tileX(), core.tileY(), item);
                                }
                                group.core.amount += amount;
                            } else {
                                group.stored.add(new Stored(parentSector, tile.x, tile.y, item, amount));
                            }
                        });
                    }
                }

                parseResourcePatch.accept(Resource.ofOrNone(tile.drop()));
                parseResourcePatch.accept(Resource.ofOrNone(tile.floor().liquidDrop));
            });
        });

        return bySector;
    }

    // private Seq<ResourceLocation<?>> getResourceLocations(UnlockableContent content, Sector sector) {
    //     if (!(content instanceof Item) && !(content instanceof Liquid)) {
    //         throw new IllegalArgumentException("Resource must be an Item or Liquid");
    //     }

    //     // TODO complete implementation
    //     // TODO handle other sectors from game saves
    //     // TODO Tiles has an internal puddles array, useful for finding water locations?

    //     // A sector can only be inspected directly when it is the currently
    //     // loaded world. Vars.world contains the currently loaded sector.
    //     Sector current = Vars.state.getSector();

    //     if (current == null) { throw new IllegalStateException("No sector is currently loaded"); }

    //     if (sector != null && sector != current) {
    //         throw new IllegalArgumentException("The requested sector is not currently loaded");
    //     }

    //     Sector target = current;
    //     Seq<ResourceLocation<?>> result = new Seq<>();

    //     // if (content instanceof Item item) {
    //     //     // --- Cores and launch pads ---

    //     //     for (CoreBuild core : Vars.state.teams().get(Vars.state.rules().defaultTeam).cores) {
    //     //         float amount = core.items.get(item);

    //     //         if (amount > 0) {
    //     //             result.add(new CollectedItemLocation(item, target, core.tileX(), core.tileY(),
    //     //             ResourceStatus.CORE,
    //     //                                                  amount));
    //     //         }
    //     //     }

    //     //     // --- Other buildings that can contain the item ---
    //     //     //
    //     //     // Launch pads are buildings, so inspect them separately rather
    //     //     // than treating every ItemModule as a resource location.

    //     //     for (Building build : Vars.state.teams().get(Vars.state.rules().defaultTeam).buildings) {
    //     //         if (build instanceof LaunchPad.LaunchPadBuild pad) {
    //     //             float amount = pad.items.get(item);

    //     //             if (amount > 0) {
    //     //                 result.add(new CollectedItemLocation(item, target, pad.tileX(), pad.tileY(),
    //     //                                                      ResourceStatus.LAUNCH_PAD, amount));
    //     //             }
    //     //         }
    //     //     }

    //     //     // --- Uncollected ore ---

    //     //     for (int x = 0; x < Vars.world.width(); x++) {
    //     //         for (int y = 0; y < Vars.world.height(); y++) {
    //     //             Tile tile = Vars.world.tile(x, y);

    //     //             if (tile == null) continue;

    //     //             if (tile.drop() == item) { result.add(new UncollectedItemLocation(item, target, x, y, 1)); }
    //     //         }
    //     //     }

    //     // } else {
    //     //     Liquid liquid = (Liquid)content;

    //     //     // --- Pumpable liquid ---

    //     //     for (int x = 0; x < Vars.world.width(); x++) {
    //     //         for (int y = 0; y < Vars.world.height(); y++) {
    //     //             Tile tile = Vars.world.tile(x, y);

    //     //             if (tile == null) continue;

    //     //             if (tile.floor().liquidDrop == liquid) { result.add(new LiquidLocation(liquid, target, x, y,
    //     1));
    //     //             }
    //     //         }
    //     //     }
    //     // }

    //     return result;
    // }

    // formatting method for outputting to console
    // String formattedLocations(UnlockableContent content, Sector sector) {
    //     var locations = getResourceLocations(content, sector);
    //     if (locations.isEmpty()) { return "No locations found."; }

    //     var firstSector = locations.first().sector;
    //     boolean singleSector = sector != null || locations.find(location -> location.sector != firstSector) == null;

    //     var builder = new StringBuilder();

    //     if (singleSector) {
    //         // TODO location.amount means different things:
    //         //  - for collected items, it's the amount in launchpad or core
    //         //  - for uncollected items, it's the number of tiles
    //         return locations.toString(
    //             "\n",
    //             location
    //             -> "%d, %d : %s, %d".formatted(location.x, location.y, location.statusText(), location.amount));
    //     }

    //     var bySector = new ObjectMap<Sector, Seq<ResourceLocation<?>>>();

    //     for (var location : locations) {
    //         var group = bySector.get(location.sector);

    //         if (group == null) {
    //             group = new Seq<>();
    //             bySector.put(location.sector, group);
    //         }

    //         group.add(location);
    //     }

    //     builder.append("%-30s %12s %12s %16s%n".formatted("Sector", "Launchable", "Core", "Unprocessed"));

    //     for (var entry : bySector) {
    //         var locationSector = entry.key;
    //         var group = entry.value;

    //         int launchable = 0;
    //         int core = 0;
    //         int uncollected = 0;

    //         // TODO what about in vaults/containers or liquid containers/tanks?
    //         for (var location : group) {
    //             if (!(location instanceof CollectedItemLocation collected)) {
    //                 uncollected += location.amount;
    //             } else if (collected.status == ResourceStatus.LAUNCH_PAD) {
    //                 launchable += collected.amount;
    //             } else if (collected.status == ResourceStatus.CORE) {
    //                 core += collected.amount;
    //             }
    //         }

    //         builder.append("%-30s %12d %12d %16d%n".formatted(locationSector.name(), launchable, core, uncollected));
    //     }

    //     trimBuilderEOL(builder);
    //     return builder.toString();
    // }

    // the whereis overloads return string values; they are intended for use in the
    // console
    // public String whereis(Item item, Sector sector) {
    //     return formattedLocations(item, sector);
    // }

    // public String whereis(Liquid liquid, Sector sector) {
    //     return formattedLocations(liquid, sector);
    // }

    // public String whereis(String name, Sector sector) {
    //     // TODO this finds by internal name; handle also localized names
    //     Item item = Vars.content.getByName(ContentType.item, name);
    //     if (item != null) { return whereis(item, sector); }
    //     Liquid liquid = Vars.content.getByName(ContentType.liquid, name);
    //     if (liquid != null) return whereis(liquid, sector);
    //     throw new IllegalArgumentException("Unknown item or liquid: " + name);
    // }

    // note that this could be trivially extended via overloads to groupings of liquid, or groupings of resources
    // I have no current use case for doing so.
    private <T extends Location> String formattedSectorItemGroups(Seq<T> data, Function<T, Item> itemGetter,
                                                                  TriFunction<Sector, Item, Seq<T>, String> formatter) {
        if (data.isEmpty()) { return ""; }

        ObjectMap<Sector, ObjectMap<Resource, Seq<T>>> bySector = new ObjectMap<>();

        for (var element : data) {
            var sector = element.sector;
            var resource = Optional.ofNullable(itemGetter.apply(element)).map(Resource::of).orElse(Resource.NONE);

            var byResource = bySector.get(sector);
            if (byResource == null) {
                byResource = new ObjectMap<>();
                bySector.put(sector, byResource);
            }

            var group = byResource.get(resource);
            if (group == null) {
                group = new Seq<>();
                byResource.put(resource, group);
            }

            group.add(element);
        }

        Seq<Sector> sectors = bySector.keys().toSeq();
        sectors.sort(Comparator.comparing(Sector::name));

        Seq<String> output = new Seq<>();

        for (var sector : sectors) {
            var byResource = bySector.get(sector);
            Seq<Resource> resources = byResource.keys().toSeq();
            resources.sort(Comparator.comparing(Resource::localizedName));

            for (var resource : resources) {
                var group = byResource.get(resource);
                group.sort(Comparator.comparingInt((T element) -> element.x).thenComparingInt(element -> element.y));

                // .item() returns null for Resource.NONE
                output.add(formatter.apply(sector, resource.item(), group));
            }
        }

        return output.toString("\n");
    }

    public String landingpads(Sector sector) {
        var landingPads = ScanPlanet.scanBuildings(sector, LandingpadData::fromBuilding);
        if (landingPads.isEmpty()) { return "No landing pads."; }

        return formattedSectorItemGroups(landingPads, pad -> pad.receivedItem, (sectorKey, item, pads) -> {
            var coordinates = pads.toString("; ", pad -> "%d,%d".formatted(pad.x, pad.y));

            // if no item:
            // sector (x1,y1; x2,y2)
            if (item == null) { return "%s (%s)".formatted(sectorKey.name(), coordinates); }

            var first = pads.first();
            var sources = first.sources.isEmpty() ? "" : " <- " + first.sources.toString(", ", source -> source.name());
            var rate = first.rate > 0 ? " @ %.0f/m".formatted(first.rate) : "";

            // sector: item @ rate (x1,y1; x2,y2) source1, source2
            return "%s: %s%s (%s)%s".formatted(sectorKey.name(), item.localizedName, rate, coordinates, sources);
        });
    }

    public String landingpads(String sectorName) {
        return landingpads(findByName(sectorName));
    }

    public String landingpads() {
        return landingpads((Sector)null);
    }

    public String launchpads(Sector sector) {
        var launchpads = ScanPlanet.scanBuildings(sector, LaunchpadData::fromBuilding);
        if (launchpads.isEmpty()) { return "No launch pads."; }

        return formattedSectorItemGroups(launchpads, pad -> pad.launchItem, (sectorKey, item, pads) -> {
            var dest = sectorKey.info.destination != null ? sectorKey.info.destination.name() : "(sun)";

            // (if no item):
            // source -> dest: 0% z seconds
            if (item == null) {
                var coordinates =
                    pads.toString("; ", pad -> "%d,%d 0%% %.2f".formatted(pad.x, pad.y, pad.timeSinceLaunch / 60f));
                return "%s -> %s: %s".formatted(sectorKey.name(), dest, coordinates);
            }

            // source item -> dest: x,y items/capacity% z seconds
            var coordinates = pads.toString(
                "; ",
                pad
                -> "%d,%d %.0f%% %.2fs".formatted(pad.x, pad.y, (float)pad.itemCount / (float)pad.capacity * 100f,
                                                    pad.timeSinceLaunch / 60f));

            return "%s %s -> %s %s: ".formatted(sectorKey.name(), item.localizedName, dest, coordinates);
        });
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
