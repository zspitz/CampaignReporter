package campaignreporter;

import mindustry.type.Item;
import mindustry.type.Sector;

@Deprecated
public class CollectedItemLocation extends ResourceLocation<Item> {
    final ResourceStatus status;

    public CollectedItemLocation(Item item, Sector sector, int x, int y, ResourceStatus status, float amount) {
        super(item, sector, x, y, amount, Unit.ITEMS);
        this.status = status;
    }

    @Override
    public String statusText() {
        return status == ResourceStatus.CORE ? "core" : "launchpad";
    }
}
