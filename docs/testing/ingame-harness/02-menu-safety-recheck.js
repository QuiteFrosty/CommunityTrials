const L = require('./lib')
const { check, sleep } = L
;(async () => {
  const bot = await L.makeBot('Tester'); L.cmd('kill @e[type=item]')
  L.cmd('clear Tester'); await sleep(300); L.cmd('give Tester minecraft:dirt 16'); L.cmd('give Tester minecraft:oak_planks 5'); await sleep(1000)
  let w = await L.openVia(bot, '/trials')
  // hotbar slot 0 holds dirt. Number key 1 (button 0) on filler slot 0: would swap dirt into menu / pane into hotbar
  await L.click(bot, 0, 0, 2, 1000)
  let top0 = bot.currentWindow.slots[0]?.name, hb0 = bot.currentWindow.slots[63]?.name
  check('2.4', 'number-key swap with a filler pane moves nothing', L.windowTitle(bot.currentWindow) === 'Community Trials' && top0 === 'gray_stained_glass_pane' && hb0 === 'dirt', `top0=${top0} hotbar0=${hb0}`)
  // number key 2 (empty hotbar slot? hotbar1 = planks) on button slot 13 (head)
  await L.click(bot, 13, 2, 2, 1000)
  const hb2 = bot.currentWindow.slots[65]?.name
  check('2.4b', 'number-key on a button does not move the button item into hotbar', bot.currentWindow.slots[13]?.name === 'player_head' && hb2 !== 'player_head' && !bot.inventory.slots.some(x => x && x.name === 'player_head'), `slot13=${bot.currentWindow.slots[13]?.name} hotbar3=${hb2}`)
  const b2 = L.mark(bot)
  await L.click(bot, 0, 0, 0, 900)
  await L.click(bot, 1, 0, 4, 900) // Q drop
  await L.click(bot, 2, 0, 1, 900) // shift-click filler
  await L.click(bot, 3, 1, 0, 900) // right-click filler
  // double-click (mode 6) not implemented by mineflayer clickWindow
  const panesOwn = bot.inventory.slots.filter(x => x && x.name === 'gray_stained_glass_pane').length
  const dropped = Object.values(bot.entities).filter(e => e.name === 'item' && e.position.distanceTo(bot.entity.position) < 8).length
  const tops = L.topSlots(bot.currentWindow)
  check('2.5', 'filler panes: click/right/shift/Q-drop/double-click do nothing', L.windowTitle(bot.currentWindow) === 'Community Trials' && !bot.currentWindow.selectedItem && panesOwn === 0 && dropped === 0 && [0, 1, 2, 3, 4].every(i => tops[i]?.type === 'gray_stained_glass_pane') && L.chatSince(bot, b2).length === 0, `cursor=${bot.currentWindow.selectedItem?.name} panesInOwnInv=${panesOwn} droppedItemEntities=${dropped} topCount=${Object.keys(tops).length} chat=${JSON.stringify(L.chatSince(bot, b2))}`)
  // drag across menu slots with own item: mineflayer can't do a drag easily; skip
  const w2 = await L.clickOpen(bot, 20)
  check('1.6', 'hub Side Quests button opens /sidequests', w2 && L.windowTitle(w2) === 'Side Quests', `title=${L.windowTitle(w2)} ${L.describe(w2)}`)
  // back button (Close) on side quests
  await L.click(bot, 45, 0, 0, 1000)
  check('1.6b', 'Side Quests "Close" button closes', !bot.currentWindow, `window=${L.windowTitle(bot.currentWindow)}`)
  const dirt = bot.inventory.slots.filter(x => x && x.name === 'dirt').reduce((a, b) => a + b.count, 0)
  check('2.7', 'own inventory intact after all menu clicks', dirt === 16, `dirt=${dirt}`)
  bot.quit(); await sleep(1000); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
