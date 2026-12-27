# Seasons
 Seasons plugin - Add temperature and seasons to your world.

![Modrinth Game Versions](https://img.shields.io/modrinth/game-versions/seasonsplus?style=flat)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/seasonsplus?style=flat&label=Modrinth%20Downloads)](https://modrinth.com/plugin/seasonsplus)
[![Spiget Downloads](https://img.shields.io/spiget/downloads/121435?style=flat&label=Spigot%20Downloads)](https://www.spigotmc.org/resources/seasons.121435/)
[![Hangar Views](https://img.shields.io/hangar/views/SeasonsPlus?style=flat&label=Hangar%20Views)](https://hangar.papermc.io/icecubetr/SeasonsPlus)
![GitHub License](https://img.shields.io/github/license/whiteh4cker-tr/Seasons?style=flat)
[![CodeFactor](https://www.codefactor.io/Content/badges/A.svg)](https://www.codefactor.io/repository/github/whiteh4cker-tr/seasons)

<big>Supported Platforms</big><br>
[![spigot software](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.2.0/assets/compact-minimal/supported/spigot_vector.svg)](https://www.spigotmc.org/)
[![paper software](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact-minimal/supported/paper_vector.svg)](https://papermc.io/)
[![purpur software](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact-minimal/supported/purpur_vector.svg)](https://purpurmc.org/)

![features](https://i.imgur.com/JFPNAPj.png)

-   Temperature
-   Freezing (to death)

-   Burning (to death)
-   Hunger

-   Slowness
-   Visible cold breath

-   PlaceholderAPI support: `%seasons_current%`
-   Custom season events

![alt text](https://i.imgur.com/vqd7ImQ.png)

![summer](https://i.imgur.com/QoD9qoQ.png)

-   Rain can fall and cools players down
-   Berry bushes everywhere

-   Faster crop growth
-   Husks will spawn instead of zombies

-   Removes flowers that were spawned during the Spring season when a chunk loads.
-   Increases the spawn rate of jungle animals (Parrots, Ocelots, and Pandas) by 30%.

![autumn](https://i.imgur.com/0ePOSSK.png)

-   Gives mobs a 20% chance to spawn with a Carved Pumpkin on their head.
-   Removes any Sweet Berry Bushes that might have spawned in previous seasons.

-   Increases the spawn rate of Mooshrooms, Frogs, and Foxes by 30%.
-   Spawns mushroom patches.

![winter](https://imgur.com/4vpOXyN.png)

-   Skeletons that spawn naturally during Winter will be replaced with Strays.
-   Crops exposed to the sky grow at half speed (`season-settings.winter.outdoor-crop-growth`).
-   A lit campfire nearby keeps you warm (up to +15°C right next to it).

-   Has a 20% chance to display an aurora borealis effect in the sky each night.
-   The effect consists of FIREWORK_SPARK particles spawning high in the sky around players.

-   Increases the spawn rate of Wolves, Foxes, and Polar Bears by 50%.

![spring](https://imgur.com/l1dXOqs.png)

-   Adds a variety of flowers to newly generated chunks
-   Increases the spawn rate of Sheep, Cows, Pigs, Rabbits, and Chickens by 30%.

![modifiers](https://imgur.com/424WENZ.png)

-   Armor
-   Biome

-   Block light
-   Food

-   Height
-   Season

-   Sprinting
-   Time

-   Water
-   Weather

How it adds up (all numbers under `temperature:` in config.yml): the biome's own Minecraft climate
mapped to °C, plus the season, a smooth day/night curve, sun only in direct sunlight, and rain or
snow only when it actually falls on you. Indoors and in caves the temperature is pulled toward a
mild value. Your body temperature moves toward that a little each update instead of jumping.
Below 0°C you get frost on the screen and Slowness I (`temperature-effects.cold.chill`).
Slowness and hunger start at `heat-effect-threshold` (40) and `cold-effect-threshold` (-10);
burning starts 10 degrees past the heat threshold, freezing damage 10 past the cold one (at most
one heart per update). Seasons only happen in the overworld: the Nether (38°C) and the End (15°C)
have fixed temperatures and no season effects.

![config](https://imgur.com/WuW0y71.png)
## config.yml
```
# Seasons Plugin - Configuration File

# Disabled Worlds
# List world names here to disable this plugin in those worlds. Players in these
# worlds will not have their temperature tracked, and no seasonal effects will
# happen there. Names are matched exactly; worlds that do not exist are ignored.
disabled-worlds:
  - the_nether
  - world_nether

# Display Temperature Action Bar
# Set to 'true' to show the temperature action bar, 'false' to hide it entirely.
display-temperature: true

# Temperature Unit
# Set to 'true' to use Fahrenheit, 'false' to use Celsius.
temperature-in-fahrenheit: false

# Temperature Effect Thresholds
# Players will start experiencing negative effects when their temperature goes below the cold threshold or above the heat threshold.
cold-effect-threshold: -10.0
heat-effect-threshold: 50.0

# Visual Effects
# Enable or disable visual effects like sweating or visible breath.
visual-effects:
  enabled: true

# Temperature Update Interval
# How often (in seconds) the plugin should recalculate player temperatures.
temperature-update-interval: 2

# Season Settings
# Length of each season in ticks (20 ticks = 1 second).
season-duration-ticks: 216000  # 3 hours

# Settings for specific seasons and their effects
season-settings:
  winter:
    # Controls how water freezes in winter: 'disabled' (default), 'partial' (lightweight freezing), or 'full' (all water to ice)
    water-freezing: "disabled"
  summer:
    # Enable or disable plugin-driven sweet berry bush spawning during summer. Set to 'false' to disable it.
    berry-bush-spawning: true

# Temperature Effects
# Configure the effects applied to players when they are too cold or too hot.
temperature-effects:
  cold:
    slowness:
      enabled: true
      amplifier-per-degree: 0.2 # How much the slowness amplifier increases per degree below the threshold
      max-amplifier: 5
    hunger:
      enabled: true
      amplifier-per-degree: 0.2
      max-amplifier: 5
    freezing-damage:
      enabled: true
      threshold-offset: -10 # How many degrees below the cold threshold that damage starts
      damage-per-degree: 1 # How much damage to apply per degree below the freezing damage threshold
  heat:
    slowness:
      enabled: true
      amplifier-per-degree: 0.2
      max-amplifier: 5
    hunger:
      enabled: true
      amplifier-per-degree: 0.2
      max-amplifier: 5
    burning:
      enabled: true
      ticks-per-degree: 4 # How many ticks of fire to apply per degree above the threshold (20 ticks = 1 second)
      max-ticks: 100
```
## seasons.yml
```
# Default Season Configuration

current-season: SPRING
```

## Commands (Bone Network fork)

| Command | Permission | What it does |
|---------|------------|--------------|
| `/season` | everyone | Current season, time left and the next season |
| `/season help` | everyone | List the commands |
| `/season set <season>` | `bonenetwork.seasons.admin` (op) | Change the season now |
| `/season reload` | `bonenetwork.seasons.admin` (op) | Reload config.yml (season length, temperature, messages) |

Text is under `messages` in config.yml.

## Developer API (Bone Network fork)

Add `depend: [SeasonsPlugin]` to your plugin.yml, then:

```java
Season season = SeasonsAPI.getCurrentSeason();   // SPRING, SUMMER, AUTUMN, WINTER (global)
Season next   = SeasonsAPI.getNextSeason();
Duration left = SeasonsAPI.getTimeLeft();        // until the next change
SeasonsAPI.setSeason(Season.WINTER);             // switch now

@EventHandler
public void onSeasonChange(SeasonChangeEvent event) { ... }  // previous, current

@EventHandler
public void onSeasonInfo(SeasonInfoEvent event) {     // someone ran /season
    event.getSender().sendMessage("...");             // add your own lines after ours
}
```

The season start time is saved in `seasons.yml` (`season-started-at`), so restarts continue the
current season instead of starting it over.
