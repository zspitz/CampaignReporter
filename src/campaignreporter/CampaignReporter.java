package campaignreporter;

import java.util.Objects;
import arc.struct.ObjectMap;
import arc.struct.Seq;
import arc.util.*;
import mindustry.Vars;
import mindustry.ctype.ContentType;
import mindustry.ctype.UnlockableContent;
import mindustry.gen.Building;
import mindustry.gen.Groups;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.Sector;
import mindustry.type.SectorPreset;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Tile;
import mindustry.world.blocks.campaign.LandingPad;
import mindustry.world.blocks.campaign.LaunchPad;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

import mindustry.core.World;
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

    // public void test() {
    // Log.info("CampaignReporter test");
    // }

    // public String hello() {
    // return "Hello from CampaignReporter";
    // }

    // public void showDialog() {
    // Time.runTask(10f, () -> {
    // BaseDialog dialog = new BaseDialog("frog");
    // dialog.cont.add("behold").row();
    // dialog.cont.button("I see", dialog::hide).size(100f, 50f);
    // dialog.show();
    // });
    // }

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
            for (var location : locations) {
                // TODO move this logic into polymorphic method on ResourceLocation
                var status = location instanceof LiquidLocation            ? "pumpable"
                             : location instanceof UncollectedItemLocation ? "drillable"
                             : location instanceof CollectedItemLocation collected
                                 ? collected.status == ResourceStatus.LAUNCH_PAD ? "launchpad" : "core"
                                 : "unknown";

                builder.append("%d, %d : %s, %d\n".formatted(location.x, location.y, status, location.amount));
            }
            trimBuilderEOL(builder);
            return builder.toString();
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

            for (var location : group) {
                if (location instanceof CollectedItemLocation collected) {
                    if (collected.status == ResourceStatus.LAUNCH_PAD) {
                        launchable += collected.amount;
                    } else if (collected.status == ResourceStatus.CORE) {
                        core += collected.amount;
                    }
                } else {
                    uncollected += location.amount;
                }
            }

            builder.append("%-30s %12d %12d %16d%n".formatted(locationSector.name(), launchable, core, uncollected));
        }

        trimBuilderEOL(builder);
        return builder.toString();
    }

    // the whereis overloads return string values; they are intended for use in the
    // console
    // they get the resource locations from getResourceLocations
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

        // TODO this implementation is not safe:
        //      1. newly created worlds have effects on global state, specifically registering a handler for the global
        //      WorldLoadEvent https://github.com/Anuken/Mindustry/blob/v159.7/core/src/mindustry/core/World.java#L44
        //      2. even with generating set to true, a prohibitive amount of unnecessary rendering calculation is still
        //      involved

        // get landing pads in the non-current sectors by inspecting their saved state; produce LandingPadData instances
        // if (sector == null || sector != currentSector) {
        //     var savedSectors = sector == null ? Vars.state.getSector().planet.sectors : Seq.with(sector);
        //     savedSectors.each(s -> {
        //         if (!s.hasBase() || s.save == null) return;

        //         var tempWorld = new World();
        //         tempWorld.setGenerating(true);

        //         var context = tempWorld.makeSectorContext(s);

        //         var realWorld = Vars.world;

        //         try (var stream = SaveIO.getStream(s.save.file)) {
        //             Vars.world = tempWorld;

        //             SaveIO.readHeader(stream);

        //             int version = stream.readInt();
        //             SaveVersion saveVersion = SaveIO.versions.get(version);

        //             if (saveVersion == null) { throw new IOException("Unknown save version: " + version); }

        //             // Skip meta region.
        //             skipRegion(stream);

        //             // Save versions >= 12 have a data-patches region.
        //             if (version >= 12) { skipRegion(stream); }

        //             // Read the content mapping. This is required because block IDs in
        //             // the save are mapped through the names stored in this region.
        //             int contentLength = stream.readInt();
        //             byte[] contentData = new byte[contentLength];
        //             stream.readFully(contentData);

        //             saveVersion.readContentHeader(new DataInputStream(new ByteArrayInputStream(contentData)));

        //             // Read the map region into memory, then let SaveVersion deserialize it.
        //             int mapLength = stream.readInt();
        //             byte[] mapData = new byte[mapLength];
        //             stream.readFully(mapData);

        //             saveVersion.readMap(new DataInputStream(new ByteArrayInputStream(mapData)), context);

        //             // The save has now populated tempWorld with its buildings.
        //             tempWorld.tiles.each((x, y) -> {
        //                 var tile = tempWorld.tile(x, y);

        //                 if (!tile.isCenter()) return;
        //                 var data = LandingPadData.fromBuilding(tile.build, s);
        //                 if (data == null) return;
        //                 result.add(data);
        //             });

        //         } catch (IOException e) {
        //             throw new RuntimeException("Failed to inspect sector save: " + s, e);
        //         } finally { Vars.world = realWorld; }
        //     });
        // }

        return result;
    }

    public String receivers(Sector sector) {
        var landingPads = getLandingPads(sector);
        if (landingPads.isEmpty()) { return "No receivers."; }

        var result = new StringBuilder();

        for (var pad : landingPads) {
            var sourcesString = pad.sources.isEmpty() ? "(none)" : pad.sources.toString(", ");
            result.append("%s %.0f/m at %d,%d <- %s\n".formatted(pad.item.localizedName, pad.rate, pad.x, pad.y,
                                                                   sourcesString));
        }

        trimBuilderEOL(result);
        return result.toString();
    }

    public String receivers(String sectorName) {
        // TODO this finds by internal name; handle also localized names
        SectorPreset preset = Vars.content.getByName(ContentType.sector, sectorName);
        if (preset == null) { throw new IllegalArgumentException("Unknown sector: " + sectorName); }
        return receivers(preset.sector);
    }

    public void dashboard() {
        // open ui
    }
}
