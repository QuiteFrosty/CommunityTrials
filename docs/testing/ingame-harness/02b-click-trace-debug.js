const L = require('./lib')
const { sleep } = L
async function inv (tag) {
  const r = await L.consoleCmd('data get entity Tester Inventory', /Tester has the following entity data: .*/)
  const items = await L.consoleCmd('execute at Tester run data get entity @e[type=item,limit=1,sort=nearest,distance=..10] Item', /has the following entity data: .*|No entity was found|Found no elements/)
  console.log(tag, '|', (r || '').replace(/.*entity data: /, '').replace(/\x1b\[[0-9;]*m/g, '').slice(0, 200), '| nearItem:', (items || '').replace(/\x1b\[[0-9;]*m/g, '').slice(-80))
}
;(async () => {
  L.cmd('kill @e[type=item]')
  const bot = await L.makeBot('Tester')
  L.cmd('clear Tester'); await sleep(300); L.cmd('give Tester minecraft:dirt 16'); L.cmd('give Tester minecraft:oak_planks 5'); await sleep(1000)
  await inv('start')
  await L.openVia(bot, '/trials')
  await L.click(bot, 0, 0, 2, 1000); await inv('numkey1 on filler0')
  await L.click(bot, 13, 2, 2, 1000); await inv('numkey3 on head13')
  await L.click(bot, 0, 0, 0, 900); await inv('left filler0')
  await L.click(bot, 1, 0, 4, 900); await inv('Q filler1')
  await L.click(bot, 2, 0, 1, 900); await inv('shift filler2')
  await L.click(bot, 3, 1, 0, 900); await inv('right filler3')
  await L.click(bot, 4, 0, 6, 900); await inv('double filler4')
  L.closeWin(bot); await sleep(800); await inv('closed')
  bot.quit(); await sleep(800); process.exit(0)
})()
