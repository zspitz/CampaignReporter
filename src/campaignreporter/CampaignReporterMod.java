package campaignreporter;

import mindustry.Vars;
import mindustry.mod.*;
import rhino.NativeJavaObject;
import rhino.ScriptableObject;

public class CampaignReporterMod extends Mod {
    public final CampaignReporter campaign = new CampaignReporter();

    @Override
    public void init() {
        var scripts = Vars.mods.getScripts();

        ScriptableObject.putProperty(
                scripts.scope,
                "campaign",
                new NativeJavaObject(
                        scripts.scope,
                        campaign,
                        CampaignReporter.class));
    }
}
