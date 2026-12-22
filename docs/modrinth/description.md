![CommunityTrials](https://raw.githubusercontent.com/QuiteFrosty/CommunityTrials/main/branding/banner.png)

**CommunityTrials** turns your server into a democracy that grows together. The whole community chases one shared goal before a deadline. Hit it, and players vote on the next plugin you add and the world border grows. Miss it, and the punishment you set up kicks in. Personal side quests with item rewards run alongside.

## Features

### One shared community goal
- Mine, kill, craft or fish: pick the goal type, target and deadline in-game
- Milestone broadcasts as progress climbs
- Every player sees their own contribution in `/trials`
- Anti-farming built in: player-placed blocks and cobblestone-generator blocks don't count, and neither do creative players
- Success unlocks plugin voting and a world border bonus. Failure fires a configurable message and console command

### Side quests
- Admins create quests from a menu: mine, kill, craft, fish or manual
- Optional filter to a single block, mob or item (e.g. `diamond_ore`, `zombie`, `bread`)
- Any item in your hand can be the reward; players claim it from `/sidequests`
- `/trialsgrant` for manual quests and fixes, even for offline players

### Plugin democracy
- Players suggest plugins with `/suggestplugin`
- Admins approve or deny each suggestion
- Voting stays locked until a community goal succeeds, then players vote with `/trials_vote`
- Results are announced to the whole server

### A world border that grows
- +100 blocks every week, automatically (configurable)
- +500 bonus when a community goal succeeds (configurable)
- Optional shrink on failure, smooth animated transitions, multi-world support

### Everything in-game
- One admin panel (`/trialsadmin`) for the goal, punishment, quests, submissions, voting and the world border
- Configurable sounds, messages and limits
- Safe YAML storage with autosave, and reload without losing progress

## Commands

| Command | What it does |
|---|---|
| `/trials` | Hub: goal progress, your contribution, vote status, world border |
| `/sidequests` | Browse and claim side quests |
| `/suggestplugin [name]` | Suggest a plugin for the next vote |
| `/trials_vote` | Vote for the next plugin |
| `/trialshelp` | Help page |
| `/trialsadmin` | Admin panel |
| `/trialsgrant <quest> <player> <amount>` | Grant quest progress |
| `/trialsreload` | Reload `config.yml` |

## Permissions

| Permission | Default |
|---|---|
| `communitytrials.use` | everyone |
| `communitytrials.admin` | operators |

## Requirements

- **Paper 26.3** or newer (Purpur and other Paper forks should work too)
- **Java 25**
- No other plugins required

## Getting started

1. Drop the jar into `plugins/` and start the server.
2. Set a starting world border once, e.g. `/worldborder set 2000`. The vanilla border is ~60 million blocks wide, so it can't visibly grow.
3. Run `/trialsadmin`, set your goal and press **Start**.

## Source & support

Source code, issues and releases: [github.com/QuiteFrosty/CommunityTrials](https://github.com/QuiteFrosty/CommunityTrials)

CommunityTrials is open source under the GNU GPL v3.0.
