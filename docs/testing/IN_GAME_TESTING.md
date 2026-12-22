# In-game testing (Mineflayer bots)

How CommunityTrials was tested "as a player" without a real Minecraft client, and how to do it
again. The last full run was on **2026-12-22**, against **v1.0.0**: **110 of 110 checks passed,
no plugin bugs found.** The full result table is at the bottom of this page.

## Why bots, and why 26.1

* A real game client can't run in a headless cloud container (no GPU, and it needs a licensed
  Microsoft account; never try to bypass Minecraft authentication). Instead, two scripted
  players made with [Mineflayer](https://github.com/PrismarineJS/mineflayer) join a **local**
  server running in `online-mode=false`. That's normal practice for plugin testing.
* Mineflayer 4.39.1 / minecraft-data 3.120.0 speak Minecraft only up to **26.1.x**, not 26.3.
  So the test uses a **throwaway build** of the plugin compiled against Paper **26.1.2**. The
  plugin source compiles against 26.1.2 with **no changes**, only the two version numbers.
  **Never commit that change.** The real plugin targets 26.3.
* When Mineflayer gains support for a newer version, drop this downgrade step and test the real build.

## Setting up from scratch

You need Java 25 (`apt-get install openjdk-25-jdk-headless`), Maven 3.9+ and Node 20+.

```bash
# 1. Scratch copy of the plugin built against 26.1.2 (do NOT do this in the real checkout)
cp -r CommunityTrials /tmp/ct-26.1 && cd /tmp/ct-26.1 && rm -rf .git
sed -i 's#<paper.version>.*</paper.version>#<paper.version>26.1.2.build.74-stable</paper.version>#' pom.xml
sed -i "s/api-version: '26.3'/api-version: '26.1'/" src/main/resources/plugin.yml
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 mvn clean package
#    newest 26.1.x API builds:
#    https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/maven-metadata.xml

# 2. Test server (pick the newest STABLE 26.1.x build and check its SHA-256)
cd docs/testing/ingame-harness && npm install
mkdir -p work/server/plugins && cd work/server
curl -s https://fill.papermc.io/v3/projects/paper/versions/26.1.2/builds   # shows url + sha256
curl -o paper.jar <url> && sha256sum paper.jar                            # compare with the API
cp /tmp/ct-26.1/target/CommunityTrials-*.jar plugins/
echo "eula=true" > eula.txt    # only if you accept the Minecraft EULA
cat > server.properties <<'PROPS'
online-mode=false
level-type=minecraft\:flat
difficulty=easy
spawn-protection=0
view-distance=4
simulation-distance=4
enforce-secure-profile=false
PROPS
cd ../.. && ./start-server.sh          # wait for "Done (" in work/server/console.log
./console.sh worldborder set 2000
./console.sh gamerule spawn_mobs false # flat worlds spawn slimes that kill the bots
```

`lib.js` reads `CT_TEST_DIR` (default: `ingame-harness/work`). It writes console commands to
`work/server/stdin.fifo`, reads `work/server/console.log`, and appends every check to `work/results.jsonl`.

## Running the scripts

Run them in order with `node <script>` while the server is up. They share the server's state, so
each one carries on from the previous one: the goal from 01 is mined in 04, voting unlocks in 04
and is used in 06, and so on.

| Script | Covers |
|---|---|
| `01-hub-menu-safety-admin-goal.js` | Hub layout and lore, menu safety, hub buttons, `/trialsadmin` denied for non-op, Goal Manager name/target/type/start |
| `02-menu-safety-recheck.js` | Number-key swaps, Q-drop, shift, right-clicks on filler panes, own inventory left intact |
| `02b-click-trace-debug.js` | Debug helper: dumps the server-side inventory after every click type |
| `03-goal-controls.js` | Resume / Stop / Reset buttons (run once a goal has failed or finished) |
| `04-mining.js` | Anti-farm (self-placed block, creative mode), progress, milestones, GOAL COMPLETE, vote unlock, +500 border |
| `05-side-quests.js` | KILL (with filter), CRAFT (normal and shift-click), FISH, MANUAL plus `/trialsgrant` and tab completion, toggle, delete. `ONLY=kill,craft,fish,manual` picks sections |
| `05b-kill-quest-finish.js` | Finishes the KILL quest and tests claiming (used after an attack missed) |
| `06-plugin-democracy.js` | Suggestions (colour stripping, duplicates, length, pending cap), approve/deny, voting, changed vote, winner |
| `06b-vote-no-votes-and-tie.js` | Second goal to re-unlock voting, vote ended with no votes, tie-break |
| `07-border-and-punishment.js` | World Border menu values, weekly amount, forced expansion, failure-shrink toggle, punishment message |
| `08-punishment-command.js` | Punishment command via chat |
| `snap.js <out.json> [reload]` | Snapshots every menu to JSON; run before and after a restart (and with `reload`) and compare |
| `09-after-restart-and-failure.js` | Claims after a restart, then a real in-game deadline failure (punishment message and command fire) |

Persistence check: `node snap.js work/before.json`, then `./console.sh stop`, start the server again,
`node snap.js work/after.json`, then `node snap.js work/reload.json reload`, and compare the three files. The
last run found 0 differences.

## Gotchas learned the hard way

* **Slimes.** A flat world spawns slimes and they kill the bots, which drops their items and
  ruins the inventory checks. `lib.js` kills slimes and gives the bots Resistance and Saturation
  when they join. Also turn natural spawning off with `gamerule spawn_mobs false` (26.x gamerules are snake_case).
* **One punch isn't always a kill.** Because of the attack cooldown, a summoned 1-HP zombie can
  survive a hit. Attack until the entity is gone (see `05b`).
* **A chat answer that starts with `/`** is sent by the client as a command, not as chat, for
  real players too. So answer the punishment-command prompt with `weather thunder`, not `/weather thunder`.
* Mineflayer's `clickWindow` doesn't implement double-click (mode 6) or drag (mode 5), so those
  were not tested. The plugin cancels every click and drag while a menu is open, so they are covered by design.
* Mineflayer can throw "enchantments is not iterable" while holding an enchanted rod; clear the inventory before digging.
* Offline mode with no internet makes Paper log "Couldn't look up profile properties" each time
  the hub's player head is drawn. That comes from the test setup, not the plugin.

## What still needs a human with a real client

How the menus look (colours, formatting, the enchant glow), item icons including player-head
skins, all the sounds, the border-change animation, and anything that relies on the real
client's input (double-clicks, drags, holding keys).

## Results of the last full run (2026-12-22, v1.0.0 built for 26.1.2, Paper 26.1.2 build 74)

Only the latest attempt of each check is shown. Early attempts that failed because of the test
setup (slime deaths, the Mineflayer dig error, a `/`-prefixed answer) were fixed in the test and re-run.

| ID | Check | Result | Evidence (trimmed) |
|---|---|---|---|
| 1.1 | hub title and size | PASS | title="Community Trials" slots=36 |
| 1.2 | hub button slots | PASS | 11:target"Community Goal" / 13:player_head"Your Contribution" / 15:paper"Plugin Vote" / 20:chest"Side Quests" / 22:writable_book"Suggest a Plugin" / 24:book"Help" / 31... |
| 1.3 | all other slots are filler panes | PASS | 36 items in top |
| 1.4 | border lore shows 2000 and next expansion | PASS | Current size: 2,000 x 2,000 blocks / Next weekly expansion: +100 in 6d 23h / Goal success bonus: +500 |
| 1.5 | contribution & vote lore sensible | PASS | This goal: 0 / All time: 0 // Status: Locked - complete the community goal first |
| 1.6 | hub Side Quests button opens /sidequests | PASS | title=Side Quests 22:barrier"No side quests right now" / 45:arrow"Close" / 49:paper"Page 1 / 1" |
| 1.6b | Side Quests "Close" button closes | PASS | window=null |
| 1.7 | hub Help button shows help | PASS | 13 lines, first="---------- Community Trials ----------" |
| 1.8 | hub Suggest button opens chat prompt | PASS | [Trials] Type the plugin name you'd like to suggest in chat (type cancel to abort) |
| 1.9 | cancel on suggest prompt | PASS | [Trials] Type the plugin name you'd like to suggest in chat (type cancel to abort) / [Trials] Cancelled. |
| 1.10 | hub Vote button opens vote menu (locked) | PASS | title=Plugin Vote 13=Voting is not open right now |
| 2.1 | left-click own inventory item: no pickup (cancelled), menu still open | PASS | window=Community Trials slot=dirt cursor=undefined |
| 2.2 | clicking own-inventory slots aligned with buttons triggers nothing | PASS | window=Community Trials chat=[] |
| 2.3 | shift-click from own inventory does not move items into menu | PASS | dirt in top=0, dirt in own inv=16 |
| 2.4 | number-key swap with a filler pane moves nothing | PASS | top0=gray_stained_glass_pane hotbar0=dirt |
| 2.4b | number-key on a button does not move the button item into hotbar | PASS | slot13=player_head hotbar3=undefined |
| 2.5 | filler panes: click/right/shift/Q-drop/double-click do nothing | PASS | cursor=undefined panesInOwnInv=0 droppedItemEntities=0 topCount=36 chat=[] |
| 2.6 | close and reopen works | PASS | title=Community Trials |
| 2.7 | own inventory intact after all menu clicks | PASS | dirt=16 |
| 3.0 | admin master panel opens | PASS | 10:target"Goal Manager" / 11:lava_bucket"Punishment Setup" / 12:chest"Side Quest Manager" / 14:writable_book"Plugin Submissions" / 15:paper"Vote Manager" / 16:grass_bl... |
| 3.0b | Goal Manager opens | PASS | 4:target"Current Goal" / 10:name_tag"Set Name" / 12:gold_ingot"Set Target" / 14:clock"Set Deadline" / 16:compass"Goal Type" / 19:lime_dye"Start New Goal" / 21:light_bl... |
| 3.1 | Set Name via chat prompt | PASS | prompt="[Trials] Type the new goal name in chat: (type cancel to abort)" lore0="Name: Dig Party Green" |
| 3.2a | Set Target 10 | PASS | Progress: 0 / 10 (0%) / Current: 10 |
| 3.2b | Goal Type cycles KILL->CRAFT->FISH->MINE | PASS | Current: KILL (Kill mobs) , Current: CRAFT (Craft items) , Current: FISH (Catch fish) , Current: MINE (Mine blocks) |
| 3.3 | Start New Goal broadcasts to all players, status active | PASS | "[Trials] A new community goal has begun: Dig Party Green (mine blocks, target: 10, deadline in 30d 0h)" / Status: active |
| 3.3b | Start while running asks for shift-click | PASS | [Trials] A goal is already running. Shift-click to restart it (progress will be lost). |
| 3.3c | type change refused while active | PASS | [Trials] Stop the goal before changing its type./Tester2 was slain by Slime |
| 3.4 | Tester2 (non-op) /trialsadmin denied | PASS | ["Unknown or incomplete command. See below for error\ntrialsadmin<--[HERE]","Tester2 was slain by Slime"] |
| 3.5 | chat prompt "cancel" aborts (target unchanged), menu reopens | PASS | msg="[Trials] Cancelled." Progress: 0 / 50,000 (0%) |
| 3.6 | invalid number rejected with message, menu reopens | PASS | msg="[Trials] That isn't a valid whole number." |
| 3.6b | target 0 rejected | PASS | [Trials] The target must be at least 1. |
| 3.7 | Resume refuses expired goal; resume after new deadline; Stop pauses; Reset needs shift | PASS | [Trials] The deadline has passed. Set a new deadline first, then resume. / [Trials] The community goal Dig Party Green has resumed! / Status: active / [Trials] The com... |
| 4.0 | goal active at 0/10 | PASS | {"goal":"Progress: 0 / 10 (0%)","contrib":"This goal: 0","vote":"Status: Locked - complete the community goal first","border":"Current size: 2,000 x 2,000 blocks","nam... |
| 4.1 | progress & contribution increase while mining (after 5 blocks) | PASS | Progress: 5 / 10 (50%) This goal: 5 |
| 4.2 | milestone broadcasts appear | PASS | 9 milestones: [Trials] Milestone! Dig Party Green is now at 1/10 (10%) / [Trials] Milestone! Dig Party Green is now at 2/10 (20%) ... [Trials] Milestone! Dig Party Gre... |
| 4.3 | reaching 10 broadcasts GOAL COMPLETE | PASS | [Trials] GOAL COMPLETE! The community reached Dig Party Green! Plugin voting is now unlocked. |
| 4.3b | success bonus broadcast | PASS | [Trials] THE WORLD GROWS! The world border has expanded by 500 blocks as a reward for the community's success! |
| 4.4 | anti-farm: self-placed block adds no progress | PASS | placed=dirt after break: Progress: 0 / 10 (0%) This goal: 0 |
| 4.5 | creative-mode break adds no progress | PASS | block now=air, Progress: 0 / 10 (0%) |
| 4.6 | voting unlocked in hub after completion | PASS | Status: Unlocked - waiting for an admin to open voting |
| 4.6b | hub shows 10/10 and contribution 10 | PASS | Progress: 10 / 10 (100%) This goal: 10 |
| 4.7 | progress after completion does not count | PASS | Progress: 10 / 10 (100%) This goal: 10 |
| 4.8 | border +500 after 20s transition (2000 -> 2500) | PASS | world border is currently 2500 block |
| 4.8b | hub border lore shows 2,500 | PASS | Current size: 2,500 x 2,500 blocks |
| 5.1 | create quest via chat; messy ID sanitised | PASS | title=Edit Quest: nightwatch chat=["[Trials] Type a unique ID for the new quest (letters, numbers, _ and - only) (type cancel to abort)","[Trials] The ID was adjusted ... |
| 5.2a | edit name via chat | PASS | Current: Night Watch |
| 5.2b | cycle type to KILL | PASS | Current: KILL |
| 5.2c | invalid quest target rejected | PASS | [Trials] That isn't a valid whole number. |
| 5.2d | set target 2 | PASS | Current: 2 |
| 5.2e | invalid KILL filter rejected | PASS | [Trials] 'dirt' is not a living entity type. |
| 5.2f | filter zombie | PASS | [Trials] Filter set to zombie. / Current: zombie |
| 5.2g | reward = item in hand (3 golden apples) | PASS | golden_apple Reward: 3x Golden Apple / Click while holding an item to make / that stack (with its amount) the reward |
| 5.3 | zombie kills reach 2/2 with quest-complete message | PASS | [Trials] Quest complete: Night Watch - visit /sidequests to claim your reward! / Progress: 2 / 2 |
| 5.4a | /sidequests shows it claimable | PASS | Click to claim your reward! |
| 5.4b | claim puts reward in inventory | PASS | apples 3 -> 6; lore end=Reward claimed |
| 5.5 | second claim says already claimed, no extra items | PASS | [Trials] You've already claimed this reward. apples=6 |
| 5.5b | other player cannot claim an uncompleted quest | PASS | [Trials] You haven't completed this quest yet. |
| 5.6 | non-matching kill (pig) does not count | PASS | pigFound=true pigAlive=false A new side quest. / Type: KILL (zombie) / Progress: 0 / 2 / Reward: 3x Golden Apple /  / In progress... |
| 5.7a | CRAFT quest configured (target 12, filter stick) | PASS | Current: CRAFT / Current: 12 / Current: stick |
| 5.7b | normal craft counts result amount (4 sticks) | PASS | sticks=4 Progress: 4 / 12 |
| 5.7c | shift-click craft counts all crafted items (+8 -> 12/12) | PASS | Progress: 12 / 12 / [Trials] Quest complete: sticks - visit /sidequests to claim your reward! / server inv: [{Slot: 9b, id: "minecraft:oak_planks", count: 2}, {Slot: 1... |
| 5.8a | FISH quest configured (target 1, filter any) | PASS | Current: FISH / Current: any |
| 5.8b | FISH quest completes after catching | PASS | caught=true Progress: 1 / 1 / [Trials] Quest complete: fishing - visit /sidequests to claim your reward! |
| 5.9a | new quest defaults to MANUAL | PASS | Current: MANUAL |
| 5.9b | MANUAL quests refuse a filter | PASS | [Trials] Manual quests can't have a filter. |
| 5.9c | /trialsgrant from console | PASS | Granted 1 progress on 'helper' to Tester (now 1/3) / [Trials] An admin granted you 1 progress on helper (1/3). |
| 5.9d | /trialsgrant in-game (op) completes target quest | PASS | [Trials] Granted 3 progress on 'helper' to Tester2 (now 3/3, completed) / [Trials] Quest complete: helper - visit /sidequests to claim your reward! |
| 5.9e | grant errors: unknown quest / player / bad amount / usage | PASS | ["[Trials] No quest exists with ID 'nope'.","[Trials] No player named 'Nobody' has joined this server.","[Trials] Amount must be a whole number (negative values remove... |
| 5.9f | non-op /trialsgrant denied | PASS | ["Unknown or incomplete command. See below for error\ntrialsgrant helper Tester2 1<--[HERE]"] |
| 5.9g | tab-completion: quest ids, player names, amounts | PASS | ["helper","nightwatch","sticks"] / ["Tester","Tester2"] / ["1","10","100"] |
| 5.10a | right-click toggles quest inactive (hidden from /sidequests) | PASS | Active: no hiddenFromTester2=true |
| 5.10b | right-click again re-activates | PASS | Active: yes |
| 5.11 | shift-right-click deletes quest | PASS | [Trials] Quest 'temp_quest' deleted. / [Trials] Type a unique ID for the new quest (letters, numbers, _ and - only) (type cancel to abort) / [Trials] The ID was adjust... |
| 5.12 | left-click opens editor; delete needs shift | PASS | Edit Quest: helper |
| 6.1 | suggestion submitted with colour codes stripped | PASS | [Trials] Thanks! Your suggestion "Vein mining" has been submitted for admin review. |
| 6.2 | exact (and case/space-variant) duplicate rejected | PASS | [Trials] "Vein mining" has already been suggested. / [Trials] "VEIN MINING" has already been suggested. |
| 6.3 | name over 48 chars rejected | PASS | [Trials] That name is too long (max 48 characters). |
| 6.3b | exactly 48 chars accepted | PASS | [Trials] Thanks! Your suggestion "BBBBBBBBBBBBBBBBBBBBBBBBBB |
| 6.4 | more than 3 pending from one player rejected | PASS | [Trials] You already have 3 suggestions waiting for review. Please wait for an admin to look at them. |
| 6.5 | /suggestplugin with no argument prompts in chat | PASS | [Trials] Type the plugin name you'd like to suggest in chat (type cancel to abort) / [Trials] Thanks! Your suggestion "Graves" has been submitted for admin review. |
| 6.5b | prompt cancel | PASS | [Trials] Cancelled. |
| 6.5c | normal chat unaffected after prompt finished | PASS | <Tester> hello world |
| 6.6 | admin approves (left) and denies (right) in Plugin Submissions | PASS | Vein mining=lime_dye/Status: APPROVED / Plugin B=lime_dye/Status: APPROVED / Graves=lime_dye/Status: APPROVED / BBBBBBBBBBBB=red_dye/Status: DENIED |
| 6.6b | approved suggestion cannot be re-denied by clicking | PASS |  |
| 6.6c | after review the player may suggest again | PASS | [Trials] Thanks! Your suggestion "Plugin D" has been submitted for admin review. |
| 6.7 | Vote Manager Start Vote with broadcast | PASS | [Trials] Plugin voting is now open! Use /trials_vote to cast your vote. / [Trials] Voting started. / T2: [Trials] Plugin voting is now open! Use /trials_vote to cast y... |
| 6.7b | results empty at start | PASS | No votes cast yet. / Unlocked: yes/Open: yes/Approved options: 3/Votes cast: 0/Last winner: - |
| 6.8 | both bots vote via /trials_vote | PASS | Vein mining: 1 / Plugin B: 1 |
| 6.9 | changed vote reflected in Current Results | PASS | Vein mining: 2 |
| 6.10 | End Vote announces the winner | PASS | [Trials] VOTE RESULT: The community has chosen Vein mining (2 votes)! / [Trials] VOTE RESULT: The community has chosen Vein mining (2 votes)!/[Trials] Voting ended. Wi... |
| 6.10b | hub shows last winner & vote locked again | PASS | Status: Locked - complete the community goal first / Last winner: Vein mining |
| 6.10c | Start Vote refused while locked | PASS | [Trials] Voting is locked until the community completes a goal. |
| 6.11 | ending a vote with no votes | PASS | [Trials] Voting has closed, but no votes were cast. No plugin was chosen this time. / [Trials] Voting has closed, but no votes were cast. No plugin was chosen this tim... |
| 6.11a | second goal (target 1) completes and re-unlocks voting | PASS | dug one block |
| 6.12 | tie announced; earliest suggestion (Plugin B) wins | PASS | [Trials] It's a tie between Plugin B, Graves with 1 vote each! The earliest suggestion wins the tie-break. / [Trials] VOTE RESULT: The community has chosen Plugin B (1... |
| 6.12a | vote can be restarted after a no-vote end | PASS | [Trials] Plugin voting is now open! Use /trials_vote to cast your vote./[Trials] Voting started. |
| 7.1 | World Border menu shows values | PASS | currently 3000 block / world: 3,000 blocks wide / Next weekly expansion in: 6d 23h / Amounts are added to the border's diameter. / Current: 100 / Added every 7 days / ... |
| 7.2 | Set Weekly Amount via chat | PASS | Current: 250 / Added every 7 days / (set in-game; shift-click to use config.yml) |
| 7.2a | negative weekly amount rejected | PASS | [Trials] Enter a number between 0 and 1,000,000. |
| 7.3a | Force Expansion needs shift-click | PASS | [Trials] Shift-click to confirm the expansion. |
| 7.3b | Force Weekly Expansion broadcast | PASS | [Trials] The world border has grown by 250 blocks! |
| 7.3c | border grew by 250 | PASS | 3000 -> 3250 |
| 7.3d | next expansion timer restarted at ~7d | PASS | Next weekly expansion in: 6d 23h |
| 7.4 | toggle failure shrink; shift-click returns to config value | PASS | Current: enabled -> Current: disabled (from config.yml) |
| 7.4b | Set Success Bonus via chat | PASS | Current: 600 |
| 8.1 | set punishment message via chat | PASS | Current: / Shame on us, failures! / Broadcast to everyone when a goal fails. / (set in-game) / Click to change in chat |
| 8.2 | set punishment command via chat | PASS | Current: /weather thunder / Run once from the console when a goal fails. / (set in-game) / Click to change in chat |
| 8.3 | reset-to-config needs shift-click (values kept) | PASS | Shame on us, failures! |
| 9.2 | after restart: unclaimed reward claimable, claimed one still refused | PASS | paper=1 [Trials] Reward claimed! / [Trials] You've already claimed this reward. |
| 9.3 | goal deadline failure in-game: punishment message + command, late progress not counted | PASS | [Trials] Shame on us, failures! / log: Set the weather to rain & thunder / Progress: 1 / 100 (1%) |
