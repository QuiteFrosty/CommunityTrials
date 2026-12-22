# Publishing CommunityTrials on Modrinth

Everything needed to create the Modrinth project, keep it updated automatically, and take
the in-game screenshots.

## 1. Create the project

On [modrinth.com](https://modrinth.com) → **Create a project**.

| Field | Value |
|---|---|
| Name | `CommunityTrials` |
| URL / slug | `communitytrials` |
| Project type | Plugin |
| Summary | `A shared community goal, side quests, plugin voting and a world border that grows. Work together, grow the world.` |
| Icon | [`branding/icon.png`](../../branding/icon.png) (512×512) |
| Description | Paste [`description.md`](description.md) |
| Categories | Game Mechanics, Management, Social |
| Loaders | Paper, Purpur |
| Environment | Server-side only |
| License | The license you choose for the repository (see below) |
| Source code | `https://github.com/QuiteFrosty/CommunityTrials` |
| Issues | `https://github.com/QuiteFrosty/CommunityTrials/issues` |

> **License:** the repository has no `LICENSE` file yet, and Modrinth asks for one. Pick a
> license (MIT if you want anyone to reuse the code freely; GPL-3.0 if changes must stay
> open source), add it to the repo, then select the same one on Modrinth.

## 2. Gallery

Upload these from [`branding/gallery/`](../../branding/gallery/). They are feature overviews,
not in-game screenshots, so keep the titles honest:

| File | Title | Description |
|---|---|---|
| `1-community-goal.png` (featured) | Community goal | One shared goal with milestones, contributions and a deadline |
| `2-side-quests.png` | Side quests | Personal quests with filters and item rewards |
| `3-plugin-democracy.png` | Plugin democracy | Suggest, review, unlock, vote |
| `4-world-border.png` | World border growth | Weekly growth plus a bonus for every goal you hit |
| `5-admin-panel.png` | Admin panel | Everything configured in-game |

Add real in-game screenshots next to them (section 4).

## 3. Automatic uploads from GitHub releases

The `Release` workflow can upload every new version to Modrinth by itself. One-time setup:

1. Create the Modrinth project (step 1) and upload the first version by hand, or let the
   workflow do it.
2. On Modrinth: **Settings → PATs → Create a PAT** with the **Create versions** scope. Copy it.
3. On GitHub: **Settings → Secrets and variables → Actions**
   - **Secrets** tab → New secret `MODRINTH_TOKEN` = the PAT
   - **Variables** tab → New variable `MODRINTH_PROJECT_ID` = the project ID (shown on the
     Modrinth project page under the ⋯ menu → *Copy ID*)
   - Optional variables: `MODRINTH_GAME_VERSIONS` (default `26.3`, comma-separated, must
     match Modrinth's version names) and `MODRINTH_LOADERS` (default `paper,purpur`)

Without `MODRINTH_PROJECT_ID`, the Modrinth step is skipped and only the GitHub Release is made.

## 4. In-game screenshots to take

Use a test server, 1920×1080, GUI scale 3, and press **F1** where noted to hide the HUD.
Quick setup so every screen has something to show:

```
/worldborder set 2000
/trialsadmin      → Goal Manager: Set Name "Mine 500 blocks", Goal Type MINE, Set Target 500, Start New Goal
/trialsadmin      → Side Quest Manager: create "diamond_hunter" (MINE, filter diamond_ore, target 5)
/suggestplugin Vein mining        (and two or three more)
/trialsadmin      → Plugin Submissions: approve them
/trialsgrant diamond_hunter <you> 5
```

| # | Screen | How |
|---|---|---|
| 1 | `/trials` hub | Mine a little first so the progress bar and your contribution aren't zero |
| 2 | `/sidequests` | With `diamond_hunter` complete, so it glows with *Click to claim your reward!* |
| 3 | Milestone + goal-complete chat | Lower the target to just above your progress, then mine past it; open chat (**T**) |
| 4 | `/trials_vote` | After the goal completes: Vote Manager → Start Vote, then open the ballot |
| 5 | `/trialsadmin` master panel | Hover the Goal Manager so its tooltip shows |
| 6 | Goal Manager | Shows the goal settings and the Start / Stop (Pause) / Reset buttons |
| 7 | World border growing | Stand near the edge, `/trialsadmin` → World Border → *Force Weekly Expansion Now*, then press **F1** and take the shot during the 20-second animation |

Name them after the table (e.g. `screenshot-1-hub.png`) and add them to the Modrinth gallery.
