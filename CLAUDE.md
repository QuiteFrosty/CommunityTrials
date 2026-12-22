# CommunityTrials

Paper Minecraft plugin: a shared community goal, side quests, plugin suggestion/voting and a
world border that grows weekly and on goal success. The original requirements are in
`COMMUNITY_TRIALS_SPEC.md`.

**Read `docs/PROJECT_HANDOFF.md` first.** It covers the current status, history, design
decisions, known quirks and backlog. In-game test procedure and results: `docs/testing/IN_GAME_TESTING.md`.

## Build and verify
- Java 25 + Maven 3.9+: `mvn clean package` → `target/CommunityTrials-<version>.jar`.
  Keep it at **zero** `-Xlint` warnings and use no deprecated Paper/Bukkit API (Adventure
  components, `AsyncChatEvent`, `WorldBorder#changeSize`, ...).
- Target: Paper **26.3** (`paper.version` in `pom.xml`, `api-version` in `plugin.yml`).
  "Latest Minecraft" means the newest **STABLE** Paper build on fill.papermc.io.
- There are no unit tests. Verify on a real local Paper server (see the handoff doc) and, for
  player-facing changes, with the Mineflayer harness in `docs/testing/ingame-harness/`.
- Workflows: `.github/workflows/*.yml`; lint with `actionlint` (with shellcheck installed).

## Network needs (cloud sessions)
The build downloads `paper-api` from `repo.papermc.io`, which the default cloud environment
blocks. Use the personal cloud environment **`solotosquad`**, which allows `repo.papermc.io`,
`fill.papermc.io`, `fill-data.papermc.io`, `piston-meta.mojang.com`, `piston-data.mojang.com`
and `libraries.minecraft.net`, or add those hosts. GitHub Actions has no such restriction.

## Releasing
Every push or merge to `main` that changes the plugin publishes a GitHub Release
automatically, numbered as the next patch (`next-version.sh`). Changes only to docs, `*.md`,
`branding/` or `build.yml` don't release. Raise `<version>` in `pom.xml` to start a new
minor or major line. So: don't merge half-finished plugin changes to `main`.

## Conventions
- Work on a branch and open a PR into `main`. GitHub REST via `gh api` uses the old repo
  name `QuiteFrosty/solotosquad` (renamed to `QuiteFrosty/CommunityTrials`; GitHub redirects).
- Admin features live in GUIs reached from `/trialsadmin`. Don't add new admin slash commands
  (spec §5). Destructive admin actions need a shift-click.
- Text uses `&` colour codes through `MessageUtil`. Quest IDs are `[a-z0-9_-]{1,32}` (they are
  YAML keys).
- License: GPL-3.0-only.
