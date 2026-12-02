/* Kids Learn - app logic. Runs inside the Android WebView (window.Android bridge)
   and also in a normal browser for testing (falls back to Web Speech APIs). */
(function () {
  'use strict';

  /* ---------- state ---------- */
  var KEY = 'kidslearn_v1';
  var S = null;
  try { S = JSON.parse(localStorage.getItem(KEY)); } catch (e) { S = null; }
  var fresh = !S;
  S = Object.assign({ name: '', cls: 1, pin: '', limit: 45, online: true, stars: 0, usage: {}, extra: {},
    scores: [], videos: [], lastDay: '', streak: 0 }, S || {});
  function save() { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch (e) { } }

  /* ---------- inside ThinkPhonics ----------
     ThinkPhonics opens one game at a time as index.html#play=<screen>&cls=<1-5>. The host app owns the class, the
     stars, the time limit and the PIN, so here the setup, PIN, home and time lock are skipped, and leaving the game
     (its back button, or any link to another screen) closes the game and returns to ThinkPhonics. */
  var EMBED = (location.hash.match(/play=([a-z]+)/) || [])[1] || null;
  if (EMBED) {
    fresh = false;
    S.pin = S.pin || '0000';
    S.limit = 0;
    S.cls = Math.min(5, Math.max(1, +((location.hash.match(/cls=(\d)/) || [])[1] || S.cls) || 1));
    try { if (window.Android && Android.stars) S.stars = +Android.stars() || 0; } catch (e) { }
    document.documentElement.className += ' embed';
  }

  function dayStr(d) {
    d = d || new Date();
    return d.getFullYear() + '-' + ('0' + (d.getMonth() + 1)).slice(-2) + '-' + ('0' + d.getDate()).slice(-2);
  }
  function usageOf(day) {
    if (!S.usage[day]) S.usage[day] = { video: 0, audio: 0, quiz: 0, game: 0 };
    if (S.usage[day].game == null) S.usage[day].game = 0;
    return S.usage[day];
  }
  function totalToday() { var u = usageOf(dayStr()); return u.video + u.audio + u.quiz + (u.game || 0); }
  function secondsLeft() {
    if (!S.limit) return Infinity;
    return S.limit * 60 + (S.extra[dayStr()] || 0) - totalToday();
  }

  /* ---------- helpers ---------- */
  var $ = function (id) { return document.getElementById(id); };
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function shuffle(a) { a = a.slice(); for (var i = a.length - 1; i > 0; i--) { var j = Math.floor(Math.random() * (i + 1)); var t = a[i]; a[i] = a[j]; a[j] = t; } return a; }
  function pick(a) { return a[Math.floor(Math.random() * a.length)]; }
  function rnd(lo, hi) { return lo + Math.floor(Math.random() * (hi - lo + 1)); }
  function sleep(ms) { return new Promise(function (r) { setTimeout(r, ms); }); }
  var toastT;
  function toast(msg) { var t = $('toast'); t.textContent = msg; t.className = 'show'; clearTimeout(toastT); toastT = setTimeout(function () { t.className = ''; }, 2600); }
  function confetti() {
    var fx = $('fx'), bits = ['⭐', '🎉', '🌟', '🎈', '✨', '💛'];
    for (var i = 0; i < 26; i++) {
      var s = document.createElement('span');
      s.textContent = pick(bits);
      s.style.left = rnd(0, 95) + '%';
      s.style.animationDelay = (Math.random() * 0.6) + 's';
      s.style.fontSize = rnd(18, 34) + 'px';
      fx.appendChild(s);
    }
    setTimeout(function () { fx.innerHTML = ''; }, 2600);
  }
  function addStars(n) {
    S.stars += n; save();
    try { if (EMBED && window.Android && Android.addStars) Android.addStars(n); } catch (e) { }
  }

  /* ---------- speech out ---------- */
  var ttsResolve = null, ttsTimer = null, ttsId = 0;
  function finishSay() { clearTimeout(ttsTimer); var r = ttsResolve; ttsResolve = null; if (r) r(); }
  function stopSay() {
    finishSay();
    try { if (window.Android) Android.stopSpeak(); else if (window.speechSynthesis) speechSynthesis.cancel(); } catch (e) { }
  }
  function say(text, o) {
    o = o || {};
    var lang = o.lang || 'en-IN', rate = o.rate || 0.9;
    if (lang.indexOf('en') === 0) text = text.replace(/[^\x20-\x7E]/g, ' ');
    finishSay();
    var id = ++ttsId;
    return new Promise(function (res) {
      ttsResolve = res;
      ttsTimer = setTimeout(function () { if (id === ttsId) finishSay(); }, 2000 + text.length * 200 / rate);
      try {
        if (window.Android) Android.speak(text, lang, rate, id);
        else if (window.speechSynthesis && window.SpeechSynthesisUtterance) {
          speechSynthesis.cancel();
          var u = new SpeechSynthesisUtterance(text);
          u.lang = lang; u.rate = rate;
          u.onend = u.onerror = function () { if (id === ttsId) finishSay(); };
          speechSynthesis.speak(u);
        } else { clearTimeout(ttsTimer); ttsTimer = setTimeout(finishSay, 300); }
      } catch (e) { finishSay(); }
    });
  }
  window.onTtsDone = function (id) { if (id === ttsId) finishSay(); };

  /* ---------- speech in ---------- */
  var listenCb = null;
  function canListen() {
    try { if (window.Android) return !!Android.canListen(); } catch (e) { return false; }
    return !!(window.SpeechRecognition || window.webkitSpeechRecognition);
  }
  function listenDone(res, err) { var cb = listenCb; listenCb = null; if (cb) cb(res, err); }
  function listen(lang, cb) {
    listenCb = cb;
    try {
      if (window.Android) { Android.listen(lang); return; }
      var R = window.SpeechRecognition || window.webkitSpeechRecognition;
      var r = new R();
      r.lang = lang; r.maxAlternatives = 5;
      r.onresult = function (e) { var out = []; for (var i = 0; i < e.results[0].length; i++) out.push(e.results[0][i].transcript); listenDone(out); };
      r.onerror = function (e) { listenDone(null, e.error); };
      r.onend = function () { listenDone(null, 'nomatch'); };
      r.start();
    } catch (e) { listenDone(null, 'unsupported'); }
  }
  window.onSpeechResult = function (arr) { listenDone(arr); };
  window.onSpeechError = function (code) { listenDone(null, code); };

  /* ---------- phonics: sounds and mouth shapes ---------- */
  var GROUPS = ['igh', 'sh', 'ch', 'th', 'ck', 'ng', 'ee', 'oo', 'ai', 'ay', 'ea', 'oa', 'ou', 'ow', 'oy', 'ey', 'ar', 'er', 'ir', 'or', 'qu', 'wh', 'ph'];
  var SND = { a: 'ah', b: 'buh', c: 'kuh', d: 'duh', e: 'eh', f: 'fff', g: 'guh', h: 'huh', i: 'ih', j: 'juh', k: 'kuh', l: 'lll', m: 'mmm', n: 'nnn',
    o: 'aw', p: 'puh', q: 'kuh', r: 'rrr', s: 'sss', t: 'tuh', u: 'uh', v: 'vvv', w: 'wuh', x: 'ks', y: 'yuh', z: 'zzz',
    igh: 'eye', sh: 'shh', ch: 'chuh', th: 'thh', ck: 'kuh', ng: 'ng', ee: 'ee', oo: 'oo', ai: 'ay', ay: 'ay', ea: 'ee', oa: 'oh', ou: 'ow', ow: 'ow',
    oy: 'oy', ey: 'ee', ar: 'ar', er: 'er', ir: 'er', or: 'or', qu: 'kwuh', wh: 'wuh', ph: 'fff' };
  var VIS = { a: 'open', ar: 'open', e: 'wide', ai: 'wide', ay: 'wide', i: 'smile', ee: 'smile', ea: 'smile', ey: 'smile', igh: 'open', o: 'round', oa: 'round', ou: 'round', ow: 'round', oy: 'round',
    er: 'round', ir: 'round', or: 'round', u: 'pucker', oo: 'pucker', w: 'pucker', wh: 'pucker', qu: 'pucker', b: 'closed', p: 'closed', m: 'closed', f: 'bite', v: 'bite', ph: 'bite',
    th: 'tongueOut', l: 'tongueUp', t: 'tongueUp', d: 'tongueUp', n: 'tongueUp', s: 'teeth', z: 'teeth', sh: 'push', ch: 'push', j: 'push', r: 'rr',
    c: 'back', k: 'back', g: 'back', h: 'back', x: 'back', q: 'back', ck: 'back', ng: 'back', y: 'smile' };
  var SHAPES = {
    rest: { W: 26, H: 3, teeth: 0, tongue: 'none', tip: 'Relax your lips.' },
    open: { W: 34, H: 26, teeth: 1, tongue: 'low', tip: 'Open your mouth wide, like a yawn.' },
    wide: { W: 38, H: 14, teeth: 1, tongue: 'low', tip: 'Stretch your lips and open a little.' },
    smile: { W: 40, H: 8, teeth: 1, tongue: 'none', tip: 'Smile wide and keep teeth close.' },
    round: { W: 20, H: 22, teeth: 0, tongue: 'low', tip: 'Make your lips round like an O.' },
    pucker: { W: 11, H: 10, teeth: 0, tongue: 'none', tip: 'Push your lips out, like blowing a candle.' },
    closed: { W: 32, H: 1, teeth: 0, tongue: 'none', tip: 'Press both lips together, then pop!' },
    bite: { W: 30, H: 7, teeth: 2, tongue: 'none', tip: 'Top teeth gently touch your lower lip.' },
    tongueOut: { W: 30, H: 10, teeth: 1, tongue: 'out', tip: 'Put your tongue between your teeth.' },
    tongueUp: { W: 30, H: 14, teeth: 1, tongue: 'up', tip: 'Tongue tip touches behind your top teeth.' },
    teeth: { W: 36, H: 7, teeth: 3, tongue: 'none', tip: 'Teeth together and blow like a snake: sss.' },
    push: { W: 18, H: 13, teeth: 1, tongue: 'none', tip: 'Push your lips forward: shh.' },
    rr: { W: 16, H: 11, teeth: 0, tongue: 'low', tip: 'Round your lips a little and curl your tongue.' },
    back: { W: 28, H: 16, teeth: 1, tongue: 'low', tip: 'Open a little. The sound comes from the back.' }
  };

  function splitSounds(word) {
    var out = [], i = 0;
    while (i < word.length) {
      var g = null;
      for (var k = 0; k < GROUPS.length; k++) if (word.substr(i, GROUPS[k].length) === GROUPS[k]) { g = GROUPS[k]; break; }
      if (!g && word[i + 1] === word[i] && 'aeiou'.indexOf(word[i]) < 0) g = word[i] + word[i];
      if (!g) g = word[i];
      out.push({ g: g, silent: false });
      i += g.length;
    }
    var last = out[out.length - 1];
    if (word.length >= 4 && last.g === 'e' && 'aeiou'.indexOf(word[word.length - 2]) < 0) last.silent = true;
    return out;
  }
  function soundOf(g) { return SND[g] || SND[g[0]] || g; }
  function shapeOf(g) { return VIS[g] || VIS[g[0]] || 'rest'; }

  function faceSVG() {
    return '<svg class="face" viewBox="0 0 200 200" aria-hidden="true">' +
      '<defs><clipPath id="mclip"><ellipse id="m-clip" cx="100" cy="135" rx="26" ry="3"/></clipPath></defs>' +
      '<circle cx="100" cy="100" r="92" fill="#FFD54F" stroke="#F9A825" stroke-width="4"/>' +
      '<circle cx="52" cy="118" r="13" fill="#FFAB91" opacity=".7"/><circle cx="148" cy="118" r="13" fill="#FFAB91" opacity=".7"/>' +
      '<g class="eyes"><ellipse cx="68" cy="76" rx="10" ry="12" fill="#3E2723"/><ellipse cx="132" cy="76" rx="10" ry="12" fill="#3E2723"/>' +
      '<circle cx="72" cy="71" r="3.5" fill="#fff"/><circle cx="136" cy="71" r="3.5" fill="#fff"/></g>' +
      '<ellipse id="m-lip" cx="100" cy="135" rx="32" ry="10" fill="#E53935"/>' +
      '<ellipse id="m-in" cx="100" cy="135" rx="26" ry="3" fill="#4E1212"/>' +
      '<g clip-path="url(#mclip)"><rect id="m-teeth" x="70" y="120" width="60" height="6" rx="3" fill="#fff"/>' +
      '<ellipse id="m-tongue" cx="100" cy="150" rx="16" ry="8" fill="#FF8A80"/></g>' +
      '<ellipse id="m-tout" cx="100" cy="139" rx="13" ry="7" fill="#FF8A80" stroke="#E57373" stroke-width="1.5" opacity="0"/>' +
      '</svg>';
  }
  function setMouth(name) {
    var p = SHAPES[name] || SHAPES.rest, lip = $('m-lip');
    if (!lip) return;
    var cy = 135, set = function (id, o) { var el = $(id); for (var k in o) el.setAttribute(k, o[k]); };
    set('m-lip', { rx: p.W + 6, ry: p.H + 7 });
    set('m-in', { rx: p.W, ry: Math.max(p.H, 1) });
    set('m-clip', { rx: p.W, ry: Math.max(p.H, 1) });
    var th = p.teeth === 0 ? 0 : p.teeth === 1 ? Math.min(p.H * 0.45, 9) : p.teeth === 2 ? p.H * 1.3 : p.H * 2;
    set('m-teeth', { x: 100 - p.W, y: cy - p.H, width: p.W * 2, height: th });
    var t = { cx: 100, cy: cy + p.H * 0.6, rx: p.W * 0.55, ry: Math.max(p.H * 0.45, 0.1), opacity: 1 };
    if (p.tongue === 'none' || p.tongue === 'out') t.opacity = 0;
    if (p.tongue === 'up') { t.cy = cy - p.H * 0.25; t.ry = p.H * 0.5; t.rx = p.W * 0.4; }
    set('m-tongue', t);
    set('m-tout', { opacity: p.tongue === 'out' ? 1 : 0 });
    var tip = $('tip'); if (tip) tip.textContent = p.tip;
  }

  /* ---------- screens / router ---------- */
  var cur = 'home', runId = 0, cat = null, locked = false, camStream = null;
  var CATS = { write: 'quiz', play: 'video', videos: 'video', speak: 'audio', lang: 'audio', sentences: 'quiz', quiz: 'quiz', quizplay: 'quiz' };
  var PARENT = { play: 'phonics', quizplay: 'quiz' };
  var screens = {};

  var leaveFn = null;
  function runLeave() { var f = leaveFn; leaveFn = null; if (f) { try { f(); } catch (e) { } } }
  function go(name, arg) {
    runLeave(); runId++; stopSay(); stopCam(); stopRec(); listenCb = null;
    if (EMBED && name !== EMBED) { save(); try { if (window.Android) Android.exit(); } catch (e) { } return; }
    cur = name; cat = CATS[name] || null;
    screens[name](arg);
    window.scrollTo(0, 0);
    tickUI();
  }
  function bar(title, noBack) {
    return '<header class="bar">' + (noBack ? '<span class="logo">🦉</span>' : '<button class="back" data-a="back" aria-label="Back">◀</button>') +
      '<h1>' + title + '</h1><span class="pill">⭐ <b id="stars">' + S.stars + '</b></span><span class="pill" id="left"></span></header>';
  }
  function show(html) { $('app').innerHTML = html; }
  function clsChips(sel, act) {
    var h = '<div class="chips">';
    for (var c = 1; c <= 5; c++) h += '<button class="chip' + (c === sel ? ' on' : '') + '" data-a="' + act + '" data-v="' + c + '">Class ' + c + '</button>';
    return h + '</div>';
  }
  function wordsFor(len, cls) {
    var all = DATA.words[len], ok = all.filter(function (w) { return w[2] <= cls; });
    if (ok.length < 6) ok = all.slice(0, 6);
    return ok;
  }

  /* ----- first-run setup ----- */
  screens.setup = function () {
    show('<main class="setup"><div class="big">🦉</div><h2>Welcome to Kids Learn!</h2><p>A grown-up should fill this in.</p>' +
      '<label>Child\'s name<input id="su-name" maxlength="20" autocomplete="off"></label>' +
      '<label>Class</label>' + clsChips(S.cls, 'suCls') +
      '<label>Daily learning time<select id="su-limit">' + limitOpts(S.limit) + '</select></label>' +
      '<label>Create a 4-digit parent PIN<input id="su-pin" type="password" inputmode="numeric" maxlength="4" autocomplete="off"></label>' +
      '<button class="btn go" data-a="suDone">Start learning ▶</button></main>');
  };
  function limitOpts(sel) {
    return [15, 30, 45, 60, 90, 120, 0].map(function (m) { return '<option value="' + m + '"' + (m === sel ? ' selected' : '') + '>' + (m ? m + ' minutes' : 'No limit') + '</option>'; }).join('');
  }

  /* ----- home ----- */
  screens.home = function () {
    var n = Math.min(Math.floor(S.stars / 10), DATA.stickers.length), st = '';
    for (var i = 0; i < DATA.stickers.length; i++) st += '<span class="' + (i < n ? 'got' : 'no') + '">' + (i < n ? DATA.stickers[i] : '❔') + '</span>';
    var tiles = [['phonics', '📺', 'Phonics Videos', 'c1'], ['speak', '👄', 'Speak & Lips', 'c2'], ['sentences', '🧩', 'Make Sentences', 'c3'],
      ['write', '✍️', 'Write & Say', 'c6'], ['quiz', '❓', 'Quiz Time', 'c4'], ['lang', 'ಕ अ', 'Kannada & Hindi', 'c5'], ['games', '🎮', 'Games', 'c2'], ['wordfun', '🔤', 'Spelling & Typing', 'c3'], ['fun', '🎨', 'Fun Corner', 'c4'], ['videos', '🎬', 'My Videos', 'c1']];
    show(bar('Kids Learn', true) + '<main><div class="hero"><div><h2>Hi ' + esc(S.name || 'friend') + '! 👋</h2><p>Class ' + S.cls + ' · 🔥 ' + S.streak + ' day' + (S.streak === 1 ? '' : 's') + ' in a row</p></div></div>' +
      '<div class="tiles">' + tiles.map(function (t) { return '<button class="tile ' + t[3] + '" data-a="go" data-v="' + t[0] + '"><span>' + t[1] + '</span>' + t[2] + '</button>'; }).join('') + '</div>' +
      '<h3>My sticker book <small>(a new sticker every 10 ⭐)</small></h3><div class="stickers">' + st + '</div>' +
      '<button class="btn ghost" data-a="parent">👪 Parents</button></main>');
  };

  /* ----- phonics ----- */
  var P = { len: 3, cls: S.cls, list: [], i: 0, playing: false };
  screens.phonics = function () {
    var ws = wordsFor(P.len, P.cls), h = bar('Phonics Videos') + '<main><h3>How many letters?</h3><div class="chips">';
    [2, 3, 4, 5].forEach(function (n) { h += '<button class="chip big' + (n === P.len ? ' on' : '') + '" data-a="pLen" data-v="' + n + '">' + n + ' letters</button>'; });
    h += '</div><h3>Class</h3>' + clsChips(P.cls, 'pCls') +
      '<button class="btn go" data-a="pStart">▶ Play video lesson</button>' +
      '<h3>Tap a word to hear it</h3><div class="wgrid">' + ws.map(function (w) { return '<button data-a="pHear" data-v="' + w[0] + '"><span>' + w[1] + '</span>' + w[0] + '</button>'; }).join('') + '</div></main>';
    show(h);
  };
  screens.play = function () {
    show(bar(P.len + '-letter words') + '<main><div class="stage"><div class="word" id="pw"></div><div class="pic" id="pp"></div><div class="sent" id="ps"></div>' +
      '<div class="lips">' + faceSVG() + '<p id="tip"></p></div></div>' +
      '<div class="prog"><i id="pbar"></i></div><div class="ctrl"><button data-a="pPrev">⏮</button><button id="pplay" class="main" data-a="pToggle">⏸</button><button data-a="pNext">⏭</button></div></main>');
    P.playing = true; playWord();
  };
  function lipSync(parts, step, id) {
    parts.forEach(function (p, j) { setTimeout(function () { if (id === runId) setMouth(p.silent ? 'rest' : shapeOf(p.g)); }, j * step); });
    setTimeout(function () { if (id === runId) setMouth('rest'); }, parts.length * step + 150);
  }
  async function playWord() {
    var id = ++runId, w = P.list[P.i], parts = splitSounds(w[0]);
    $('pw').innerHTML = parts.map(function (p) { return '<span' + (p.silent ? ' class="silent"' : '') + '>' + p.g + '</span>'; }).join('');
    $('pp').textContent = ''; $('pp').className = 'pic'; $('ps').textContent = '';
    $('pbar').style.width = (P.i / P.list.length * 100) + '%';
    $('pplay').textContent = '⏸';
    setMouth('rest');
    var spans = $('pw').children;
    await sleep(500); if (id !== runId) return;
    for (var j = 0; j < parts.length; j++) {
      for (var k = 0; k < spans.length; k++) spans[k].classList.toggle('hot', k === j);
      if (parts[j].silent) { $('tip').textContent = 'Shh! This e is quiet.'; await sleep(900); }
      else { setMouth(shapeOf(parts[j].g)); await say(soundOf(parts[j].g), { rate: 0.7 }); await sleep(350); }
      if (id !== runId) return;
    }
    for (k = 0; k < spans.length; k++) { spans[k].classList.remove('hot'); spans[k].classList.add('blend'); }
    $('tip').textContent = 'Now join the sounds together!';
    lipSync(parts, 380, id);
    await say(w[0], { rate: 0.5 }); if (id !== runId) return;
    $('pp').textContent = w[1]; $('pp').className = 'pic pop';
    await say(w[0], { rate: 0.85 }); if (id !== runId) return;
    $('ps').textContent = w[3];
    await say(w[3], { rate: 0.8 }); if (id !== runId) return;
    await sleep(900); if (id !== runId) return;
    if (P.i < P.list.length - 1) { P.i++; playWord(); } else lessonDone();
  }
  function lessonDone() {
    P.playing = false; addStars(3); confetti(); say(pick(DATA.cheers) + ' You finished the lesson.');
    show(bar('Lesson done!') + '<main class="center"><div class="big">🎉</div><h2>You learned ' + P.list.length + ' words!</h2><p class="got3">+3 ⭐</p>' +
      '<div class="wgrid">' + P.list.map(function (w) { return '<button data-a="pHear" data-v="' + w[0] + '"><span>' + w[1] + '</span>' + w[0] + '</button>'; }).join('') + '</div>' +
      '<button class="btn go" data-a="quizGo" data-v="phonics">❓ Quiz on these words</button><button class="btn" data-a="pStart">▶ New lesson</button></main>');
    tickUI();
  }

  /* ----- speak & lips ----- */
  var K = { len: 3, w: null };
  screens.speak = function () {
    var ws = wordsFor(K.len, S.cls);
    if (!K.w || K.w[0].length !== K.len) K.w = ws[0];
    var h = bar('Speak & Lips') + '<main><div class="chips">';
    [2, 3, 4, 5].forEach(function (n) { h += '<button class="chip' + (n === K.len ? ' on' : '') + '" data-a="kLen" data-v="' + n + '">' + n + ' letters</button>'; });
    h += '</div><div class="stage"><div class="duo">' + faceSVG() + '<video id="cam" playsinline muted hidden></video></div><p id="tip"></p>' +
      '<div class="word" id="kw"></div><div class="pic small">' + K.w[1] + '</div><div id="kres" class="res"></div></div>' +
      '<div class="row4"><button class="btn" data-a="kWatch">👀 Watch slowly</button><button class="btn" data-a="kHear">🔊 Hear</button>' +
      '<button class="btn go" data-a="kTry">🎤 My turn</button><button class="btn" data-a="kCam">🪞 Mirror</button>' + recButtons() + '</div>' +
      '<div class="wgrid tight">' + ws.map(function (w) { return '<button class="' + (w === K.w ? 'on' : '') + '" data-a="kPick" data-v="' + w[0] + '">' + w[0] + '</button>'; }).join('') + '</div></main>';
    show(h);
    $('kw').innerHTML = splitSounds(K.w[0]).map(function (p) { return '<span' + (p.silent ? ' class="silent"' : '') + '>' + p.g + '</span>'; }).join('');
    setMouth('rest');
  };
  async function kWatch() {
    var id = ++runId, parts = splitSounds(K.w[0]), spans = $('kw').children;
    $('kres').textContent = '';
    for (var j = 0; j < parts.length; j++) {
      for (var k = 0; k < spans.length; k++) spans[k].classList.toggle('hot', k === j);
      if (!parts[j].silent) { setMouth(shapeOf(parts[j].g)); await say(soundOf(parts[j].g), { rate: 0.6 }); await sleep(900); }
      if (id !== runId) return;
    }
    for (k = 0; k < spans.length; k++) spans[k].classList.remove('hot');
    lipSync(parts, 420, id);
    await say(K.w[0], { rate: 0.5 }); if (id !== runId) return;
    $('tip').textContent = 'Your turn! Tap 🎤 and say "' + K.w[0] + '".';
  }
  function lev(a, b) {
    var d = [], i, j;
    for (i = 0; i <= a.length; i++) d[i] = [i];
    for (j = 0; j <= b.length; j++) d[0][j] = j;
    for (i = 1; i <= a.length; i++) for (j = 1; j <= b.length; j++)
      d[i][j] = Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
    return d[a.length][b.length];
  }
  function kTry() {
    var res = $('kres'), word = K.w[0], id = ++runId;
    stopSay();
    if (!canListen()) {
      res.innerHTML = 'Say "<b>' + word + '</b>" out loud, then tap: <button class="chip on" data-a="kSelf">👍 I said it!</button>';
      return;
    }
    res.innerHTML = '<span class="listening">🎤 Listening… say "' + word + '"</span>';
    listen('en-IN', function (arr, err) {
      if (id !== runId || cur !== 'speak') return;
      if (!arr || !arr.length) { res.innerHTML = '🙉 I could not hear you. Tap 🎤 and try again. <button class="chip on" data-a="kSelf">👍 I said it!</button>'; return; }
      var best = 99, heard = arr[0];
      arr.forEach(function (t) {
        t.toLowerCase().replace(/[^a-z ]/g, '').split(' ').forEach(function (tok) { if (tok) best = Math.min(best, lev(tok, word)); });
      });
      if (best === 0) { addStars(2); confetti(); res.innerHTML = '🌟🌟🌟 Perfect! You said "<b>' + word + '</b>". +2 ⭐'; say(pick(DATA.cheers)); }
      else if (best <= (word.length > 3 ? 2 : 1)) { addStars(1); res.innerHTML = '🌟🌟 Very close! I heard "' + esc(heard) + '". +1 ⭐'; say('Very close! Try once more.'); }
      else { res.innerHTML = '🌟 I heard "' + esc(heard) + '". Watch the lips and try again!'; say(pick(DATA.oops)); }
      tickUI();
    });
  }
  function startCam() {
    var v = $('cam');
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) { toast('Camera is not available here.'); return; }
    if (camStream) { stopCam(); v.hidden = true; return; }
    navigator.mediaDevices.getUserMedia({ video: { facingMode: 'user' }, audio: false }).then(function (s) {
      if (cur !== 'speak') { s.getTracks().forEach(function (t) { t.stop(); }); return; }
      camStream = s; v.srcObject = s; v.hidden = false; v.play();
    }).catch(function () { toast('Please allow the camera to use the mirror.'); });
  }
  function stopCam() { if (camStream) { camStream.getTracks().forEach(function (t) { t.stop(); }); camStream = null; } }

  /* ----- voice recorder (record and play back the child's own voice) ----- */
  var rec = null, recUrl = null, recTimer = null;
  function recButtons() { return '<button class="btn" id="recbtn" data-a="recToggle">⏺ Record my voice</button><button class="btn" id="playbtn" data-a="recPlay"' + (recUrl ? '' : ' disabled') + '>▶ Play my voice</button>'; }
  function stopRec() { clearTimeout(recTimer); if (rec) { try { rec.stop(); } catch (e) { } } }
  function recToggle() {
    if (rec) { stopRec(); return; }
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || !window.MediaRecorder) { toast('Voice recording is not available on this device.'); return; }
    stopSay();
    navigator.mediaDevices.getUserMedia({ audio: true }).then(function (stream) {
      var chunks = [], r = new MediaRecorder(stream);
      rec = r;
      r.ondataavailable = function (e) { if (e.data && e.data.size) chunks.push(e.data); };
      r.onstop = function () {
        stream.getTracks().forEach(function (t) { t.stop(); });
        rec = null; clearTimeout(recTimer);
        if (recUrl) URL.revokeObjectURL(recUrl);
        recUrl = chunks.length ? URL.createObjectURL(new Blob(chunks, { type: r.mimeType || 'audio/webm' })) : null;
        var b = $('recbtn'), p = $('playbtn');
        if (b) { b.textContent = '⏺ Record my voice'; b.classList.remove('recording'); }
        if (p) p.disabled = !recUrl;
        if (recUrl && b) A.recPlay();
      };
      r.start();
      var b = $('recbtn'); if (b) { b.textContent = '⏹ Stop (recording…)'; b.classList.add('recording'); }
      recTimer = setTimeout(stopRec, 10000);
    }).catch(function () { toast('Please allow the microphone to record your voice.'); });
  }

  /* ----- write & say: finger writing checked against the letter shape ----- */
  var W = { set: 'abc', i: 0, guide: true, won: false };
  var WSETS = [['abc', 'abc'], ['ABC', 'ABC'], ['123', '123'], ['words', 'Words'], ['kn', 'ಕನ್ನಡ'], ['hi', 'हिंदी']];
  function wItems() {
    if (W.set === 'ABC') return 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');
    if (W.set === '123') return '0123456789'.split('');
    if (W.set === 'words') return wordsFor(2, S.cls).concat(wordsFor(3, S.cls)).map(function (w) { return w[0]; });
    if (W.set === 'kn' || W.set === 'hi') return DATA.lang[W.set].vowels.concat(DATA.lang[W.set].consonants);
    return 'abcdefghijklmnopqrstuvwxyz'.split('');
  }
  screens.write = function () {
    var items = wItems(); W.i = (W.i + items.length) % items.length; W.won = false;
    show(bar('Write & Say') + '<main><div class="chips">' + WSETS.map(function (s) { return '<button class="chip' + (s[0] === W.set ? ' on' : '') + '" data-a="wSet" data-v="' + s[0] + '">' + s[1] + '</button>'; }).join('') + '</div>' +
      '<div class="wtarget"><button class="chip" data-a="wStep" data-v="-1">◀</button><span>Write <b>' + items[W.i] + '</b></span><button class="chip" data-a="wHear">🔊</button><button class="chip" data-a="wStep" data-v="1">▶</button></div>' +
      '<div class="pad" id="pad"><canvas id="wg"></canvas><canvas id="wc"></canvas></div>' +
      '<div class="row2"><button class="btn" data-a="wClear">🧽 Clear</button><button class="btn" data-a="wGuide">' + (W.guide ? '🙈 Hide guide' : '👁️ Show guide') + '</button></div>' +
      '<button class="btn go" data-a="wCheck">✅ Check my writing</button><div id="wres" class="res"></div>' +
      '<h3>Now say it!</h3><div class="row2">' + recButtons() + '</div></main>');
    setupPad(items[W.i]);
  };
  function setupPad(text) {
    var pad = $('pad'), g = $('wg'), c = $('wc'), w = Math.max(240, Math.min(pad.clientWidth || 320, 600)), h = 240;
    g.width = c.width = w; g.height = c.height = h;
    var gx = g.getContext('2d'), size = h * 0.78;
    gx.fillStyle = '#000'; gx.textAlign = 'center'; gx.textBaseline = 'alphabetic';
    var font = function () { gx.font = '500 ' + size + 'px system-ui, Roboto, "Noto Sans", "Noto Sans Kannada", "Noto Sans Devanagari", sans-serif'; };
    font();
    while (size > 30 && gx.measureText(text).width > w * 0.86) { size -= 6; font(); }
    var m = gx.measureText(text), asc = m.actualBoundingBoxAscent || size * 0.7, desc = m.actualBoundingBoxDescent || 0;
    if (asc + desc > h * 0.86) { size *= h * 0.86 / (asc + desc); font(); m = gx.measureText(text); asc = m.actualBoundingBoxAscent || size * 0.7; desc = m.actualBoundingBoxDescent || 0; }
    gx.fillText(text, w / 2, (h + asc - desc) / 2);
    g.style.opacity = W.guide ? 0.16 : 0;
    var cx = c.getContext('2d'), down = false, last = null;
    cx.lineWidth = 15; cx.lineCap = 'round'; cx.lineJoin = 'round'; cx.strokeStyle = '#5B5BD6'; cx.fillStyle = '#5B5BD6';
    var pos = function (e) { var r = c.getBoundingClientRect(); return { x: (e.clientX - r.left) * w / r.width, y: (e.clientY - r.top) * h / r.height }; };
    c.onpointerdown = function (e) { e.preventDefault(); down = true; last = pos(e); try { c.setPointerCapture(e.pointerId); } catch (x) { } cx.beginPath(); cx.arc(last.x, last.y, 7.5, 0, 6.3); cx.fill(); };
    c.onpointermove = function (e) { if (!down) return; e.preventDefault(); var p = pos(e); cx.beginPath(); cx.moveTo(last.x, last.y); cx.lineTo(p.x, p.y); cx.stroke(); last = p; };
    c.onpointerup = c.onpointercancel = function () { down = false; };
  }
  function inkGrid(canvas, cs) {
    var w = canvas.width, h = canvas.height, d = canvas.getContext('2d').getImageData(0, 0, w, h).data;
    var gw = Math.ceil(w / cs), gh = Math.ceil(h / cs), g = new Uint8Array(gw * gh), n = 0, x0 = gw, y0 = gh, x1 = -1, y1 = -1;
    for (var y = 0; y < h; y += 2) for (var x = 0; x < w; x += 2) if (d[(y * w + x) * 4 + 3] > 60) {
      var gx = Math.floor(x / cs), gy = Math.floor(y / cs), k = gy * gw + gx;
      if (!g[k]) { g[k] = 1; n++; if (gx < x0) x0 = gx; if (gx > x1) x1 = gx; if (gy < y0) y0 = gy; if (gy > y1) y1 = gy; }
    }
    return { g: g, gw: gw, gh: gh, n: n, x0: x0, y0: y0, x1: x1, y1: y1 };
  }
  function dilate(a, r) {
    var o = new Uint8Array(a.g.length);
    for (var y = 0; y < a.gh; y++) for (var x = 0; x < a.gw; x++) if (a.g[y * a.gw + x])
      for (var dy = -r; dy <= r; dy++) for (var dx = -r; dx <= r; dx++) { var X = x + dx, Y = y + dy; if (X >= 0 && Y >= 0 && X < a.gw && Y < a.gh) o[Y * a.gw + X] = 1; }
    return o;
  }
  /* Free writing (guide hidden): stretch the child's writing onto the letter's box before comparing. */
  function fitTo(d, t) {
    var o = new Uint8Array(d.g.length), n = 0, sx = (t.x1 - t.x0 + 1) / (d.x1 - d.x0 + 1), sy = (t.y1 - t.y0 + 1) / (d.y1 - d.y0 + 1);
    sx = Math.min(3, Math.max(0.33, sx)); sy = Math.min(3, Math.max(0.33, sy));
    for (var y = t.y0; y <= t.y1; y++) for (var x = t.x0; x <= t.x1; x++) {
      var X = d.x0 + Math.floor((x - t.x0) / sx), Y = d.y0 + Math.floor((y - t.y0) / sy);
      if (X <= d.x1 && Y <= d.y1 && d.g[Y * d.gw + X]) { o[y * d.gw + x] = 1; n++; }
    }
    return { g: o, gw: d.gw, gh: d.gh, n: n };
  }
  function scoreWriting(guideCanvas, drawCanvas, free) {
    var cs = 5, rad = 2, t = inkGrid(guideCanvas, cs), d = inkGrid(drawCanvas, cs);
    if (d.n < 3 || !t.n) return null;
    if (free) d = fitTo(d, t);
    if (!d.n) return { cover: 0, neat: 0, weak: 0 };
    /* Overall overlap, plus a 3x3 zone check so a missing or extra part (b vs o, b vs d) is noticed. */
    var dd = dilate(d, rad), td = dilate(t, rad), hit = 0, inside = 0, i, z;
    var x0 = t.gw, y0 = t.gh, x1 = 0, y1 = 0;
    for (i = 0; i < t.g.length; i++) if (t.g[i] || d.g[i]) { var X = i % t.gw, Y = (i - X) / t.gw; if (X < x0) x0 = X; if (X > x1) x1 = X; if (Y < y0) y0 = Y; if (Y > y1) y1 = Y; }
    var zw = (x1 - x0 + 1) / 3, zh = (y1 - y0 + 1) / 3, tT = [], tH = [], dT = [], dH = [];
    for (z = 0; z < 9; z++) tT[z] = tH[z] = dT[z] = dH[z] = 0;
    for (i = 0; i < t.g.length; i++) {
      if (!t.g[i] && !d.g[i]) continue;
      X = i % t.gw; Y = (i - X) / t.gw; z = Math.min(2, Math.floor((Y - y0) / zh)) * 3 + Math.min(2, Math.floor((X - x0) / zw));
      if (t.g[i]) { tT[z]++; if (dd[i]) { tH[z]++; hit++; } }
      if (d.g[i]) { dT[z]++; if (td[i]) { dH[z]++; inside++; } }
    }
    var weak = 1;
    for (z = 0; z < 9; z++) {
      if (tT[z] >= t.n * 0.05) weak = Math.min(weak, tH[z] / tT[z]);
      if (dT[z] >= d.n * 0.05) weak = Math.min(weak, dH[z] / dT[z]);
    }
    return { cover: hit / t.n, neat: inside / d.n, weak: weak };
  }

  /* ----- sentences ----- */
  var B = { mode: 'build', list: [], i: 0, pool: [], placed: [], done: false, silly: [0, 0, 0] };
  function newBuild() {
    var ok = DATA.sentences.filter(function (s) { return s[1] <= S.cls; });
    var mine = ok.filter(function (s) { return s[1] === S.cls; });
    B.list = shuffle(mine).concat(shuffle(ok.filter(function (s) { return s[1] !== S.cls; }))).slice(0, 5);
    B.i = 0; loadBuild();
  }
  function loadBuild() {
    var words = B.list[B.i][0].split(' ');
    B.pool = shuffle(words.map(function (w, i) { return { w: w, k: i }; }));
    if (B.pool.map(function (x) { return x.w; }).join(' ') === B.list[B.i][0]) B.pool.reverse();
    B.placed = []; B.done = false;
  }
  screens.sentences = function (keep) {
    if (!keep) { B.mode = 'build'; newBuild(); }
    var h = bar('Make Sentences') + '<main><div class="chips"><button class="chip' + (B.mode === 'build' ? ' on' : '') + '" data-a="bMode" data-v="build">🧩 Build it</button>' +
      '<button class="chip' + (B.mode === 'silly' ? ' on' : '') + '" data-a="bMode" data-v="silly">🤪 Silly maker</button>' +
      '<button class="chip' + (B.mode === 'own' ? ' on' : '') + '" data-a="bMode" data-v="own">✏️ My own</button></div>';
    if (B.mode === 'build') {
      h += '<p class="hint">Sentence ' + (B.i + 1) + ' of ' + B.list.length + ' — tap the words in the right order. <button class="chip" data-a="bHear">🔊 Listen</button></p>' +
        '<div class="slots' + (B.done ? ' ok' : '') + '" id="slots">' + (B.placed.map(function (x, i) { return '<button data-a="bUn" data-v="' + i + '">' + x.w + '</button>'; }).join('') || '<i>Tap words below…</i>') + '</div>' +
        '<div class="pool">' + B.pool.map(function (x, i) { return '<button data-a="bPut" data-v="' + i + '">' + x.w + '</button>'; }).join('') + '</div>' +
        (B.done ? '<button class="btn go" data-a="bNext">' + (B.i < B.list.length - 1 ? 'Next sentence ▶' : 'Finish 🎉') + '</button>' : '');
    } else if (B.mode === 'silly') {
      var keys = ['who', 'does', 'where'], labels = ['Who?', 'Does what?', 'Where?'];
      keys.forEach(function (k, n) {
        h += '<h3>' + labels[n] + '</h3><div class="pool">' + DATA.silly[k].map(function (t, i) { return '<button class="' + (B.silly[n] === i ? 'on' : '') + '" data-a="bSilly" data-n="' + n + '" data-v="' + i + '">' + t + '</button>'; }).join('') + '</div>';
      });
      h += '<div class="slots ok big">' + sillyText() + '.</div><div class="row2"><button class="btn go" data-a="bSillyRead">🔊 Read it</button><button class="btn" data-a="bSillyRand">🎲 Surprise me</button></div>';
    } else {
      h += '<p class="hint">Type your own sentence and I will read it to you.</p><textarea id="own" rows="3" maxlength="140" placeholder="My name is…"></textarea>' +
        '<button class="btn go" data-a="bOwn">🔊 Read my sentence</button><div id="ownres" class="res"></div>';
    }
    show(h + '</main>');
  };
  function sillyText() { return DATA.silly.who[B.silly[0]] + ' ' + DATA.silly.does[B.silly[1]] + ' ' + DATA.silly.where[B.silly[2]]; }

  /* ----- quiz ----- */
  var SUBJ = [['maths', '🔢', 'Maths'], ['english', '📚', 'English'], ['evs', '🌏', 'EVS'], ['gk', '💡', 'General Knowledge'], ['animals', '🐾', 'Animals'],
    ['plants', '🌿', 'Plants'], ['phonics', '🔤', 'Phonics words'], ['kn', 'ಕ', 'Kannada'], ['hi', 'अ', 'Hindi']];
  var Q = { subj: 'gk', cls: S.cls, list: [], i: 0, score: 0, answered: false, online: false };
  screens.quiz = function () {
    var h = bar('Quiz Time') + '<main><h3>Class</h3>' + clsChips(Q.cls, 'qCls') + '<h3>Pick a subject</h3><div class="tiles small">' +
      SUBJ.map(function (s, i) { return '<button class="tile c' + (i % 6 + 1) + '" data-a="quizGo" data-v="' + s[0] + '"><span>' + s[1] + '</span>' + s[2] + '</button>'; }).join('') + '</div>';
    if (S.online) h += '<h3>🌐 Fresh questions from the internet</h3><div class="row2"><button class="btn" data-a="quizOnline" data-v="9">💡 GK online</button><button class="btn" data-a="quizOnline" data-v="27">🐾 Animals online</button></div>' +
      '<div class="row2"><button class="btn" data-a="quizOnline" data-v="17">🔬 Science online</button><button class="btn" data-a="quizOnline" data-v="22">🗺️ Geography online</button></div>';
    show(h + '</main>');
  };
  function mk(q, right, wrongs, fact, speak) {
    var opts = shuffle([right].concat(wrongs.slice(0, 3)));
    return { q: q, opts: opts, ans: opts.indexOf(right), fact: fact || '', speak: speak };
  }
  function nums(right, spread) {
    var set = [], guard = 0;
    while (set.length < 3 && guard++ < 200) {
      var v = right + rnd(-spread, spread);
      if (v !== right && v >= 0 && set.indexOf(v) < 0) set.push(v);
    }
    while (set.length < 3) set.push(right + set.length + 1);
    return set.map(String);
  }
  function mathQ(c) {
    var a, b, t = rnd(1, 4), names = ['Ravi', 'Anu', 'Kiran', 'Meena', 'Arjun', 'Diya'], things = ['🍎 apples', '🎈 balloons', '✏️ pencils', '🍬 sweets', '⚽ balls'];
    if (c === 1) {
      if (t === 1) { a = rnd(1, 9); b = rnd(1, 9); return mk(a + ' + ' + b + ' = ?', String(a + b), nums(a + b, 3)); }
      if (t === 2) { a = rnd(5, 15); b = rnd(1, 5); return mk(a + ' − ' + b + ' = ?', String(a - b), nums(a - b, 3)); }
      if (t === 3) { a = rnd(2, 9); b = rnd(1, 6); return mk(pick(names) + ' has ' + a + ' ' + pick(things) + ' and gets ' + b + ' more. How many now?', String(a + b), nums(a + b, 3)); }
      a = rnd(3, 18); return mk('Which number comes just after ' + a + '?', String(a + 1), [String(a - 1), String(a + 2), String(a + 10)]);
    }
    if (c === 2) {
      if (t === 1) { a = rnd(10, 60); b = rnd(10, 39); return mk(a + ' + ' + b + ' = ?', String(a + b), nums(a + b, 10)); }
      if (t === 2) { a = rnd(30, 99); b = rnd(5, 29); return mk(a + ' − ' + b + ' = ?', String(a - b), nums(a - b, 10)); }
      if (t === 3) { a = rnd(2, 5); b = rnd(1, 10); return mk(a + ' × ' + b + ' = ?', String(a * b), nums(a * b, 6)); }
      a = rnd(2, 9) * 10; b = rnd(5, 20); return mk(pick(names) + ' had ' + a + ' ' + pick(things) + ' and gave away ' + b + '. How many are left?', String(a - b), nums(a - b, 8));
    }
    if (c === 3) {
      if (t === 1) { a = rnd(3, 10); b = rnd(2, 10); return mk(a + ' × ' + b + ' = ?', String(a * b), nums(a * b, 8)); }
      if (t === 2) { b = rnd(2, 9); a = b * rnd(2, 10); return mk(a + ' ÷ ' + b + ' = ?', String(a / b), nums(a / b, 4)); }
      if (t === 3) { a = rnd(100, 500); b = rnd(100, 400); return mk(a + ' + ' + b + ' = ?', String(a + b), nums(a + b, 40)); }
      a = rnd(3, 9); b = rnd(4, 9); return mk('There are ' + a + ' boxes with ' + b + ' pencils in each. How many pencils in all?', String(a * b), nums(a * b, 8));
    }
    if (c === 4) {
      if (t === 1) { a = rnd(12, 40); b = rnd(3, 9); return mk(a + ' × ' + b + ' = ?', String(a * b), nums(a * b, 20)); }
      if (t === 2) { b = rnd(3, 12); a = b * rnd(6, 15); return mk(a + ' ÷ ' + b + ' = ?', String(a / b), nums(a / b, 5)); }
      if (t === 3) { a = rnd(2, 12) * 4; b = pick([['Half', 2], ['One quarter', 4]]); return mk(b[0] + ' of ' + a + ' is ?', String(a / b[1]), nums(a / b[1], 5)); }
      a = rnd(3, 12); return mk('A square has sides of ' + a + ' cm. What is its perimeter?', (4 * a) + ' cm', nums(4 * a, 8).map(function (x) { return x + ' cm'; }));
    }
    if (t === 1) { a = rnd(11, 25); b = rnd(11, 19); return mk(a + ' × ' + b + ' = ?', String(a * b), nums(a * b, 30)); }
    if (t === 2) { a = rnd(2, 20) * 20; b = pick([10, 25, 50]); return mk(b + '% of ' + a + ' is ?', String(a * b / 100), nums(a * b / 100, 15)); }
    if (t === 3) { a = rnd(4, 15); b = rnd(3, 12); return mk('A rectangle is ' + a + ' cm long and ' + b + ' cm wide. What is its area?', (a * b) + ' sq cm', nums(a * b, 15).map(function (x) { return x + ' sq cm'; })); }
    a = rnd(2, 9); b = rnd(2, 9); var c2 = rnd(2, 9); return mk(a + ' + ' + b + ' × ' + c2 + ' = ?', String(a + b * c2), nums(a + b * c2, 10), 'Remember: multiply first, then add.');
  }
  function langQ(code) {
    var L = DATA.lang[code], n = code === 'hi' ? 2 : 4, w = pick(DATA.langWords);
    var others = shuffle(DATA.langWords.filter(function (x) { return x !== w; })).slice(0, 3);
    var f = function (x) { return x[n] + ' (' + x[n + 1] + ')'; };
    if (Math.random() < 0.5) return mk(w[0] + ' What is "' + w[1] + '" in ' + L.name + '?', f(w), others.map(f));
    return mk('What does ' + f(w) + ' mean?', w[0] + ' ' + w[1], others.map(function (x) { return x[0] + ' ' + x[1]; }));
  }
  function buildQuiz(subj, cls) {
    var out = [], i;
    if (subj === 'maths') { for (i = 0; i < 10; i++) out.push(mathQ(cls)); return out; }
    if (subj === 'kn' || subj === 'hi') { for (i = 0; i < 10; i++) out.push(langQ(subj)); return out; }
    if (subj === 'phonics') {
      var pool = P.list.length >= 4 ? P.list : wordsFor(P.len, P.cls);
      shuffle(pool).slice(0, 8).forEach(function (w) {
        var others = shuffle(wordsFor(w[0].length, 5).filter(function (x) { return x[0] !== w[0]; })).slice(0, 3).map(function (x) { return x[0]; });
        out.push(mk('🔊 Listen! Which word do you hear?', w[0], others, w[1] + ' ' + w[3], w[0]));
      });
      return out;
    }
    var bank = DATA.quiz[subj], ok = shuffle(bank.filter(function (q) { return q[2] <= cls; }));
    ok.sort(function (a, b) { return b[2] - a[2]; });
    var top = shuffle(ok.slice(0, Math.max(10, Math.min(ok.length, 10))));
    if (top.length < 8) top = top.concat(shuffle(bank.filter(function (q) { return q[2] > cls; })).slice(0, 8 - top.length));
    return top.slice(0, 10).map(function (q) { return mk(q[0], q[1][0], q[1].slice(1), q[3]); });
  }
  function startQuiz(subj, list, online) {
    Q.subj = subj; Q.list = list; Q.i = 0; Q.score = 0; Q.online = !!online;
    go('quizplay');
  }
  function fetchOnline(catId) {
    toast('Getting new questions… 🌐');
    var dec = function (s) { try { return decodeURIComponent(s); } catch (e) { return s; } };
    var ctl = window.AbortController ? new AbortController() : null;
    if (ctl) setTimeout(function () { ctl.abort(); }, 9000);
    fetch('https://opentdb.com/api.php?amount=10&category=' + catId + '&difficulty=easy&type=multiple&encode=url3986', ctl ? { signal: ctl.signal } : {})
      .then(function (r) { return r.json(); })
      .then(function (j) {
        if (cur !== 'quiz') return;
        if (!j || j.response_code !== 0 || !j.results || !j.results.length) throw new Error('empty');
        startQuiz('online', j.results.map(function (x) { return mk(dec(x.question), dec(x.correct_answer), x.incorrect_answers.map(dec)); }), true);
      })
      .catch(function () {
        if (cur !== 'quiz') return;
        toast('No internet right now — using built-in questions.');
        startQuiz('gk', buildQuiz('gk', Q.cls));
      });
  }
  screens.quizplay = function () {
    var q = Q.list[Q.i];
    Q.answered = false;
    show(bar('Question ' + (Q.i + 1) + ' / ' + Q.list.length) + '<main><div class="prog"><i style="width:' + (Q.i / Q.list.length * 100) + '%"></i></div>' +
      '<div class="qcard"><p>' + esc(q.q) + '</p><button class="chip" data-a="qRead">🔊</button></div>' +
      '<div class="opts">' + q.opts.map(function (o, i) { return '<button data-a="qAns" data-v="' + i + '">' + esc(o) + '</button>'; }).join('') + '</div>' +
      '<div id="qfb" class="res"></div></main>');
    if (q.speak) say(q.speak, { rate: 0.7 }); else if (Q.cls <= 2 && !Q.online) say(q.q);
  };
  function quizEnd() {
    var n = Q.list.length, name = Q.online ? 'Online quiz' : (SUBJ.filter(function (s) { return s[0] === Q.subj; })[0] || [0, 0, Q.subj])[2];
    addStars(Q.score);
    S.scores.unshift({ d: dayStr(), s: name, c: Q.score, n: n }); S.scores = S.scores.slice(0, 30); save();
    var good = Q.score >= n * 0.7;
    if (good) confetti();
    say(good ? pick(DATA.cheers) + ' You got ' + Q.score + ' right.' : 'You got ' + Q.score + ' right. Let us practise again!');
    show(bar('Quiz done!') + '<main class="center"><div class="big">' + (good ? '🏆' : '💪') + '</div><h2>' + Q.score + ' out of ' + n + '</h2><p class="got3">+' + Q.score + ' ⭐</p>' +
      '<button class="btn go" data-a="go" data-v="quiz">Play another quiz</button><button class="btn" data-a="go" data-v="home">Home</button></main>');
    tickUI();
  }

  /* ----- Kannada & Hindi ----- */
  var Lg = { code: 'kn', tab: 'letters' };
  screens.lang = function () {
    var L = DATA.lang[Lg.code], n = Lg.code === 'hi' ? 2 : 4;
    var h = bar('Kannada & Hindi') + '<main><div class="chips"><button class="chip big' + (Lg.code === 'kn' ? ' on' : '') + '" data-a="lCode" data-v="kn">ಕನ್ನಡ Kannada</button>' +
      '<button class="chip big' + (Lg.code === 'hi' ? ' on' : '') + '" data-a="lCode" data-v="hi">हिंदी Hindi</button></div><div class="chips">' +
      [['letters', 'Letters'], ['words', 'Words'], ['numbers', 'Numbers']].map(function (t) { return '<button class="chip' + (Lg.tab === t[0] ? ' on' : '') + '" data-a="lTab" data-v="' + t[0] + '">' + t[1] + '</button>'; }).join('') +
      '<button class="chip" data-a="quizGo" data-v="' + Lg.code + '">❓ Quiz</button></div><p class="hint">Tap anything to hear it.</p>';
    var cell = function (t) { return '<button data-a="lSay" data-v="' + t + '">' + t + '</button>'; };
    if (Lg.tab === 'letters') h += '<h3>Vowels</h3><div class="lgrid">' + L.vowels.map(cell).join('') + '</div><h3>Consonants</h3><div class="lgrid">' + L.consonants.map(cell).join('') + '</div>';
    else if (Lg.tab === 'words') h += '<div class="cards">' + DATA.langWords.map(function (w) { return '<button data-a="lSay" data-v="' + w[n] + '" data-en="' + w[1] + '"><span>' + w[0] + '</span><b>' + w[n] + '</b><i>' + w[n + 1] + '</i><small>' + w[1] + '</small></button>'; }).join('') + '</div>';
    else h += '<div class="cards">' + L.numbers.map(function (x, i) { return '<button data-a="lSay" data-v="' + x[1] + '"><span>' + x[0] + '</span><b>' + x[1] + '</b><i>' + x[2] + '</i><small>' + (i + 1) + '</small></button>'; }).join('') + '</div>';
    show(h + '</main>');
  };

  /* ----- parent-added videos ----- */
  screens.videos = function (idx) {
    var h = bar('My Videos') + '<main>';
    if (!S.videos.length) h += '<div class="center"><div class="big">🎬</div><p>No videos yet. A parent can add YouTube links in the Parents area.</p><button class="btn go" data-a="go" data-v="phonics">📺 Watch phonics lessons</button></div>';
    else {
      if (idx != null && S.videos[idx]) h += '<div class="vid"><iframe src="https://www.youtube-nocookie.com/embed/' + S.videos[idx].id + '?rel=0&playsinline=1" allow="autoplay; encrypted-media; fullscreen" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe></div>';
      h += '<div class="vlist">' + S.videos.map(function (v, i) { return '<button data-a="vPlay" data-v="' + i + '">▶ ' + esc(v.t) + '</button>'; }).join('') + '</div>';
    }
    show(h + '</main>');
  };

  /* ----- PIN pad ----- */
  var pinBuf = '', pinDone = null;
  function askPin(title, cb) {
    runId++; stopSay(); cat = null; pinBuf = ''; pinDone = cb;
    var keys = '';
    ['1', '2', '3', '4', '5', '6', '7', '8', '9', '', '0', '⌫'].forEach(function (k) { keys += k ? '<button data-a="pin" data-v="' + k + '">' + k + '</button>' : '<span></span>'; });
    $('pinpad').innerHTML = '<div class="pinbox"><h2>🔒 ' + title + '</h2><div id="dots" class="dots">○ ○ ○ ○</div><div class="keys">' + keys + '</div><button class="btn ghost" data-a="pinCancel">Cancel</button></div>';
    $('pinpad').hidden = false;
  }
  function closePin() { $('pinpad').hidden = true; pinDone = null; cat = locked ? null : (CATS[cur] || null); }

  /* ----- parent area ----- */
  function mins(s) { return Math.round(s / 60); }
  screens.parent = function () {
    var u = usageOf(dayStr()), tot = u.video + u.audio + u.quiz + u.game, lim = S.limit ? S.limit * 60 + (S.extra[dayStr()] || 0) : 0;
    var row = function (label, sec, cls) { return '<div class="urow"><span>' + label + '</span><div class="ubar"><i class="' + cls + '" style="width:' + Math.min(100, sec / Math.max(lim || 3600, 1) * 100) + '%"></i></div><b>' + mins(sec) + ' min</b></div>'; };
    var week = '', max = 1, days = [];
    for (var i = 6; i >= 0; i--) { var d = new Date(); d.setDate(d.getDate() - i); var x = S.usage[dayStr(d)] || {}; x = { video: x.video || 0, audio: x.audio || 0, quiz: x.quiz || 0, game: x.game || 0 }; days.push([d, x]); max = Math.max(max, x.video + x.audio + x.quiz + x.game); }
    days.forEach(function (p) {
      var x = p[1], t = x.video + x.audio + x.quiz + x.game;
      week += '<div class="wd"><div class="stack" title="' + mins(t) + ' min"><i class="v" style="height:' + (x.video / max * 100) + '%"></i><i class="a" style="height:' + (x.audio / max * 100) + '%"></i><i class="q" style="height:' + (x.quiz / max * 100) + '%"></i><i class="g" style="height:' + (x.game / max * 100) + '%"></i></div><b>' + mins(t) + '</b><small>' + ['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'][p[0].getDay()] + '</small></div>';
    });
    show(bar('Parents') + '<main class="parent"><section><h3>Today</h3>' + row('📺 Videos', u.video, 'v') + row('🔊 Audio &amp; speaking', u.audio, 'a') + row('❓ Quiz, writing &amp; spelling', u.quiz, 'q') + row('🎮 Games &amp; fun', u.game, 'g') +
      '<p class="tot">Total <b>' + mins(tot) + ' min</b>' + (lim ? ' of ' + mins(lim) + ' min allowed' : ' (no limit set)') + '</p>' +
      '<button class="btn" data-a="paMore">➕ Allow 15 more minutes today</button></section>' +
      '<section><h3>Last 7 days (minutes)</h3><div class="week">' + week + '</div><p class="legend"><i class="v"></i>Videos <i class="a"></i>Audio <i class="q"></i>Quiz <i class="g"></i>Games</p></section>' +
      '<section><h3>Settings</h3><label>Child\'s name<input id="pa-name" maxlength="20" value="' + esc(S.name) + '"></label>' +
      '<label>Class<select id="pa-cls">' + [1, 2, 3, 4, 5].map(function (c) { return '<option' + (c === S.cls ? ' selected' : '') + '>' + c + '</option>'; }).join('') + '</select></label>' +
      '<label>Daily time limit<select id="pa-limit">' + limitOpts(S.limit) + '</select></label>' +
      '<label class="check"><input type="checkbox" id="pa-online"' + (S.online ? ' checked' : '') + '> Allow online quiz questions (internet)</label>' +
      '<label>New PIN (leave empty to keep)<input id="pa-pin" type="password" inputmode="numeric" maxlength="4" autocomplete="off"></label>' +
      '<button class="btn go" data-a="paSave">Save settings</button></section>' +
      '<section><h3>My Videos (YouTube links)</h3><label>Title<input id="pa-vt" maxlength="40" placeholder="Phonics song"></label><label>Link<input id="pa-vl" placeholder="https://youtu.be/…"></label>' +
      '<button class="btn" data-a="paAddVid">Add video</button><div class="vlist">' + S.videos.map(function (v, i) { return '<div class="vrow"><span>' + esc(v.t) + '</span><button class="chip" data-a="paDelVid" data-v="' + i + '">Remove</button></div>'; }).join('') + '</div></section>' +
      '<section><h3>Recent quiz scores</h3>' + (S.scores.length ? '<table>' + S.scores.slice(0, 10).map(function (s) { return '<tr><td>' + s.d.slice(5) + '</td><td>' + esc(s.s) + '</td><td><b>' + s.c + '/' + s.n + '</b></td></tr>'; }).join('') + '</table>' : '<p>No quizzes played yet.</p>') + '</section>' +
      '<section><h3>Backup and move to another device</h3><p class="hint">Export saves all settings, stars, time history, scores and videos to a file. Copy that file to the other phone and use Import there.</p>' +
      '<div class="row2"><button class="btn" data-a="paExport">⬆️ Export</button><button class="btn" data-a="paImport">⬇️ Import</button></div><input type="file" id="pa-file" accept=".json,application/json" hidden></section>' +
      '<section><button class="btn ghost" id="pa-reset" data-a="paReset">Reset stars and history</button></section></main>');
  };

  /* ---------- lock & timer ---------- */
  function lock() {
    locked = true; runLeave(); runId++; stopSay(); stopCam(); stopRec(); cat = null;
    $('lock').innerHTML = '<div class="pinbox"><div class="big">😴</div><h2>Time is up for today!</h2><p>Great learning, ' + esc(S.name || 'friend') + '! Rest your eyes and come back tomorrow.</p><button class="btn" data-a="unlock">👪 Parent: add more time</button></div>';
    $('lock').hidden = false;
    if (cur === 'play' || cur === 'videos') go('home');
    cat = null;
  }
  function unlock() { locked = false; $('lock').hidden = true; if (cur !== 'setup') go(cur); cat = CATS[cur] || null; tickUI(); }
  function tickUI() {
    var el = $('left'), st = $('stars');
    if (st) st.textContent = S.stars;
    if (el) { var s = secondsLeft(); el.textContent = s === Infinity ? '⏳ ∞' : '⏳ ' + Math.max(0, Math.ceil(s / 60)) + 'm'; el.className = 'pill' + (s < 300 ? ' low' : ''); }
  }
  var tickN = 0;
  setInterval(function () {
    if (document.hidden || locked || !cat || !S.pin) return;
    if (cur === 'play' && !P.playing) return;
    usageOf(dayStr())[cat]++;
    if (++tickN % 5 === 0) save();
    tickUI();
    if (secondsLeft() <= 0) { save(); lock(); }
  }, 1000);
  document.addEventListener('visibilitychange', function () { if (document.hidden) { save(); if (cur === 'play' && P.playing) A.pToggle(); else stopSay(); } });

  /* ---------- actions ---------- */
  var A = {
    go: function (d) { if (locked) return; go(d.v); },
    back: function () { go(PARENT[cur] || 'home'); },
    suCls: function (d) { S.cls = +d.v; var n = $('su-name').value, p = $('su-pin').value, l = $('su-limit').value; screens.setup(); $('su-name').value = n; $('su-pin').value = p; $('su-limit').value = l; },
    suDone: function () {
      var pin = $('su-pin').value.trim();
      if (!/^\d{4}$/.test(pin)) { toast('Please enter a 4-digit PIN.'); return; }
      S.name = $('su-name').value.trim(); S.pin = pin; S.limit = +$('su-limit').value; P.cls = Q.cls = S.cls; save(); go('home');
      say('Hi ' + (S.name || 'friend') + '! Let us learn and play.');
    },
    parent: function () { askPin('Parent PIN', function () { go('parent'); }); },
    pin: function (d) {
      if (d.v === '⌫') pinBuf = pinBuf.slice(0, -1); else if (pinBuf.length < 4) pinBuf += d.v;
      $('dots').textContent = [0, 1, 2, 3].map(function (i) { return i < pinBuf.length ? '●' : '○'; }).join(' ');
      if (pinBuf.length === 4) {
        if (pinBuf === S.pin) { var cb = pinDone; closePin(); if (cb) cb(); }
        else { pinBuf = ''; $('dots').textContent = '○ ○ ○ ○'; toast('Wrong PIN. Try again.'); }
      }
    },
    pinCancel: function () { closePin(); },
    unlock: function () { askPin('Parent PIN', function () { var d = dayStr(); S.extra[d] = (S.extra[d] || 0) + 900 + Math.max(0, -secondsLeft()); save(); unlock(); toast('15 more minutes added.'); }); },

    pLen: function (d) { P.len = +d.v; screens.phonics(); },
    pCls: function (d) { P.cls = +d.v; screens.phonics(); },
    pHear: function (d) { say(d.v, { rate: 0.7 }); },
    pStart: function () { P.list = shuffle(wordsFor(P.len, P.cls)).slice(0, 6); P.i = 0; go('play'); },
    pToggle: function () {
      if (P.playing) { P.playing = false; runId++; stopSay(); $('pplay').textContent = '▶'; }
      else { P.playing = true; playWord(); }
    },
    pPrev: function () { P.i = Math.max(0, P.i - 1); P.playing = true; stopSay(); playWord(); },
    pNext: function () { stopSay(); if (P.i < P.list.length - 1) { P.i++; P.playing = true; playWord(); } else { runId++; lessonDone(); } },

    kLen: function (d) { K.len = +d.v; K.w = null; go('speak'); },
    kPick: function (d) { K.w = wordsFor(K.len, S.cls).filter(function (w) { return w[0] === d.v; })[0]; var cam = !!camStream; go('speak'); if (cam) startCam(); kWatch(); },
    kWatch: function () { kWatch(); },
    kHear: function () { var id = ++runId; lipSync(splitSounds(K.w[0]), 300, id); say(K.w[0], { rate: 0.75 }); },
    kTry: function () { kTry(); },
    kSelf: function () { addStars(1); $('kres').innerHTML = '🌟 Well done for practising! +1 ⭐'; say(pick(DATA.cheers)); tickUI(); },
    kCam: function () { startCam(); },

    recToggle: function () { recToggle(); },
    recPlay: function () { if (!recUrl) return; stopSay(); var a = new Audio(recUrl); a.play().catch(function () { toast('Could not play the recording.'); }); },
    wSet: function (d) { W.set = d.v; W.i = 0; screens.write(); },
    wStep: function (d) { W.i += +d.v; screens.write(); },
    wHear: function () { var t = wItems()[W.i], kn = W.set === 'kn' || W.set === 'hi'; say(kn ? t : t.toLowerCase(), { lang: kn ? DATA.lang[W.set].tts : 'en-IN', rate: 0.75 }); },
    wClear: function () { var c = $('wc'); c.getContext('2d').clearRect(0, 0, c.width, c.height); $('wres').textContent = ''; },
    wGuide: function () { W.guide = !W.guide; screens.write(); },
    wCheck: function () {
      var r = scoreWriting($('wg'), $('wc'), !W.guide), res = $('wres');
      res.dataset.score = r ? r.cover.toFixed(2) + '/' + r.neat.toFixed(2) + '/' + r.weak.toFixed(2) : '';
      if (!r) { res.textContent = '✏️ Write on the pad with your finger first.'; return; }
      var s = Math.min(r.cover, r.neat), stars = s >= 0.8 && r.weak >= 0.7 ? 3 : s >= 0.65 && r.weak >= 0.5 ? 2 : s >= 0.45 ? 1 : 0;
      var tip = r.cover < r.neat ? 'Try to draw every part of it.' : 'Try to stay on the shape.';
      if (stars === 3) { res.innerHTML = '🌟🌟🌟 Beautiful writing!' + (W.won ? '' : ' +2 ⭐'); if (!W.won) { addStars(2); confetti(); } W.won = true; say(pick(DATA.cheers)); }
      else if (stars === 2) { res.innerHTML = '🌟🌟 Good! ' + tip + (W.won ? '' : ' +1 ⭐'); if (!W.won) addStars(1); W.won = true; say('Good writing!'); }
      else if (stars === 1) { res.innerHTML = '🌟 Nice try! ' + tip + ' Tap 🧽 and write again.'; say(pick(DATA.oops)); }
      else { res.innerHTML = '🙂 That does not look like it yet. ' + (W.guide ? 'Trace over the grey shape.' : 'Tap 👁️ to see the guide.'); say(pick(DATA.oops)); }
      tickUI();
    },
    bMode: function (d) { B.mode = d.v; stopSay(); screens.sentences(true); },
    bHear: function () { say(B.list[B.i][0], { rate: 0.75 }); },
    bPut: function (d) {
      if (B.done) return;
      B.placed.push(B.pool.splice(+d.v, 1)[0]);
      if (!B.pool.length) {
        if (B.placed.map(function (x) { return x.w; }).join(' ') === B.list[B.i][0]) { B.done = true; addStars(1); screens.sentences(true); tickUI(); say(B.list[B.i][0] + '. ' + pick(DATA.cheers)); return; }
        screens.sentences(true); $('slots').classList.add('bad'); say(pick(DATA.oops));
        setTimeout(function () { if (cur === 'sentences' && B.mode === 'build' && !B.done) { loadBuild(); screens.sentences(true); } }, 1200);
        return;
      }
      screens.sentences(true);
    },
    bUn: function (d) { if (B.done) return; B.pool.push(B.placed.splice(+d.v, 1)[0]); screens.sentences(true); },
    bNext: function () {
      if (B.i < B.list.length - 1) { B.i++; loadBuild(); screens.sentences(true); }
      else { confetti(); addStars(2); toast('All sentences done! +2 ⭐'); newBuild(); screens.sentences(true); tickUI(); }
    },
    bSilly: function (d) { B.silly[+d.n] = +d.v; screens.sentences(true); },
    bSillyRand: function () { B.silly = [rnd(0, 7), rnd(0, 7), rnd(0, 7)]; screens.sentences(true); say(sillyText()); },
    bSillyRead: function () { say(sillyText()); },
    bOwn: function () {
      var t = $('own').value.trim();
      if (!t) { toast('Type a sentence first.'); return; }
      var tips = [];
      if (!/^[A-Z]/.test(t)) tips.push('Start with a capital letter.');
      if (!/[.!?]$/.test(t)) tips.push('End with a full stop, ! or ?');
      if (t.split(/\s+/).length < 3) tips.push('Try to use three or more words.');
      $('ownres').innerHTML = tips.length ? '💡 ' + tips.join(' ') : '🌟 Lovely sentence!';
      say(t);
    },

    qCls: function (d) { Q.cls = +d.v; screens.quiz(); },
    quizGo: function (d) { if (locked) return; if (cur !== 'quiz' && cur !== 'play') Q.cls = S.cls; startQuiz(d.v, buildQuiz(d.v, Q.cls)); },
    quizOnline: function (d) { fetchOnline(d.v); },
    qRead: function () { var q = Q.list[Q.i]; say(q.speak || q.q, { rate: q.speak ? 0.7 : 0.9 }); },
    qAns: function (d, el) {
      if (Q.answered) return;
      Q.answered = true;
      var q = Q.list[Q.i], ok = +d.v === q.ans, btns = el.parentNode.children;
      btns[q.ans].classList.add('right');
      if (ok) { Q.score++; say(pick(DATA.cheers)); } else { el.classList.add('wrong'); say('The answer is ' + q.opts[q.ans]); }
      $('qfb').innerHTML = (ok ? '✅ ' + pick(DATA.cheers) : '❌ The answer is <b>' + esc(q.opts[q.ans]) + '</b>.') + (q.fact ? '<p class="fact">💡 ' + esc(q.fact) + '</p>' : '') +
        '<button class="btn go" data-a="qNext">' + (Q.i < Q.list.length - 1 ? 'Next ▶' : 'See my score 🏆') + '</button>';
      $('qfb').scrollIntoView({ block: 'nearest' });
    },
    qNext: function () { if (Q.i < Q.list.length - 1) { Q.i++; stopSay(); screens.quizplay(); window.scrollTo(0, 0); tickUI(); } else quizEnd(); },

    lCode: function (d) { Lg.code = d.v; screens.lang(); },
    lTab: function (d) { Lg.tab = d.v; screens.lang(); },
    lSay: function (d) { var id = ++runId; say(d.v, { lang: DATA.lang[Lg.code].tts, rate: 0.75 }).then(function () { if (d.en && id === runId) say(d.en); }); },

    vPlay: function (d) { screens.videos(+d.v); tickUI(); },

    paMore: function () { var d = dayStr(); S.extra[d] = (S.extra[d] || 0) + 900; save(); screens.parent(); toast('15 more minutes added for today.'); },
    paSave: function () {
      var pin = $('pa-pin').value.trim();
      if (pin && !/^\d{4}$/.test(pin)) { toast('PIN must be 4 digits.'); return; }
      S.name = $('pa-name').value.trim(); S.cls = +$('pa-cls').value; S.limit = +$('pa-limit').value; S.online = $('pa-online').checked;
      if (pin) S.pin = pin;
      P.cls = Q.cls = S.cls; save(); screens.parent(); tickUI(); toast('Saved.');
    },
    paAddVid: function () {
      var m = /(?:youtu\.be\/|[?&]v=|embed\/|shorts\/)([\w-]{11})/.exec($('pa-vl').value);
      if (!m) { toast('That does not look like a YouTube link.'); return; }
      S.videos.push({ id: m[1], t: $('pa-vt').value.trim() || 'Video ' + (S.videos.length + 1) }); save(); screens.parent(); toast('Video added.');
    },
    paDelVid: function (d) { S.videos.splice(+d.v, 1); save(); screens.parent(); },
    paExport: function () {
      save();
      var text = JSON.stringify({ app: 'kidslearn', version: 1, exported: new Date().toISOString(), state: S });
      saveFile(btoa(unescape(encodeURIComponent(text))), 'kidslearn-backup-' + dayStr() + '.json', 'application/json', 'Backup file');
    },
    paImport: function () {
      if (window.Android && Android.importData) { Android.importData(); return; }
      var f = $('pa-file');
      f.onchange = function () { if (!f.files[0]) return; var r = new FileReader(); r.onload = function () { window.onImport(r.result); }; r.readAsText(f.files[0]); };
      f.click();
    },
    paReset: function (d, el) {
      if (el.dataset.sure) { S.stars = 0; S.scores = []; S.usage = {}; S.extra = {}; save(); screens.parent(); tickUI(); toast('Progress reset.'); }
      else { el.dataset.sure = '1'; el.textContent = 'Tap again to confirm reset'; }
    }
  };
  document.addEventListener('click', function (e) {
    var el = e.target.closest ? e.target.closest('[data-a]') : null;
    if (!el) return;
    var f = A[el.dataset.a];
    if (f) f(el.dataset, el);
  });
  /* Save a file the child or parent made (backup, drawing). data is base64. */
  var saveLabel = 'File';
  function saveFile(b64, name, mime, label) {
    saveLabel = label || 'File';
    if (window.Android && Android.saveFile) { Android.saveFile(b64, name, mime); return; }
    var a = document.createElement('a');
    a.href = 'data:' + mime + ';base64,' + b64; a.download = name;
    document.body.appendChild(a); a.click(); a.remove(); toast(saveLabel + ' saved.');
  }
  window.onExportDone = function (ok) { toast(ok ? saveLabel + ' saved.' : 'Could not save the ' + saveLabel.toLowerCase() + '.'); };
  window.onImport = function (text) {
    var st = null;
    try { var j = JSON.parse(text); if (j && j.app === 'kidslearn' && j.state && typeof j.state === 'object') st = j.state; } catch (e) { }
    if (!st || !/^\d{4}$/.test(st.pin || '') || typeof st.usage !== 'object') { toast('That is not a Kids Learn backup file.'); return; }
    Object.keys(st).forEach(function (k) { if (st[k] !== undefined && k !== '__proto__' && k !== 'constructor') S[k] = st[k]; });
    S.cls = Math.min(5, Math.max(1, +S.cls || 1)); S.stars = +S.stars || 0; S.limit = +S.limit || 0;
    if (!Array.isArray(S.scores)) S.scores = [];
    if (!Array.isArray(S.videos)) S.videos = [];
    S.videos = S.videos.filter(function (v) { return v && /^[\w-]{11}$/.test(v.id); });
    if (!S.extra || typeof S.extra !== 'object') S.extra = {};
    P.cls = Q.cls = S.cls; save(); go('home'); toast('Backup imported. Welcome back, ' + (S.name || 'friend') + '!');
    if (secondsLeft() <= 0) lock();
  };
  window.onBack = function () {
    if (!$('pinpad').hidden) { closePin(); return; }
    if (locked || cur === 'home' || cur === 'setup') { try { if (window.Android) Android.exit(); } catch (e) { } return; }
    A.back();
  };

  /* ---------- shared with games.js ---------- */
  window.KL = {
    S: S, DATA: DATA, screens: screens, A: A, CATS: CATS, PARENT: PARENT,
    $: $, esc: esc, shuffle: shuffle, pick: pick, rnd: rnd, sleep: sleep, toast: toast, confetti: confetti,
    say: say, stopSay: stopSay, save: save, show: show, bar: bar, go: go, tickUI: tickUI, dayStr: dayStr,
    clsChips: clsChips, wordsFor: wordsFor, mathQ: mathQ, soundOf: soundOf, splitSounds: splitSounds, saveFile: saveFile,
    addStars: function (n) { addStars(n); tickUI(); },
    setLeave: function (f) { leaveFn = f; },
    cur: function () { return cur; }
  };

  /* ---------- start ---------- */
  var today = dayStr();
  if (S.lastDay !== today) {
    var y = new Date(); y.setDate(y.getDate() - 1);
    S.streak = S.lastDay === dayStr(y) ? S.streak + 1 : 1;
    S.lastDay = today; save();
  }
  window.addEventListener('load', function () {
    if (EMBED) { if (screens[EMBED]) go(EMBED); else { try { Android.exit(); } catch (e) { } } return; }
    if (fresh || !S.pin) go('setup'); else { go('home'); if (secondsLeft() <= 0) lock(); }
  });
})();
