const mineflayer = require('mineflayer')
const fs = require('fs')
const nbt = require('prismarine-nbt')
// Working dir holding server/ (with console.log and the stdin.fifo) and results.jsonl.
const S = process.env.CT_TEST_DIR || require('path').resolve(__dirname, 'work')
const LOG = S + '/server/console.log'
const VERSION = '26.1.2'
let ChatMessage
const sleep = ms => new Promise(r => setTimeout(r, ms))

const results = []
function record (id, name, pass, evidence) {
  results.push({ id, name, pass, evidence })
  console.log(`${pass ? 'PASS' : 'FAIL'} [${id}] ${name} :: ${evidence}`)
  fs.appendFileSync(S + '/results.jsonl', JSON.stringify({ id, name, pass, evidence, t: Date.now() }) + '\n')
}
function check (id, name, cond, evidence) { record(id, name, !!cond, evidence); return !!cond }

function cmd (line) { fs.writeFileSync(S + '/server/stdin.fifo', line + '\n') }
function logSize () { return fs.statSync(LOG).size }
function logSince (off) {
  const fd = fs.openSync(LOG, 'r'); const len = logSize() - off
  const buf = Buffer.alloc(Math.max(0, len)); fs.readSync(fd, buf, 0, len, off); fs.closeSync(fd)
  return buf.toString('utf8')
}
async function waitLog (re, off, timeout = 15000) {
  const end = Date.now() + timeout
  while (Date.now() < end) {
    const txt = logSince(off); const m = txt.match(re)
    if (m) return m
    await sleep(200)
  }
  return null
}
async function consoleCmd (line, re, timeout = 8000) {
  const off = logSize(); cmd(line)
  if (!re) { await sleep(400); return logSince(off) }
  const m = await waitLog(re, off, timeout)
  return m ? m[0] : null
}

function text (comp) {
  if (comp == null) return ''
  try {
    if (typeof comp === 'string') { try { comp = JSON.parse(comp) } catch { return comp } }
    if (comp.type && comp.value !== undefined && typeof comp.type === 'string' && ['compound', 'string', 'list'].includes(comp.type)) comp = nbt.simplify(comp)
    return new ChatMessage(comp).toString()
  } catch (e) { return JSON.stringify(comp) }
}
function itemInfo (item) {
  if (!item) return null
  const name = item.customName != null ? text(item.customName) : item.name
  let lore = []
  const l = item.customLore
  if (l) lore = (Array.isArray(l) ? l : (l.value || [])).map(text)
  return { type: item.name, count: item.count, name, lore, slot: item.slot }
}

async function makeBot (username) {
  const bot = mineflayer.createBot({ host: '127.0.0.1', port: 25565, username, version: VERSION, auth: 'offline' })
  ChatMessage = ChatMessage || require('prismarine-chat')(VERSION)
  bot.chatLog = []
  bot.on('messagestr', (m) => { bot.chatLog.push({ t: Date.now(), m }); if (process.env.V) console.log(`  <${username}> ${m}`) })
  bot.on('kicked', r => console.log(username, 'KICKED', JSON.stringify(r)))
  bot.on('error', e => console.log(username, 'ERROR', e.message))
  await new Promise((res, rej) => { bot.once('spawn', res); bot.once('error', rej); setTimeout(() => rej(new Error('spawn timeout')), 30000) })
  await sleep(1000)
  cmd('kill @e[type=slime]'); cmd(`effect give ${username} minecraft:resistance infinite 4 true`); cmd(`effect give ${username} minecraft:saturation infinite 4 true`)
  await sleep(800)
  return bot
}
function mark (bot) { return bot.chatLog.length }
async function waitChat (bot, re, from = 0, timeout = 6000) {
  const end = Date.now() + timeout
  while (Date.now() < end) {
    for (let i = from; i < bot.chatLog.length; i++) { const m = bot.chatLog[i].m.match(re); if (m) return bot.chatLog[i].m }
    await sleep(100)
  }
  return null
}
function chatSince (bot, from) { return bot.chatLog.slice(from).map(x => x.m) }

async function waitWindow (bot, timeout = 5000) {
  return new Promise((res) => {
    const t = setTimeout(() => { bot.removeListener('windowOpen', h); res(null) }, timeout)
    function h (w) { clearTimeout(t); setTimeout(() => res(w), 400) }
    bot.once('windowOpen', h)
  })
}
async function openVia (bot, command) {
  const p = waitWindow(bot); bot.chat(command); return p
}
function windowTitle (w) { return w ? text(w.title) : null }
function topSlots (w) { const out = {}; for (let i = 0; i < w.inventoryStart; i++) { const it = w.slots[i]; if (it) out[i] = itemInfo(it) } return out }
function describe (w) { const s = topSlots(w); return Object.entries(s).filter(([, v]) => v.type !== 'gray_stained_glass_pane').map(([k, v]) => `${k}:${v.type}"${v.name}"`).join(' | ') }
async function click (bot, slot, button = 0, mode = 0, waitMs = 700) {
  await bot.clickWindow(slot, button, mode).catch(e => console.log('click err', e.message))
  await sleep(waitMs)
}
// Click that is expected to open a new window
async function clickOpen (bot, slot, button = 0, mode = 0) {
  const p = waitWindow(bot); await bot.clickWindow(slot, button, mode).catch(e => console.log('click err', e.message)); return p
}
async function answer (bot, textMsg, waitMs = 1200) { bot.chat(textMsg); await sleep(waitMs) }
function closeWin (bot) { if (bot.currentWindow) bot.closeWindow(bot.currentWindow) }

module.exports = { sleep, record, check, results, cmd, consoleCmd, logSize, logSince, waitLog, makeBot, mark, waitChat, chatSince, waitWindow, openVia, windowTitle, topSlots, describe, itemInfo, click, clickOpen, answer, closeWin, text, S, LOG }
module.exports.hubInfo = async function (bot) {
  const w = await module.exports.openVia(bot, '/trials')
  const s = module.exports.topSlots(w)
  module.exports.closeWin(bot); await module.exports.sleep(400)
  return { goal: s[11], contrib: s[13], vote: s[15], border: s[31] }
}
