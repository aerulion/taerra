![TAERRA](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/description-header.png?v=419fb9af)

**A live map of your Minecraft worlds, isometric or top-down, in the browser and in game.**

TAERRA renders your worlds into a map you open in a browser or right in the game, drawn block by block, with sunlight and shadows, seen from above or at an angle from all four sides. It keeps itself up to date as the world changes, shows who is online and where, and comes with a minimap.

It runs on **Paper servers** as a plugin, and on **Fabric servers** and in **singleplayer** as a mod. Everything is rendered where the world runs. Visitors and players only download finished images, so the map is as fast on a phone as on a gaming PC.

**[See it live on map.corpium.net →](https://map.corpium.net/)**

![Showreel](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-showreel.png?v=338ec45a)

<p><iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/7u9XtATjbF8" title="TAERRA showreel" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture" allowfullscreen></iframe></p>

![Early access](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-early-access.png?v=004324dc)

TAERRA is early in its development. It already runs on live servers, but it is not feature complete yet, and you may run into bugs or rough edges. Things can still change between versions as it grows.

If something breaks or looks wrong, or you have an idea, please report it on [GitHub](https://github.com/aerulion/taerra/issues): every report helps make TAERRA better for everyone. Questions are welcome on [Discord](https://discord.taerra.dev).

![Features](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-features.png?v=ec83b754)

### Runs where you play

| You have | Install | Set up | Open the map |
|---|---|---|---|
| **A Paper server** | The Paper version, in the server's `plugins/` | Choose your worlds and render them once | In every browser, and in game with the mod |
| **A Fabric server** | The Fabric version and Fabric API, in the server's `mods/` | Choose your worlds and render them once | In every browser, and in game with the mod |
| **A singleplayer world** | The Fabric version and Fabric API, in your game's `mods/` | Nothing, it starts with your world | In game, and in a browser on the same computer |
| **A server with TAERRA you play on** | Nothing, or the Fabric version and Fabric API, in your game's `mods/` | Nothing, it connects and logs in by itself | In every browser, and in game with the mod |

Players never need the mod to join a server or to open its map in the browser.

### A map worth looking at

- **Isometric and top-down views.** Switch any time. The isometric view turns in four directions, so nothing hides behind a mountain.
- **Every block, one cube.** Lit, shaded, and biome-tinted, from the whole world at a glance down to a single block.
- **Light like a trailer.** A warm sun and a cool sky, so shadows turn blue-violet instead of muddy gray.
- **Water you can see into.** Reefs glow turquoise, trenches fade to navy, and a sunken build shows through.
- **Every dimension.** Overworld, Nether, End, and custom worlds, each on its own map.
- **Color or gray.** Switch the map to gray when the markers on it matter more than the terrain.

### Live

- **Players move live**, updated every second, with a player list, and a follow mode that keeps someone in view, even across worlds.
- **Colors from the Locator Bar.** Every player wears the color of their dot on the Locator Bar, so you know who is who at a glance, on the map and in game.
- **The map updates itself.** Every change is recorded, built by players or grown by nature, and redrawn at an interval you choose, 15 minutes by default. A spot changed a hundred times is drawn once.
- **Watch it render.** A render shows its progress right on the map, with the time it has left, in the browser and in game. Staff start a full render of a world, or cancel one, from the map's right-click menu.
- **Discover the world.** Discoverable regions stay under fog on your map until you walk into them, then clear for you alone, with a sound and a burst of sparks on the web map, a toast in the mod, or a line in chat without it. Every region shows as an outline in its own color, and gets its name and fill once you've found it, so you always see what is left to explore.
- **Installable as an app** on phones and desktops, when the map is served over HTTPS.

### Made for servers

- **Logins without passwords.** The map's login menu shows a short code: type `/taerra login <code>` in game and that browser logs in by itself. `/taerra login` on its own sends a link instead, and a browser that is logged in shows a QR code that logs in a phone. Browsers stay logged in for 30 days, or as long as the server sets, down to until the browser closes, codes and links work once, for five minutes, and players are told in game whenever a browser logs in as them. `/taerra devices`, the map's account menu and the mod list every device that is logged in and log out any one of them. There are no accounts to create and no passwords to leak. Banned players are logged out of the web map on their own, and `/taerra logout <player>` logs anyone out by hand, say after taking their permissions away.
- **Private worlds and layers.** Keep a world or a layer hidden from everyone except logged-in players with the right permission. Or keep only where players in a world are private: everyone still sees who is online and in which world, and only staff see where. Players in worlds a viewer can't see are listed too, in an unknown world.
- **Teleport from the map.** Logged-in players with permission right-click the map to teleport there.
- **Waypoints, areas, and lines** in named groups and colors, private ones too, each with an optional description. Players with permission draw, move, and recolor them right on the map, in the browser or in game, with areas traced from selected chunks or clicked point by point, and lines straight or smooth. Every waypoint is a pixel badge in its color with an arrow pointing at the spot, edged in gold if it's a personal one, and an icon on it: 39 built in, any 8 × 8 PNG your staff upload or draw pixel by pixel on the web map or in the mod, or icons other plugins and mods add. A layer can give its icon to every waypoint in it without one of its own. The mod shows waypoints as labels in the world itself, icons included.
- **Waypoints of your own.** Every logged-in player can keep up to 100 waypoints, areas, and lines only they see, in the browser and in game. Without an icon of their own they show a gem, and their areas and lines are dashed, so they never pass for the server's. A list of them, on the web map and in the mod, sorts by name or distance, filters by world, hides single ones from the map, and exports any of them to a JSON file to share or back up, which imports again by adding to yours or replacing them. When you die, a Last Death waypoint marks the spot, replacing the one before. Other plugins and mods can show players their own markers the same way, like their homes.
- **Privacy built in.** Invisible players don't appear, and neither does anyone with `taerra.hide`. That goes for players hidden by a vanish plugin too, or by the Vanish mod on Fabric. Players in spectator mode are listed like players in an unknown world, without where they are. Staff with `taerra.see.hidden-players` still see them all, marked as hidden, and staff with `taerra.see.fog` see through the fog of every region. Players who turned off server listings in their client show as an anonymous gray dot. Player heads are served by your server, so viewing the map never reveals a visitor's address to Mojang.
- **One jar.** No database required, no CDN, and no separate admin panel: everything is configured in game, or on the settings page of the web map and the mod.
- **A settings page** for staff with `taerra.config`, in the browser and in the mod: which worlds are on the map, their order and names, where each map ends, private worlds, layers and players, the built-in layers, the server name, the join hint, and how the renderer and its caches run. Every change applies right away, without a restart. Several staff can edit at once: the page shows who else has it open, and where, updates live as others save, and when two people changed the same setting, asks which to keep. Each setting shows who changed it last. The web server's port and address stay in game only, so the page can never cut itself off.
- **Right-click any place** to copy its coordinates, or a link straight to it.
- **Search everything.** Press `/` to find players, markers, worlds, or coordinates across every world, and jump there. The mod has the same search on a key of its own.
- **Limit the map** to a circle, square, or rectangle, so it ends where your playable area does, with `/taerra limit` or on the settings page.
- **Select chunks on the map**, in the browser or in game, to render them again.
- **Regions you draw chunk by chunk**, in the browser or in game, each with a name shown on the map. Hide a region under fog while staff build there, or veil it in thin fog that only hints at what lies beneath. Make it discoverable, and every player clears the fog for themselves by walking in, a fog of war that is theirs alone. Players inside a region are hidden from everyone who hasn't discovered it.
- **Loaded chunks** as a private layer for staff, outlined by load level (entity ticking, ticking, loaded), with each area's players, force-loaded chunks and, on Paper, plugin tickets.
- **Export the map as images** with `/taerra render image`.
- **English and German** in the web map, the mod, and every in-game message.

### Plays well with others

The map, the web map and the mod are the same on every setup. This is what they work with, and where.

| | Paper server | Fabric server | Singleplayer |
|---|:-:|:-:|:-:|
| **World borders**<br>The vanilla world border and ChunkyBorder's borders as a layer. | ✓ | ✓ | ✓ |
| **Chunky**<br>While Chunky pre-generates a world, TAERRA stays out of its way, then tells you when a full render is worth starting. | ✓ | ✓ | ✓ |
| **WorldEdit**<br>Every edit shows up on the map, biome changes included. | ✓ | ✓ | ✓ |
| **dynmap**<br>Bring your existing markers over as waypoints with `/taerra import dynmap`, each marker set becoming a waypoint group and each icon the closest built-in one. | ✓ | ✓ | ✓ |
| **An API for plugins and mods**<br>They add their own layers, markers and icons, show each player markers of their own, and react to what happens on the map. | ✓ | ✓ | ✓ |
| **LuckPerms**<br>Permission changes reach the map right away, even for players who are offline. | ✓ | ✓ | – |
| **Vanish**<br>Players hidden by a vanish plugin, or by the Vanish mod on Fabric, stay off the map. Only staff you allow still see them. | ✓ | ✓ | – |
| **WorldGuard**<br>Regions as a layer, private to staff unless you share it. | ✓ | – | – |
| **Towny**<br>Towns as a layer, each with its mayor, nation and residents. | ✓ | – | – |
| **GriefPrevention**<br>Claims as a layer, private to staff unless you share it. | ✓ | – | – |
| **PlotSquared**<br>Claimed plots as a layer, each with its owners and members. | ✓ | – | – |

![Speed](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-speed.png?v=b9d65983)

- **A whole world in minutes.** A 6,000-block-radius world, about 440,000 chunks, renders in every view, top-down and all four isometric rotations, in **2 minutes 21 seconds** on an Intel Core Ultra 7 265 with 64 GB of RAM.
- **Easy on your server.** Live updates cost the main thread about 2 ms per tick, full renders nothing at all: rendering runs on its own threads, half your CPU cores by default, always leaving at least two to the game, and a quarter of them in singleplayer.
- **Light on disk.** Tiles are stored as compact indexed PNGs and only rewritten when they actually changed, in files or, for hosts that limit disk space, a MariaDB or MySQL database.

![The mod](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-mod.png?v=02fa42ef)

The Fabric mod does two jobs. On a Fabric server or in singleplayer, it runs the map, like the plugin does on Paper. And it puts the map into your game: your own world in singleplayer, or any server running TAERRA, on Paper or Fabric. There it connects by itself, already logged in, so no `/taerra login` is needed in game:

- a **full world map** on M that does everything the web map does: both views and all four rotations, layers, players and follow mode, waypoints, search on K, teleporting, chunk selection, and render progress. Right-click any spot to navigate there, set a waypoint, or copy its coordinates or a link
- a **minimap** you can size, zoom, place on either side, and turn with the player, with the lines you pick below it: coordinates, Nether coordinates, chunk, facing, biome, weather, time, day, light level, real time, and FPS
- **waypoints in the world** as labels where they are, with the distance, hidden and shown with B, a list of your own on J to filter, sort, hide, export and import them, and a key to set one where you stand, H by default
- **navigation** to a waypoint, a player, or any spot on the map, started in game or from the web map while you play: a beacon beam where it is, and an arrow with the distance at the top of the screen, through the Nether too
- the **server's settings page** for staff with `taerra.config`, the same as on the web map, from the mod's settings

When you join a server running TAERRA, your game renders nothing: it draws the images the server already made. In singleplayer, the map renders in the background while you play. It needs Fabric API. Mod Menu is optional, for the settings screen.

![Getting started](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-getting-started.png?v=1d46c996)

### On a server

1. **Install.** On Paper, put the plugin jar in `plugins/`. On Fabric, put the mod jar and Fabric API in `mods/`. Then start the server. On the first start, Paper's library loader downloads the libraries the plugin needs, so a Paper server needs internet access once.
2. **Choose your worlds.** None are on the map until you enable them: `/taerra config world minecraft:overworld enable`
3. **Render.** `/taerra render full minecraft:overworld` draws the whole world. From then on, changes are drawn automatically. `/taerra status` shows the progress.
4. **Open the map** at `http://<your-server>:8100`.
5. **Make it public.** Put the map behind a reverse proxy with HTTPS, on its own domain or under a path like `/map/`, and set its address with `/taerra config web.public-url https://map.example.com`. Login links and link previews in chat apps use it.
6. **Name it.** `/taerra config web.name "My Server"` shows your server's name in the map's header, page title, and link previews.

### In singleplayer

1. **Install.** Put the mod jar and Fabric API in your game's `mods/` folder.
2. **Open your world.** Every world is on the map by itself. TAERRA draws everything explored so far, then your changes every 30 seconds. In a brand-new world, the first of the map shows up after about half a minute.
3. **Press M** for the map in game, or open `http://localhost:8100` in a browser on the same computer. When that port is taken, TAERRA picks a free one, and `/taerra login` sends you a link to it.

The map stays on your computer: friends who join your world over LAN don't get it.

Every setting can also be changed in game with `/taerra config`, or on the settings page of the web map and the mod.

![Commands](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-commands.png?v=47c06971)

| Command | What it does |
|---|---|
| `/taerra status` | What the renderer is doing, with details on hover |
| `/taerra render full <world>` | Render a whole world |
| `/taerra render radius <world> <radius> [x z]` | Render an area around you, around spawn, or around a point |
| `/taerra render image <world> [zoom]` | Export the map as images |
| `/taerra render cancel` | Stop a running render |
| `/taerra render flush` | Drop every queued tile, unrendered changes included |
| `/taerra limit <world> circle\|square\|rectangle …` | Set how much of a world the map shows |
| `/taerra config …` | Change settings, enable, name, order and hide worlds, make layers private or give them an icon |
| `/taerra waypoint add\|remove …` | Add or remove waypoints |
| `/taerra import dynmap <file>` | Import markers from dynmap |
| `/taerra login [code]` | Log in to the web map |
| `/taerra logout [player]` | Log out of the web map in every browser |
| `/taerra devices` | See and log out your web map devices |
| `/taerra mod` | See who plays with the TAERRA mod, and which build |
| `/taerra debug` | Copy the versions and setup a bug report needs |

![Permissions](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-permissions.png?v=f3f283ed)

| Permission | Default | Allows |
|---|---|---|
| `taerra.login` | everyone | `/taerra login`, `/taerra logout` and `/taerra devices`, and being logged in by the mod |
| `taerra.logout.others` | op | Logging other players out with `/taerra logout <player>` |
| `taerra.status` | op | `/taerra status` |
| `taerra.mods` | op | `/taerra mod` |
| `taerra.debug` | op | `/taerra debug` |
| `taerra.teleport` | op | Teleporting from the map and the waypoint list |
| `taerra.render.world` | op | Rendering a whole world again, with `/taerra render full` or from the map |
| `taerra.render.area` | op | Rendering an area again, with `/taerra render radius` or by selecting chunks on the map |
| `taerra.render.cancel` | op | Canceling the running render, with `/taerra render cancel` or from the map |
| `taerra.render.flush` | op | `/taerra render flush` |
| `taerra.render.image` | op | `/taerra render image` |
| `taerra.limit` | op | `/taerra limit` |
| `taerra.config` | op | `/taerra config` and the settings on the map and in the mod |
| `taerra.import` | op | `/taerra import` |
| `taerra.waypoint.edit` | op | Adding, editing, moving and removing the server's waypoints, with `/taerra waypoint` or on the map |
| `taerra.waypoint.private-groups` | op | Creating private waypoint groups |
| `taerra.waypoint.personal` | everyone | Keeping waypoints only you see |
| `taerra.waypoint.death` | everyone | Getting a personal waypoint where you last died |
| `taerra.icon.edit` | op | Uploading, renaming, replacing and deleting the server's map icons |
| `taerra.region.edit` | op | Drawing, naming, fogging and removing regions |
| `taerra.region.reset` | op | Resetting who discovered a region, with `taerra.region.edit` |
| `taerra.see.hidden-players` | op | Seeing hidden and anonymous players on the map |
| `taerra.see.fog` | op | Seeing through every region's fog, and the players in it |
| `taerra.world.<world>` | op | Seeing a private world, such as `taerra.world.minecraft.the_end` |
| `taerra.players.<world>` | op | Seeing where players are in a world with private players, such as `taerra.players.minecraft.overworld` |
| `taerra.layer.<layer>` | op | Seeing a private layer, such as `taerra.layer.worldguard` |
| `taerra.hide` | nobody | Being hidden from the map |

The web map picks up permission changes while a player is online. With LuckPerms it picks them up right away for players who are offline too.

On a Fabric server, LuckPerms uses the same names. Other permissions mods work through Fabric's permission API, where `taerra.waypoint.edit` is `taerra:waypoint.edit`. Without a permissions mod, the defaults above apply. In singleplayer you have them all, and only teleporting and seeing through fog need cheats.

![Requirements](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-requirements.png?v=65cae706)

- **Plugin:** a server with Paper 26.4.1 and Java 25. Spigot and Folia are not supported.
- **Mod:** Fabric Loader, Fabric API, and Minecraft 26.4.1, in your game or on a server with Java 25. Made for vanilla blocks: blocks from other mods are not supported yet.
- **Updates:** on a server, update the server first. A mod newer than the server's TAERRA tells players to ask the server to update. Plugin and mod share one build counter, so their build numbers skip and don't have to match.

Render threads and cache sizes are configurable, so you decide how much CPU and memory the map may use.

![More](https://raw.githubusercontent.com/aerulion/taerra/main/branding/images/modrinth/section-more.png?v=020fdb28)

See TAERRA running on a real server at [map.corpium.net](https://map.corpium.net/), and if you are curious how it works under the hood, read the [technical deep dive](https://aerulion.net/work/taerra/). Questions are welcome on [Discord](https://discord.taerra.dev), bug reports and ideas on [GitHub](https://github.com/aerulion/taerra/issues).

TAERRA is free to use in singleplayer and on any server, commercial ones included. Its source code is available on [GitHub](https://github.com/aerulion/taerra), and the [license](https://github.com/aerulion/taerra/blob/main/LICENSE.md) has the details.

<sub>NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</sub>
