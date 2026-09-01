# Campaign Reporter

This is a Mindustry mod that aims to answer the following questions:

* In which sectors do I have launch pads with resource X?
* In which sectors do I have landing pads in use, that I can replace with local processing?
* Where did I store resources?

Currently, it's possible to open the in-game console in any sector, type in `campaign.landingPads()`, and get a list of all landing pads in all sectors:

![campaign.landingPads() output](screenshot-landingpads.png)

<sub>*Note the launchpads with actively configured sources, that include the rates of transfer*</sub>

## Local build + installation

From the root folder:

```
.\gradlew build
```

The Gradle script automatically (on Windows, not on Steam) copies the desktop `.jar` from `./build/libs` to the Mindustry mods directory.

## Getting the mod

Either from the Releases page, which only appear on a new release; or via the Actions page, which is produced with every commit:

1. Go to the [Actions](https://github.com/zspitz/CampaignReporter/actions) page.
2. Find the most recent workflow run.
3. Under the **Artifacts** section, download the `.jar` that works with both desktop and Android.

## Usage

Open the in-game console and type any of the following, off the provided `campaign` object:

| Command | Description | Examples |
| -- | -- | -- |
| `landingpads` | Lists all the landing pads in all previously entered sectors, or in a given sector | `campaign.landingpads()`<br>`campaing.landingpads("Ground Zero")` |
| `launchpads` | Lists all the launch pads in all previously entered sectors, or in a given sector | `campaign.launchpads()`<br>`campaing.launchpads("Ground Zero")` |
| `resources` | Lists the launchable, core, and stored resources, and uncovered and total tile counts per resource in all previously entered sectors, or in a given sector | `campaign.resources()`<br>`capaign.resources("testingGrounds")` |
