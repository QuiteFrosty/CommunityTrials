const L = require('./lib')
const { check, sleep } = L
;(async () => {
  const bot = await L.makeBot('Tester'); const bot2 = await L.makeBot('Tester2')
  await L.openVia(bot, '/trialsadmin'); let w = await L.clickOpen(bot, 10)
  let m = L.mark(bot); await L.click(bot, 21, 0, 0, 1000)
  const r1 = await L.waitChat(bot, /deadline has passed|no paused goal/, m)
  let re = L.waitWindow(bot, 6000); await L.click(bot, 14, 0, 0, 700); bot.chat('2'); w = await re
  m = L.mark(bot); let m2 = L.mark(bot2); await L.click(bot, 21, 0, 0, 1000)
  const r2 = await L.waitChat(bot2, /has resumed/, m2)
  const st1 = L.topSlots(bot.currentWindow)[4].lore[4]
  m2 = L.mark(bot2); await L.click(bot, 23, 0, 0, 1000)
  const r3 = await L.waitChat(bot2, /paused by an admin/, m2)
  const st2 = L.topSlots(bot.currentWindow)[4].lore[4]
  m = L.mark(bot); await L.click(bot, 25, 0, 0, 900); const r4 = await L.waitChat(bot, /Shift-click to confirm resetting/, m)
  await L.click(bot, 25, 0, 1, 1000); const r5 = await L.waitChat(bot, /Goal reset/, m)
  const info = L.topSlots(bot.currentWindow)[4].lore
  check('3.7', 'Resume refuses expired goal; resume after new deadline; Stop pauses; Reset needs shift', /deadline has passed/.test(r1) && r2 && /active/.test(st1) && r3 && /paused/.test(st2) && r4 && r5 && /Progress: 0 \/ 100/.test(info[2]) && /Deadline: not set/.test(info[3]), [r1, r2, st1, r3, st2, r4, r5, info[2], info[3]].join(' | '))
  L.closeWin(bot); bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
