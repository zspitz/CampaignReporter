# Campaign Reporter

This is a Mindustry mod that aims to answer the following burning questions:

* In which sectors do I have launch pads with resource X?
* In which sectors do I have landing pads in use, that I can replace with local processing?

Currently, it's possible to open the in-game console in any sector, type in `campaign.landingPads()`, and get a list of all landing pads in all sectors:

![campaign.landingPads() output](screenshot-landingpads.png)

<sub>*Note the launchpads with actively configured sources, that include the rates of transfer*</sub>

I'm not sure yet of the feature scope of the mod. Some possible directions:

* Extend to answering additional questions, such as "Where do I have core/unprocessed resource X?"
* UI dialog with a sortable list

WIP. Bear with me please.

## Local build + installation

From the root folder:

```
.\gradlew build
```

The Gradle script automatically (on Windows, not on Steam) copies the desktop `.jar` from `./build/libs` to the Mindustry mods directory.

## GH Actions build + Installation

1. Go to the [Actions](https://github.com/zspitz/CampaignReporter/actions) page.
2. Find the most recent workflow run.
3. Under the **Artifacts** section, download the `.jar` that works with both desktop and Android.

<sub>(This plumbing comes from the [official JVM mod template](https://github.com/Anuken/MindustryJavaModTemplate/tree/master))</sub>

## Usage

Open the in-game console and type any of the following:

| Command | Description | Example |
| -- | -- | -- |
| `campaign.landingpads()` | Lists all the landing pads in all previously entered sectors | |
| `campaign.landingpads("sector-name")` | Lists all the landing pads in a given sector | `campaign.landingPads("testingGrounds") |
| `campaign.launchpads()` | Lists all the landing pads in all previously entered sectors | |
| `campaign.launchpads("sector-name")` | Lists all the landing pads in a given sector | `campaign.landingPads("testingGrounds") |

More to come.