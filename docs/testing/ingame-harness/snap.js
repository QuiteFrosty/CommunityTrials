const L = require('./lib')
const { sleep } = L
const fs = require('fs')
async function admin (bot, slot) { await L.openVia(bot, '/trialsadmin'); return L.clickOpen(bot, slot) }
const strip = (o) => Object.fromEntries(Object.entries(o).filter(([, v]) => v.type !== 'gray_stained_glass_pane').map(([k, v]) => [k, v.name + ' :: ' + v.lore.filter(x => !/Next weekly expansion|Time left|Deadline:|Current: in |^Current: \d+d/.test(x)).join(' | ')]))
;(async () => {
  const out = process.argv[2]
  const bot = await L.makeBot('Tester')
  const bot2 = await L.makeBot('Tester2')
  const snap = {}
  if (process.argv[3] === 'reload') { const m = L.mark(bot); bot.chat('/trialsreload'); snap.reloadMsg = await L.waitChat(bot, /reloaded/, m) }
  let w = await L.openVia(bot, '/trials'); snap.hub = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await L.openVia(bot, '/sidequests'); snap.sq1 = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await L.openVia(bot2, '/sidequests'); snap.sq2 = strip(L.topSlots(w)); L.closeWin(bot2); await sleep(300)
  w = await admin(bot, 10); snap.goal = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await admin(bot, 12); snap.qm = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await admin(bot, 14); snap.subs = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await admin(bot, 15); snap.vote = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await admin(bot, 16); snap.border = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  w = await admin(bot, 11); snap.punish = strip(L.topSlots(w)); L.closeWin(bot); await sleep(300)
  snap.worldborder = await L.consoleCmd('worldborder get', /currently [\d.]+ block/)
  fs.writeFileSync(out, JSON.stringify(snap, null, 1))
  bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
