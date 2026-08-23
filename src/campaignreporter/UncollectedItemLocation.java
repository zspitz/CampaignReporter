package campaignreporter;

import mindustry.type.Item;
import mindustry.type.Sector;

@Deprecated
public class UncollectedItemLocation extends ResourceLocation<Item> {
    public UncollectedItemLocation(Item item, Sector sector, int x, int y, float amount) {
        super(item, sector, x, y, amount, Unit.ITEMS);
    }

    @Override
    public String statusText() {
        return "drillable";
    }
}
