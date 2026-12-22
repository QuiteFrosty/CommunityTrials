const L = require('./lib')
const { check, sleep } = L
function questSlot (w, name) { const s = L.topSlots(w); for (const [k, v] of Object.entries(s)) if (v.name === name) return { slot: +k, ...v }; return null }
;(async () => {
  const bot = await L.makeBot('Tester')
  L.cmd('time set midnight'); L.cmd('kill @e[type=item]')
  const near = (type) => Object.values(bot.entities).filter(e => e.name === type && e.position.distanceTo(bot.entity.position) < 5).sort((a, b) => a.position.distanceTo(bot.entity.position) - b.position.distanceTo(bot.entity.position))[0]
  const killNear = async (type) => {
    const z = near(type); if (!z) return 'none'
    for (let i = 0; i < 10; i++) { if (!bot.entities[z.id]) return 'dead after ' + i; await bot.lookAt(z.position.offset(0, 1, 0)); bot.attack(z); await sleep(700) }
    return 'still alive'
  }
  const prog = async () => { const w = await L.openVia(bot, '/sidequests'); const q = questSlot(w, 'Night Watch'); L.closeWin(bot); await sleep(300); return q }
  let q = await prog(); console.log('  before:', q.lore[2])
  const start = L.logSize()
  const m = L.mark(bot)
  L.cmd('execute at Tester run summon minecraft:zombie ~1.5 ~ ~ {NoAI:1b,Health:1f,PersistenceRequired:1b}'); await sleep(1200)
  console.log('  kill:', await killNear('zombie'))
  await sleep(800)
  q = await prog()
  console.log('  log:', L.logSince(start).split('\n').filter(x => /Zombie|died|slain|killed/i.test(x)).join(' / '))
  const qc = await L.waitChat(bot, /Quest complete: Night Watch/, m)
  check('5.3', 'zombie kills reach 2/2 with quest-complete message', qc && q.lore.includes('Progress: 2 / 2'), `${qc} | ${q.lore[2]}`)
  check('5.4a', '/sidequests shows it claimable', q.lore.some(x => /Click to claim/.test(x)), q.lore.slice(-1)[0])
  let w = await L.openVia(bot, '/sidequests'); q = questSlot(w, 'Night Watch')
  const cnt = () => bot.inventory.items().filter(i => i.name === 'golden_apple').reduce((a, b) => a + b.count, 0)
  const applesBefore = cnt()
  let mm = L.mark(bot); await L.click(bot, q.slot, 0, 0, 1200)
  const applesAfter = cnt(); const q2 = questSlot(bot.currentWindow, 'Night Watch')
  check('5.4b', 'claim puts reward in inventory', (await L.waitChat(bot, /Reward claimed!/, mm)) && applesAfter === applesBefore + 3 && q2.lore.includes('Reward claimed'), `apples ${applesBefore} -> ${applesAfter}; lore end=${q2.lore.slice(-1)}`)
  mm = L.mark(bot); await L.click(bot, q.slot, 0, 0, 1200)
  check('5.5', 'second claim says already claimed, no extra items', (await L.waitChat(bot, /already claimed/, mm)) && cnt() === applesAfter, `${L.chatSince(bot, mm).join(' / ')} apples=${cnt()}`)
  L.closeWin(bot); L.cmd('time set day'); await sleep(500); bot.quit(); await sleep(1000); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
