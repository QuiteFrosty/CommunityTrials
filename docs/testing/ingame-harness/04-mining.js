const L = require('./lib')
const { check, sleep } = L
const { Vec3 } = require('vec3')
;(async () => {
  const bot = await L.makeBot('Tester')
  const bot2 = await L.makeBot('Tester2')
  L.cmd('kill @e[type=item]'); L.cmd('gamemode survival Tester'); L.cmd('gamemode survival Tester2')
  L.cmd('clear Tester'); await sleep(300)
  L.cmd('give Tester minecraft:diamond_shovel'); L.cmd('give Tester minecraft:dirt 8'); await sleep(1000)
  L.cmd('tp Tester2 Tester'); await sleep(1000)
  const p = bot.entity.position.floored()
  const y = p.y - 1
  const prog = async () => { const h = await L.hubInfo(bot); return { goal: h.goal.lore[1], contrib: h.contrib.lore[0], vote: h.vote.lore[0], border: h.border.lore[0], name: h.goal.name } }
  let h0 = await prog(); console.log('  start', JSON.stringify(h0))
  check('4.0', 'goal active at 0/10', /0 \/ 10/.test(h0.goal) && /This goal: 0/.test(h0.contrib), JSON.stringify(h0))
  // --- anti-farm: place a dirt block and break it
  const shovel = bot.inventory.items().find(i => i.name === 'diamond_shovel')
  const dirt = bot.inventory.items().find(i => i.name === 'dirt')
  await bot.equip(dirt, 'hand')
  const ref = bot.blockAt(new Vec3(p.x + 2, y, p.z))
  await bot.placeBlock(ref, new Vec3(0, 1, 0)).catch(e => console.log('place err', e.message))
  await sleep(600)
  const placed = bot.blockAt(new Vec3(p.x + 2, y + 1, p.z))
  console.log('  placed block:', placed?.name)
  await bot.equip(shovel, 'hand')
  await bot.dig(placed); await sleep(800)
  let h = await prog()
  check('4.4', 'anti-farm: self-placed block adds no progress', placed?.name === 'dirt' && /0 \/ 10/.test(h.goal) && /This goal: 0/.test(h.contrib), `placed=${placed?.name} after break: ${h.goal} ${h.contrib}`)
  // --- creative mode: Tester2 breaks a natural block in creative
  L.cmd('gamemode creative Tester2'); await sleep(800)
  const p2 = bot2.entity.position.floored()
  const cb = bot2.blockAt(new Vec3(p2.x - 2, p2.y - 1, p2.z + 1))
  await bot2.dig(cb).catch(e => console.log('dig2 err', e.message)); await sleep(800)
  const gone = bot2.blockAt(cb.position)?.name
  h = await prog()
  check('4.5', 'creative-mode break adds no progress', gone === 'air' && /0 \/ 10/.test(h.goal), `block now=${gone}, ${h.goal}`)
  L.cmd('gamemode survival Tester2'); await sleep(500)
  // --- dig 10 natural blocks
  const m2 = L.mark(bot2), m1 = L.mark(bot)
  const targets = []
  for (const [dx, dz] of [[1, 0], [-1, 0], [0, 1], [0, -1], [1, 1], [-1, -1], [1, -1], [-1, 1], [2, 1], [2, -1], [-2, 0], [0, 2], [0, -2]]) targets.push(new Vec3(p.x + dx, y, p.z + dz))
  let dug = 0; const progLog = []
  for (const t of targets) {
    if (dug >= 10) break
    const b = bot.blockAt(t); if (!b || b.name === 'air') continue
    await bot.dig(b).catch(e => console.log('dig err', e.message)); await sleep(350)
    if (bot.blockAt(t).name === 'air') dug++
    if (dug === 5) { const hh = await prog(); progLog.push(hh.goal + ' ' + hh.contrib) }
  }
  await sleep(1500)
  const ch2 = L.chatSince(bot2, m2)
  const milestones = ch2.filter(x => /Milestone!/.test(x))
  const complete = ch2.find(x => /GOAL COMPLETE/.test(x))
  const grows = ch2.find(x => /THE WORLD GROWS/.test(x))
  console.log('  broadcasts seen by Tester2:', JSON.stringify(ch2))
  check('4.1', 'progress & contribution increase while mining (after 5 blocks)', /5 \/ 10/.test(progLog[0]) && /This goal: 5/.test(progLog[0]), progLog[0])
  check('4.2', 'milestone broadcasts appear', milestones.length >= 1, `${milestones.length} milestones: ${milestones.slice(0, 2).join(' / ')} ... ${milestones.slice(-1)}`)
  check('4.3', 'reaching 10 broadcasts GOAL COMPLETE', !!complete, complete)
  check('4.3b', 'success bonus broadcast', !!grows, grows)
  h = await prog()
  check('4.6', 'voting unlocked in hub after completion', /Unlocked/.test(h.vote), h.vote)
  check('4.6b', 'hub shows 10/10 and contribution 10', /10 \/ 10/.test(h.goal) && /This goal: 10/.test(h.contrib), `${h.goal} ${h.contrib}`)
  // after completion: dig more
  for (const t of targets.slice(10)) { const b = bot.blockAt(t); if (b && b.name !== 'air') { await bot.dig(b).catch(() => {}); await sleep(300) } }
  const deeper = bot.blockAt(new Vec3(p.x + 1, y - 1, p.z)); await bot.dig(deeper).catch(() => {}); await sleep(600)
  h = await prog()
  check('4.7', 'progress after completion does not count', /10 \/ 10/.test(h.goal) && /This goal: 10/.test(h.contrib), `${h.goal} ${h.contrib}`)
  console.log('  waiting for border transition...')
  await sleep(21000)
  const bg = await L.consoleCmd('worldborder get', /world border is currently [\d.]+ block/)
  check('4.8', 'border +500 after 20s transition (2000 -> 2500)', /2500 block/.test(bg), bg)
  h = await prog()
  check('4.8b', 'hub border lore shows 2,500', /2,500 x 2,500/.test(h.border), h.border)
  bot.quit(); bot2.quit(); await sleep(1500); process.exit(0)
})().catch(e => { console.error('FATAL', e); process.exit(1) })
