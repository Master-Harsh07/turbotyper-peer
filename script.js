const $ = id => document.getElementById(id);
const esc = s => String(s).replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const rnd = a => a[Math.floor(Math.random() * a.length)];
const input = $("typed");

/* ---------- race settings and text ---------- */
const DUR_LABEL = {30:"30 seconds", 60:"1 minute", 300:"5 minutes", 600:"10 minutes"};
const DIFF_LABEL = {easy:"Easy", medium:"Medium", hard:"Hard"};
const BOT_WPM = {easy:30, medium:45, hard:65};
const cleanDur = v => DUR_LABEL[Number(v)] ? Number(v) : 60;
const cleanDiff = v => DIFF_LABEL[v] ? v : "medium";

const EASY = ("the and run fast car road race time hand key type fox dog sun blue red light wind jump over near far good best win play " +
  "home day night step move turn stop start line lap wheel speed flag track team big small quick slow wave fire ring drive ride point " +
  "word text cloud rain tree stone river fish bird gold hill lake sand wood ball door book cake moon star ship tent").split(" ");
const MED = {
  adj:"quick calm bright steady brave clever quiet heavy gentle sharp young golden narrow loud smooth patient cheerful".split(" "),
  noun:"driver engine mountain river tiger keyboard window garden captain teacher bridge lantern farmer pilot harbor racer valley rocket market".split(" "),
  tv:"followed crossed watched passed reached carried noticed repaired chased remembered studied".split(" "),
  iv:"smiled waited stopped arrived laughed shouted vanished".split(" "),
  adv:"carefully quickly quietly slowly bravely easily safely early".split(" ")
};
const HARD = {
  adj:"relentless treacherous meticulous enormous unpredictable ancient fragile magnificent stubborn exhausted".split(" "),
  noun:"mechanic championship thunderstorm architect circuit sculptor expedition volcano apprentice laboratory".split(" "),
  tv:"reconstructed investigated outmaneuvered documented rehearsed overtook".split(" "),
  iv:"hesitated collapsed celebrated disappeared protested".split(" "),
  adv:"relentlessly methodically unexpectedly gracefully reluctantly".split(" ")
};
function sentence(hard){
  const W = hard ? HARD : MED, k = Math.floor(Math.random() * 3), n = () => 2 + Math.floor(Math.random() * 98);
  const a = () => rnd(W.adj), o = () => rnd(W.noun), tv = () => rnd(W.tv), iv = () => rnd(W.iv), av = () => rnd(W.adv);
  let s;
  if(!hard){
    s = k === 0 ? "The " + a() + " " + o() + " " + tv() + " the " + a() + " " + o() + " " + av() + "."
      : k === 1 ? "The " + o() + " " + iv() + " " + av() + " before the " + o() + " " + iv() + "."
      : "Every " + o() + " " + tv() + " a " + a() + " " + o() + ", and the " + o() + " " + iv() + ".";
  } else {
    s = k === 0 ? "On lap " + n() + ", the " + a() + " " + o() + " " + tv() + " the " + a() + " " + o() + " " + av() + "."
      : k === 1 ? '"' + a() + " " + o() + " " + iv() + '," said the ' + o() + "; nobody believed it."
      : n() + " " + o() + "s (all " + a() + ") " + tv() + " the " + o() + ", then " + iv() + ": " + n() + "% sure!";
  }
  return s[0].toUpperCase() + s.slice(1);
}
function makeText(diff, sec){
  const need = Math.max(240, Math.round(sec / 60 * 115 * 5));   // long enough that only a very fast typist reaches the end
  let out = "";
  while(out.length < need){
    if(diff === "easy"){ const w = []; for(let i = 0; i < 8; i++) w.push(rnd(EASY)); out += w.join(" ") + " "; }
    else out += sentence(diff === "hard") + " ";
  }
  return out.trim();
}

/* ---------- state ---------- */
let text = "", lines = [], starts = [], pos = 0, errors = 0, streak = 0, stallSec = 0, startT = 0, endT = 0, durMs = 60000;
let locked = false, running = false, done = false, myId = "me";
let mode = "single", isHost = false, players = [], botsOn = false, lastBotT = 0;
let peer = null, conns = {}, hostConn = null, room = "", racing = false, sendTimer = null, stateTimer = null;
let cfg = {dur:60, diff:"medium"};

/* ---------- typing engine ---------- */
function elapsed(){ return startT ? (done ? endT : performance.now()) - startT : 0; }
function wpm(){ const e = elapsed(); return e > 1500 ? Math.round(pos / 5 / (e / 60000)) : 0; }
function acc(){ const t = pos + errors; return t ? Math.round(pos / t * 100) : 100; }
function fmt(ms){ const s = Math.max(0, Math.ceil(ms / 1000)); return Math.floor(s / 60) + ":" + String(s % 60).padStart(2, "0"); }

function setText(t){
  text = t; lines = []; starts = [];
  let i = 0;
  while(i < text.length){
    let j = i + 52;
    if(j < text.length){ const k = text.lastIndexOf(" ", j - 1); if(k > i) j = k + 1; } else j = text.length;
    lines.push(text.slice(i, j)); starts.push(i); i = j;
  }
}

function render(){
  if(!lines.length){ $("passage").innerHTML = ""; return; }
  let li = lines.length - 1;
  while(li > 0 && starts[li] > pos) li--;
  const from = Math.max(0, li - 1), to = Math.min(lines.length - 1, li + 2);
  let html = "";
  for(let n = from; n <= to; n++){
    const s = starts[n], e = s + lines[n].length;
    if(e <= pos) html += '<div class="ln ok">' + esc(lines[n]) + '</div>';
    else if(s > pos) html += '<div class="ln">' + esc(lines[n]) + '</div>';
    else {
      const k = pos - s;
      html += '<div class="ln"><span class="ok">' + esc(lines[n].slice(0, k)) + '</span><span class="cur">' + esc(lines[n][k]) +
        '</span>' + esc(lines[n].slice(k + 1)) + '</div>';
    }
  }
  $("passage").innerHTML = html;
}

function clearNote(){ $("stall").textContent = ""; $("stall").classList.remove("bad"); }

function resetRace(t){
  setText(t); pos = 0; errors = 0; streak = 0; stallSec = 0; startT = 0; endT = 0;
  locked = false; done = false; running = false;
  $("result").classList.add("hide"); clearNote();
  render();
}

function typeChar(ch){
  if(!running || locked || done) return;
  if(!startT){ startT = performance.now(); onGo(); }
  if(ch === text[pos]){
    pos++; streak = 0; render();
    if(pos >= text.length) finish();
  } else {
    errors++; streak++;
    const ms = Math.min(2000, 700 + (streak - 1) * 300);   // repeated mistakes = longer stall
    locked = true; stallSec += ms / 1000;
    $("stall").textContent = "Wrong key. Engine stalled for " + (ms / 1000).toFixed(1) + "s."; $("stall").classList.add("bad");
    const p = $("passage"); p.classList.remove("flash"); void p.offsetWidth; p.classList.add("flash");
    setTimeout(() => { locked = false; clearNote(); }, ms);
  }
}

input.addEventListener("input", e => {
  const s = e.inputType === "insertFromPaste" ? "" : (e.data || input.value);
  input.value = "";
  for(const ch of String(s)) typeChar(ch);
});
document.addEventListener("keydown", () => { if(running && document.activeElement !== input) input.focus(); });
$("passage").addEventListener("click", () => input.focus());

function finish(){
  done = true; endT = performance.now(); running = false;
  if(mode === "single") botsOn = false;
  showResult("Finished");
}
function timeUp(){
  done = true; endT = startT + durMs; running = false; locked = false; clearNote();
  if(mode === "single") botsOn = false;
  showResult("Time's up");
}

function showResult(title){
  $("rTitle").textContent = title;
  const st = [["Speed", wpm() + " WPM"], ["Accuracy", acc() + "%"], ["Mistakes", errors],
    ["Characters", pos], ["Lost to stalls", stallSec.toFixed(1) + "s"]];
  $("rText").innerHTML = st.map(s => "<div><span>" + s[0] + "</span><b>" + s[1] + "</b></div>").join("");
  $("result").classList.remove("hide");
  $("bAgain").classList.toggle("hide", mode === "multi" && !isHost);
}

function tick(){
  if(running && startT && !done && elapsed() >= durMs) timeUp();
  $("wpm").textContent = wpm(); $("acc").textContent = acc() + "%";
  $("err").textContent = errors; $("time").textContent = fmt(durMs - elapsed());
  frame();
  requestAnimationFrame(tick);
}

/* ---------- race: cars, bots, standings ---------- */
const BOTS = ["Turbo", "Blaze", "Nitro", "Viper", "Bolt"];
const COLORS = ["#e4572e", "#1f6fd1", "#e8b400", "#1a9c8a", "#8a94a6", "#c2307a", "#4f9d2d", "#d97b1d", "#2a3d8f", "#a3472c"];
const NUMS = ["7", "14", "27", "33", "44", "55", "63", "77", "88", "99"];

function ordinal(n){ const s = ["th","st","nd","rd"], v = n % 100; return n + (s[(v - 20) % 10] || s[v] || s[0]); }
function show(id){ ["menu", "lobby", "race"].forEach(s => { const e = $(s); if(e) e.classList.toggle("hide", s !== id); }); }
function myName(){ return ($("name").value.trim() || "Racer").slice(0, 12); }
function newPlayer(id, name){ return {id, name, p:0, wpm:0, err:0, fin:false, full:false, place:0}; }
function resetPlayer(r){ r.p = 0; r.wpm = 0; r.err = 0; r.fin = false; r.full = false; r.place = 0; }
// fin = this racer is done (reached the end or time ran out); full = reached the end of the text
function markFinish(r){
  r.fin = true;
  if((+r.p || 0) >= 1){ r.full = true; r.place = players.filter(x => x.full).length; }
}
function sorted(){ return players.slice().sort((a, b) => (b.full - a.full) || (a.full ? a.place - b.place : (b.p - a.p) || (b.wpm - a.wpm))); }
function rank(){ return sorted().findIndex(r => r.id === myId); }

function startSingle(){
  mode = "single"; myId = "me"; show("race");
  const diff = cleanDiff($("diff").value), sec = cleanDur($("dur").value), base = BOT_WPM[diff];
  durMs = sec * 1000;
  const names = BOTS.slice().sort(() => Math.random() - .5).slice(0, 4);
  players = [newPlayer("me", myName())].concat(names.map((n, i) => {
    const b = newPlayer("b" + i, n);
    b.bot = true; b.cps = base * (0.75 + Math.random() * 0.5) * 5 / 60; b.seed = Math.random() * 9; b.stallUntil = 0;
    return b;
  }));
  botsOn = false; resetRace(makeText(diff, sec)); running = true; input.focus();
  $("stall").textContent = "Start typing to begin the race.";
}

function onGo(){   // the player pressed the first key: cars start moving
  if(mode === "single"){ botsOn = true; lastBotT = performance.now(); clearNote(); }
}

function moveBots(){
  const now = performance.now(), dt = Math.min((now - lastBotT) / 1000, .1); lastBotT = now;
  players.forEach(r => {
    if(!r.bot || r.fin || now < r.stallUntil) return;
    if(Math.random() < 0.25 * dt) r.stallUntil = now + 700;            // bots make mistakes too
    r.p += r.cps * (0.85 + 0.3 * Math.sin(now / 1250 + r.seed)) * dt / text.length;
    r.wpm = Math.round(r.cps * 12);
    if(r.p >= 1){ r.p = 1; markFinish(r); }
  });
}

function carSvg(i){
  return '<svg viewBox="0 0 160 52" aria-hidden="true"><use href="#car"/><text x="68" y="32" text-anchor="middle" font-size="7.6" ' +
    'font-weight="800" fill="#111" font-family="Archivo,Arial,sans-serif">' + NUMS[i % NUMS.length] + '</text></svg>';
}
function laneHeight(n){ return n <= 5 ? 78 : n <= 8 ? 66 : n <= 12 ? 54 : 44; }

function drawTrack(){
  const t = $("track"), key = players.map(r => r.id).join();
  if(t.dataset.k !== key){
    t.dataset.k = key;
    t.style.setProperty("--lh", laneHeight(players.length) + "px");
    t.innerHTML = players.map((r, i) => '<div class="lane' + (r.id === myId ? ' me' : '') + '"><span class="nm">' + esc(r.name) +
      '</span><div class="road"><div class="car" style="--c:' + COLORS[i % COLORS.length] + '">' + carSvg(i) +
      '</div></div><span class="pc">0%</span></div>').join("");
  }
  players.forEach((r, i) => {
    const lane = t.children[i]; if(!lane) return;
    const p = Math.min(1, Math.max(0, +r.p || 0)), car = lane.querySelector(".car");
    car.style.left = (p * 100) + "%"; car.style.transform = "translateX(-" + (p * 100) + "%)";
    lane.querySelector(".pc").textContent = Math.round(p * 100) + "%";
  });
}

function drawBoard(){
  $("board").innerHTML = sorted().map(r => '<li' + (r.id === myId ? ' class="me"' : "") + '><span class="who">' + esc(r.name) +
    (r.id === myId ? " (you)" : "") + '</span><span class="sc">' + (r.full ? "Reached the end" : Math.round((+r.p || 0) * 100) + "%") +
    ", " + (+r.wpm || 0) + " WPM</span></li>").join("");
}

function allDone(){ return mode === "single" || players.every(r => r.fin); }

function frame(){
  const me = players.find(r => r.id === myId);
  if(me){
    me.p = text ? pos / text.length : 0; me.wpm = wpm(); me.err = errors;
    if(done && !me.fin){ if(mode === "single" || isHost) markFinish(me); else me.fin = true; }
  }
  if(mode === "single" && botsOn && !done) moveBots();
  drawTrack(); drawBoard();
  if(players.length) $("pos").textContent = (rank() + 1) + "/" + players.length;
  if(done && me){
    $("rTitle").textContent = me.full ? (me.place === 1 ? "You won the race" : "You finished " + ordinal(me.place) + " of " + players.length)
      : allDone() ? (rank() === 0 ? "Time's up. You won the race" : "Time's up. You finished " + ordinal(rank() + 1) + " of " + players.length)
      : "Time's up. Waiting for the others";
  }
}

function toMenu(){ botsOn = false; running = false; leaveRoom(); $("result").classList.add("hide"); show("menu"); }
function again(){ if(mode === "single") startSingle(); else if(isHost) backToLobby(); }

$("bSingle").addEventListener("click", startSingle);
$("bMenu").addEventListener("click", toMenu);
$("bAgain").addEventListener("click", again);

/* ---------- online multiplayer (PeerJS: the host's browser is the server) ---------- */
const PREFIX = "turbotyper-";
/* Signaling server. null = PeerJS free cloud (0.peerjs.com). If that is blocked/down on your network,
   host your own (npx peerjs --port 9000, or deploy to Render) and set e.g.
   {host:"your-app.onrender.com", port:443, secure:true, path:"/"} */
const PEER_SERVER = {host:"turbotyper-peer.onrender.com", port:443, secure:true, path:"/"};
const PEER_OPTS = Object.assign({debug:1}, PEER_SERVER || {}, {config:{iceCandidatePoolSize:4, iceServers:[
  {urls:"stun:stun.l.google.com:19302"}, {urls:"stun:stun1.l.google.com:19302"}, {urls:"stun:global.stun.twilio.com:3478"},
  {urls:["turn:openrelay.metered.ca:80","turn:openrelay.metered.ca:443","turn:openrelay.metered.ca:443?transport=tcp"],username:"openrelayproject",credential:"openrelayproject"}
]}});
function havePeer(){ if(typeof Peer === "undefined"){ msg("Online play could not load (PeerJS blocked or offline). Check your internet and reload."); return false; } return true; }
function msg(m){ $("menuMsg").textContent = m; }
function sendAll(m){ Object.values(conns).forEach(c => { if(c.open) c.send(m); }); }
function newCode(){ const a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; let c = ""; for(let i = 0; i < 4; i++) c += a[Math.floor(Math.random() * a.length)]; return c; }

function leaveRoom(){
  clearInterval(sendTimer); clearInterval(stateTimer);
  if(peer){ try{ peer.destroy(); }catch(e){} }
  peer = null; conns = {}; hostConn = null; isHost = false; racing = false; mode = "single"; myId = "me";
  $("count").classList.add("hide");
}

function drawLobby(){
  $("plist").innerHTML = players.map((r, i) => "<li>" + esc(r.name) + (r.id === myId ? " (you)" : "") + (i === 0 ? '<span class="tag">Host</span>' : "") + "</li>").join("");
  $("cfgHost").classList.toggle("hide", !isHost);
  $("cfgInfo").classList.toggle("hide", isHost);
  if(isHost){ $("cfgDur").value = cfg.dur; $("cfgDiff").value = cfg.diff; }
  $("cfgInfo").textContent = "Race length: " + DUR_LABEL[cfg.dur] + ". Difficulty: " + DIFF_LABEL[cfg.diff] + ".";
  $("bStart").classList.toggle("hide", !isHost);
  $("bStart").disabled = players.length < 2;
  $("lobbyMsg").textContent = isHost ? (players.length < 2 ? "Waiting for friends to join…" : players.length + " racers are in. Press Start race when everyone is ready.") : "Waiting for the host to start…";
}
function sendLobby(){ sendAll({t:"lobby", players, cfg}); drawLobby(); }

function createRoom(attempt){
  attempt = attempt || 0;
  if(!havePeer()) return;
  leaveRoom(); msg(attempt ? "Retrying…" : "Creating room…");
  const c = newCode();
  const opts = attempt && !PEER_SERVER ? Object.assign({}, PEER_OPTS, {host:"0.peerjs.com", port:443, secure:true, path:"/"}) : PEER_OPTS;
  peer = new Peer(PREFIX + c, opts);
  const mine = peer; let opened = false;
  setTimeout(() => {
    if(peer !== mine || opened) return;
    if(attempt < 1){ createRoom(attempt + 1); return; }
    msg("Could not reach the room server (0.peerjs.com). It may be blocked or down on this network. Try mobile data or a VPN, or set PEER_SERVER to your own server.");
  }, 10000);
  peer.on("disconnected", () => { try{ if(peer === mine && !mine.destroyed) mine.reconnect(); }catch(e){} });
  peer.on("open", id => {
    opened = true;
    mode = "multi"; isHost = true; myId = id; room = c; players = [newPlayer(id, myName())];
    $("code").textContent = c; show("lobby"); drawLobby(); msg("");
  });
  peer.on("connection", conn => {
    conn.on("data", d => hostGets(conn, d));
    conn.on("close", () => dropPlayer(conn.peer));
    conn.on("error", () => dropPlayer(conn.peer));
  });
  peer.on("error", e => {
    if(peer !== mine) return;
    if(e.type === "unavailable-id") createRoom(attempt);
    else if(e.type !== "peer-unavailable" && e.type !== "disconnected") msg("Connection problem (" + e.type + "). " + (e.type === "network" || e.type === "server-error" || e.type === "socket-error" ? "The room server is unreachable from this network." : "Try again."));
  });
}

function hostGets(conn, d){
  if(!d || typeof d !== "object") return;
  if(d.t === "join"){
    if(racing){ conn.send({t:"busy"}); return; }
    conns[conn.peer] = conn;
    if(!players.some(x => x.id === conn.peer)) players.push(newPlayer(conn.peer, String(d.name || "Racer").slice(0, 12)));
    sendLobby();
  } else if(d.t === "p"){
    const r = players.find(x => x.id === conn.peer); if(!r) return;
    r.p = Math.min(1, Math.max(0, Number(d.p) || 0));
    r.wpm = Math.min(300, Math.floor(Number(d.wpm) || 0)); r.err = Math.floor(Number(d.err) || 0);
    if(d.fin && !r.fin) markFinish(r);
  }
}

function dropPlayer(id){
  delete conns[id]; players = players.filter(x => x.id !== id);
  if(!racing) sendLobby(); else sendAll({t:"state", players});
}

function hostStart(){
  if(players.length < 2 || racing) return;
  racing = true;
  players.forEach(resetPlayer);
  const t = makeText(cfg.diff, cfg.dur);
  sendAll({t:"start", text:t, players, dur:cfg.dur});
  beginMulti(t, cfg.dur * 1000);
  const hardStop = Date.now() + cfg.dur * 1000 + 10000;
  stateTimer = setInterval(() => {
    if(Date.now() > hardStop) players.forEach(r => { if(!r.fin) markFinish(r); });
    sendAll({t:"state", players});
    if(players.every(r => r.fin)){ clearInterval(stateTimer); sendAll({t:"state", players}); }
  }, 150);
}

function beginMulti(t, ms){
  mode = "multi"; durMs = ms; show("race"); resetRace(t); botsOn = false;
  let n = 3; const c = $("count"); c.classList.remove("hide"); c.textContent = n;
  const iv = setInterval(() => {
    n--;
    if(n > 0){ c.textContent = n; return; }
    clearInterval(iv); c.textContent = "GO!";
    running = true; startT = performance.now(); input.value = ""; input.focus();
    setTimeout(() => c.classList.add("hide"), 700);
    clearInterval(sendTimer); if(!isHost) sendTimer = setInterval(sendMine, 150);
  }, 1000);
}

function sendMine(){
  if(hostConn && hostConn.open) hostConn.send({t:"p", p: text ? pos / text.length : 0, wpm: wpm(), err: errors, fin: done});
}

function backToLobby(){
  racing = false; clearInterval(stateTimer);
  players.forEach(resetPlayer);
  $("result").classList.add("hide"); show("lobby"); sendLobby();
}

function joinRoom(){
  const c = $("joinCode").value.trim().toUpperCase();
  if(c.length !== 4){ msg("Enter the 4-letter room code."); return; }
  if(!havePeer()) return;
  leaveRoom(); msg("Joining…");
  peer = new Peer(undefined, PEER_OPTS);
  const mine = peer; let joined = false;
  peer.on("open", id => {
    myId = id; room = c; mode = "multi";
    hostConn = peer.connect(PREFIX + c, {reliable:true, serialization:"json"});
    const hc = hostConn;
    hc.on("open", () => { joined = true; hc.send({t:"join", name: myName()}); });
    hc.on("data", clientGets);
    hc.on("close", () => { if(peer !== mine) return; leaveRoom(); show("menu"); msg("The host left the room."); });
    hc.on("error", () => { if(peer === mine && !joined) msg("Could not connect to that room."); });
  });
  peer.on("disconnected", () => { try{ if(peer === mine && !mine.destroyed) mine.reconnect(); }catch(e){} });
  peer.on("error", e => { if(peer !== mine) return; msg(e.type === "peer-unavailable" ? "Room not found. Check the code (the host must keep the room open)." : "Connection problem (" + e.type + ")."); });
  setTimeout(() => { if(peer === mine && !joined && !$("menu").classList.contains("hide")) msg("Could not connect. Check the code, or try a different network."); }, 15000);
}

function clientGets(d){
  if(!d || typeof d !== "object" || !Array.isArray(d.players) && d.t !== "busy") return;
  if(d.t === "lobby"){
    clearInterval(sendTimer); players = d.players;
    if(d.cfg) cfg = {dur: cleanDur(d.cfg.dur), diff: cleanDiff(d.cfg.diff)};
    $("code").textContent = room;
    $("result").classList.add("hide"); show("lobby"); drawLobby();
  } else if(d.t === "start" && typeof d.text === "string" && d.text.length < 20000){
    players = d.players; beginMulti(d.text, cleanDur(d.dur) * 1000);
  } else if(d.t === "state"){
    players = d.players;
  } else if(d.t === "busy"){
    leaveRoom(); show("menu"); msg("That race already started. Ask the host to open a new one.");
  }
}

$("bCreate").addEventListener("click", () => createRoom(0));
$("bJoin").addEventListener("click", joinRoom);
$("bStart").addEventListener("click", hostStart);
$("bLeave").addEventListener("click", toMenu);
$("cfgDur").addEventListener("change", () => { cfg.dur = cleanDur($("cfgDur").value); sendLobby(); });
$("cfgDiff").addEventListener("change", () => { cfg.diff = cleanDiff($("cfgDiff").value); sendLobby(); });
$("bCopy").addEventListener("click", () => {
  const url = location.origin + location.pathname + "?room=" + room;
  const ok = () => $("lobbyMsg").textContent = "Invite link copied.";
  const fail = () => $("lobbyMsg").textContent = url;
  navigator.clipboard ? navigator.clipboard.writeText(url).then(ok, fail) : fail();
});
const q = new URLSearchParams(location.search).get("room");
if(q){ $("joinCode").value = q.slice(0, 4).toUpperCase(); msg("Enter your name, then press Join room."); }

show("menu");
tick();
