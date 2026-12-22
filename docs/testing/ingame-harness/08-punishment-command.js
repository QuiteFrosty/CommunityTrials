const L = require('./lib')
const { check, sleep } = L
;(async () => {
  const bot = await L.makeBot('Tester')
  await L.openVia(bot, '/trialsadmin'); let w = await L.clickOpen(bot, 11)
  let m = L.mark(bot); const reopen = L.waitWindow(bot, 7000)
  await L.click(bot, 15, 0, 0, 700); await L.waitChat(bot, /Type the console command/, m); bot.chat('weather thunder')
  w = await reopen
  const s = L.topSlots(w)
  check('8.2', 'set punishment command via chat', (await L.waitChat(bot, /Punishment command updated/, m)) && s[15].lore[0] === 'Current: /weather thunder' && s[15].lore.includes('(set in-game)'), s[15].lore.join(' / '))
  m = L.mark(bot); await L.click(bot, 13, 0, 0, 900)
  check('8.3', 'reset-to-config needs shift-click (values kept)', !!(await L.waitChat(bot, /Shift-click to confirm/, m)) && L.topSlots(bot.currentWindow)[11].lore[1] === 'Shame on us, failures!', L.topSlots(bot.currentWindow)[11].lore[1])
  L.closeWin(bot); L.cmd('weather clear'); await sleep(300); bot.quit(); await sleep(1000); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
