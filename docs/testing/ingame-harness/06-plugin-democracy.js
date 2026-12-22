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
  L.cmd('tp Tester2 Tester'); await sleep(500)
  let r = await say(bot2, '/suggestplugin &cVein mining', /Thanks|already|too long|waiting/)
  check('6.1', 'suggestion submitted with colour codes stripped', /Your suggestion "Vein mining" has been submitted/.test(r), r)
  r = await say(bot2, '/suggestplugin &cVein mining', /Thanks|already|too long|waiting/)
  const r2 = await say(bot2, '/suggestplugin VEIN   MINING', /Thanks|already|too long|waiting/)
  check('6.2', 'exact (and case/space-variant) duplicate rejected', /already been suggested/.test(r) && /already been suggested/.test(r2), `${r} | ${r2}`)
  const long49 = 'A'.repeat(49); const long48 = 'B'.repeat(48)
  r = await say(bot2, '/suggestplugin ' + long49, /Thanks|already|too long|waiting/)
  check('6.3', 'name over 48 chars rejected', /too long \(max 48/.test(r), r)
  r = await say(bot2, '/suggestplugin Plugin B', /Thanks|already|too long|waiting/)
  const r48 = await say(bot2, '/suggestplugin ' + long48, /Thanks|already|too long|waiting/)
  check('6.3b', 'exactly 48 chars accepted', /Thanks/.test(r48), r48.slice(0, 60))
  r = await say(bot2, '/suggestplugin Plugin D', /Thanks|already|too long|waiting/)
  check('6.4', 'more than 3 pending from one player rejected', /already have 3 suggestions waiting/.test(r), r)
  // no-arg prompt
  let m = L.mark(bot); bot.chat('/suggestplugin'); const pr = await L.waitChat(bot, /Type the plugin name/, m)
  bot.chat('Graves'); const g = await L.waitChat(bot, /Thanks|already/, m)
  check('6.5', '/suggestplugin with no argument prompts in chat', pr && /"Graves" has been submitted/.test(g), `${pr} | ${g}`)
  m = L.mark(bot); bot.chat('/suggestplugin'); await L.waitChat(bot, /Type the plugin name/, m); bot.chat('cancel')
  const cc = await L.waitChat(bot, /Cancelled/, m)
  check('6.5b', 'prompt cancel', !!cc, cc)
  // chat message that is not a prompt goes to public chat (prompt consumed)
  m = L.mark(bot2); bot.chat('hello world'); const pub = await L.waitChat(bot2, /hello world/, m)
  check('6.5c', 'normal chat unaffected after prompt finished', !!pub, pub)
  // admin approve / deny
  let w = await admin(bot, 14)
  const list = Object.values(L.topSlots(w)).filter(x => x.type === 'paper' && x.name !== 'Page 1 / 1').map(x => x.name)
  console.log('  pending list:', JSON.stringify(list))
  const order = list
  m = L.mark(bot)
  for (const name of ['Vein mining', 'Plugin B', 'Graves']) { const s = slotByName(bot.currentWindow, name); await L.click(bot, s.slot, 0, 0, 900) }
  let s = slotByName(bot.currentWindow, long48); await L.click(bot, s.slot, 1, 0, 900)
  const ch = L.chatSince(bot, m)
  const icons = ['Vein mining', 'Plugin B', 'Graves', long48].map(n => { const x = slotByName(bot.currentWindow, n); return `${n.slice(0, 12)}=${x?.type}/${x?.lore[1]}` })
  check('6.6', 'admin approves (left) and denies (right) in Plugin Submissions', ch.filter(x => /Approved:/.test(x)).length === 3 && ch.some(x => /Denied: B{48}/.test(x)) && /lime_dye\/Status: APPROVED/.test(icons[0]) && /red_dye\/Status: DENIED/.test(icons[3]), icons.join(' | '))
  // reviewed items can't be re-toggled
  m = L.mark(bot); s = slotByName(bot.currentWindow, 'Vein mining'); await L.click(bot, s.slot, 1, 0, 900)
  check('6.6b', 'approved suggestion cannot be re-denied by clicking', slotByName(bot.currentWindow, 'Vein mining').type === 'lime_dye' && L.chatSince(bot, m).length === 0, L.chatSince(bot, m).join('/'))
  L.closeWin(bot); await sleep(300)
  r = await say(bot2, '/suggestplugin Plugin D', /Thanks|already|too long|waiting/)
  check('6.6c', 'after review the player may suggest again', /Thanks/.test(r), r)
  // start vote
  const m1 = L.mark(bot), m2 = L.mark(bot2)
  let ch2 = await vm(bot, 10)
  const bc = await L.waitChat(bot2, /Plugin voting is now open/, m2)
  check('6.7', 'Vote Manager Start Vote with broadcast', ch2.some(x => /Voting started/.test(x)) && !!bc, `${ch2.join(' / ')} | T2: ${bc}`)
  let res = await results(bot)
  check('6.7b', 'results empty at start', res.r[0] === 'No votes cast yet.' && res.st.includes('Open: yes'), res.r.join('/') + ' | ' + res.st.join('/'))
  let v1 = await vote(bot, 'Vein mining'); let v2 = await vote(bot2, 'Plugin B')
  console.log('  vote options:', Object.values(L.topSlots(v1.w)).filter(x => x.type !== 'gray_stained_glass_pane').map(x => x.name).join(', '))
  res = await results(bot)
  check('6.8', 'both bots vote via /trials_vote', v1.ok && v2.ok && v1.after.type === 'lime_dye' && v1.after.lore.includes('Your current vote') && res.r.includes('Vein mining: 1') && res.r.includes('Plugin B: 1'), res.r.join(' / '))
  v2 = await vote(bot2, 'Vein mining')
  res = await results(bot)
  check('6.9', 'changed vote reflected in Current Results', v2.ok && res.r.length === 1 && res.r[0] === 'Vein mining: 2', res.r.join(' / '))
  const mm2 = L.mark(bot2)
  ch2 = await vm(bot, 12)
  const vr = await L.waitChat(bot2, /VOTE RESULT/, mm2)
  check('6.10', 'End Vote announces the winner', /The community has chosen Vein mining \(2 votes\)/.test(vr || '') && ch2.some(x => /Winner: Vein mining/.test(x)), `${vr} | ${ch2.join('/')}`)
  const hub = await L.hubInfo(bot2)
  check('6.10b', 'hub shows last winner & vote locked again', hub.vote.lore.some(x => /Last winner: Vein mining/.test(x)) && /Locked/.test(hub.vote.lore[0]), hub.vote.lore.join(' / '))
  ch2 = await vm(bot, 10)
  check('6.10c', 'Start Vote refused while locked', ch2.some(x => /locked until the community completes a goal/.test(x)), ch2.join('/'))
  // ---- re-unlock via new 1-block goal
  w = await admin(bot, 10)
  const re = L.waitWindow(bot, 6000); await L.click(bot, 12, 0, 0, 700); bot.chat('1'); await re
  await L.click(bot, 19, 0, 0, 1200); L.closeWin(bot); await sleep(500)
  await bot.equip(bot.inventory.items().find(i => /shovel/.test(i.name)) || null, 'hand').catch(() => {})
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
