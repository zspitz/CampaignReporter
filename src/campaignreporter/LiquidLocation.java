package campaignreporter;

import mindustry.type.Liquid;
import mindustry.type.Sector;

@Deprecated
public class LiquidLocation extends ResourceLocation<Liquid> {
    public LiquidLocation(Liquid liquid, Sector sector, int x, int y, float amount) {
        super(liquid, sector, x, y, amount, Unit.TILES);
    }

    @Override
    public String statusText() {
        return "pumpable";
    }
}
