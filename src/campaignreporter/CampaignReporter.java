package campaignreporter;

import arc.math.geom.Point2;
import arc.struct.IntSet;
import arc.struct.ObjectMap;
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
import java.util.function.Consumer;
import java.util.function.Function;

public class CampaignReporter {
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

    private static String formatAmount(int amount) {
        return amount >= 1000 ? "%dK".formatted(amount / 1000) : "%d".formatted(amount);
    }
    private static String formatAmount(String prefix, int amount) {
        return amount >= 1000 ? "%s: %dK".formatted(prefix, amount / 1000) : "%s: %d".formatted(prefix, amount);
    }

    private static final int[][] adjacentDeltas = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    private ObjectMap<Sector, ObjectMap<Resource, SectorResourceGroup>> getSectorResourceGroups(Sector sector) {
        ObjectMap<Sector, ObjectMap<Resource, SectorResourceGroup>> bySector = new ObjectMap<>();

        ScanPlanet.forEachSector(sector, (parentSector, world) -> {
            ObjectMap<Resource, ObjectMap<Tile, Patch>> visited = new ObjectMap<>();

            IntSet covered = new IntSet();

            // generally, forEachBuilding could iterate over the buildings in all sectors
            // but not here, because the sector interation is controlled by the forEachSector call at the beginning
            // thus parentSector and _parentSector refer to the same sector
            ScanPlanet.forEachBuilding(parentSector, (build, _parentSector) -> {
                build.block.iterateTaken(build.tileX(), build.tileY(), (x, y) -> {
                    if (Vars.world.tile(x, y) != null) { covered.add(Point2.pack(x, y)); }
                });
            });

            // see the above note before the call to forEachBuilding
            ScanPlanet.forEachTile(parentSector, (tile, _parentSector) -> {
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

                        patch.tileCount += 1;

                        for (var direction : adjacentDeltas) {
                            var adjacent = current.nearby(direction[0], direction[1]);
                            if (adjacent != null && !visitedByResource.containsKey(adjacent)) { queue.add(adjacent); }
                        }

                        if (!covered.contains(Point2.pack(current.x, current.y))) { patch.uncoveredTileCount++; }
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

                    if (build.items != null) {
                        var isCore = build instanceof CoreBuild;
                        var isSeparateStorage = build instanceof StorageBuild storage && storage.linkedCore == null;
                        if (isCore || isSeparateStorage) {
                            build.items.each((item, amount) -> {
                                if (amount <= 0) { return; }
                                var group = itemToGroup.apply(item);
                                if (isCore) {
                                    if (group.core == null) {
                                        group.core = new Stored(parentSector, build.tileX(), build.tileY(), item);
                                    }
                                    group.core.amount += amount;
                                } else {
                                    group.stored.add(new Stored(parentSector, tile.x, tile.y, item, amount));
                                }
                            });
                        }
                    }
                }

                parseResourcePatch.accept(Resource.ofOrNone(tile.drop()));
                parseResourcePatch.accept(Resource.ofOrNone(tile.floor().liquidDrop));
            });
        });

        return bySector;
    }

    private String formatSectorResourceGroups(ObjectMap<Sector, ObjectMap<Resource, SectorResourceGroup>> groups) {
        Seq<SectorResourceGroup> values = new Seq<>();

        for (ObjectMap<Resource, SectorResourceGroup> resources : groups.values()) {
            values.addAll(resources.values());
        }

        values.sort(Comparator.comparing((SectorResourceGroup g) -> g.sector.name())
                        .thenComparing(g -> g.resource.localizedName()));

        return values.toString("\n", group -> {
            Seq<String> parts = new Seq<>();

            if (!group.launchable.isEmpty()) {
                // TODO proper formatting of launch rate
                int launchable = group.launchable.reduce(0, (a, prev) -> prev + a.count);
                parts.add(formatAmount("L", launchable));
            }

            if (group.core != null) { parts.add(formatAmount("C", group.core.amount)); }

            if (!group.stored.isEmpty()) {
                int stored = group.stored.reduce(0, (a, prev) -> prev + a.amount);
                parts.add(formatAmount("S", stored));
            }

            if (!group.patches.isEmpty()) {
                int availableTiles = group.patches.reduce(0, (a, prev) -> prev + a.uncoveredTileCount);
                int totalTiles = group.patches.reduce(0, (a, prev) -> prev + a.tileCount);
                if (totalTiles > 0) {
                    parts.add("TC: %s/%s".formatted(formatAmount(availableTiles), formatAmount(totalTiles)));
                }
            }

            return "%s @ %s -- %s".formatted(group.resource.localizedName(), group.sector.name(), parts.toString("; "));
        });
    }

    public String resources(Sector sector) {
        var groups = getSectorResourceGroups(sector);
        return "L = launchable, C = core, S = stored, TC = available/total tiles\n\n" +
            formatSectorResourceGroups(groups);
    }

    public String resources(String sectorName) {
        return resources(findByName(sectorName));
    }

    public String resources() {
        return resources((Sector)null);
    }

    // note that this could be trivially extended via overloads to groupings of liquid, or groupings of resources
    // I have no current use case for doing so.
    // the above getSectorResourceGroups already returns grouped data, but returns multiple kinds of data for each
    // grouping, so I can't use such a method there
    private <T extends Location> String formattedSectorItemGroups(Seq<T> data, Function<T, Item> itemGetter,
                                                                  TriFunction<Sector, Item, Seq<T>, String> formatter) {
        if (data.isEmpty()) { return ""; }

        ObjectMap<Sector, ObjectMap<Resource, Seq<T>>> bySector = new ObjectMap<>();

        for (var element : data) {
            var sector = element.sector;
            var resource = Resource.ofOrNone(itemGetter.apply(element));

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
                output.add(formatter.apply(sector, resource.item, group));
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
