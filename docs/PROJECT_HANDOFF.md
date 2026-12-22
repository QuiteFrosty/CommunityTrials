# CommunityTrials: project handoff / "start here"

This page holds everything needed to pick the project up again after a break, without the
original chat sessions: what the idea is, what has been built, how it was checked, why things
are the way they are, and what to do next. Last updated **2026-12-22**, at **v1.0.0**.

Related documents:

| Document | What it is |
|---|---|
| [`../COMMUNITY_TRIALS_SPEC.md`](../COMMUNITY_TRIALS_SPEC.md) | The original functional spec (the "what to build" from the Skript prototype) |
| [`../README.md`](../README.md) | User-facing docs: install, commands, behaviour, data, build |
| [`testing/IN_GAME_TESTING.md`](testing/IN_GAME_TESTING.md) | How the plugin was tested in-game with bot players, the full results table, and how to re-run it |
| [`modrinth/LISTING.md`](modrinth/LISTING.md) / [`modrinth/description.md`](modrinth/description.md) | Kit for publishing on Modrinth |
| [`../src/main/resources/config.yml`](../src/main/resources/config.yml) | Every tunable setting, with comments |

---

## 1. The idea in one minute

**CommunityTrials** is a democratic server-progression plugin for Paper Minecraft servers.

* **One shared community goal.** The whole server works toward one target, such as "mine 50,000
  blocks" (types: MINE, KILL, CRAFT, FISH), before a deadline (default 30 days). There are
  milestone broadcasts along the way.
* **Success** unlocks **plugin democracy**: players suggest plugins (`/suggestplugin`), admins
  approve or deny them, then everyone votes (`/trials_vote`) and the winner is announced. Success
  also grows the **world border** by a bonus (default +500).
* **Failure** (deadline passes) broadcasts a punishment message and can run a console command.
  The border can optionally shrink too.
* **Side quests** are personal: kill, mine, craft, fish or manual tasks with item rewards that
  players claim in `/sidequests`. Admins create them entirely in a GUI.
* **The world border grows every real-world week** (default +100), whatever the goal's state.
* **Everything is managed in-game** through GUIs (`/trialsadmin`) and chat prompts; no config
  editing is needed.

It started as a **Skript prototype** ("Community Trials") and was rewritten as a self-contained
Java Paper plugin with no Skript or SkBee dependency. The world border system was new in the Java
version. The full requirements are in `COMMUNITY_TRIALS_SPEC.md`.

## 2. Where things stand

| | |
|---|---|
| Latest release | **v1.0.0**, published 2026-12-22, `CommunityTrials-1.0.0.jar` on [GitHub Releases](https://github.com/QuiteFrosty/CommunityTrials/releases) |
| Target | Paper / Minecraft **26.3** (build 277, STABLE), `paper-api 26.3.build.277-stable`, `api-version: '26.3'`, **Java 25** |
| Build | `mvn clean package`, 0 warnings under `-Xlint` |
| Spec coverage | Everything in spec §2–9, plus most §10 nice-to-haves (goal types, `/trialsreload`, sounds). Not done: PlaceholderAPI, multiple simultaneous goals |
| Server-side verification | Done on a live headless Paper 26.3 server (startup, console commands, deadline failure, border downtime catch-up, data saving) |
| In-game verification | Done 2026-12-22 with scripted bot players: **110/110 checks passed, no bugs found** (see `testing/IN_GAME_TESTING.md`) |
| Never checked with a real client | How menus look (colours, glow, icons, head skins), sounds, the border animation |
| Modrinth | Listing kit is ready. Whether the Modrinth project, token and auto-upload were actually set up is **not confirmed**; check the repository's Actions variables and secrets |
| Open PRs / known bugs | None |

### History

| Date | What happened |
|---|---|
| 2026-09-08 | PR #1: first Java implementation of the spec |
| 2026-12-21–22 | PR #2: moved to Paper 26.3 / Java 25 and modern Adventure APIs; fixed every review bug plus more; filled in missing spec features; smoke-tested on a live 26.3 server |
| 2026-12-22 | PR #3: GitHub Actions build and release, logo, banner, gallery images, Modrinth kit |
| 2026-12-22 | PR #4: automatic release on every push to `main`; GPL-3.0 licence. **v1.0.0 released** |
| 2026-12-22 | Full in-game test with Mineflayer bots against a 26.1.2 test build: all pass, no code changes needed. Harness and results saved in `docs/testing/` |

The repository was **renamed** from `QuiteFrosty/solotosquad` to `QuiteFrosty/CommunityTrials`.
GitHub redirects the old name. Some tools (and old sessions) still use `solotosquad`.

## 3. How to resume

### Build
```bash
# JDK 25 on JAVA_HOME (Ubuntu: apt-get install openjdk-25-jdk-headless), Maven 3.9+
mvn clean package            # -> target/CommunityTrials-<version>.jar
```
`maven-compiler-plugin` runs javac in fork mode, because the in-process compiler crashed on
JDK 25 in the original build environment. Keep the build at zero `-Xlint` warnings.

### Release (automatic)
* Merging or pushing to `main` with plugin changes publishes the **next patch** version
  automatically (`1.0.0` → `1.0.1` → ...). See `.github/workflows/release.yml` and
  `.github/scripts/next-version.sh`.
* Changes only to `*.md`, `docs/**`, `branding/**` or `build.yml` do **not** release.
* For a new minor or major line, raise `<version>` in `pom.xml` (for example `1.1.0`).
* By hand: Actions → Release → Run workflow (optionally with a version; a `-` makes a pre-release).
* Modrinth upload runs only once `MODRINTH_PROJECT_ID` (variable) and `MODRINTH_TOKEN` (secret)
  are set; see `docs/modrinth/LISTING.md`.

### Moving to a newer Minecraft / Paper version
1. Find the newest **STABLE** build: `https://fill.papermc.io/v3/projects/paper` and
   `.../versions/<ver>/builds` (check `channel`). As of 2026-12-22, 26.4.1 was still ALPHA.
2. Set `<paper.version>` in `pom.xml` (format `<mc>.build.<n>-stable`; list them at
   `https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/maven-metadata.xml`)
   and `api-version` in `plugin.yml`.
3. `mvn clean package`, fix any deprecations, update the README "Target versions" table, and
   re-run the in-game tests (a Mineflayer release that supports the new version will remove the
   need for the 26.1 test build).

### Test
* Server-side smoke test: run the jar on a local Paper server, then check the startup log and the
  console commands (see PR #2's verification list, summarised in §5 below).
* In-game test: follow `docs/testing/IN_GAME_TESTING.md`. The scripts are in
  `docs/testing/ingame-harness/`.

## 4. Code map

```
src/main/java/com/communitytrials/
  CommunityTrialsPlugin.java   wiring: managers, listeners, commands, autosave, reloadSettings()
  command/                     one class per command (/trials, /sidequests, /suggestplugin,
                               /trialshelp, /trials_vote, /trialsadmin, /trialsgrant, /trialsreload)
  manager/                     game logic: GoalManager, QuestManager, VoteManager,
                               WorldBorderManager, PlayerDataManager
  data/                        YAML storage per area (goal, quests, suggestions/vote, border, players)
  model/                       plain data classes (CommunityGoal, Quest, QuestProgress, PlayerData, ...)
  gui/                         Menu base class + MenuListener + one class per screen
  listener/                    ProgressListener (break/kill/craft/fish), chat input, join/quit
  tracking/PlacedBlockTracker  anti-farm: player-placed blocks as bitsets in chunk PDC
  util/                        ChatInputManager, DataWriter (async atomic writes), ItemBuilder,
                               MessageUtil (& colour codes -> Adventure), SoundManager, TimeUtil
```
Data lives in `plugins/CommunityTrials/data/` (`goal.yml`, `quests.yml`, `vote.yml`,
`border.yml`, `players/<uuid>.yml`). Settings changed in-game are stored as **overrides** in
`data/` and win over `config.yml` until reset from the GUI with a shift-click.

## 5. Key design decisions (and why)

* **Menus:** every click is cancelled while a plugin menu is open. Only clicks on the menu's
  own (top) slots are handled, and they run on the **next tick**, because opening or closing
  inventories inside the click event is unsafe. A number-key press over a button counts as
  clicking that button (by design; nothing moves).
* **Destructive actions need a shift-click:** restarting a running goal, reset goal, delete
  quest, clear vote options, force border expansion, reset punishment.
* **Saving:** progress is kept in memory and saved every 5 minutes (configurable), on quit, on
  goal end and on shutdown. Admin edits and reward claims save immediately. A reward is marked
  claimed and saved **before** the item is given, so a crash can't duplicate it. Writes are
  async and atomic (temp file + move).
* **Anti-farm:** blocks placed by players (tracked per chunk, following pistons and falling
  blocks) and generator stone, cobblestone, obsidian and basalt don't count for MINE. Creative
  and spectator players earn nothing (both configurable).
* **Shift-click crafting** is counted from the change in the player's inventory one tick later.
* **Votes:** one vote per player, which can be changed while voting is open. Ending with no votes
  keeps voting unlocked. A **tie goes to the earliest suggestion** (lowest ID) and the tie is
  announced. After a winner is chosen, voting locks until the next successful goal.
* **Suggestions:** colour codes are stripped, names are capped at 48 characters, duplicates of
  pending or approved names are rejected (case-insensitive), and each player can have at most 3
  awaiting review. Denied names may be suggested again.
* **World border:** amounts add to the **diameter**. If the server was offline when an
  expansion was due, it is applied **once** on startup and the next one is scheduled 7 days
  later; missed weeks are not stacked. Sizes are clamped to the border's maximum, and nothing is
  announced if nothing changed.
* **Deadlines:** starting a goal uses now + the default deadline, unless an admin explicitly set
  a deadline that is still in the future. Progress after the deadline doesn't count.
* **Quest IDs** are `[a-z0-9_-]{1,32}` because they are YAML keys; input like `Night.Watch!` is
  sanitised to `nightwatch`. Progress is tied to the quest's creation time, so a re-created ID
  starts fresh.
* **`/trialsgrant`** never does a blocking web lookup (online players or ones cached locally
  only); negative amounts remove progress.
* **`/trialsreload`** reloads settings only and keeps in-memory progress.

## 6. Known quirks (not bugs)

* Typing a chat-prompt answer that starts with `/` runs it as a command, because the client
  sends it as one. The punishment-command prompt says "no leading slash".
* On an **offline-mode server with no internet**, Paper logs "Couldn't look up profile
  properties" whenever the hub's player head is drawn. Online servers don't see this.
* Editing a quest's name or target gives no confirmation message, unlike the goal menu
  (cosmetic).
* The Vote Manager's "Current Results" keeps showing the last vote's tally until a new vote is
  started.

## 7. Ideas / backlog

From spec §10 and the README "Future work":
* PlaceholderAPI placeholders (goal progress, border size) for scoreboards and tab lists. This
  was left out only because PlaceholderAPI's Maven repository wasn't reachable from the build
  environment.
* Several community goals running at once.
* SQLite storage for very large servers.
* Vault economy rewards for side quests (spec mentions Vault as optional).

Other possible improvements noticed during testing:
* Confirmation messages for quest name, description and target edits.
* Look at the menus with a real client and take the real in-game screenshots listed in
  `docs/modrinth/LISTING.md` ("In-game screenshots to take").
* When a Mineflayer release supports 26.3+, re-run the in-game tests against the real build.

## 8. Practical notes for future sessions (incl. Claude Code)

* GitHub REST via `gh api` works with the **old** repository name: `repos/QuiteFrosty/solotosquad/...`.
* The working branch used so far was `claude/community-trials-java-spec-ofoj8j`. Work went in
  through PRs into `main`, and merging to `main` releases automatically.
* Paper 26.x uses Java 25 and snake_case gamerules (for example `spawn_mobs`).
* **Network:** building or testing in a Claude Code cloud session needs `repo.papermc.io`
  (paper-api), and test servers also need `fill.papermc.io`, `fill-data.papermc.io`,
  `piston-meta.mojang.com`, `piston-data.mojang.com` and `libraries.minecraft.net`. The
  personal cloud environment **`solotosquad`** was created with exactly those hosts; start new
  sessions on it. The default environment blocks them.
* `CLAUDE.md` at the repository root is a short version of this page that Claude Code loads
  automatically.
* **Modrinth status:** to check whether auto-upload is configured, look at GitHub → Settings →
  Secrets and variables → Actions for `MODRINTH_PROJECT_ID` and `MODRINTH_TOKEN` (this couldn't be
  read from the cloud session). If they're missing, follow `docs/modrinth/LISTING.md`.
* The Minecraft EULA was accepted for scratch test servers only (`eula=true` in throwaway dirs).
