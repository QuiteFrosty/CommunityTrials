const L = require('./lib')
const { check, sleep } = L
;(async () => {
  L.cmd('op Tester'); L.cmd('deop Tester2'); L.cmd('gamemode survival Tester'); L.cmd('time set day')
  const bot = await L.makeBot('Tester')
  const bot2 = await L.makeBot('Tester2')
  L.cmd('clear Tester'); L.cmd('clear Tester2'); await sleep(500)
  L.cmd('give Tester minecraft:dirt 16'); L.cmd('give Tester minecraft:oak_planks 5'); await sleep(1000)

  // ===== 1. Hub =====
  let w = await L.openVia(bot, '/trials')
  const t = L.windowTitle(w)
  check('1.1', 'hub title and size', t === 'Community Trials' && w.inventoryStart === 36, `title="${t}" slots=${w && w.inventoryStart}`)
  const s = L.topSlots(w)
  const exp = { 11: 'target', 13: 'player_head', 15: 'paper', 20: 'chest', 22: 'writable_book', 24: 'book', 31: 'map' }
  const got = Object.entries(exp).map(([k, v]) => `${k}:${s[k]?.type}"${s[k]?.name}"`)
  check('1.2', 'hub button slots', Object.entries(exp).every(([k, v]) => s[k] && s[k].type === v), got.join(' | '))
  const fill = Object.keys(s).filter(k => !exp[k]).every(k => s[k].type === 'gray_stained_glass_pane')
  check('1.3', 'all other slots are filler panes', fill && Object.keys(s).length === 36, `${Object.keys(s).length} items in top`)
  console.log('  lore:', JSON.stringify({ g: s[11].lore, c: s[13].lore, v: s[15].lore, q: s[20].lore, sg: s[22].lore, h: s[24].lore, b: s[31].lore }))
  check('1.4', 'border lore shows 2000 and next expansion', s[31].lore.some(l => /2,000 x 2,000/.test(l)) && s[31].lore.some(l => /Next weekly expansion: \+100 in \d+d/.test(l)), s[31].lore.join(' / '))
  check('1.5', 'contribution & vote lore sensible', /This goal: 0/.test(s[13].lore[0]) && /Locked/.test(s[15].lore[0]), s[13].lore.join(' / ') + ' || ' + s[15].lore.join(' / '))

  // ===== 2. Menu safety =====
  const invRaw = (invSlot) => invSlot >= 9 ? invSlot + 27 : invSlot + 63 // raw slot in a 36-slot container window
  const dirtSlot = bot.inventory.slots.findIndex(x => x && x.name === 'dirt') // player inventory slot (36..44 hotbar)
  const dirtInv = dirtSlot >= 36 ? dirtSlot - 36 : dirtSlot // convert to bukkit-ish index
  // mineflayer window slot for bottom section: inventoryStart + (playerSlot - 9)
  const dirtWin = w.inventoryStart + (dirtSlot - 9)
  console.log('  dirt playerSlot', dirtSlot, 'windowSlot', dirtWin)
  // pickup click on own dirt
  await L.click(bot, dirtWin, 0, 0, 900)
  const cur = bot.currentWindow
  check('2.1', 'left-click own inventory item: no pickup (cancelled), menu still open', cur && L.windowTitle(cur) === 'Community Trials' && cur.slots[dirtWin]?.name === 'dirt' && !cur.selectedItem, `window=${L.windowTitle(cur)} slot=${cur?.slots[dirtWin]?.name} cursor=${cur?.selectedItem?.name}`)
  // clicking own inventory slots that line up with menu buttons (inv indices 20,22,24 / 11,13,15)
  const before = L.mark(bot)
  for (const raw of [38, 40, 42, 47, 49, 51, 58]) { await L.click(bot, raw, 0, 0, 500) }
  await sleep(800)
  check('2.2', 'clicking own-inventory slots aligned with buttons triggers nothing', bot.currentWindow && L.windowTitle(bot.currentWindow) === 'Community Trials' && L.chatSince(bot, before).length === 0, `window=${L.windowTitle(bot.currentWindow)} chat=${JSON.stringify(L.chatSince(bot, before))}`)
  // shift-click dirt from own inventory into the menu
  await L.click(bot, dirtWin, 0, 1, 1000)
  const s2 = L.topSlots(bot.currentWindow)
  const dirtTop = Object.values(s2).filter(x => x.type === 'dirt').length
  const dirtStill = bot.currentWindow.slots.slice(36).filter(x => x && x.name === 'dirt').reduce((a, b) => a + b.count, 0)
  check('2.3', 'shift-click from own inventory does not move items into menu', dirtTop === 0 && dirtStill === 16 && L.windowTitle(bot.currentWindow) === 'Community Trials', `dirt in top=${dirtTop}, dirt in own inv=${dirtStill}`)
  // number-key swap a menu button into hotbar
  await L.click(bot, 20, 1, 2, 1000)
  const hot = bot.currentWindow.slots[w.inventoryStart + 27 + 1]
  check('2.4', 'number-key swap on menu slot neither moves the item nor opens a menu', L.windowTitle(bot.currentWindow) === 'Community Trials' && (!hot || hot.name !== 'chest') && bot.currentWindow.slots[20]?.name === 'chest', `window=${L.windowTitle(bot.currentWindow)} hotbar2=${hot?.name} slot20=${bot.currentWindow.slots[20]?.name}`)
  // filler pane click / drop
  const b2 = L.mark(bot)
  await L.click(bot, 0, 0, 0, 900)
  await L.click(bot, 1, 0, 4, 900) // Q drop
  await L.click(bot, 2, 0, 1, 900) // shift-click filler
  const panesOwn = bot.inventory.slots.filter(x => x && x.name === 'gray_stained_glass_pane').length
  const dropped = Object.values(bot.entities).filter(e => e.name === 'item' && e.position.distanceTo(bot.entity.position) < 6).length
  check('2.5', 'filler panes cannot be taken/dropped/shift-moved', L.windowTitle(bot.currentWindow) === 'Community Trials' && !bot.currentWindow.selectedItem && panesOwn === 0 && dropped === 0 && bot.currentWindow.slots[0]?.name === 'gray_stained_glass_pane' && bot.currentWindow.slots[1]?.name === 'gray_stained_glass_pane' && L.chatSince(bot, b2).length === 0, `cursor=${bot.currentWindow.selectedItem?.name} panesInOwnInv=${panesOwn} droppedItems=${dropped} slot0=${bot.currentWindow.slots[0]?.name}`)
  L.closeWin(bot); await sleep(800)
  w = await L.openVia(bot, '/trials')
  check('2.6', 'close and reopen works', w && L.windowTitle(w) === 'Community Trials', `title=${L.windowTitle(w)}`)
  // Hub buttons work: side quests, then back via /trials
  let w2 = await L.clickOpen(bot, 20)
  check('1.6', 'hub Side Quests button opens /sidequests', w2 && L.windowTitle(w2) === 'Side Quests', `title=${L.windowTitle(w2)}`)
  w = await L.openVia(bot, '/trials')
  let m = L.mark(bot); await L.click(bot, 24, 0, 0, 1200)
  check('1.7', 'hub Help button shows help', bot.chatLog.slice(m).length > 2 && !bot.currentWindow, `${bot.chatLog.slice(m).length} lines, first="${bot.chatLog[m]?.m}"`)
  w = await L.openVia(bot, '/trials')
  m = L.mark(bot); await L.click(bot, 22, 0, 0, 1200)
  const sp = await L.waitChat(bot, /Type the plugin name/, m)
  check('1.8', 'hub Suggest button opens chat prompt', !!sp, sp)
  await L.answer(bot, 'cancel')
  check('1.9', 'cancel on suggest prompt', !!(await L.waitChat(bot, /Cancelled/, m)), L.chatSince(bot, m).join(' / '))
  w = await L.openVia(bot, '/trials')
  w2 = await L.clickOpen(bot, 15)
  check('1.10', 'hub Vote button opens vote menu (locked)', w2 && L.windowTitle(w2) === 'Plugin Vote' && L.topSlots(w2)[13]?.name === 'Voting is not open right now', `title=${L.windowTitle(w2)} 13=${L.topSlots(w2)[13]?.name}`)
  L.closeWin(bot); await sleep(500)

  // ===== 3. Admin goal flow =====
  m = L.mark(bot2)
  const wDenied = await L.openVia(bot2, '/trialsadmin')
  await sleep(500)
  check('3.4', 'Tester2 (non-op) /trialsadmin denied', !wDenied && L.chatSince(bot2, m).some(x => /permission|Unknown/i.test(x)), JSON.stringify(L.chatSince(bot2, m)))
  w = await L.openVia(bot, '/trialsadmin')
  check('3.0', 'admin master panel opens', w && L.windowTitle(w) === 'Trials Admin Panel', L.describe(w))
  w = await L.clickOpen(bot, 10)
  check('3.0b', 'Goal Manager opens', L.windowTitle(w) === 'Goal Manager', L.describe(w))
  // Set name
  m = L.mark(bot)
  let reopen = L.waitWindow(bot, 6000)
  await L.click(bot, 10, 0, 0, 800)
  const pr = await L.waitChat(bot, /Type the new goal name/, m)
  bot.chat('Dig Party &aGreen')
  w = await reopen
  let info = w && L.topSlots(w)[4]
  check('3.1', 'Set Name via chat prompt', pr && w && L.windowTitle(w) === 'Goal Manager' && info.lore[0] === 'Name: Dig Party Green' && (await L.waitChat(bot, /Goal name updated/, m)), `prompt="${pr}" lore0="${info?.lore[0]}"`)
  // invalid target
  m = L.mark(bot); reopen = L.waitWindow(bot, 6000)
  await L.click(bot, 12, 0, 0, 800); bot.chat('ten'); w = await reopen
  const inv = await L.waitChat(bot, /valid whole number/, m)
  check('3.6', 'invalid number rejected with message, menu reopens', inv && w && L.windowTitle(w) === 'Goal Manager', `msg="${inv}"`)
  m = L.mark(bot); reopen = L.waitWindow(bot, 6000)
  await L.click(bot, 12, 0, 0, 800); bot.chat('0'); w = await reopen
  const inv0 = await L.waitChat(bot, /at least 1/, m)
  check('3.6b', 'target 0 rejected', !!inv0, inv0)
  // cancel
  m = L.mark(bot); reopen = L.waitWindow(bot, 6000)
  await L.click(bot, 12, 0, 0, 800); bot.chat('cancel'); w = await reopen
  const canc = await L.waitChat(bot, /Cancelled/, m)
  info = w && L.topSlots(w)[4]
  check('3.5', 'chat prompt "cancel" aborts (target unchanged), menu reopens', canc && w && /Progress: 0 \/ 50,000/.test(info.lore[2]), `msg="${canc}" ${info?.lore[2]}`)
  // valid target 10
  m = L.mark(bot); reopen = L.waitWindow(bot, 6000)
  await L.click(bot, 12, 0, 0, 800); bot.chat('10'); w = await reopen
  info = w && L.topSlots(w)[4]
  check('3.2a', 'Set Target 10', w && /Progress: 0 \/ 10 /.test(info.lore[2]) && L.topSlots(w)[12].lore[0] === 'Current: 10', `${info?.lore[2]} | ${L.topSlots(w)[12].lore[0]}`)
  // cycle type
  const seen = []
  for (let i = 0; i < 4; i++) { await L.click(bot, 16, 0, 0, 900); seen.push(L.topSlots(bot.currentWindow)[16].lore[0]) }
  check('3.2b', 'Goal Type cycles KILL->CRAFT->FISH->MINE', /KILL/.test(seen[0]) && /CRAFT/.test(seen[1]) && /FISH/.test(seen[2]) && /MINE/.test(seen[3]), seen.join(' , '))
  // start
  const m1 = L.mark(bot), m2 = L.mark(bot2)
  await L.click(bot, 19, 0, 0, 1500)
  const bc1 = await L.waitChat(bot, /A new community goal has begun/, m1), bc2 = await L.waitChat(bot2, /A new community goal has begun/, m2)
  info = L.topSlots(bot.currentWindow)[4]
  check('3.3', 'Start New Goal broadcasts to all players, status active', bc1 && bc2 && /active/.test(info.lore[4]), `"${bc2}" | ${info.lore[4]}`)
  // start again without shift -> warned
  m = L.mark(bot); await L.click(bot, 19, 0, 0, 1000)
  check('3.3b', 'Start while running asks for shift-click', !!(await L.waitChat(bot, /already running/, m)), L.chatSince(bot, m).join('/'))
  // type change while active refused
  m = L.mark(bot); await L.click(bot, 16, 0, 0, 1000)
  check('3.3c', 'type change refused while active', !!(await L.waitChat(bot, /Stop the goal before changing/, m)), L.chatSince(bot, m).join('/'))
  L.closeWin(bot)
  await sleep(500)
  bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
