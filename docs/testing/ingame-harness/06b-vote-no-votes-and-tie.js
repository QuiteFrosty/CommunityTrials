const L = require('./lib')
const { check, sleep } = L
const { Vec3 } = require('vec3')
function slotByName (w, name) { const s = L.topSlots(w); for (const [k, v] of Object.entries(s)) if (v.name === name) return { slot: +k, ...v }; return null }
async function say (bot, msg, re, wait = 2500) { const m = L.mark(bot); bot.chat(msg); const r = await L.waitChat(bot, re, m, wait); return r || ('NONE: ' + L.chatSince(bot, m).join(' / ')) }
async function admin (bot, slot) { await L.openVia(bot, '/trialsadmin'); return L.clickOpen(bot, slot) }
async function results (bot) { const w = await admin(bot, 15); const r = L.topSlots(w)[14].lore; const st = L.topSlots(w)[4].lore; L.closeWin(bot); await sleep(300); return { r, st } }
async function vote (bot, name) { const w = await L.openVia(bot, '/trials_vote'); const s = slotByName(w, name); const m = L.mark(bot); if (s) await L.click(bot, s.slot, 0, 0, 1000); const after = slotByName(bot.currentWindow, name); L.closeWin(bot); await sleep(300); return { ok: !!(await L.waitChat(bot, /Vote cast/, m, 1500)), after, w } }
async function vm (bot, slot) { const w = await admin(bot, 15); const m = L.mark(bot); await L.click(bot, slot, 0, 0, 1200); L.closeWin(bot); await sleep(300); return L.chatSince(bot, m) }

;(async () => {
  const bot = await L.makeBot('Tester')
  const bot2 = await L.makeBot('Tester2')
  L.cmd('tp Tester2 Tester'); L.cmd('clear Tester'); await sleep(400); L.cmd('give Tester minecraft:diamond_shovel'); await sleep(1000)
  let w, m, ch2, v1, v2
  await bot.equip(bot.inventory.items().find(i => /shovel/.test(i.name)), 'hand')
  // ---- re-unlock via new 1-block goal
  w = await admin(bot, 10)
  console.log('  goal mgr:', L.topSlots(w)[4].lore.join(' / '))
  const re = L.waitWindow(bot, 6000); await L.click(bot, 12, 0, 0, 700); bot.chat('1'); await re
  m = L.mark(bot2); await L.click(bot, 19, 0, 0, 1200); console.log('  start:', await L.waitChat(bot2, /new community goal/, m)); L.closeWin(bot); await sleep(500)
  const p = bot.entity.position.floored()
  let dugOk = false
  for (const [dx, dz] of [[-3, 0], [0, 3], [3, 3], [-3, -3], [0, -3]]) { const b = bot.blockAt(new Vec3(p.x + dx, p.y - 1, p.z + dz)); if (b && b.name !== 'air' && b.name !== 'water') { m = L.mark(bot2); await bot.dig(b).catch(e => console.log('dig', e.message)); dugOk = !!(await L.waitChat(bot2, /GOAL COMPLETE/, m, 3000)); break } }
  check('6.11a', 'second goal (target 1) completes and re-unlocks voting', dugOk, 'dug one block')
  // no-vote end
  ch2 = await vm(bot, 10)
  const mm = L.mark(bot2)
  ch2 = await vm(bot, 12)
  const nv = await L.waitChat(bot2, /no votes were cast/, mm)
  check('6.11', 'ending a vote with no votes', !!nv && ch2.some(x => /closed with no votes cast/.test(x)), `${nv} | ${ch2.join('/')}`)
  // tie
  ch2 = await vm(bot, 10)
  check('6.12a', 'vote can be restarted after a no-vote end', ch2.some(x => /Voting started/.test(x)), ch2.join('/'))
  v1 = await vote(bot, 'Graves'); v2 = await vote(bot2, 'Plugin B')
  const mt = L.mark(bot2)
  ch2 = await vm(bot, 12)
  await sleep(500)
  const tie = await L.waitChat(bot2, /tie between/, mt); const tr = await L.waitChat(bot2, /VOTE RESULT/, mt)
  check('6.12', 'tie announced; earliest suggestion (Plugin B) wins', v1.ok && v2.ok && /tie between Plugin B, Graves/.test(tie || '') && /chosen Plugin B \(1 vote\)/.test(tr || '') && ch2.some(x => /2-way tie-break/.test(x)), `${tie} | ${tr} | ${ch2.join('/')}`)
  bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
