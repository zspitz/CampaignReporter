package campaignreporter;

import mindustry.core.World;

// class that avoids World lifecycle events; purely for inspecting saved sector state
public final class SaveInspectionWorld extends World {
    @Override
    public void beginMapLoad() {
        setGenerating(true);
    }

    @Override
    public void endMapLoad() {
        setGenerating(false);
    }
}
