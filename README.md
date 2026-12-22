![CommunityTrials](branding/banner.png)

# CommunityTrials

[![Release](https://github.com/QuiteFrosty/CommunityTrials/actions/workflows/release.yml/badge.svg)](https://github.com/QuiteFrosty/CommunityTrials/actions/workflows/release.yml)
[![Latest release](https://img.shields.io/github/v/release/QuiteFrosty/CommunityTrials?include_prereleases&label=release)](https://github.com/QuiteFrosty/CommunityTrials/releases)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

A self-contained Paper plugin implementing a democratic server-progression system:
a shared community goal, personal side quests, a plugin-suggestion/voting system,
and a weekly-growing world border tied to the goal's outcome. See
`COMMUNITY_TRIALS_SPEC.md` for the functional specification this plugin implements.

## Download

Grab the latest `CommunityTrials-<version>.jar` from
[Releases](https://github.com/QuiteFrosty/CommunityTrials/releases).

## Releases are automatic

Every push to `main` that changes the plugin is built by GitHub Actions
([`.github/workflows/release.yml`](.github/workflows/release.yml)) and published as a new
GitHub Release with the jar attached and auto-generated release notes. Nothing to do by hand:
merge a pull request, and a minute or two later the release is up.

- **Version numbers** count up automatically: `1.0.0`, `1.0.1`, `1.0.2`, ... (the next patch
  after the newest release). To start a new line, raise `<version>` in `pom.xml` (for example
  to `1.1.0` or `2.0.0`); releases continue from there.
- Changes only to docs, `*.md` files or `branding/` don't make a release.
- **By hand:** Actions → **Release** → *Run workflow*. Leave the version empty for the next
  automatic one, or type one (a version with a `-`, like `1.2.0-beta.1`, becomes a pre-release).
- The jar's `plugin.yml` carries the release version. Once configured, each release is also
  uploaded to Modrinth; see [`docs/modrinth/LISTING.md`](docs/modrinth/LISTING.md).

Branches and pull requests are built by [`build.yml`](.github/workflows/build.yml); the jar
is attached to each run as an artifact. Logo, banner and gallery images live in
[`branding/`](branding/) (regenerate with `node branding/render.mjs`, then compress with `pngquant`).

## Target versions

| Component | Version |
|---|---|
| Minecraft / Paper | **26.3** (Paper build 277, `STABLE` channel on fill.papermc.io; newest stable line as of 2026-12-21) |
| Paper API artifact | `io.papermc.paper:paper-api:26.3.build.277-stable` |
| `api-version` (plugin.yml) | `26.3` |
| Java | **25** (required by Paper 26.x; `maven.compiler.release` = 25) |
| Build tool | Maven 3.9+ |

Paper 26.4 / 26.4.1 exist but were still on the `ALPHA` channel when this was written, so
26.3 was chosen as the newest stable target. Paper loads plugins whose `api-version` is at or
below the server version, so the jar is expected to keep working on 26.4 once it is stable.

## Building

```
# JDK 25 must be on JAVA_HOME
mvn clean package
```

The jar is written to `target/CommunityTrials-1.0.0.jar`. The build pulls `paper-api` from
PaperMC's Maven repository (`https://repo.papermc.io/repository/maven-public/`), so it needs
network access to that host.

The code compiles with **zero warnings** under `-Xlint:all` against the 26.3 API — no
deprecated or for-removal API is used (Adventure components for all text, `AsyncChatEvent`
for chat input, `WorldBorder#changeSize`, etc.).

> `maven-compiler-plugin` is configured with `<fork>true</fork>`: on JDK 25 its in-process
> javac crashed in this environment ("Cannot load from object array because this.hashes is
> null"); forking the real `javac` avoids that and changes nothing else.

## Installation

1. Build the jar (see above) and drop it into your server's `plugins/` folder.
2. Start the server once to generate `plugins/CommunityTrials/config.yml` and
   `plugins/CommunityTrials/data/`.
3. Edit `config.yml` to taste (goal deadline, milestones, world border amounts and worlds,
   punishment defaults, sounds, limits) and run `/trialsreload`.
4. In-game, an operator (or anyone with `communitytrials.admin`) runs `/trialsadmin` to set
   the community goal's name, type, target and deadline and start it, configure the
   punishment, and create side quests.

**World border:** the plugin grows the border from its *current* size. Set a starting size
once with vanilla `/worldborder set <diameter>` (the default border is ~60 million blocks
wide, so growth would be meaningless). Border sizes are **diameters**: `weekly-amount: 100`
moves each edge out by 50 blocks.

## Commands

| Command | Permission | Description |
|---|---|---|
| `/trials` | `communitytrials.use` | Hub: goal progress, your contribution, vote status, world border size and next expansion |
| `/sidequests` | `communitytrials.use` | Browse and claim side quests |
| `/suggestplugin [name]` | `communitytrials.use` | Suggest a plugin for the next vote (prompts in chat without a name) |
| `/trialshelp` | `communitytrials.use` | Help page |
| `/trials_vote` | `communitytrials.use` | Vote for the next plugin |
| `/trialsadmin` | `communitytrials.admin` | Admin panel (goal, punishment, quests, submissions, vote, world border) |
| `/trialsgrant <questId> <player> <amount>` | `communitytrials.admin` | Grant (or with a negative amount, remove) quest progress; works from the console and for offline players; tab-completes |
| `/trialsreload` | `communitytrials.admin` | Reload `config.yml` (game state is kept) |

As required by the spec, the admin sub-menus are only reachable through `/trialsadmin`.

## How it behaves (design decisions)

* **Goal types:** MINE, KILL, CRAFT and FISH are all tracked; the admin cycles the type in the
  Goal Manager while the goal is stopped.
* **Start / resume / stop / reset:** *Start* always begins a fresh goal (progress 0, new
  contribution cycle). The deadline is *now + `goal.default-deadline-days`* unless an admin set
  a deadline since the last completion/reset. *Stop* pauses without punishment; *Resume*
  continues a paused goal with its progress and deadline. Restarting a running goal and
  resetting require a shift-click.
* **Contributions:** the hub shows the player's contribution to the current goal and their
  lifetime total.
* **Anti-farming:** with `goal.ignore-player-placed-blocks: true` (default), blocks placed by
  players and stone/cobblestone/obsidian/basalt made by lava + water don't count for MINE.
  Positions are stored as compact per-section bitsets in each chunk's persistent data and
  follow pistons and falling blocks. Creative/spectator players don't earn progress
  (`goal.ignore-creative-mode`). Armor stands don't count as kills.
* **Crafting:** shift-click crafts count every item produced (measured from the inventory one
  tick later); other clicks count one recipe result only if it actually fits.
* **Quest filters:** each MINE/KILL/CRAFT/FISH quest can be limited to one block, mob or item
  id (e.g. `diamond_ore`, `zombie`, `bread`, `salmon`), validated against the game registry.
* **Quest IDs** are restricted to `a-z 0-9 _ -` (input is sanitised) because they are used as
  YAML keys. Deleting a quest and re-creating the same ID starts everyone from zero.
* **Voting:** voting unlocks when a goal succeeds; an admin opens it (or set
  `vote.auto-open-on-success: true`). Players can change their vote while it's open. Ending a
  vote with no votes closes it but keeps it unlocked. **Ties** are announced and broken in
  favour of the option that was suggested first (lowest suggestion ID), so there is always
  a deterministic winner.
* **Suggestions:** colour codes are stripped, names are capped at
  `suggestions.max-name-length`, a name already pending/approved is rejected, and each player
  may have at most `suggestions.max-pending-per-player` suggestions awaiting review.
* **World border downtime:** if the server was offline when one or more weekly expansions
  were due, a single expansion is applied on startup and the next is scheduled 7 days later
  (missed weeks are not stacked). Missing worlds are logged once.
* **In-game vs config.yml values:** punishment and world-border values changed in-game are
  stored as overrides in `data/` and win over `config.yml` until reset from the admin menu
  (shift-click the value / "Reset to config.yml"), so editing `config.yml` is never silently
  ignored.
* **Chat prompts** time out after `chat-input.timeout-seconds` and are cancelled when the
  player opens another menu; typing `cancel` aborts.
* **Sounds** for goal start, milestones, success, failure, border changes, quest completion
  and votes are configurable (or disabled) under `sounds`.

## Data

All state lives in `plugins/CommunityTrials/data/` as YAML (`goal.yml`, `quests.yml`,
`vote.yml`, `border.yml`, `players/<uuid>.yml`). High-frequency changes (goal progress,
contributions, quest progress) are kept in memory and written by an autosave task
(`storage.autosave-minutes`, default 5), when a player leaves, when a goal ends and on
shutdown. Admin edits and reward claims are written immediately. Writes happen off the main
thread and are atomic (temp file + rename), so a crash mid-write can't corrupt a file.

## Verification status

* **Server side:** verified on a live headless Paper 26.3 server: startup, console commands,
  deadline failure, border downtime catch-up and data saving.
* **In-game:** every GUI, chat prompt, progress tracker, reward claim and vote was tested on
  2026-12-22 with scripted bot players. 110/110 checks passed. See
  [`docs/testing/IN_GAME_TESTING.md`](docs/testing/IN_GAME_TESTING.md).
* **Not yet checked with a real client:** how the menus look, item icons and sounds.

Picking the project back up? Start with [`docs/PROJECT_HANDOFF.md`](docs/PROJECT_HANDOFF.md).

## Future work

* PlaceholderAPI placeholders for goal progress / border size (PlaceholderAPI's repository
  was not reachable from the build environment, so it was left out).
* Multiple simultaneous community goals (spec §10).
* SQLite storage for very large servers.

## License

CommunityTrials is free software, released under the
[GNU General Public License v3.0](LICENSE). You may use, study, share and modify it;
if you distribute a modified version, it must also be released under GPL-3.0 with its
source code.
