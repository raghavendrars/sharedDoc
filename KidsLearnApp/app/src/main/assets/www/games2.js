/* Kids Learn - games corner (part 2): Robot Path, Memory Match, Pretend Town, Explore Science,
   Words corner (Word Bank, Spelling Bee, Typing) and Fun corner (Draw, Music, Riddles & Jokes, Move Break). */
(function () {
  'use strict';
  var K = window.KL;
  if (!K || !K.reg) return;
  var $ = K.$, esc = K.esc, say = K.say, toast = K.toast, shuffle = K.shuffle, pick = K.pick, rnd = K.rnd, S = K.S, DATA = K.DATA, A = K.A, reg = K.reg;
  function show(h) { K.show(h); }
  function bar(t) { return K.bar(t); }

  /* ================= Robot Path: plan the robot's moves ================= */
  var DIRS = { U: [-1, 0, '⬆️'], D: [1, 0, '⬇️'], L: [0, -1, '⬅️'], R: [0, 1, '➡️'] };
  var RP = { lvl: 0, prog: [], pos: null, gems: {}, running: false, tok: 0, msg: '' };
  function rpLevel() {
    var rows = DATA.robotLevels[RP.lvl], L = { rows: rows, h: rows.length, w: rows[0].length, gems: [] };
    rows.forEach(function (row, r) { row.split('').forEach(function (ch, c) { if (ch === 'S') L.s = [r, c]; if (ch === 'G') L.g = [r, c]; if (ch === '*') L.gems.push(r + ',' + c); }); });
    return L;
  }
  function rpReset() { RP.pos = rpLevel().s.slice(); RP.gems = {}; RP.running = false; }
  function rpDraw() {
    var L = rpLevel(), cells = '', unlocked = Math.min(S.robotLvl || 0, DATA.robotLevels.length - 1);
    for (var r = 0; r < L.h; r++) for (var c = 0; c < L.w; c++) {
      var ch = L.rows[r][c], k = r + ',' + c, here = RP.pos[0] === r && RP.pos[1] === c, t = '';
      if (ch === '#') t = '🧱'; else if (ch === 'G') t = '⭐'; else if (ch === '*' && !RP.gems[k]) t = '💎';
      cells += '<div class="rp-c' + (ch === '#' ? ' wall' : '') + '">' + (here ? '<b id="rp-bot">🤖</b>' : t) + '</div>';
    }
    show(bar('Robot Path') + '<main><div class="chips">' + DATA.robotLevels.map(function (x, i) { return '<button class="chip' + (i === RP.lvl ? ' on' : '') + '" data-a="rpLvl" data-v="' + i + '"' + (i > unlocked ? ' disabled' : '') + '>' + (i > unlocked ? '🔒' : i + 1) + '</button>'; }).join('') + '</div>' +
      '<p class="hint">Plan the moves to take 🤖 to the ⭐. Collect 💎 for bonus stars!</p>' +
      '<div class="rp-board" style="grid-template-columns:repeat(' + L.w + ',1fr);max-width:' + L.w * 56 + 'px">' + cells + '</div>' +
      '<div class="rp-prog">' + (RP.prog.length ? RP.prog.map(function (d, i) { return '<span id="rp-s' + i + '">' + DIRS[d][2] + '</span>'; }).join('') : '<i>Tap the arrows to add moves</i>') + '</div>' +
      '<div class="rp-keys"><button data-a="rpAdd" data-v="U">⬆️</button><button data-a="rpAdd" data-v="L">⬅️</button><button data-a="rpAdd" data-v="D">⬇️</button><button data-a="rpAdd" data-v="R">➡️</button>' +
      '<button data-a="rpUndo">⌫</button><button data-a="rpClear">🗑️</button></div>' +
      '<button class="btn go" data-a="rpRun"' + (RP.running ? ' disabled' : '') + '>▶ Run the robot</button><div class="res center" id="rp-msg">' + RP.msg + '</div></main>');
  }
  reg('robot', 'game', 'games', function () { RP.lvl = Math.min(RP.lvl, S.robotLvl || 0); RP.prog = []; RP.msg = ''; rpReset(); rpDraw(); K.setLeave(function () { RP.tok++; }); });
  A.rpLvl = function (d) { if (RP.running) return; RP.lvl = +d.v; RP.prog = []; RP.msg = ''; rpReset(); rpDraw(); };
  A.rpAdd = function (d) { if (RP.running) return; if (RP.prog.length >= 30) { toast('That is a lot of moves! Try running it.'); return; } RP.prog.push(d.v); RP.msg = ''; rpReset(); rpDraw(); };
  A.rpUndo = function () { if (RP.running) return; RP.prog.pop(); rpReset(); rpDraw(); };
  A.rpClear = function () { if (RP.running) return; RP.prog = []; RP.msg = ''; rpReset(); rpDraw(); };
  A.rpRun = function () {
    if (RP.running || !RP.prog.length) { if (!RP.prog.length) toast('Add some moves first.'); return; }
    rpReset(); RP.running = true; RP.msg = ''; var tok = ++RP.tok, L = rpLevel(), i = 0;
    rpDraw();
    (function step() {
      if (tok !== RP.tok) return;
      if (i >= RP.prog.length) { RP.running = false; RP.msg = '🤔 The robot did not reach the star. Add or change some moves!'; say('Almost! Change your moves and try again.'); rpDraw(); return; }
      var d = DIRS[RP.prog[i]], r = RP.pos[0] + d[0], c = RP.pos[1] + d[1];
      if (r < 0 || c < 0 || r >= L.h || c >= L.w || L.rows[r][c] === '#') {
        RP.running = false; RP.msg = '💥 Bonk! Move ' + (i + 1) + ' hits a wall. Fix it and run again.'; say('Bonk! The robot hit a wall.');
        rpDraw(); var s = $('rp-s' + i); if (s) s.classList.add('bad'); return;
      }
      RP.pos = [r, c];
      if (L.rows[r][c] === '*') RP.gems[r + ',' + c] = 1;
      rpDraw(); var cur = $('rp-s' + i); if (cur) cur.classList.add('now');
      i++;
      if (L.rows[r][c] === 'G') {
        var got = Object.keys(RP.gems).length, stars = 1 + Math.min(2, got);
        RP.running = false; K.addStars(stars); K.confetti();
        S.robotLvl = Math.max(S.robotLvl || 0, RP.lvl + 1); K.save();
        RP.msg = '🎉 You did it in ' + i + ' moves! +' + stars + ' ⭐' + (RP.lvl < DATA.robotLevels.length - 1 ? ' <button class="btn go" data-a="rpLvl" data-v="' + (RP.lvl + 1) + '">Next level ▶</button>' : ' You finished every level! 🏆');
        say('You did it!'); rpDraw(); return;
      }
      setTimeout(step, 450);
    })();
  };

  /* ================= Memory Match ================= */
  var MM = { size: 6, mode: 'pic', cards: [], open: [], moves: 0, lock: false, done: false };
  function mmNew() {
    var cat = pick(DATA.vocab.filter(function (c) { return c.words.length >= 10 && c.id !== 'colours'; })), ws = shuffle(cat.words).slice(0, MM.size), cards = [];
    ws.forEach(function (w, i) { cards.push({ p: i, t: w[0], e: true }); cards.push({ p: i, t: MM.mode === 'word' ? w[1] : w[0], e: MM.mode !== 'word' }); });
    MM.cards = shuffle(cards).map(function (c) { c.up = false; c.got = false; return c; });
    MM.open = []; MM.moves = 0; MM.lock = false; MM.done = false; MM.cat = cat.name;
  }
  function mmDraw() {
    show(bar('Memory Match') + '<main><div class="chips">' + [[4, 'Easy'], [6, 'Medium'], [8, 'Hard']].map(function (s) { return '<button class="chip' + (MM.size === s[0] ? ' on' : '') + '" data-a="mmSize" data-v="' + s[0] + '">' + s[1] + '</button>'; }).join('') +
      '<button class="chip' + (MM.mode === 'word' ? ' on' : '') + '" data-a="mmMode">' + (MM.mode === 'word' ? '🔤 Picture + word' : '🖼️ Picture + picture') + '</button></div>' +
      '<div class="bf-top"><span>' + esc(MM.cat) + '</span><span>Moves <b>' + MM.moves + '</b></span></div>' +
      '<div class="mm-grid">' + MM.cards.map(function (c, i) { return '<button class="mm-card' + (c.up || c.got ? ' up' : '') + (c.got ? ' got' : '') + '" data-a="mmFlip" data-v="' + i + '"><span class="' + (c.e ? 'e' : 'w') + '">' + (c.up || c.got ? esc(c.t) : '❓') + '</span></button>'; }).join('') + '</div>' +
      (MM.done ? '<div class="center"><h2>All pairs found in ' + MM.moves + ' moves! 🎉</h2><button class="btn go" data-a="mmAgain">Play again</button></div>' : '') + '</main>');
  }
  reg('memory', 'game', 'games', function () { mmNew(); mmDraw(); });
  A.mmSize = function (d) { MM.size = +d.v; mmNew(); mmDraw(); };
  A.mmMode = function () { MM.mode = MM.mode === 'word' ? 'pic' : 'word'; mmNew(); mmDraw(); };
  A.mmAgain = function () { mmNew(); mmDraw(); };
  A.mmFlip = function (d) {
    var c = MM.cards[+d.v];
    if (MM.lock || c.up || c.got) return;
    c.up = true; MM.open.push(c);
    if (!c.e) say(c.t);
    if (MM.open.length === 2) {
      MM.moves++;
      var a = MM.open[0], b = MM.open[1];
      if (a.p === b.p) {
        a.got = b.got = true; MM.open = [];
        var w = DATA.vocab.reduce(function (f, cat) { return f || cat.words.filter(function (x) { return x[0] === a.t || x[0] === b.t; })[0]; }, null);
        say(w ? w[1] : pick(DATA.cheers));
        if (MM.cards.every(function (x) { return x.got; })) { MM.done = true; var st = MM.moves <= MM.size * 1.6 ? 3 : MM.moves <= MM.size * 2.5 ? 2 : 1; K.addStars(st); K.confetti(); }
      } else {
        MM.lock = true;
        setTimeout(function () { a.up = b.up = false; MM.open = []; MM.lock = false; if (K.cur() === 'memory') mmDraw(); }, 900);
      }
    }
    mmDraw();
  };

  /* ================= Pretend Town: make a scene with stickers ================= */
  var SCENES = [
    ['park', '🌳', 'Park', ['🌳', '🌷', '🐕', '🐦', '⚽', '🪁', '🚲', '🍦', '🦋', '🐿️', '🌼', '🛴']],
    ['beach', '🏖️', 'Beach', ['🌴', '🐚', '🦀', '⛱️', '🏄', '🐬', '🍉', '⛵', '🦩', '🏐', '🍹', '🌞']],
    ['space', '🚀', 'Space', ['🚀', '🛸', '👽', '🪐', '🌙', '⭐', '🛰️', '☄️', '🌍', '🧑‍🚀', '🌟', '🔭']],
    ['farm', '🚜', 'Farm', ['🐄', '🐖', '🐑', '🐔', '🐐', '🐴', '🚜', '🌽', '🌻', '🏡', '🥕', '🐶']],
    ['city', '🏙️', 'City', ['🏢', '🏠', '🚗', '🚌', '🚓', '🚑', '🚒', '🚦', '🏪', '🚲', '🌳', '🏥']],
    ['sea', '🐠', 'Under the Sea', ['🐠', '🐟', '🐡', '🐙', '🦈', '🐬', '🐳', '🦀', '🐚', '🌿', '🐢', '🧜']]
  ];
  var PEOPLE = ['👦', '👧', '👶', '👩', '👨', '👵', '👴', '🐕', '🐈', '🎈', '🎁', '🏠'];
  var TW = { scene: 0, sel: '', size: 1, del: false, items: {} };
  function twItems() { var k = SCENES[TW.scene][0]; if (!TW.items[k]) TW.items[k] = []; return TW.items[k]; }
  function twDraw() {
    var sc = SCENES[TW.scene], items = twItems();
    show(bar('Pretend Town') + '<main><div class="chips">' + SCENES.map(function (s, i) { return '<button class="chip' + (i === TW.scene ? ' on' : '') + '" data-a="twScene" data-v="' + i + '">' + s[1] + ' ' + s[2] + '</button>'; }).join('') + '</div>' +
      '<div class="tw-scene tw-' + sc[0] + (TW.del ? ' del' : '') + '" id="tw-scene">' + items.map(function (it, i) { return '<span class="tw-it" data-i="' + i + '" style="left:' + it.x + '%;top:' + it.y + '%;font-size:' + it.s * 34 + 'px">' + it.e + '</span>'; }).join('') + '</div>' +
      '<p class="hint">' + (TW.del ? '🗑️ Tap a sticker to remove it.' : TW.sel ? 'Tap the picture to place ' + TW.sel + '. Drag stickers to move them.' : 'Pick a sticker, then tap the picture.') + '</p>' +
      '<div class="tw-tray">' + sc[3].concat(PEOPLE).map(function (e) { return '<button class="' + (TW.sel === e ? 'on' : '') + '" data-a="twPick" data-v="' + e + '">' + e + '</button>'; }).join('') + '</div>' +
      '<div class="row4"><button class="btn" data-a="twSize">Size: ' + ['', 'S', 'M', 'L'][TW.size] + '</button><button class="btn' + (TW.del ? ' go' : '') + '" data-a="twDel">🗑️ Remove</button>' +
      '<button class="btn" data-a="twClear">🧹 Clear</button><button class="btn" data-a="twStory">📢 Tell</button></div></main>');
    var scene = $('tw-scene'), drag = null;
    scene.onpointerdown = function (e) {
      var r = scene.getBoundingClientRect(), it = e.target.closest('.tw-it');
      if (it) {
        var i = +it.dataset.i;
        if (TW.del) { items.splice(i, 1); twDraw(); return; }
        drag = { i: i, el: it, moved: false, sx: e.clientX, sy: e.clientY };
        try { scene.setPointerCapture(e.pointerId); } catch (x) { }
        return;
      }
      if (TW.del || !TW.sel) { if (!TW.sel && !TW.del) toast('Pick a sticker first 👇'); return; }
      if (items.length >= 40) { toast('The picture is full! Remove some stickers.'); return; }
      items.push({ e: TW.sel, x: Math.max(0, Math.min(90, (e.clientX - r.left) / r.width * 100 - 5)), y: Math.max(0, Math.min(86, (e.clientY - r.top) / r.height * 100 - 7)), s: [0, 0.75, 1.1, 1.6][TW.size] });
      twDraw();
    };
    scene.onpointermove = function (e) {
      if (!drag) return;
      if (Math.abs(e.clientX - drag.sx) + Math.abs(e.clientY - drag.sy) > 5) drag.moved = true;
      if (!drag.moved) return;
      var r = scene.getBoundingClientRect(), it = items[drag.i];
      it.x = Math.max(0, Math.min(92, (e.clientX - r.left) / r.width * 100 - 5)); it.y = Math.max(0, Math.min(88, (e.clientY - r.top) / r.height * 100 - 7));
      drag.el.style.left = it.x + '%'; drag.el.style.top = it.y + '%';
    };
    scene.onpointerup = scene.onpointercancel = function () {
      if (drag && !drag.moved) { drag.el.classList.remove('boing'); void drag.el.offsetWidth; drag.el.classList.add('boing'); }
      drag = null;
    };
  }
  reg('town', 'game', 'games', twDraw);
  A.twScene = function (d) { TW.scene = +d.v; TW.sel = ''; TW.del = false; twDraw(); };
  A.twPick = function (d) { TW.sel = d.v; TW.del = false; twDraw(); };
  A.twSize = function () { TW.size = TW.size % 3 + 1; twDraw(); };
  A.twDel = function () { TW.del = !TW.del; twDraw(); };
  A.twClear = function () { TW.items[SCENES[TW.scene][0]] = []; twDraw(); };
  A.twStory = function () {
    var items = twItems();
    if (!items.length) { say('Add some stickers to tell a story!'); return; }
    say('Once upon a time, at the ' + SCENES[TW.scene][2].toLowerCase() + ', there were ' + items.length + ' friends playing together. What happens next? You tell the story!');
  };

  /* ================= Explore Science ================= */
  var EX = { topic: 0, sel: -1, quiz: null };
  function exDraw() {
    var t = DATA.explore[EX.topic], h = bar('Explore Science') + '<main><div class="chips">' + DATA.explore.map(function (x, i) { return '<button class="chip' + (i === EX.topic ? ' on' : '') + '" data-a="exTopic" data-v="' + i + '">' + x.icon + ' ' + x.name + '</button>'; }).join('') + '</div>';
    if (EX.quiz) {
      var q = EX.quiz;
      if (q.i >= q.list.length) h += '<div class="center"><div class="big">🔬</div><h2>' + q.score + ' out of ' + q.list.length + '!</h2><button class="btn go" data-a="exTopic" data-v="' + EX.topic + '">Back to ' + esc(t.name) + '</button></div>';
      else {
        var it = q.list[q.i];
        h += '<div class="qcard"><p>' + esc(it[3]) + '</p></div><div class="opts two">' + q.opts.map(function (o, i) { return '<button data-a="exAns" data-v="' + i + '">' + t.items[o][0] + ' ' + esc(t.items[o][1]) + '</button>'; }).join('') + '</div><div id="ex-res" class="res"></div>';
      }
    } else {
      if (EX.sel >= 0) { var s = t.items[EX.sel]; h += '<div class="ex-card"><span>' + s[0] + '</span><h2>' + esc(s[1]) + '</h2><p>' + esc(s[2]) + '</p></div>'; }
      h += '<div class="cards ex-grid">' + t.items.map(function (x, i) { return '<button class="' + (i === EX.sel ? 'on' : '') + '" data-a="exPick" data-v="' + i + '"><span>' + x[0] + '</span><b>' + esc(x[1]) + '</b></button>'; }).join('') + '</div>' +
        '<button class="btn go" data-a="exQuiz">❓ Quiz me on ' + esc(t.name) + '</button>';
    }
    show(h + '</main>');
  }
  function exNewQ() {
    var q = EX.quiz, t = DATA.explore[EX.topic], idx = t.items.indexOf(q.list[q.i]);
    q.opts = shuffle([idx].concat(shuffle(t.items.map(function (x, i) { return i; }).filter(function (i) { return i !== idx; })).slice(0, 3)));
    q.ans = q.opts.indexOf(idx); q.done = false;
  }
  reg('explore', 'game', 'games', function () { EX.quiz = null; EX.sel = -1; exDraw(); });
  A.exTopic = function (d) { EX.topic = +d.v; EX.sel = -1; EX.quiz = null; exDraw(); };
  A.exPick = function (d) { EX.sel = +d.v; var s = DATA.explore[EX.topic].items[EX.sel]; exDraw(); say(s[1] + '. ' + s[2]); window.scrollTo(0, 0); };
  A.exQuiz = function () { var t = DATA.explore[EX.topic]; EX.quiz = { list: shuffle(t.items).slice(0, Math.min(5, t.items.length)), i: 0, score: 0 }; exNewQ(); exDraw(); say(EX.quiz.list[0][3]); };
  A.exAns = function (d, el) {
    var q = EX.quiz; if (q.done) return; q.done = true;
    var ok = +d.v === q.ans, btns = document.querySelectorAll('.opts button');
    btns[q.ans].classList.add('right'); if (!ok) el.classList.add('wrong'); else q.score++;
    say(ok ? pick(DATA.cheers) : 'It is ' + DATA.explore[EX.topic].items[q.opts[q.ans]][1]);
    $('ex-res').innerHTML = '<p class="fact">💡 ' + esc(q.list[q.i][2]) + '</p><button class="btn go" data-a="exNext">Next ▶</button>';
  };
  A.exNext = function () {
    var q = EX.quiz; q.i++;
    if (q.i < q.list.length) { exNewQ(); exDraw(); say(q.list[q.i][3]); }
    else { if (q.score >= q.list.length - 1) { K.addStars(2); K.confetti(); } exDraw(); }
  };

  /* ================= Words corner hub ================= */
  reg('wordfun', 'quiz', null, function () {
    var total = DATA.vocab.reduce(function (n, c) { return n + c.words.length; }, 0) + DATA.opposites.length * 2;
    show(bar('Spelling & Typing') + '<main><p class="hint">' + total + ' picture words to learn, spell and type!</p>' +
      K.tiles([['wordbank', '📚', 'Word Bank'], ['spell', '🐝', 'Spelling Bee'], ['typing', '⌨️', 'Typing Fun']]) + '</main>');
  });

  /* ---------- Word Bank ---------- */
  var WB = { cat: 0, quiz: null };
  function wbCats() { return DATA.vocab.concat([{ id: 'opp', icon: '↔️', name: 'Opposites', words: [] }]); }
  function wbDraw() {
    var cats = wbCats(), c = cats[WB.cat], h = bar('Word Bank') + '<main><div class="chips scroll">' + cats.map(function (x, i) { return '<button class="chip' + (i === WB.cat ? ' on' : '') + '" data-a="wbCat" data-v="' + i + '">' + x.icon + ' ' + x.name + '</button>'; }).join('') + '</div>';
    if (WB.quiz) {
      var q = WB.quiz;
      if (q.i >= q.n) h += '<div class="center"><div class="big">📚</div><h2>' + q.score + ' out of ' + q.n + '!</h2><button class="btn go" data-a="wbCat" data-v="' + WB.cat + '">Back to words</button></div>';
      else h += '<div class="qcard"><p>' + q.cur.q + '</p><button class="chip" data-a="wbHear">🔊</button></div><div class="opts two big-opts">' + q.cur.opts.map(function (o, i) { return '<button data-a="wbAns" data-v="' + i + '">' + esc(o) + '</button>'; }).join('') + '</div><div id="wb-res" class="res"></div>';
    } else if (c.id === 'opp') {
      h += '<p class="hint">Tap a pair to hear it.</p><div class="opp">' + DATA.opposites.map(function (o, i) { return '<button data-a="wbOpp" data-v="' + i + '"><span>' + o[1] + ' ' + o[0] + '</span><i>↔</i><span>' + o[3] + ' ' + o[2] + '</span></button>'; }).join('') + '</div><button class="btn go" data-a="wbQuiz">❓ Quiz me</button>';
    } else {
      h += '<p class="hint">' + c.words.length + ' words — tap a card to hear it.</p><div class="cards wb">' + c.words.map(function (w) { return '<button data-a="wbSay" data-v="' + esc(w[1]) + '"><span>' + w[0] + '</span><b>' + esc(w[1]) + '</b></button>'; }).join('') + '</div><button class="btn go" data-a="wbQuiz">❓ Quiz me</button>';
    }
    show(h + '</main>');
  }
  function wbNewQ() {
    var q = WB.quiz, c = wbCats()[WB.cat], cur = {};
    if (c.id === 'opp') {
      var o = pick(DATA.opposites), flip = Math.random() < 0.5, word = flip ? o[2] : o[0], ans = flip ? o[0] : o[2];
      var wrong = shuffle(DATA.opposites.filter(function (x) { return x !== o; })).slice(0, 3).map(function (x) { return Math.random() < 0.5 ? x[0] : x[2]; });
      cur = { q: 'What is the opposite of <b>' + esc(word) + '</b>? ' + (flip ? o[3] : o[1]), speak: 'What is the opposite of ' + word + '?', opts: shuffle([ans].concat(wrong)), ans: ans };
    } else {
      var w = pick(c.words), others = shuffle(c.words.filter(function (x) { return x !== w; })).slice(0, 3);
      if (Math.random() < 0.5 || S.cls <= 1) cur = { q: '<span class="qpic">' + w[0] + '</span> What is this?', speak: 'What is this?', opts: shuffle([w[1]].concat(others.map(function (x) { return x[1]; }))), ans: w[1] };
      else cur = { q: 'Find the picture for: <b>' + esc(w[1]) + '</b>', speak: 'Find ' + w[1], opts: shuffle([w[0]].concat(others.map(function (x) { return x[0]; }))), ans: w[0], word: w[1] };
    }
    cur.done = false; q.cur = cur;
  }
  reg('wordbank', 'quiz', 'wordfun', function () { WB.quiz = null; wbDraw(); });
  A.wbCat = function (d) { WB.cat = +d.v; WB.quiz = null; wbDraw(); };
  A.wbSay = function (d) { say(d.v, { rate: 0.8 }); };
  A.wbOpp = function (d) { var o = DATA.opposites[+d.v]; say(o[0] + '. ' + o[2], { rate: 0.8 }); };
  A.wbQuiz = function () { WB.quiz = { i: 0, n: 8, score: 0 }; wbNewQ(); wbDraw(); say(WB.quiz.cur.speak); };
  A.wbHear = function () { say(WB.quiz.cur.speak); };
  A.wbAns = function (d, el) {
    var q = WB.quiz, cur = q.cur; if (cur.done) return; cur.done = true;
    var ok = cur.opts[+d.v] === cur.ans, btns = document.querySelectorAll('.opts button');
    btns[cur.opts.indexOf(cur.ans)].classList.add('right'); if (!ok) el.classList.add('wrong'); else q.score++;
    say(ok ? pick(DATA.cheers) + (cur.word ? ' ' + cur.word : '') : 'The answer is ' + (cur.word || cur.ans));
    $('wb-res').innerHTML = '<button class="btn go" data-a="wbNext">Next ▶</button>';
  };
  A.wbNext = function () {
    var q = WB.quiz; q.i++;
    if (q.i < q.n) { wbNewQ(); wbDraw(); say(q.cur.speak); }
    else { if (q.score >= 6) { K.addStars(2); K.confetti(); } wbDraw(); }
  };

  /* ---------- Spelling Bee ---------- */
  function spellWords() {
    var lim = [[3, 4], [3, 4], [3, 5], [4, 6], [4, 8], [5, 10]][S.cls] || [3, 5], out = [], seen = {};
    function add(word, e) { if (/^[a-z]+$/.test(word) && word.length >= lim[0] && word.length <= lim[1] && !seen[word]) { seen[word] = 1; out.push([word, e]); } }
    DATA.vocab.forEach(function (c) { c.words.forEach(function (w) { add(w[1], w[0]); }); });
    [3, 4, 5].forEach(function (n) { (DATA.words[n] || []).forEach(function (w) { if (w[2] <= S.cls + 1) add(w[0], w[1]); }); });
    return out;
  }
  var SB = { mode: 'hear', list: [], i: 0, pos: 0, tiles: [], miss: 0, perfect: 0, blanks: [], done: false };
  function sbNew() {
    var w = SB.list[SB.i], word = w[0], letters = 'abcdefghijklmnopqrstuvwxyz';
    SB.pos = 0; SB.miss = 0; SB.done = false;
    if (SB.mode === 'miss') {
      var n = word.length <= 4 ? 1 : 2, idx = shuffle(word.split('').map(function (x, i) { return i; })).slice(0, n).sort(function (a, b) { return a - b; });
      SB.blanks = idx; SB.pos = 0;
      sbMissOpts();
    } else {
      var t = word.split('');
      if (SB.mode === 'hear') { var extra = S.cls <= 2 ? 2 : 3; for (var i = 0; i < extra; i++) t.push(letters[rnd(0, 25)]); }
      var sh = shuffle(t), guard = 0;
      while (sh.join('') === word && guard++ < 10) sh = shuffle(t);
      SB.tiles = sh.map(function (l) { return { l: l, used: false }; });
    }
  }
  function sbMissOpts() {
    var w = SB.list[SB.i][0], right = w[SB.blanks[SB.pos]], pool = 'aeioubcdfghlmnprst'.split('').filter(function (l) { return l !== right; });
    SB.tiles = shuffle([right].concat(shuffle(pool).slice(0, 3))).map(function (l) { return { l: l, used: false }; });
  }
  function sbDraw() {
    var h = bar('Spelling Bee') + '<main><div class="chips">' + [['hear', '👂 Hear & spell'], ['miss', '❔ Missing letter'], ['jumble', '🔀 Unscramble']].map(function (m) { return '<button class="chip' + (SB.mode === m[0] ? ' on' : '') + '" data-a="sbMode" data-v="' + m[0] + '">' + m[1] + '</button>'; }).join('') + '</div>';
    if (SB.i >= SB.list.length) {
      h += '<div class="center"><div class="big">🐝</div><h2>' + SB.perfect + ' of ' + SB.list.length + ' spelled perfectly!</h2><button class="btn go" data-a="sbMode" data-v="' + SB.mode + '">Play again</button></div>';
      show(h + '</main>'); return;
    }
    var w = SB.list[SB.i], word = w[0], slots = '';
    for (var i = 0; i < word.length; i++) {
      var shown = SB.mode === 'miss' ? (SB.blanks.indexOf(i) < 0 || SB.blanks.indexOf(i) < SB.pos || SB.done) : (i < SB.pos || SB.done);
      var isNext = SB.mode === 'miss' ? SB.blanks[SB.pos] === i && !SB.done : i === SB.pos && !SB.done;
      slots += '<span class="sb-slot' + (shown ? ' got' : '') + (isNext ? ' next' : '') + '">' + (shown ? word[i] : '') + '</span>';
    }
    h += '<p class="hint">Word ' + (SB.i + 1) + ' of ' + SB.list.length + '</p><div class="sb-pic">' + w[1] + '</div>' +
      '<div class="center"><button class="chip" data-a="sbHear">🔊 Hear the word</button></div><div class="sb-slots">' + slots + '</div>';
    if (SB.done) h += '<div class="res center">' + (SB.miss ? '🌟 Good! You spelled <b>' + word + '</b>.' : '🌟🌟🌟 Perfect spelling!') + '</div><button class="btn go" data-a="sbNext">Next word ▶</button>';
    else h += '<div class="sb-tiles">' + SB.tiles.map(function (t, i) { return '<button' + (t.used ? ' disabled' : '') + ' data-a="sbTile" data-v="' + i + '">' + t.l + '</button>'; }).join('') + '</div>';
    show(h + '</main>');
  }
  function sbStart() { SB.list = shuffle(spellWords()).slice(0, 10); SB.i = 0; SB.perfect = 0; sbNew(); sbDraw(); if (SB.mode !== 'jumble') say(SB.list[0][0], { rate: 0.75 }); }
  reg('spell', 'quiz', 'wordfun', sbStart);
  A.sbMode = function (d) { SB.mode = d.v; sbStart(); };
  A.sbHear = function () { say(SB.list[SB.i][0], { rate: 0.7 }); };
  A.sbTile = function (d, el) {
    var t = SB.tiles[+d.v], word = SB.list[SB.i][0], need = SB.mode === 'miss' ? word[SB.blanks[SB.pos]] : word[SB.pos];
    if (SB.done || t.used) return;
    if (t.l !== need) { SB.miss++; el.classList.add('shake'); say(t.l + '? Try another letter.', { rate: 0.9 }); setTimeout(function () { el.classList.remove('shake'); }, 500); return; }
    SB.pos++;
    if (SB.mode === 'miss') { if (SB.pos < SB.blanks.length) sbMissOpts(); } else t.used = true;
    var total = SB.mode === 'miss' ? SB.blanks.length : word.length;
    if (SB.pos >= total) {
      SB.done = true;
      if (!SB.miss) { SB.perfect++; K.addStars(1); }
      say(word.split('').join(', ') + '. ' + word + '! ' + (SB.miss ? 'Good job!' : pick(DATA.cheers)), { rate: 0.8 });
    } else say(t.l, { rate: 0.9 });
    sbDraw();
  };
  A.sbNext = function () {
    SB.i++;
    if (SB.i < SB.list.length) { sbNew(); sbDraw(); if (SB.mode !== 'jumble') say(SB.list[SB.i][0], { rate: 0.75 }); }
    else { if (SB.perfect >= 7) K.confetti(); sbDraw(); }
  };

  /* ---------- Typing Fun ---------- */
  var ROWS = ['qwertyuiop', 'asdfghjkl', 'zxcvbnm'];
  var LESSONS = [['Home row: f j', 'fj'], ['Home row: a s d f', 'asdf'], ['Home row: j k l', 'jkl'], ['Home row: all', 'asdfjkl'], ['Add g h', 'asdfghjkl'],
    ['Top row', 'qwertyuiop'], ['Bottom row', 'zxcvbnm'], ['All letters', 'abcdefghijklmnopqrstuvwxyz']];
  var TY = { mode: 'learn', lesson: 0, text: '', pos: 0, errs: 0, done: false, balloons: [], raf: 0, score: 0, lives: 5, level: 0, last: 0, spawnT: 0, race: null };
  function kbHTML(next) {
    return '<div class="kb">' + ROWS.map(function (r, ri) {
      return '<div class="kb-row" style="padding-left:' + ri * 14 + 'px">' + r.split('').map(function (k) {
        return '<button class="key' + (ri === 1 && 'fj'.indexOf(k) >= 0 ? ' bump' : '') + (k === next ? ' next' : '') + '" data-a="tyKey" data-v="' + k + '">' + k + '</button>';
      }).join('') + '</div>';
    }).join('') + '<div class="kb-row"><button class="key space' + (next === ' ' ? ' next' : '') + '" data-a="tyKey" data-v=" ">space</button></div></div>';
  }
  function tyLessonText() {
    var keys = LESSONS[TY.lesson][1], out = [];
    if (TY.lesson >= 7) { var ws = shuffle(spellWords()).slice(0, 4).map(function (w) { return w[0]; }); return ws.join(' '); }
    for (var g = 0; g < 5; g++) { var grp = ''; for (var i = 0; i < 3; i++) grp += keys[rnd(0, keys.length - 1)]; out.push(grp); }
    return out.join(' ');
  }
  function tyStop() { cancelAnimationFrame(TY.raf); TY.raf = 0; document.removeEventListener('keydown', tyKeydown); if (TY.race) clearInterval(TY.race.timer); }
  function tyKeydown(e) {
    if (e.ctrlKey || e.metaKey || e.altKey) return;
    var k = e.key && e.key.length === 1 ? e.key.toLowerCase() : '';
    if (/^[a-z ]$/.test(k)) { e.preventDefault(); tyInput(k); }
  }
  function tyDraw() {
    var h = bar('Typing Fun') + '<main><div class="chips">' + [['learn', '🎓 Lessons'], ['balloon', '🎈 Balloon Pop'], ['race', '🏁 Word Race']].map(function (m) { return '<button class="chip' + (TY.mode === m[0] ? ' on' : '') + '" data-a="tyMode" data-v="' + m[0] + '">' + m[1] + '</button>'; }).join('') + '</div>';
    if (TY.mode === 'learn') {
      h += '<div class="chips scroll">' + LESSONS.map(function (l, i) { return '<button class="chip' + (i === TY.lesson ? ' on' : '') + '" data-a="tyLesson" data-v="' + i + '">' + (i + 1) + '. ' + l[0] + '</button>'; }).join('') + '</div>' +
        '<div class="ty-text">' + TY.text.split('').map(function (ch, i) { return '<span class="' + (i < TY.pos ? 'ok' : i === TY.pos ? 'cur' : '') + '">' + (ch === ' ' ? '&nbsp;' : ch) + '</span>'; }).join('') + '</div>' +
        (TY.done ? '<div class="res center">🎉 Done! Accuracy ' + Math.round(TY.text.length / (TY.text.length + TY.errs) * 100) + '%</div><button class="btn go" data-a="tyLesson" data-v="' + Math.min(TY.lesson + (TY.errs <= 3 ? 1 : 0), LESSONS.length - 1) + '">Next ▶</button>' : '<p class="hint center">Keep your fingers on the home row. The bumps are on F and J!</p>') +
        kbHTML(TY.done ? '' : TY.text[TY.pos]);
    } else if (TY.mode === 'balloon') {
      h += '<div class="bf-top"><span>Popped <b id="ty-score">' + TY.score + '</b></span><span id="ty-lives">' + '❤️'.repeat(Math.max(0, TY.lives)) + '</span></div>' +
        '<div class="sky" id="ty-sky">' + (TY.lives <= 0 ? '<div class="sky-over"><h2>Game over!</h2><p>You popped ' + TY.score + ' balloons.</p><button class="btn go" data-a="tyMode" data-v="balloon">Play again</button></div>' : '') + '</div>' + kbHTML('');
    } else {
      var R = TY.race;
      h += '<div class="bf-top"><span>⏱️ <b id="ty-time">' + Math.max(0, R.left) + '</b>s</span><span>Words <b>' + R.words + '</b></span></div>';
      if (R.left <= 0) h += '<div class="center"><h2>' + R.words + ' words!</h2><p>Speed: ' + Math.round(R.chars / 5) + ' words per minute · Accuracy ' + Math.round(R.chars / Math.max(1, R.chars + R.errs) * 100) + '%</p><button class="btn go" data-a="tyMode" data-v="race">Race again</button></div>';
      else h += '<div class="sb-pic">' + R.w[1] + '</div><div class="ty-text big">' + R.w[0].split('').map(function (ch, i) { return '<span class="' + (i < R.pos ? 'ok' : i === R.pos ? 'cur' : '') + '">' + ch + '</span>'; }).join('') + '</div>' + kbHTML(R.w[0][R.pos]);
    }
    show(h + '</main>');
  }
  function flashKey(k, cls) { var b = document.querySelector('.key[data-v="' + (k === ' ' ? ' ' : k) + '"]'); if (b) { b.classList.add(cls); setTimeout(function () { b.classList.remove(cls); }, 250); } }
  function tyInput(k) {
    if (TY.mode === 'learn') {
      if (TY.done) return;
      if (k === TY.text[TY.pos]) { TY.pos++; if (TY.pos >= TY.text.length) { TY.done = true; if (TY.errs <= 3) K.addStars(1); say(pick(DATA.cheers)); } tyDraw(); }
      else { TY.errs++; flashKey(k, 'bad'); }
    } else if (TY.mode === 'balloon') {
      if (TY.lives <= 0) return;
      var hit = null;
      TY.balloons.forEach(function (b) { if (b.l === k && !b.pop && (!hit || b.y < hit.y)) hit = b; });
      if (hit) {
        hit.pop = true; hit.el.classList.add('pop'); TY.score++; $('ty-score').textContent = TY.score;
        (function (el) { setTimeout(function () { el.remove(); }, 250); })(hit.el);
        if (TY.score % 10 === 0) { TY.level++; K.addStars(1); toast('Level up! Faster balloons 🎈'); }
      } else flashKey(k, 'bad');
    } else {
      var R = TY.race; if (R.left <= 0) return;
      if (k === R.w[0][R.pos]) {
        R.pos++; R.chars++;
        if (R.pos >= R.w[0].length) { R.words++; R.chars++; R.w = pick(R.pool); R.pos = 0; }
        tyDraw();
      } else { R.errs++; flashKey(k, 'bad'); }
    }
  }
  function tyBalloons() {
    var keys = ['asdfjkl', 'asdfghjkl', 'asdfghjklqwertyuiop', 'abcdefghijklmnopqrstuvwxyz'];
    TY.balloons = []; TY.score = 0; TY.lives = 5; TY.level = 0; TY.last = 0; TY.spawnT = 0;
    var colors = ['#EF476F', '#F78C3B', '#FFC233', '#06A77D', '#118AB2', '#8B5CF6'];
    function frame(ts) {
      if (K.cur() !== 'typing' || TY.mode !== 'balloon') return;
      TY.raf = requestAnimationFrame(frame);
      if (document.hidden || TY.lives <= 0) { TY.last = ts; return; }
      var sky = $('ty-sky'); if (!sky) return;
      var dt = TY.last ? Math.min(100, ts - TY.last) : 16; TY.last = ts;
      var speed = 0.05 + TY.level * 0.012 + (S.cls - 1) * 0.006, every = Math.max(700, 2000 - TY.level * 150 - S.cls * 60);
      TY.spawnT -= dt;
      if (TY.spawnT <= 0) {
        TY.spawnT = every;
        var pool = keys[Math.min(TY.level, keys.length - 1)], b = { l: pool[rnd(0, pool.length - 1)], x: rnd(4, 82), y: sky.clientHeight + 10, pop: false };
        b.el = document.createElement('div'); b.el.className = 'balloon'; b.el.style.left = b.x + '%'; b.el.style.background = pick(colors); b.el.textContent = b.l;
        sky.appendChild(b.el); TY.balloons.push(b);
      }
      TY.balloons = TY.balloons.filter(function (b) {
        if (b.pop) return false;
        b.y -= speed * dt; b.el.style.top = b.y + 'px';
        if (b.y < -60) {
          b.el.remove(); TY.lives--; var lv = $('ty-lives'); if (lv) lv.textContent = '❤️'.repeat(Math.max(0, TY.lives));
          if (TY.lives <= 0) { tyDraw(); say('Game over! You popped ' + TY.score + ' balloons.'); }
          return false;
        }
        return true;
      });
    }
    TY.raf = requestAnimationFrame(frame);
  }
  function tyStart() {
    tyStop();
    document.addEventListener('keydown', tyKeydown);
    K.setLeave(tyStop);
    if (TY.mode === 'learn') { TY.text = tyLessonText(); TY.pos = 0; TY.errs = 0; TY.done = false; tyDraw(); }
    else if (TY.mode === 'balloon') { tyDraw(); tyBalloons(); }
    else {
      var pool = spellWords();
      TY.race = { left: 60, words: 0, chars: 0, errs: 0, pool: pool, w: pick(pool), pos: 0 };
      TY.race.timer = setInterval(function () {
        if (document.hidden) return;
        TY.race.left--; var t = $('ty-time'); if (t) t.textContent = Math.max(0, TY.race.left);
        if (TY.race.left <= 0) { clearInterval(TY.race.timer); if (TY.race.words >= 5) K.addStars(Math.min(3, Math.floor(TY.race.words / 5))); tyDraw(); }
      }, 1000);
      tyDraw();
    }
  }
  reg('typing', 'quiz', 'wordfun', tyStart);
  A.tyMode = function (d) { TY.mode = d.v; tyStart(); };
  A.tyLesson = function (d) { TY.lesson = +d.v; TY.mode = 'learn'; tyStart(); };
  A.tyKey = function (d) { tyInput(d.v); };

  /* ================= Fun corner hub ================= */
  reg('fun', 'game', null, function () {
    show(bar('Fun Corner') + '<main>' + K.tiles([['draw', '🎨', 'Draw & Colour'], ['piano', '🎹', 'Music Maker'], ['riddles', '🤔', 'Riddles & Jokes'], ['move', '🤸', 'Move Break']]) + '</main>');
  });

  /* ---------- Draw & Colour ---------- */
  var DCOL = ['#222222', '#EF476F', '#F78C3B', '#FFC233', '#06A77D', '#7ED957', '#118AB2', '#5BC0EB', '#8B5CF6', '#D6457F', '#8B5A2B', '#FFFFFF'];
  var DSTAMP = ['⭐', '❤️', '🌸', '🐱', '🐶', '🚗', '🌈', '🦋', '☀️', '🐟'];
  var DR = { color: '#EF476F', size: 10, tool: 'brush', stamp: '⭐', page: 'blank', undo: [] };
  var PAGES = { blank: '⬜', house: '🏠', fish: '🐟', flower: '🌼', sun: '☀️', car: '🚗' };
  function drTemplate(ctx, page) {
    ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, 480, 480);
    ctx.strokeStyle = '#111'; ctx.lineWidth = 6; ctx.lineJoin = 'round'; ctx.lineCap = 'round';
    function line(pts, close) { ctx.beginPath(); ctx.moveTo(pts[0], pts[1]); for (var i = 2; i < pts.length; i += 2) ctx.lineTo(pts[i], pts[i + 1]); if (close) ctx.closePath(); ctx.stroke(); }
    function circ(x, y, r) { ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.stroke(); }
    if (page === 'house') { line([100, 220, 380, 220, 380, 420, 100, 420], true); line([80, 230, 240, 90, 400, 230], false); line([200, 420, 200, 320, 280, 320, 280, 420]); line([120, 250, 180, 250, 180, 300, 120, 300], true); line([300, 250, 360, 250, 360, 300, 300, 300], true); line([40, 420, 440, 420]); circ(420, 70, 35); }
    else if (page === 'fish') { ctx.beginPath(); ctx.ellipse(220, 240, 140, 90, 0, 0, Math.PI * 2); ctx.stroke(); line([350, 240, 450, 170, 450, 310], true); circ(150, 220, 16); line([230, 160, 260, 240, 230, 320]); circ(80, 90, 14); circ(110, 50, 10); line([40, 440, 120, 410, 200, 440, 280, 410, 360, 440, 440, 410]); }
    else if (page === 'flower') { for (var i = 0; i < 6; i++) { var a = i * Math.PI / 3; ctx.beginPath(); ctx.ellipse(240 + 75 * Math.cos(a), 170 + 75 * Math.sin(a), 48, 32, a, 0, Math.PI * 2); ctx.stroke(); } circ(240, 170, 42); line([240, 250, 240, 450]); ctx.beginPath(); ctx.ellipse(300, 360, 50, 22, -0.5, 0, Math.PI * 2); ctx.stroke(); ctx.beginPath(); ctx.ellipse(180, 390, 50, 22, 0.5, 0, Math.PI * 2); ctx.stroke(); }
    else if (page === 'sun') { circ(240, 240, 100); for (var j = 0; j < 12; j++) { var b = j * Math.PI / 6; line([240 + 125 * Math.cos(b), 240 + 125 * Math.sin(b), 240 + 200 * Math.cos(b), 240 + 200 * Math.sin(b)]); } circ(205, 215, 12); circ(275, 215, 12); ctx.beginPath(); ctx.arc(240, 255, 45, 0.2, Math.PI - 0.2); ctx.stroke(); }
    else if (page === 'car') { line([40, 330, 40, 260, 120, 250, 170, 170, 330, 170, 380, 250, 440, 260, 440, 330], true); line([190, 190, 180, 250, 260, 250, 260, 190], true); line([280, 190, 280, 250, 350, 250, 315, 190], true); circ(130, 340, 45); circ(350, 340, 45); circ(130, 340, 15); circ(350, 340, 15); line([20, 400, 460, 400]); }
  }
  function drFill(ctx, x, y, hex) {
    var img = ctx.getImageData(0, 0, 480, 480), d = img.data, W = 480, i0 = (y * W + x) * 4;
    var r0 = d[i0], g0 = d[i0 + 1], b0 = d[i0 + 2];
    var nr = parseInt(hex.slice(1, 3), 16), ng = parseInt(hex.slice(3, 5), 16), nb = parseInt(hex.slice(5, 7), 16);
    if (Math.abs(r0 - nr) + Math.abs(g0 - ng) + Math.abs(b0 - nb) < 10) return;
    if (r0 + g0 + b0 < 150) return;
    function match(i) { return Math.abs(d[i] - r0) + Math.abs(d[i + 1] - g0) + Math.abs(d[i + 2] - b0) < 90 && d[i] + d[i + 1] + d[i + 2] > 150; }
    var stack = [x, y], seen = new Uint8Array(W * 480);
    while (stack.length) {
      var py = stack.pop(), px = stack.pop(), p = py * W + px;
      if (px < 0 || py < 0 || px >= W || py >= 480 || seen[p]) continue;
      seen[p] = 1;
      if (!match(p * 4)) continue;
      d[p * 4] = nr; d[p * 4 + 1] = ng; d[p * 4 + 2] = nb; d[p * 4 + 3] = 255;
      stack.push(px + 1, py, px - 1, py, px, py + 1, px, py - 1);
    }
    ctx.putImageData(img, 0, 0);
  }
  reg('draw', 'game', 'fun', function () {
    show(bar('Draw & Colour') + '<main><div class="chips">' + Object.keys(PAGES).map(function (p) { return '<button class="chip' + (DR.page === p ? ' on' : '') + '" data-a="drPage" data-v="' + p + '">' + PAGES[p] + '</button>'; }).join('') + '</div>' +
      '<canvas id="dr-c" width="480" height="480" class="dr-canvas"></canvas>' +
      '<div class="dr-cols">' + DCOL.map(function (c) { return '<button class="dot' + (DR.color === c ? ' on' : '') + '" style="background:' + c + '" data-a="drCol" data-v="' + c + '" aria-label="Colour"></button>'; }).join('') + '</div>' +
      '<div class="chips">' + [['brush', '🖌️ Brush'], ['fill', '🪣 Fill'], ['stamp', '⭐ Stamp'], ['eraser', '🧽 Eraser']].map(function (t) { return '<button class="chip' + (DR.tool === t[0] ? ' on' : '') + '" data-a="drTool" data-v="' + t[0] + '">' + t[1] + '</button>'; }).join('') +
      [4, 10, 22].map(function (s) { return '<button class="chip' + (DR.size === s ? ' on' : '') + '" data-a="drSize" data-v="' + s + '">' + (s === 4 ? 'thin' : s === 10 ? 'medium' : 'thick') + '</button>'; }).join('') + '</div>' +
      (DR.tool === 'stamp' ? '<div class="chips">' + DSTAMP.map(function (e) { return '<button class="chip' + (DR.stamp === e ? ' on' : '') + '" data-a="drStamp" data-v="' + e + '">' + e + '</button>'; }).join('') + '</div>' : '') +
      '<div class="row4"><button class="btn" data-a="drUndo">↩️ Undo</button><button class="btn" data-a="drClear">🧹 Clear</button><button class="btn go" data-a="drSave">💾 Save</button><button class="btn" data-a="drShow">🖼️ Show</button></div></main>');
    var cv = $('dr-c'), ctx = cv.getContext('2d'), down = false, last = null;
    if (DR.img) ctx.putImageData(DR.img, 0, 0); else drTemplate(ctx, DR.page);
    function pos(e) { var r = cv.getBoundingClientRect(); return [Math.round((e.clientX - r.left) * 480 / r.width), Math.round((e.clientY - r.top) * 480 / r.height)]; }
    function snap() { DR.undo.push(ctx.getImageData(0, 0, 480, 480)); if (DR.undo.length > 10) DR.undo.shift(); }
    cv.onpointerdown = function (e) {
      e.preventDefault(); snap(); var p = pos(e);
      if (DR.tool === 'fill') { drFill(ctx, Math.max(0, Math.min(479, p[0])), Math.max(0, Math.min(479, p[1])), DR.color); DR.img = ctx.getImageData(0, 0, 480, 480); return; }
      if (DR.tool === 'stamp') { ctx.font = (DR.size * 4 + 24) + 'px sans-serif'; ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.fillText(DR.stamp, p[0], p[1]); DR.img = ctx.getImageData(0, 0, 480, 480); return; }
      down = true; last = p; try { cv.setPointerCapture(e.pointerId); } catch (x) { }
      ctx.fillStyle = DR.tool === 'eraser' ? '#fff' : DR.color; ctx.beginPath(); ctx.arc(p[0], p[1], DR.size / 2 * (DR.tool === 'eraser' ? 2 : 1), 0, 7); ctx.fill();
    };
    cv.onpointermove = function (e) {
      if (!down) return;
      var p = pos(e);
      ctx.strokeStyle = DR.tool === 'eraser' ? '#fff' : DR.color; ctx.lineWidth = DR.size * (DR.tool === 'eraser' ? 2 : 1); ctx.lineCap = 'round'; ctx.lineJoin = 'round';
      ctx.beginPath(); ctx.moveTo(last[0], last[1]); ctx.lineTo(p[0], p[1]); ctx.stroke(); last = p;
    };
    cv.onpointerup = cv.onpointercancel = function () { if (down) DR.img = ctx.getImageData(0, 0, 480, 480); down = false; };
  });
  A.drPage = function (d) { DR.page = d.v; DR.img = null; DR.undo = []; DR.tool = d.v === 'blank' ? 'brush' : 'fill'; K.screens.draw(); };
  A.drCol = function (d) { DR.color = d.v; if (DR.tool === 'eraser') DR.tool = 'brush'; K.screens.draw(); };
  A.drTool = function (d) { DR.tool = d.v; K.screens.draw(); };
  A.drSize = function (d) { DR.size = +d.v; K.screens.draw(); };
  A.drStamp = function (d) { DR.stamp = d.v; K.screens.draw(); };
  A.drUndo = function () { var u = DR.undo.pop(); if (!u) { toast('Nothing to undo.'); return; } DR.img = u; K.screens.draw(); };
  A.drClear = function () { DR.img = null; DR.undo = []; K.screens.draw(); };
  A.drSave = function () { var cv = $('dr-c'); if (!cv) return; K.saveFile(cv.toDataURL('image/png').split(',')[1], 'my-drawing-' + K.dayStr() + '.png', 'image/png', 'Picture'); };
  A.drShow = function () { say('What a beautiful picture! Tell me about it.'); K.confetti(); };

  /* ---------- Music Maker ---------- */
  var NOTES = [['C', 'Sa', 261.63, '#EF476F'], ['D', 'Re', 293.66, '#F78C3B'], ['E', 'Ga', 329.63, '#FFC233'], ['F', 'Ma', 349.23, '#06A77D'],
    ['G', 'Pa', 392.0, '#2EC4B6'], ['A', 'Dha', 440.0, '#118AB2'], ['B', 'Ni', 493.88, '#8B5CF6'], ['c', 'Sa', 523.25, '#D6457F']];
  var INSTR = [['triangle', '🎹 Piano'], ['sine', '🪈 Flute'], ['square', '🤖 Robot'], ['sawtooth', '🎻 Buzzy']];
  var MU = { wave: 'triangle', song: -1, notes: [], pos: 0, tok: 0 };
  var actx = null;
  function tone(i) {
    try {
      if (!actx) actx = new (window.AudioContext || window.webkitAudioContext)();
      if (actx.state === 'suspended') actx.resume();
      var o = actx.createOscillator(), g = actx.createGain(), t = actx.currentTime;
      o.type = MU.wave; o.frequency.value = NOTES[i][2];
      g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(MU.wave === 'triangle' || MU.wave === 'sine' ? 0.5 : 0.15, t + 0.02); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.9);
      o.connect(g); g.connect(actx.destination); o.start(t); o.stop(t + 1);
    } catch (e) { }
    var k = document.querySelector('.pk[data-v="' + i + '"]'); if (k) { k.classList.remove('hit'); void k.offsetWidth; k.classList.add('hit'); }
  }
  function muParse(s) { return s.split(' ').filter(Boolean).map(function (n) { return n === '|' ? -1 : NOTES.map(function (x) { return x[0]; }).indexOf(n); }).filter(function (x) { return x !== -2; }); }
  function muNext() { while (MU.pos < MU.notes.length && MU.notes[MU.pos] < 0) MU.pos++; return MU.pos < MU.notes.length ? MU.notes[MU.pos] : null; }
  function muDraw() {
    var nx = MU.song >= 0 ? muNext() : null;
    show(bar('Music Maker') + '<main><div class="chips">' + INSTR.map(function (x) { return '<button class="chip' + (MU.wave === x[0] ? ' on' : '') + '" data-a="muWave" data-v="' + x[0] + '">' + x[1] + '</button>'; }).join('') + '</div>' +
      '<div class="piano">' + NOTES.map(function (n, i) { return '<button class="pk' + (nx === i ? ' next' : '') + '" data-a="muKey" data-v="' + i + '" style="background:' + n[3] + '"><b>' + n[0].toUpperCase() + '</b><small>' + n[1] + '</small></button>'; }).join('') + '</div>' +
      (MU.song >= 0 ? '<p class="hint center">' + DATA.songs[MU.song][0] + ' ' + esc(DATA.songs[MU.song][1]) + ' — press the glowing key! (' + Math.min(MU.pos, MU.notes.length) + ' / ' + MU.notes.length + ')</p>' : '<p class="hint center">Play anything you like, or learn a song below.</p>') +
      '<h3>Learn a song</h3><div class="vlist">' + DATA.songs.map(function (s, i) { return '<div class="vrow"><span>' + s[0] + ' ' + esc(s[1]) + '</span><span><button class="chip" data-a="muDemo" data-v="' + i + '">👂 Listen</button> <button class="chip on" data-a="muSong" data-v="' + i + '">🎹 Play</button></span></div>'; }).join('') + '</div></main>');
  }
  reg('piano', 'game', 'fun', function () { MU.song = -1; muDraw(); K.setLeave(function () { MU.tok++; }); });
  A.muWave = function (d) { MU.wave = d.v; muDraw(); };
  A.muKey = function (d) {
    var i = +d.v; tone(i);
    if (MU.song < 0) return;
    if (i === muNext()) {
      MU.pos++;
      if (muNext() === null) { var name = DATA.songs[MU.song][1]; MU.song = -1; K.addStars(1); K.confetti(); muDraw(); toast('You played ' + name + '! +1 ⭐'); return; }
      muDraw();
    }
  };
  A.muSong = function (d) { MU.tok++; MU.song = +d.v; MU.notes = muParse(DATA.songs[MU.song][2]); MU.pos = 0; muDraw(); window.scrollTo(0, 0); };
  A.muDemo = function (d) {
    var notes = muParse(DATA.songs[+d.v][2]), tok = ++MU.tok, j = 0;
    (function play() { if (tok !== MU.tok || K.cur() !== 'piano') return; if (j >= notes.length) return; if (notes[j] >= 0) tone(notes[j]); j++; setTimeout(play, notes[j - 1] < 0 ? 250 : 420); })();
  };

  /* ---------- Riddles & Jokes ---------- */
  var RJ = { tab: 'riddles', i: 0, open: false, order: {} };
  function rjList() { return RJ.tab === 'riddles' ? DATA.riddles : DATA.jokes; }
  function rjDraw() {
    var list = rjList(); if (!RJ.order[RJ.tab]) RJ.order[RJ.tab] = shuffle(list.map(function (x, i) { return i; }));
    var it = list[RJ.order[RJ.tab][RJ.i % list.length]];
    show(bar('Riddles & Jokes') + '<main><div class="chips"><button class="chip' + (RJ.tab === 'riddles' ? ' on' : '') + '" data-a="rjTab" data-v="riddles">🤔 Riddles</button><button class="chip' + (RJ.tab === 'jokes' ? ' on' : '') + '" data-a="rjTab" data-v="jokes">😂 Jokes</button></div>' +
      '<div class="rj-card"><p>' + esc(it[0]) + '</p>' + (RJ.open ? '<p class="rj-ans">' + esc(it[1]) + '</p>' : '<button class="btn go" data-a="rjShow">' + (RJ.tab === 'riddles' ? '💡 Show the answer' : '😄 Tell me!') + '</button>') + '</div>' +
      '<div class="row2"><button class="btn" data-a="rjRead">🔊 Read it</button><button class="btn" data-a="rjNext">Next ▶</button></div></main>');
  }
  reg('riddles', 'game', 'fun', function () { RJ.open = false; rjDraw(); });
  A.rjTab = function (d) { RJ.tab = d.v; RJ.i = 0; RJ.open = false; rjDraw(); };
  A.rjShow = function () { RJ.open = true; rjDraw(); var list = rjList(); say(list[RJ.order[RJ.tab][RJ.i % list.length]][1]); };
  A.rjRead = function () { var list = rjList(), it = list[RJ.order[RJ.tab][RJ.i % list.length]]; say(it[0] + (RJ.open ? ' ... ' + it[1] : '')); };
  A.rjNext = function () { RJ.i++; RJ.open = false; rjDraw(); };

  /* ---------- Move Break ---------- */
  var MV = { cur: null, left: 0, timer: null, done: 0 };
  function mvStop() { clearInterval(MV.timer); MV.timer = null; }
  function mvDraw() {
    var m = MV.cur;
    show(bar('Move Break') + '<main class="center"><p class="hint">Time to move your body! 🤸</p><div class="mv-emoji">' + m[0] + '</div><h2>' + esc(m[1]) + '</h2>' +
      (MV.timer ? '<div class="mv-clock" id="mv-left">' + MV.left + '</div>' : MV.left === 0 && MV.started ? '<p class="got3">Great moving! +1 ⭐</p>' : '') +
      (MV.timer ? '' : '<button class="btn go" data-a="mvGo">▶ Start (30 seconds)</button>') + '<button class="btn" data-a="mvNew">🔀 Another one</button></main>');
  }
  reg('move', 'game', 'fun', function () { mvStop(); MV.cur = pick(DATA.moves); MV.started = false; mvDraw(); say(MV.cur[1]); K.setLeave(mvStop); });
  A.mvNew = function () { mvStop(); var c = MV.cur; while (MV.cur === c) MV.cur = pick(DATA.moves); MV.started = false; mvDraw(); say(MV.cur[1]); };
  A.mvGo = function () {
    mvStop(); MV.left = 30; MV.started = true;
    MV.timer = setInterval(function () {
      if (document.hidden) return;
      MV.left--; var el = $('mv-left'); if (el) el.textContent = MV.left;
      if (MV.left === 10) say('Ten more seconds!');
      if (MV.left <= 0) { mvStop(); K.addStars(1); K.confetti(); say('Great moving! Well done.'); mvDraw(); }
    }, 1000);
    mvDraw(); say('Go!');
  };
})();
