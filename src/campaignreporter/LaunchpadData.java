package campaignreporter;

import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.type.Sector;
import mindustry.world.blocks.campaign.LaunchPad;

public class LaunchpadData extends Location {
    public static final LaunchpadData fromBuilding(Building building, Sector parentSector) {
        if (!(building instanceof LaunchPad.LaunchPadBuild pad)) return null;
        if (pad.team != Vars.state.rules.defaultTeam) return null;

        return new LaunchpadData(parentSector, pad.tileX(), pad.tileY(), parentSector.info.destination,
                                 pad.items.first(), pad.items.total(), pad.block.itemCapacity, pad.launchCounter);
    }

    final Sector destination;
    final Item launchItem;
    final int itemCount;
    final int capacity;
    final float timeSinceLaunch; // in ticks = 1/60 second

    public LaunchpadData(Sector parentSector, int x, int y, Sector destination, Item launchItem, int itemCount,
                         int capacity, float timeSinceLaunch) {
        super(parentSector, x, y);
        this.destination = destination;
        this.launchItem = launchItem;
        this.itemCount = itemCount;
        this.capacity = capacity;
        this.timeSinceLaunch = timeSinceLaunch;
    }
}
