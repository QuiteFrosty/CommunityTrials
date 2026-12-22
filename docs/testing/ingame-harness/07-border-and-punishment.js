const L = require('./lib')
const { check, sleep } = L
async function admin (bot, slot) { await L.openVia(bot, '/trialsadmin'); return L.clickOpen(bot, slot) }
async function promptAnswer (bot, slot, answer, expectRe) {
  const m = L.mark(bot); const reopen = L.waitWindow(bot, 7000)
  await L.click(bot, slot, 0, 0, 700)
  const pr = await L.waitChat(bot, /Type/, m, 4000)
  bot.chat(answer)
  const w = await reopen
  const msg = expectRe ? await L.waitChat(bot, expectRe, m, 3000) : null
  return { w, pr, msg, chat: L.chatSince(bot, m) }
}
;(async () => {
  const bot = await L.makeBot('Tester')
  const bot2 = await L.makeBot('Tester2')
  const bg0 = await L.consoleCmd('worldborder get', /currently [\d.]+ block/)
  let w = await admin(bot, 16)
  let s = L.topSlots(w)
  console.log('  border menu:', JSON.stringify([4, 10, 11, 12, 13, 15].map(i => [s[i].name, s[i].lore])))
  check('7.1', 'World Border menu shows values', L.windowTitle(w) === 'World Border' && s[4].lore[0] === `world: ${Number(bg0.match(/[\d.]+/)[0]).toLocaleString('en-US')} blocks wide` && s[10].lore[0] === 'Current: 100' && s[11].lore[0] === 'Current: 500' && /from config.yml/.test(s[10].lore[2]) && /Next weekly expansion in: \d+d/.test(s[4].lore[1]), `${bg0} | ${s[4].lore.join(' / ')} | ${s[10].lore.join(' / ')}`)
  let r = await promptAnswer(bot, 10, '-5', /between 0 and/)
  check('7.2a', 'negative weekly amount rejected', !!r.msg, r.msg)
  r = await promptAnswer(bot, 10, '250', /Updated/)
  s = L.topSlots(r.w)
  check('7.2', 'Set Weekly Amount via chat', r.msg && s[10].lore[0] === 'Current: 250' && /set in-game/.test(s[10].lore[2]), s[10].lore.join(' / '))
  let m = L.mark(bot); await L.click(bot, 15, 0, 0, 1000)
  check('7.3a', 'Force Expansion needs shift-click', !!(await L.waitChat(bot, /Shift-click to confirm the expansion/, m)), L.chatSince(bot, m).join('/'))
  const m2 = L.mark(bot2); m = L.mark(bot)
  await L.click(bot, 15, 0, 1, 1200)
  const bc = await L.waitChat(bot2, /world border has grown by 250 blocks/, m2)
  check('7.3b', 'Force Weekly Expansion broadcast', !!bc && !!(await L.waitChat(bot, /Weekly expansion applied/, m)), bc)
  s = L.topSlots(bot.currentWindow)
  console.log('  next expansion after force:', s[4].lore[1])
  L.closeWin(bot)
  await sleep(21500)
  const bg1 = await L.consoleCmd('worldborder get', /currently [\d.]+ block/)
  const before = Number(bg0.match(/[\d.]+/)[0]), after = Number(bg1.match(/[\d.]+/)[0])
  check('7.3c', 'border grew by 250', after === before + 250, `${before} -> ${after}`)
  check('7.3d', 'next expansion timer restarted at ~7d', /6d 23h|7d 0h/.test(s[4].lore[1]), s[4].lore[1])
  // toggle failure shrink & shift-reset of an override
  w = await admin(bot, 16)
  await L.click(bot, 12, 0, 0, 900)
  const fsOn = L.topSlots(bot.currentWindow)[12].lore[0]
  await L.click(bot, 12, 0, 1, 900)
  const fsReset = L.topSlots(bot.currentWindow)[12].lore
  check('7.4', 'toggle failure shrink; shift-click returns to config value', fsOn === 'Current: enabled' && fsReset[0] === 'Current: disabled' && /from config.yml/.test(fsReset[1]), `${fsOn} -> ${fsReset.join(' ')}`)
  r = await promptAnswer(bot, 11, '600', /Updated/)
  check('7.4b', 'Set Success Bonus via chat', L.topSlots(r.w)[11].lore[0] === 'Current: 600', L.topSlots(r.w)[11].lore[0])
  L.closeWin(bot); await sleep(300)
  // ===== 8 punishment
  w = await admin(bot, 11)
  s = L.topSlots(w)
  console.log('  punish menu:', JSON.stringify([11, 13, 15].map(i => [s[i].name, s[i].lore])))
  r = await promptAnswer(bot, 11, '&4Shame on us, &lfailures!', /Punishment message updated/)
  s = L.topSlots(r.w)
  check('8.1', 'set punishment message via chat', r.msg && s[11].lore[1] === 'Shame on us, failures!' && s[11].lore.includes('(set in-game)'), s[11].lore.join(' / '))
  r = await promptAnswer(bot, 15, '/weather thunder', /Punishment command updated/)
  s = L.topSlots(r.w)
  check('8.2', 'set punishment command via chat (leading slash stripped)', r.msg && s[15].lore[0] === 'Current: /weather thunder' && s[15].lore.includes('(set in-game)'), s[15].lore.join(' / '))
  L.closeWin(bot)
  bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
