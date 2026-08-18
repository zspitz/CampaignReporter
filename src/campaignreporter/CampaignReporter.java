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
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Tile;
import mindustry.world.blocks.campaign.LandingPad;
import mindustry.world.blocks.campaign.LaunchPad;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

public class CampaignReporter {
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

    void trimBuilderEOL(StringBuilder builder) {
        if (builder.length() == 0) { return; }
        builder.setLength(builder.length() - 1);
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
        Item item = Vars.content.getByName(ContentType.item, name);
        if (item != null) { return whereis(item, sector); }
        Liquid liquid = Vars.content.getByName(ContentType.liquid, name);
        if (liquid != null) return whereis(liquid, sector);
        throw new IllegalArgumentException("Unknown item or liquid: " + name);
    }

    private Seq<LandingPadData> getLandingPads(Sector sector) {
        var result = new Seq<LandingPadData>();

        // get landing pads in current sector by iterating over Groups.build; produce LandingPadData instances
        if (sector == null || sector == Vars.state.getSector()) {
            Groups.build.each(build -> {
                if (!(build instanceof LandingPad.LandingPadBuild pad)) return;
                if (pad.config == null) return;
                if (pad.team != Vars.state.rules.defaultTeam) return;
                if (pad.isFake()) return;

                var sources = new Seq<Sector>();
                float rate = 0;

                for (var source : Vars.state.getSector().planet.sectors) {
                    if (source == Vars.state.getSector()) continue;
                    if (!source.hasBase()) continue;
                    if (source.info.destination != Vars.state.getSector()) continue;
                    if (!source.info.hasExport(pad.config)) continue;

                    sources.add(source);
                    rate += source.info.getExport(pad.config) * 60f;
                }

                // Only report pads that actually have at least one source.
                if (sources.isEmpty()) return;

                result.add(
                    new LandingPadData(Vars.state.getSector(), pad.tileX(), pad.tileY(), pad.config, sources, rate));
            });
        }

        // get landing pads in other sectors by inspecting their saved state; produce LandingPadData instances
        // TODO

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

    public void dashboard() {
        // open ui
    }
}
