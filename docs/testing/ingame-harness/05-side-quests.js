const L = require('./lib')
const { check, sleep } = L
const { Vec3 } = require('vec3')
const ONLY = process.env.ONLY // e.g. "kill,craft"
const want = (k) => !ONLY || ONLY.split(',').includes(k)

async function sqm (bot) { // open Side Quest Manager
  let w = await L.openVia(bot, '/trialsadmin'); w = await L.clickOpen(bot, 12); return w
}
async function promptAnswer (bot, slot, answer, expectRe) {
  const m = L.mark(bot); const reopen = L.waitWindow(bot, 7000)
  await L.click(bot, slot, 0, 0, 700)
  const pr = await L.waitChat(bot, /Type/, m, 4000)
  bot.chat(answer)
  const w = await reopen
  const msg = expectRe ? await L.waitChat(bot, expectRe, m, 3000) : null
  return { w, pr, msg, chat: L.chatSince(bot, m) }
}
async function createQuest (bot, rawId) {
  await sqm(bot)
  const m = L.mark(bot); const reopen = L.waitWindow(bot, 7000)
  await L.click(bot, 53, 0, 0, 700)
  const pr = await L.waitChat(bot, /unique ID/, m, 4000)
  bot.chat(rawId)
  const w = await reopen
  return { w, pr, chat: L.chatSince(bot, m) }
}
async function cycleTo (bot, type) {
  for (let i = 0; i < 6; i++) {
    const cur = L.topSlots(bot.currentWindow)[12].lore[0]
    if (cur === 'Current: ' + type) return true
    await L.click(bot, 12, 0, 0, 800)
  }
  return false
}
function questSlot (w, name) { const s = L.topSlots(w); for (const [k, v] of Object.entries(s)) if (v.name === name) return { slot: +k, ...v }; return null }
async function sideQuests (bot) { return L.openVia(bot, '/sidequests') }

;(async () => {
  const bot = await L.makeBot('Tester')
  const bot2 = await L.makeBot('Tester2')
  L.cmd('kill @e[type=item]'); L.cmd('gamemode survival Tester'); L.cmd('tp Tester2 Tester'); await sleep(500)

  if (want('kill')) {
    L.cmd('clear Tester'); await sleep(300); L.cmd('give Tester minecraft:golden_apple 3'); await sleep(1000)
    const ga = bot.inventory.items().find(i => i.name === 'golden_apple'); await bot.equip(ga, 'hand'); await sleep(300)
    let r = await createQuest(bot, 'Night.Watch!')
    check('5.1', 'create quest via chat; messy ID sanitised', r.w && L.windowTitle(r.w) === 'Edit Quest: nightwatch' && r.chat.some(x => /ID was adjusted to nightwatch/.test(x)), `title=${L.windowTitle(r.w)} chat=${JSON.stringify(r.chat)}`)
    r = await promptAnswer(bot, 10, 'Night &6Watch')
    check('5.2a', 'edit name via chat', L.topSlots(r.w)[10].lore[0] === 'Current: Night Watch', L.topSlots(r.w)[10].lore[0])
    const okType = await cycleTo(bot, 'KILL')
    check('5.2b', 'cycle type to KILL', okType, L.topSlots(bot.currentWindow)[12].lore[0])
    r = await promptAnswer(bot, 13, 'two', /valid whole number/)
    check('5.2c', 'invalid quest target rejected', !!r.msg, r.msg)
    r = await promptAnswer(bot, 13, '2')
    check('5.2d', 'set target 2', L.topSlots(r.w)[13].lore[0] === 'Current: 2', L.topSlots(r.w)[13].lore[0])
    r = await promptAnswer(bot, 15, 'dirt', /not a living entity/)
    check('5.2e', 'invalid KILL filter rejected', !!r.msg, r.msg)
    r = await promptAnswer(bot, 15, 'zombie', /Filter set to/)
    check('5.2f', 'filter zombie', !!r.msg && /zombie/i.test(L.topSlots(r.w)[15].lore[0]), `${r.msg} | ${L.topSlots(r.w)[15].lore[0]}`)
    let m = L.mark(bot); await L.click(bot, 14, 0, 0, 1000)
    const rw = L.topSlots(bot.currentWindow)[14]
    check('5.2g', 'reward = item in hand (3 golden apples)', (await L.waitChat(bot, /Reward updated/, m)) && rw.type === 'golden_apple' && rw.lore.some(x => /Reward: 3x Golden Apple/.test(x)), `${rw.type} ${rw.lore.join(' / ')}`)
    L.closeWin(bot); await sleep(500)
    // kills
    L.cmd('time set midnight'); L.cmd('kill @e[type=item]')
    L.cmd('execute at Tester run summon minecraft:pig ~1.5 ~ ~ {NoAI:1b,Health:1f}'); await sleep(1200)
    const near = (type) => Object.values(bot.entities).filter(e => e.name === type && e.position.distanceTo(bot.entity.position) < 4).sort((a, b) => a.position.distanceTo(bot.entity.position) - b.position.distanceTo(bot.entity.position))[0]
    let pig = near('pig'); if (pig) { await bot.lookAt(pig.position.offset(0, 0.5, 0)); bot.attack(pig) } await sleep(1200)
    let w = await sideQuests(bot2) // Tester2 sees quest too
    L.closeWin(bot2)
    w = await sideQuests(bot); let q = questSlot(w, 'Night Watch'); L.closeWin(bot); await sleep(300)
    check('5.6', 'non-matching kill (pig) does not count', pig && q && q.lore.some(x => x === 'Progress: 0 / 2'), `pigFound=${!!pig} pigAlive=${!!near('pig')} ${q?.lore.join(' / ')}`)
    m = L.mark(bot)
    for (let i = 0; i < 2; i++) {
      L.cmd('execute at Tester run summon minecraft:zombie ~1.5 ~ ~ {NoAI:1b,Health:1f,PersistenceRequired:1b}'); await sleep(1200)
      const z = near('zombie'); if (z) { await bot.lookAt(z.position.offset(0, 1, 0)); bot.attack(z) } await sleep(1200)
      if (i === 0) { w = await sideQuests(bot); q = questSlot(w, 'Night Watch'); L.closeWin(bot); await sleep(300); console.log('  after 1 zombie:', q?.lore[2]) }
    }
    const qc = await L.waitChat(bot, /Quest complete: Night Watch/, m)
    w = await sideQuests(bot); q = questSlot(w, 'Night Watch')
    check('5.3', 'kills reach 2/2 with quest-complete message', qc && q.lore.includes('Progress: 2 / 2'), `${qc} | ${q?.lore.join(' / ')}`)
    check('5.4a', '/sidequests shows it claimable', q.lore.some(x => /Click to claim/.test(x)), q.lore.slice(-1)[0])
    const applesBefore = bot.inventory.items().filter(i => i.name === 'golden_apple').reduce((a, b) => a + b.count, 0)
    m = L.mark(bot); await L.click(bot, q.slot, 0, 0, 1200)
    const applesAfter = bot.inventory.items().filter(i => i.name === 'golden_apple').reduce((a, b) => a + b.count, 0)
    const q2 = questSlot(bot.currentWindow, 'Night Watch')
    check('5.4b', 'claim puts reward in inventory', (await L.waitChat(bot, /Reward claimed!/, m)) && applesAfter === applesBefore + 3 && q2.lore.includes('Reward claimed'), `apples ${applesBefore} -> ${applesAfter}; lore end=${q2.lore.slice(-1)}`)
    m = L.mark(bot); await L.click(bot, q.slot, 0, 0, 1200)
    const again = bot.inventory.items().filter(i => i.name === 'golden_apple').reduce((a, b) => a + b.count, 0)
    check('5.5', 'second claim says already claimed, no extra items', (await L.waitChat(bot, /already claimed/, m)) && again === applesAfter, `${L.chatSince(bot, m).join(' / ')} apples=${again}`)
    // Tester2 has not completed it
    L.closeWin(bot); await sleep(300)
    w = await sideQuests(bot2); q = questSlot(w, 'Night Watch'); m = L.mark(bot2); await L.click(bot2, q.slot, 0, 0, 1000)
    check('5.5b', 'other player cannot claim an uncompleted quest', !!(await L.waitChat(bot2, /haven't completed/, m)), L.chatSince(bot2, m).join('/'))
    L.closeWin(bot2); await sleep(300)
    L.cmd('time set day')
  }

  if (want('craft')) {
    let r = await createQuest(bot, 'sticks')
    await cycleTo(bot, 'CRAFT')
    r = await promptAnswer(bot, 13, '12')
    r = await promptAnswer(bot, 15, 'stick', /Filter set to/)
    check('5.7a', 'CRAFT quest configured (target 12, filter stick)', /CRAFT/.test(L.topSlots(r.w)[12].lore[0]) && L.topSlots(r.w)[13].lore[0] === 'Current: 12' && /stick/i.test(L.topSlots(r.w)[15].lore[0]), [12, 13, 15].map(i => L.topSlots(r.w)[i].lore[0]).join(' | '))
    L.closeWin(bot); await sleep(500)
    L.cmd('clear Tester'); await sleep(300); L.cmd('give Tester minecraft:oak_planks 8'); await sleep(1000)
    const mcData = require('minecraft-data')(bot.version)
    const recipe = bot.recipesFor(mcData.itemsByName.stick.id, null, 1, null)[0]
    await bot.craft(recipe, 1, null).catch(e => console.log('craft err', e.message)); await sleep(1000)
    const sticks1 = bot.inventory.items().filter(i => i.name === 'stick').reduce((a, b) => a + b.count, 0)
    let w = await sideQuests(bot); let q = questSlot(w, 'sticks'); L.closeWin(bot); await sleep(400)
    check('5.7b', 'normal craft counts result amount (4 sticks)', sticks1 === 4 && q.lore.includes('Progress: 4 / 12'), `sticks=${sticks1} ${q.lore[2]}`)
    // shift-click craft: put 2 planks in grid slots 1 and 3 (vertical), shift-click result
    const planksSlot = () => bot.inventory.slots.findIndex((x, i) => i >= 9 && x && x.name === 'oak_planks')
    let ps = planksSlot(); console.log('  planks at', ps, bot.inventory.slots[ps]?.count)
    await L.click(bot, ps, 0, 0, 400) // pick up 6
    for (const s of [1, 3, 1, 3]) await L.click(bot, s, 1, 0, 300)
    await L.click(bot, ps, 0, 0, 500) // put rest back
    await sleep(600)
    console.log('  grid', [1, 2, 3, 4].map(i => bot.inventory.slots[i]?.name + 'x' + bot.inventory.slots[i]?.count).join(','), 'result', bot.inventory.slots[0]?.name, bot.inventory.slots[0]?.count)
    const m = L.mark(bot)
    await bot.clickWindow(0, 0, 1).catch(e => console.log('shift craft err', e.message)); await sleep(1500)
    const inv = await L.consoleCmd('data get entity Tester Inventory', /Tester has the following entity data: .*/)
    w = await sideQuests(bot); q = questSlot(w, 'sticks'); L.closeWin(bot); await sleep(400)
    const qc = await L.waitChat(bot, /Quest complete: sticks/, m)
    check('5.7c', 'shift-click craft counts all crafted items (+8 -> 12/12)', q.lore.includes('Progress: 12 / 12') && qc, `${q.lore[2]} | ${qc} | server inv: ${(inv || '').replace(/.*entity data: /, '').replace(/\x1b\[[0-9;]*m/g, '')}`)
  }

  if (want('fish')) {
    let r = await createQuest(bot, 'fishing')
    await cycleTo(bot, 'FISH')
    check('5.8a', 'FISH quest configured (target 1, filter any)', /FISH/.test(L.topSlots(bot.currentWindow)[12].lore[0]), L.topSlots(bot.currentWindow)[12].lore[0] + ' | ' + L.topSlots(bot.currentWindow)[15].lore[0])
    L.closeWin(bot); await sleep(400)
    L.cmd('clear Tester'); await sleep(300)
    L.cmd('execute at Tester run fill ~2 ~-3 ~-3 ~7 ~-1 ~3 minecraft:water'); await sleep(300)
    L.cmd('give Tester minecraft:fishing_rod[enchantments={lure:3}]'); await sleep(1200)
    let rod = bot.inventory.items().find(i => i.name === 'fishing_rod')
    if (!rod) { L.cmd('give Tester minecraft:fishing_rod'); await sleep(1000); rod = bot.inventory.items().find(i => i.name === 'fishing_rod') }
    await bot.equip(rod, 'hand')
    const p = bot.entity.position
    await bot.lookAt(new Vec3(Math.floor(p.x) + 5, p.y - 1, Math.floor(p.z) + 0.5))
    const m = L.mark(bot); let caught = false
    for (let i = 0; i < 3 && !caught; i++) {
      try { await Promise.race([bot.fish(), sleep(70000).then(() => { throw new Error('fish timeout') })]); caught = true } catch (e) { console.log('  fish attempt', i, e.message); bot.activateItem(); await sleep(500) }
    }
    await sleep(1500)
    const w = await sideQuests(bot); const q = questSlot(w, 'fishing'); L.closeWin(bot); await sleep(300)
    const qc = await L.waitChat(bot, /Quest complete: fishing/, m, 1000)
    check('5.8b', 'FISH quest completes after catching', caught && q.lore.includes('Progress: 1 / 1') && qc, `caught=${caught} ${q?.lore[2]} | ${qc}`)
  }

  if (want('manual')) {
    let r = await createQuest(bot, 'helper')
    check('5.9a', 'new quest defaults to MANUAL', L.topSlots(r.w)[12].lore[0] === 'Current: MANUAL', L.topSlots(r.w)[12].lore[0])
    let m = L.mark(bot); await L.click(bot, 15, 0, 0, 900)
    check('5.9b', 'MANUAL quests refuse a filter', !!(await L.waitChat(bot, /can't have a filter/, m)), L.chatSince(bot, m).join('/'))
    r = await promptAnswer(bot, 13, '3')
    L.closeWin(bot); await sleep(400)
    m = L.mark(bot)
    const cg = await L.consoleCmd('trialsgrant helper Tester 1', /Granted 1 progress.*/)
    const tg = await L.waitChat(bot, /An admin granted you 1 progress/, m)
    check('5.9c', '/trialsgrant from console', /now 1\/3/.test(cg || '') && !!tg, `${cg} | ${tg}`)
    const m2 = L.mark(bot2); m = L.mark(bot)
    bot.chat('/trialsgrant helper Tester2 3')
    const sg = await L.waitChat(bot, /Granted 3 progress/, m)
    const t2 = await L.waitChat(bot2, /Quest complete: helper/, m2)
    check('5.9d', '/trialsgrant in-game (op) completes target quest', /3\/3, completed/.test(sg || '') && !!t2, `${sg} | ${t2}`)
    m = L.mark(bot)
    bot.chat('/trialsgrant nope Tester 1'); bot.chat('/trialsgrant helper Nobody 1'); bot.chat('/trialsgrant helper Tester x'); bot.chat('/trialsgrant helper'); await sleep(1500)
    const errs = L.chatSince(bot, m)
    check('5.9e', 'grant errors: unknown quest / player / bad amount / usage', errs.some(x => /No quest exists/.test(x)) && errs.some(x => /No player named 'Nobody'/.test(x)) && errs.some(x => /whole number/.test(x)) && errs.some(x => /Usage/.test(x)), JSON.stringify(errs))
    m = L.mark(bot2); bot2.chat('/trialsgrant helper Tester2 1'); await sleep(1000)
    check('5.9f', 'non-op /trialsgrant denied', L.chatSince(bot2, m).some(x => /Unknown or incomplete|permission/i.test(x)), JSON.stringify(L.chatSince(bot2, m)))
    let tc1 = [], tc2 = [], tc3 = []
    try { tc1 = await bot.tabComplete('/trialsgrant ', false, false, 3000) } catch (e) { console.log('tc err', e.message) }
    try { tc2 = await bot.tabComplete('/trialsgrant helper Te', false, false, 3000) } catch (e) { console.log('tc err', e.message) }
    try { tc3 = await bot.tabComplete('/trialsgrant helper Tester2 ', false, false, 3000) } catch (e) { console.log('tc err', e.message) }
    const names = (a) => a.map(x => typeof x === 'string' ? x : x.match)
    check('5.9g', 'tab-completion: quest ids, player names, amounts', ['helper', 'nightwatch'].every(x => names(tc1).includes(x)) && ['Tester', 'Tester2'].every(x => names(tc2).includes(x)) && names(tc3).includes('10'), `${JSON.stringify(names(tc1))} | ${JSON.stringify(names(tc2))} | ${JSON.stringify(names(tc3))}`)
    // toggle active via right-click in manager
    let w = await sqm(bot); let q = questSlot(w, 'helper')
    await L.click(bot, q.slot, 1, 0, 1000)
    q = questSlot(bot.currentWindow, 'helper')
    const lore1 = q?.lore.find(x => /^Active/.test(x))
    L.closeWin(bot); await sleep(300)
    let w2 = await sideQuests(bot2); const hiddenFor2 = !questSlot(w2, 'helper'); L.closeWin(bot2); await sleep(300)
    check('5.10a', 'right-click toggles quest inactive (hidden from /sidequests)', lore1 === 'Active: no' && hiddenFor2, `${lore1} hiddenFromTester2=${hiddenFor2}`)
    w = await sqm(bot); q = questSlot(w, 'helper'); await L.click(bot, q.slot, 1, 0, 1000)
    q = questSlot(bot.currentWindow, 'helper'); const lore2 = q?.lore.find(x => /^Active/.test(x))
    check('5.10b', 'right-click again re-activates', lore2 === 'Active: yes', lore2)
    L.closeWin(bot); await sleep(300)
    // shift-right-click delete
    r = await createQuest(bot, 'temp quest')
    w = await sqm(bot); q = questSlot(w, 'temp_quest')
    m = L.mark(bot)
    await bot.clickWindow(q.slot, 1, 1).catch(e => console.log('shift-right err', e.message)); await sleep(1200)
    const del = await L.waitChat(bot, /Quest 'temp_quest' deleted/, m)
    check('5.11', 'shift-right-click deletes quest', del && !questSlot(bot.currentWindow, 'temp_quest'), `${del} | ${r.chat.join(' / ')}`)
    // left click opens editor; edit-menu TNT plain click warns
    q = questSlot(bot.currentWindow, 'helper'); w = await L.clickOpen(bot, q.slot, 0, 0)
    m = L.mark(bot); await L.click(bot, 22, 0, 0, 900)
    check('5.12', 'left-click opens editor; delete needs shift', L.windowTitle(w) === 'Edit Quest: helper' && !!(await L.waitChat(bot, /Shift-click to confirm deletion/, m)), L.windowTitle(w))
    L.closeWin(bot)
  }
  await sleep(500); bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
