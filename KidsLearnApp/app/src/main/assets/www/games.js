/* Kids Learn - games corner (part 1): hub, Math Hero, Block Fit, Shape Puzzles, Little Chef, Block World, Feed the Monster. */
(function () {
  'use strict';
  var K = window.KL;
  if (!K) return;
  var $ = K.$, esc = K.esc, say = K.say, toast = K.toast, shuffle = K.shuffle, pick = K.pick, rnd = K.rnd, S = K.S, DATA = K.DATA, A = K.A;
  function show(h) { K.show(h); }
  function bar(t) { return K.bar(t); }
  function reg(name, cat, parent, fn) { K.screens[name] = fn; K.CATS[name] = cat; if (parent) K.PARENT[name] = parent; }
  function tiles(list) {
    return '<div class="tiles">' + list.map(function (t, i) { return '<button class="tile c' + (i % 6 + 1) + '" data-a="go" data-v="' + t[0] + '"><span>' + t[1] + '</span>' + t[2] + '</button>'; }).join('') + '</div>';
  }
  K.tiles = tiles; K.reg = reg;

  /* ================= hub ================= */
  var GAMES = [['mathhero', '🦸', 'Math Hero'], ['blockfit', '🟪', 'Block Fit'], ['shapes', '🔷', 'Shape Puzzles'], ['chef', '🧑‍🍳', 'Little Chef'],
    ['world', '🧱', 'Block World'], ['monster', '👾', 'Feed the Monster'], ['robot', '🤖', 'Robot Path'], ['memory', '🃏', 'Memory Match'],
    ['town', '🏡', 'Pretend Town'], ['explore', '🔭', 'Explore Science']];
  reg('games', 'game', null, function () { show(bar('Games') + '<main><p class="hint">Play, think and earn ⭐ stars!</p>' + tiles(GAMES) + '</main>'); });

  /* ================= Math Hero: answer to attack the monster ================= */
  var MONS = [['👾', 'Zip'], ['🐙', 'Inky'], ['🦖', 'Rexy'], ['🐉', 'Blaze'], ['🤖', 'Bolt'], ['👻', 'Boo'], ['🦑', 'Squid King'], ['🧌', 'Grumble']];
  var MH = { cls: 0, lvl: 0, hero: 5, mon: 3, monMax: 3, q: null, t0: 0, busy: false, fight: false, timer: null, tok: 0 };
  function hearts(n, max) { var s = ''; for (var i = 0; i < max; i++) s += i < n ? '❤️' : '🤍'; return s; }
  function mhLimit() { return [0, 20000, 18000, 17000, 16000, 16000][MH.cls] || 16000; }
  reg('mathhero', 'game', 'games', function () {
    if (!MH.cls) MH.cls = S.cls;
    if (MH.fight) { mhDraw(); return; }
    show(bar('Math Hero') + '<main class="center"><div class="big">🦸</div><h2>Beat the monsters with maths!</h2>' +
      '<p class="hint">Answer before the time bar runs out to attack. A wrong answer lets the monster hit you.</p>' + K.clsChips(MH.cls, 'mhCls') +
      '<button class="btn go" data-a="mhStart">⚔️ Start battle</button><p class="hint">Best: ' + (S.mhBest || 0) + ' monsters beaten</p></main>');
  });
  function mhDraw() {
    var m = MONS[MH.lvl % MONS.length];
    show(bar('Math Hero · Level ' + (MH.lvl + 1)) + '<main><div class="arena"><div class="fighter" id="mh-hero"><span>🦸</span><div class="hp">' + hearts(MH.hero, 5) + '</div></div>' +
      '<div class="vs">VS</div><div class="fighter" id="mh-mon"><span>' + m[0] + '</span><div class="hpbar"><i style="width:' + (MH.mon / MH.monMax * 100) + '%"></i></div><small>' + m[1] + '</small></div></div>' +
      '<div class="tbar"><i id="mh-t"></i></div><div class="qcard"><p>' + esc(MH.q.q) + '</p></div>' +
      '<div class="opts two">' + MH.q.opts.map(function (o, i) { return '<button data-a="mhAns" data-v="' + i + '">' + esc(o) + '</button>'; }).join('') + '</div><div id="mh-msg" class="res"></div></main>');
  }
  function mhNewQ() { MH.q = K.mathQ(MH.cls); MH.t0 = Date.now(); MH.busy = false; mhDraw(); }
  function mhStop() { clearInterval(MH.timer); MH.timer = null; MH.fight = false; MH.tok++; }
  function mhTick() {
    if (!MH.fight || MH.busy || !$('mh-t')) return;
    if (document.hidden) { MH.t0 += 100; return; }
    var left = 1 - (Date.now() - MH.t0) / mhLimit();
    $('mh-t').style.width = Math.max(0, left * 100) + '%';
    if (left <= 0) mhResult(false, null);
  }
  function mhResult(ok, el) {
    MH.busy = true;
    var btns = document.querySelectorAll('.opts button');
    if (btns[MH.q.ans]) btns[MH.q.ans].classList.add('right');
    if (ok) {
      MH.mon--; $('mh-mon').classList.add('hit'); say(pick(DATA.cheers));
      $('mh-msg').textContent = '💥 Super hit!';
    } else {
      if (el) el.classList.add('wrong');
      MH.hero--; $('mh-hero').classList.add('hit');
      $('mh-msg').textContent = (el ? 'Oops! ' : '⏰ Too slow! ') + 'The answer is ' + MH.q.opts[MH.q.ans] + '.';
      say('The answer is ' + MH.q.opts[MH.q.ans]);
    }
    var tok = MH.tok;
    setTimeout(function () {
      if (!MH.fight || tok !== MH.tok) return;
      if (MH.mon <= 0) {
        MH.lvl++; S.mhBest = Math.max(S.mhBest || 0, MH.lvl); K.addStars(2); K.save(); K.confetti(); MH.busy = true;
        show(bar('Math Hero') + '<main class="center"><div class="big">🏆</div><h2>You beat ' + MONS[(MH.lvl - 1) % MONS.length][1] + '!</h2><p class="got3">+2 ⭐</p>' +
          '<button class="btn go" data-a="mhNext">Next monster ▶</button><button class="btn" data-a="go" data-v="games">Back to games</button></main>');
        say('You won! Get ready for the next monster.');
      } else if (MH.hero <= 0) {
        MH.busy = true;
        show(bar('Math Hero') + '<main class="center"><div class="big">💫</div><h2>The monster won this time.</h2><p>Practise makes perfect!</p>' +
          '<button class="btn go" data-a="mhRetry">Try again</button><button class="btn" data-a="go" data-v="games">Back to games</button></main>');
      } else mhNewQ();
    }, 1300);
  }
  function mhBattle() {
    MH.monMax = Math.min(3 + MH.lvl, 8); MH.mon = MH.monMax; MH.fight = true; MH.tok++;
    clearInterval(MH.timer); MH.timer = setInterval(mhTick, 100);
    K.setLeave(mhStop);
    mhNewQ();
  }
  A.mhCls = function (d) { MH.cls = +d.v; K.screens.mathhero(); };
  A.mhStart = function () { MH.lvl = 0; MH.hero = 5; mhBattle(); };
  A.mhNext = function () { MH.hero = Math.min(5, MH.hero + 1); mhBattle(); };
  A.mhRetry = function () { MH.hero = 5; mhBattle(); };
  A.mhAns = function (d, el) { if (MH.busy) return; mhResult(+d.v === MH.q.ans, +d.v === MH.q.ans ? null : el); };

  /* ================= Block Fit: place blocks, clear full lines ================= */
  var N = 8;
  var PIECES = [
    [[0, 0]], [[0, 0], [0, 1]], [[0, 0], [1, 0]], [[0, 0], [0, 1], [0, 2]], [[0, 0], [1, 0], [2, 0]],
    [[0, 0], [0, 1], [0, 2], [0, 3]], [[0, 0], [1, 0], [2, 0], [3, 0]], [[0, 0], [0, 1], [0, 2], [0, 3], [0, 4]], [[0, 0], [1, 0], [2, 0], [3, 0], [4, 0]],
    [[0, 0], [0, 1], [1, 0], [1, 1]], [[0, 0], [0, 1], [0, 2], [1, 0], [1, 1], [1, 2], [2, 0], [2, 1], [2, 2]],
    [[0, 0], [1, 0], [1, 1]], [[0, 0], [0, 1], [1, 0]], [[0, 0], [0, 1], [1, 1]], [[0, 1], [1, 0], [1, 1]],
    [[0, 0], [1, 0], [2, 0], [2, 1], [2, 2]], [[0, 0], [0, 1], [0, 2], [1, 1]], [[0, 0], [0, 1], [1, 1], [1, 2]], [[0, 1], [0, 2], [1, 0], [1, 1]],
    [[0, 0], [0, 1], [0, 2], [1, 0], [1, 1], [1, 2]]
  ];
  var BFC = ['', '#EF476F', '#F78C3B', '#FFC233', '#06A77D', '#118AB2', '#8B5CF6'];
  var BF = { g: null, p: [], sel: -1, score: 0, over: false, flash: [], noClick: 0 };
  function bfNew() { BF.g = []; for (var i = 0; i < N * N; i++) BF.g.push(0); BF.score = 0; BF.over = false; BF.sel = -1; bfDeal(); }
  function bfDeal() { BF.p = [0, 1, 2].map(function () { return { cells: pick(PIECES), c: rnd(1, 6) }; }); }
  function bfFits(cells, r, c) {
    return cells.every(function (q) { var R = r + q[0], C = c + q[1]; return R >= 0 && C >= 0 && R < N && C < N && !BF.g[R * N + C]; });
  }
  function bfAnyFit(pc) { for (var r = 0; r < N; r++) for (var c = 0; c < N; c++) if (bfFits(pc.cells, r, c)) return true; return false; }
  function bfPlace(k, r, c) {
    var pc = BF.p[k];
    if (!pc || !bfFits(pc.cells, r, c)) return false;
    pc.cells.forEach(function (q) { BF.g[(r + q[0]) * N + c + q[1]] = pc.c; });
    BF.score += pc.cells.length;
    var rows = [], cols = [], i, j;
    for (i = 0; i < N; i++) {
      var fr = true, fc = true;
      for (j = 0; j < N; j++) { if (!BF.g[i * N + j]) fr = false; if (!BF.g[j * N + i]) fc = false; }
      if (fr) rows.push(i); if (fc) cols.push(i);
    }
    BF.flash = [];
    rows.forEach(function (R) { for (j = 0; j < N; j++) BF.flash.push(R * N + j); });
    cols.forEach(function (C) { for (j = 0; j < N; j++) BF.flash.push(j * N + C); });
    BF.flash.forEach(function (x) { BF.g[x] = 0; });
    var lines = rows.length + cols.length;
    if (lines) { BF.score += lines * lines * 10; say(lines > 1 ? 'Combo! ' + pick(DATA.cheers) : pick(DATA.cheers)); }
    BF.p[k] = null; BF.sel = -1;
    if (BF.p.every(function (x) { return !x; })) bfDeal();
    if (!BF.p.some(function (x) { return x && bfAnyFit(x); })) {
      BF.over = true;
      var best = S.bfBest || 0, earned = Math.min(5, Math.floor(BF.score / 60));
      if (BF.score > best) S.bfBest = BF.score;
      if (earned) K.addStars(earned);
      K.save();
    }
    bfDraw();
    return true;
  }
  function pieceHTML(pc, k) {
    var w = 0, h = 0;
    pc.cells.forEach(function (q) { h = Math.max(h, q[0] + 1); w = Math.max(w, q[1] + 1); });
    return '<div class="bf-piece' + (BF.sel === k ? ' on' : '') + '" data-a="bfPick" data-v="' + k + '" data-k="' + k + '" style="grid-template-columns:repeat(' + w + ',1fr);grid-template-rows:repeat(' + h + ',1fr);width:' + w * 18 + 'px;height:' + h * 18 + 'px">' +
      pc.cells.map(function (q) { return '<i style="grid-row:' + (q[0] + 1) + ';grid-column:' + (q[1] + 1) + ';background:' + BFC[pc.c] + '"></i>'; }).join('') + '</div>';
  }
  function bfDraw() {
    var cells = '';
    for (var i = 0; i < N * N; i++) cells += '<button class="bf-c' + (BF.flash.indexOf(i) >= 0 ? ' flash' : '') + '" data-a="bfCell" data-v="' + i + '"' + (BF.g[i] ? ' style="background:' + BFC[BF.g[i]] + '"' : '') + '></button>';
    BF.flash = [];
    var h = bar('Block Fit') + '<main><div class="bf-top"><span>Score <b>' + BF.score + '</b></span><span>Best <b>' + Math.max(S.bfBest || 0, BF.score) + '</b></span></div>' +
      '<div class="bf-board" id="bf-board">' + cells + '</div>';
    if (BF.over) h += '<div class="center"><h2>No more space! 🧱</h2><p>Score ' + BF.score + (Math.floor(BF.score / 60) ? ' · +' + Math.min(5, Math.floor(BF.score / 60)) + ' ⭐' : '') + '</p><button class="btn go" data-a="bfAgain">Play again</button></div>';
    else h += '<div class="bf-tray" id="bf-tray">' + BF.p.map(function (pc, k) { return pc ? pieceHTML(pc, k) : '<div class="bf-piece used"></div>'; }).join('') + '</div><p class="hint center">Drag a block onto the board, or tap a block and then tap a square. Fill a whole row or column to clear it!</p>';
    show(h + '</main>');
    bfDrag();
  }
  function bfDrag() {
    var tray = $('bf-tray');
    if (!tray) return;
    tray.onpointerdown = function (e) {
      var el = e.target.closest('.bf-piece'), k = el ? +el.dataset.k : -1, pc = BF.p[k];
      if (!pc || BF.over) return;
      e.preventDefault();
      var board = $('bf-board'), cs = board.getBoundingClientRect().width / N, w = 0, h = 0;
      pc.cells.forEach(function (q) { h = Math.max(h, q[0] + 1); w = Math.max(w, q[1] + 1); });
      var ghost = document.createElement('div');
      ghost.className = 'bf-ghost';
      ghost.style.width = w * cs + 'px'; ghost.style.height = h * cs + 'px';
      ghost.innerHTML = pc.cells.map(function (q) { return '<i style="left:' + q[1] * cs + 'px;top:' + q[0] * cs + 'px;width:' + (cs - 2) + 'px;height:' + (cs - 2) + 'px;background:' + BFC[pc.c] + '"></i>'; }).join('');
      document.body.appendChild(ghost);
      var sx = e.clientX, sy = e.clientY, moved = false, at = null, lit = [];
      function light(on) {
        lit.forEach(function (x) { var c = board.children[x]; if (c) c.classList.remove('hint'); }); lit = [];
        if (on) pc.cells.forEach(function (q) { var x = (on[0] + q[0]) * N + on[1] + q[1]; lit.push(x); board.children[x].classList.add('hint'); });
      }
      function move(ev) {
        if (Math.abs(ev.clientX - sx) + Math.abs(ev.clientY - sy) > 6) moved = true;
        var x = ev.clientX - w * cs / 2, y = ev.clientY - h * cs - 36, rr = board.getBoundingClientRect();
        ghost.style.left = x + 'px'; ghost.style.top = y + 'px'; ghost.style.display = moved ? 'block' : 'none';
        var r = Math.round((y - rr.top) / cs), c = Math.round((x - rr.left) / cs);
        at = moved && bfFits(pc.cells, r, c) ? [r, c] : null;
        light(at);
      }
      function up() {
        document.removeEventListener('pointermove', move); document.removeEventListener('pointerup', up); document.removeEventListener('pointercancel', up);
        ghost.remove(); light(null);
        if (moved) { BF.noClick = Date.now() + 400; if (at) bfPlace(k, at[0], at[1]); }
      }
      document.addEventListener('pointermove', move); document.addEventListener('pointerup', up); document.addEventListener('pointercancel', up);
      move(e);
    };
  }
  reg('blockfit', 'game', 'games', function () { if (!BF.g) bfNew(); bfDraw(); });
  A.bfAgain = function () { bfNew(); bfDraw(); };
  A.bfPick = function (d) { if (Date.now() < BF.noClick || BF.over) return; BF.sel = BF.sel === +d.v ? -1 : +d.v; bfDraw(); };
  A.bfCell = function (d) {
    if (BF.sel < 0 || BF.over) { if (!BF.over) toast('Pick a block first 👇'); return; }
    var i = +d.v, r = Math.floor(i / N), c = i % N, pc = BF.p[BF.sel];
    for (var j = 0; j < pc.cells.length; j++) if (bfPlace(BF.sel, r - pc.cells[j][0], c - pc.cells[j][1])) return;
    toast('It does not fit there.');
  };

  /* ================= Shape Puzzles: match shapes, finish patterns ================= */
  function polyPts(n, r, rot) { var p = []; for (var i = 0; i < n; i++) { var a = (rot + i * 360 / n) * Math.PI / 180; p.push((50 + r * Math.cos(a)).toFixed(1) + ',' + (50 + r * Math.sin(a)).toFixed(1)); } return p.join(' '); }
  function starPts() { var p = []; for (var i = 0; i < 10; i++) { var a = (-90 + i * 36) * Math.PI / 180, r = i % 2 ? 18 : 44; p.push((50 + r * Math.cos(a)).toFixed(1) + ',' + (52 + r * Math.sin(a)).toFixed(1)); } return p.join(' '); }
  var SHP = {
    circle: '<circle cx="50" cy="50" r="40"/>', square: '<rect x="12" y="12" width="76" height="76" rx="4"/>',
    rectangle: '<rect x="6" y="27" width="88" height="46" rx="4"/>', triangle: '<polygon points="50,8 93,88 7,88"/>',
    oval: '<ellipse cx="50" cy="50" rx="44" ry="27"/>', diamond: '<polygon points="50,5 88,50 50,95 12,50"/>',
    pentagon: '<polygon points="' + polyPts(5, 44, -90) + '"/>', hexagon: '<polygon points="' + polyPts(6, 44, 0) + '"/>',
    star: '<polygon points="' + starPts() + '"/>', heart: '<path d="M50 88 C12 62 4 34 24 20 C38 11 50 22 50 31 C50 22 62 11 76 20 C96 34 88 62 50 88 Z"/>',
    crescent: '<path d="M62 8 A42 42 0 1 0 62 92 A34 34 0 1 1 62 8 Z"/>', octagon: '<polygon points="' + polyPts(8, 44, 22.5) + '"/>'
  };
  var SCOL = ['#EF476F', '#F78C3B', '#FFC233', '#06A77D', '#118AB2', '#8B5CF6', '#D6457F', '#2EC4B6'];
  var CNAME = { '#EF476F': 'red', '#F78C3B': 'orange', '#FFC233': 'yellow', '#06A77D': 'green', '#118AB2': 'blue', '#8B5CF6': 'purple', '#D6457F': 'pink', '#2EC4B6': 'teal' };
  function svgShape(k, fill, cls) { return '<svg viewBox="0 0 100 100" class="' + (cls || '') + '"><g fill="' + fill + '">' + SHP[k] + '</g></svg>'; }
  var SP = { mode: 'match', lvl: 0, slots: [], pieces: [], filled: {}, sel: -1, round: 0, pq: null, pscore: 0, done: false };
  function spNewMatch() {
    var n = Math.min(3 + SP.lvl, 8), keys = shuffle(Object.keys(SHP)).slice(0, n), cols = shuffle(SCOL);
    SP.slots = shuffle(keys); SP.pieces = keys.map(function (k, i) { return { k: k, c: cols[i % cols.length], used: false }; });
    SP.pieces = shuffle(SP.pieces); SP.filled = {}; SP.sel = -1; SP.done = false;
  }
  function spNewPattern() {
    var units = ['AB', 'ABC', 'AAB', 'ABB', 'AABB'], u = pick(units), vary = pick(['shape', 'colour', 'both']);
    var ks = shuffle(Object.keys(SHP)), cs = shuffle(SCOL), items = {};
    'ABC'.split('').forEach(function (L, i) {
      items[L] = { k: vary === 'colour' ? ks[0] : ks[i], c: vary === 'shape' ? cs[0] : cs[i] };
    });
    var seq = [], len = u.length * (u.length > 3 ? 2 : 3);
    for (var i = 0; i < len + 1; i++) seq.push(items[u[i % u.length]]);
    var ans = seq.pop(), opts = [ans], pool = [items.A, items.B, items.C, { k: ks[3], c: cs[3] }, { k: ks[4], c: cs[1] }];
    pool.forEach(function (o) { if (opts.length < 3 && !opts.some(function (x) { return x.k === o.k && x.c === o.c; })) opts.push(o); });
    opts = shuffle(opts);
    SP.pq = { seq: seq, opts: opts, ans: opts.indexOf(ans), answered: false };
  }
  reg('shapes', 'game', 'games', function () {
    var h = bar('Shape Puzzles') + '<main><div class="chips"><button class="chip' + (SP.mode === 'match' ? ' on' : '') + '" data-a="spMode" data-v="match">🧩 Match shapes</button>' +
      '<button class="chip' + (SP.mode === 'pattern' ? ' on' : '') + '" data-a="spMode" data-v="pattern">🔁 What comes next?</button></div>';
    if (SP.mode === 'match') {
      if (!SP.slots.length) spNewMatch();
      h += '<p class="hint">Level ' + (SP.lvl + 1) + ' — tap a coloured shape, then tap its outline.</p><div class="sp-board">' +
        SP.slots.map(function (k, i) { var f = SP.filled[i]; return '<button class="sp-slot' + (f ? ' done' : '') + '" data-a="spSlot" data-v="' + i + '">' + svgShape(k, f || 'none', f ? '' : 'outline') + '</button>'; }).join('') + '</div>';
      if (SP.done) h += '<div class="center"><h2>All shapes matched! 🎉</h2><button class="btn go" data-a="spNext">Next level ▶</button></div>';
      else h += '<div class="sp-tray">' + SP.pieces.map(function (p, j) { return p.used ? '' : '<button class="sp-piece' + (SP.sel === j ? ' on' : '') + '" data-a="spPiece" data-v="' + j + '">' + svgShape(p.k, p.c) + '</button>'; }).join('') + '</div>';
    } else {
      if (!SP.pq) { SP.round = 0; SP.pscore = 0; spNewPattern(); }
      if (SP.round >= 8) {
        h += '<div class="center"><div class="big">🏅</div><h2>' + SP.pscore + ' out of 8!</h2><button class="btn go" data-a="spMode" data-v="pattern">Play again</button></div>';
      } else {
        h += '<p class="hint">Pattern ' + (SP.round + 1) + ' of 8 — what comes next?</p><div class="sp-seq">' + SP.pq.seq.map(function (o) { return svgShape(o.k, o.c, 'mini'); }).join('') + '<span class="qmark">?</span></div>' +
          '<div class="sp-tray">' + SP.pq.opts.map(function (o, i) { return '<button class="sp-piece" data-a="spPat" data-v="' + i + '">' + svgShape(o.k, o.c) + '</button>'; }).join('') + '</div><div id="sp-res" class="res center"></div>';
      }
    }
    show(h + '</main>');
  });
  A.spMode = function (d) { SP.mode = d.v; if (d.v === 'pattern') SP.pq = null; K.screens.shapes(); };
  A.spPiece = function (d) { SP.sel = +d.v; var p = SP.pieces[SP.sel]; say(CNAME[p.c] + ' ' + p.k); K.screens.shapes(); };
  A.spSlot = function (d, el) {
    var i = +d.v;
    if (SP.filled[i]) return;
    if (SP.sel < 0) { toast('Tap a coloured shape first 👇'); return; }
    var p = SP.pieces[SP.sel];
    if (p.k !== SP.slots[i]) { el.classList.add('shake'); say('That is not a ' + p.k + '. Try again!'); setTimeout(function () { el.classList.remove('shake'); }, 500); return; }
    SP.filled[i] = p.c; p.used = true; SP.sel = -1;
    if (SP.pieces.every(function (x) { return x.used; })) { SP.done = true; K.addStars(1); K.confetti(); say('Well done! You matched all the shapes.'); }
    else say(pick(['Yes! ', 'Great! ', 'Correct! ']) + 'A ' + p.k + '.');
    K.screens.shapes();
  };
  A.spNext = function () { SP.lvl++; spNewMatch(); K.screens.shapes(); };
  A.spPat = function (d, el) {
    if (SP.pq.answered) return;
    SP.pq.answered = true;
    var ok = +d.v === SP.pq.ans, btns = document.querySelectorAll('.sp-tray .sp-piece');
    btns[SP.pq.ans].classList.add('right');
    if (ok) { SP.pscore++; say(pick(DATA.cheers)); } else { el.classList.add('wrong'); say('Look at the pattern again.'); }
    $('sp-res').innerHTML = (ok ? '✅ Correct!' : '❌ Not quite.') + '<button class="btn go" data-a="spPatNext">Next ▶</button>';
  };
  A.spPatNext = function () {
    SP.round++;
    if (SP.round >= 8) { if (SP.pscore >= 6) { K.addStars(2); K.confetti(); } } else spNewPattern();
    K.screens.shapes();
  };

  /* ================= Little Chef: read the order, cook, serve ================= */
  var ING = [['🍅', 'tomato'], ['🥕', 'carrot'], ['🥔', 'potato'], ['🧅', 'onion'], ['🌽', 'corn'], ['🥦', 'broccoli'], ['🍌', 'banana'], ['🍎', 'apple'],
    ['🍓', 'strawberry'], ['🥭', 'mango'], ['🥛', 'milk'], ['🧀', 'cheese'], ['🥚', 'egg'], ['🍞', 'bread'], ['🍚', 'rice'], ['🍯', 'honey']];
  var COOK = [['🔪', 'chop', 'chopped'], ['🍳', 'fry', 'fried'], ['🍲', 'boil', 'boiled'], ['🥤', 'blend', 'blended'], ['🔥', 'grill', 'grilled'], ['❄️', 'freeze', 'frozen']];
  var GUESTS = [['🐻', 'Bear'], ['🐰', 'Bunny'], ['🐱', 'Kitty'], ['🐶', 'Puppy'], ['🐼', 'Panda'], ['🐘', 'Ellie'], ['🦁', 'Leo'], ['🐵', 'Momo'], ['🦊', 'Foxy'], ['🐨', 'Koko']];
  var CH = { order: null, bowl: [], how: -1, served: 0, coins: 0, react: '' };
  function chList(arr) { return arr.length === 1 ? arr[0] : arr.slice(0, -1).join(', ') + ' and ' + arr[arr.length - 1]; }
  function chNewOrder() {
    var n = S.cls <= 1 ? 1 : S.cls <= 3 ? 2 : 3, items = shuffle(ING.map(function (x, i) { return i; })).slice(0, n), how = rnd(0, COOK.length - 1);
    var g = pick(GUESTS);
    CH.order = { g: g, items: items, how: how, text: 'I want ' + COOK[how][2] + ' ' + chList(items.map(function (i) { return ING[i][1]; })) + ', please!' };
    CH.bowl = []; CH.how = -1; CH.react = '';
  }
  reg('chef', 'game', 'games', function () {
    if (!CH.order) chNewOrder();
    var o = CH.order;
    show(bar('Little Chef') + '<main><div class="bf-top"><span>Served <b>' + CH.served + '</b></span><span>🪙 <b>' + CH.coins + '</b></span></div>' +
      '<div class="guest"><span class="gface" id="ch-face">' + o.g[0] + '</span><div class="bubble">' + esc(o.text) + ' <button class="chip" data-a="chRead">🔊</button></div></div>' +
      '<div class="bowl" id="ch-bowl"><span class="bowl-i">' + (CH.bowl.length ? CH.bowl.map(function (i, j) { return '<button data-a="chOut" data-v="' + j + '">' + ING[i][0] + '</button>'; }).join('') : '<i>Your bowl is empty</i>') + '</span>' +
      '<span class="bowl-how">' + (CH.how >= 0 ? COOK[CH.how][0] + ' ' + COOK[CH.how][2] : '') + '</span></div>' +
      (CH.react ? '<div class="res center">' + CH.react + '</div><button class="btn go" data-a="chNext">Next customer ▶</button>' :
        '<h3>1. Pick food</h3><div class="ing">' + ING.map(function (x, i) { return '<button data-a="chIn" data-v="' + i + '"><span>' + x[0] + '</span>' + x[1] + '</button>'; }).join('') + '</div>' +
        '<h3>2. Cook it</h3><div class="ing">' + COOK.map(function (x, i) { return '<button class="' + (CH.how === i ? 'on' : '') + '" data-a="chHow" data-v="' + i + '"><span>' + x[0] + '</span>' + x[1] + '</button>'; }).join('') + '</div>' +
        '<button class="btn go" data-a="chServe">3. Serve 🍽️</button>') + '</main>');
  });
  A.chRead = function () { say(CH.order.text); };
  A.chIn = function (d) {
    if (CH.bowl.length >= 3) { toast('The bowl is full. Tap food in the bowl to take it out.'); return; }
    if (CH.bowl.indexOf(+d.v) >= 0) return;
    CH.bowl.push(+d.v); say(ING[+d.v][1]); K.screens.chef();
  };
  A.chOut = function (d) { CH.bowl.splice(+d.v, 1); K.screens.chef(); };
  A.chHow = function (d) { CH.how = +d.v; say(COOK[CH.how][1] + '!'); K.screens.chef(); var b = $('ch-bowl'); if (b) b.classList.add('cooking'); };
  A.chServe = function () {
    if (!CH.bowl.length || CH.how < 0) { toast('Pick some food and a way to cook it first.'); return; }
    var o = CH.order, want = o.items.slice().sort().join(), got = CH.bowl.slice().sort().join(), right = 0;
    o.items.forEach(function (i) { if (CH.bowl.indexOf(i) >= 0) right++; });
    var dish = COOK[CH.how][2] + ' ' + chList(CH.bowl.map(function (i) { return ING[i][1]; }));
    if (want === got && CH.how === o.how) {
      CH.served++; CH.coins += 3; CH.react = '😋 Yummy! This is just what I wanted. Thank you, chef! +3 🪙';
      if (CH.served % 3 === 0) { K.addStars(1); CH.react += ' +1 ⭐'; }
      K.confetti(); say('Yummy! Thank you, chef!');
    } else if (right || CH.how === o.how) {
      CH.coins += 1; CH.react = '🙂 Thank you! But I asked for ' + o.text.replace('I want ', '').replace(', please!', '') + '. +1 🪙';
      say('Thank you! But I asked for something a little different.');
    } else {
      CH.react = pick(['🤢 Yuck! ' + dish + '? That is a funny dish!', '😝 Oh no, ' + dish + '! Silly chef!', '🤪 ' + dish + '? My tummy says no!']);
      say('Oh no! That is a funny dish!');
    }
    K.screens.chef();
    var f = $('ch-face'); if (f) f.classList.add('bounce');
  };
  A.chNext = function () { chNewOrder(); K.screens.chef(); say(CH.order.text); };

  /* ================= Block World: build with blocks ================= */
  var W = 14, H = 12;
  var BLK = [[0, '🧽', 'Eraser'], [1, '', 'Grass'], [2, '', 'Dirt'], [3, '', 'Stone'], [4, '', 'Sand'], [5, '', 'Water'], [6, '', 'Wood'], [7, '', 'Leaves'],
    [8, '', 'Brick'], [9, '', 'Glass'], [10, '', 'Gold'], [11, '', 'Snow'], [12, '', 'Lava'],
    [20, '🌸', 'Flower'], [21, '🌳', 'Tree'], [22, '🏠', 'House'], [23, '🐄', 'Cow'], [24, '🐑', 'Sheep'], [25, '🧍', 'Person'], [26, '🐈', 'Cat'], [27, '🐔', 'Hen'], [28, '🍄', 'Mushroom'], [29, '⭐', 'Star']];
  var EMO = {}; BLK.forEach(function (b) { if (b[0] >= 20) EMO[b[0]] = b[1]; });
  var BW = { tool: 1, night: false, saveT: null };
  function bwGen() {
    var g = [], c, r, h = rnd(6, 8);
    for (var i = 0; i < W * H; i++) g.push(0);
    for (c = 0; c < W; c++) {
      h = Math.max(5, Math.min(9, h + rnd(-1, 1)));
      for (r = h; r < H; r++) g[r * W + c] = r === h ? 1 : r < h + 2 ? 2 : 3;
    }
    for (r = 8; r < H; r++) for (c = 0; c < W; c++) if (!g[r * W + c]) g[r * W + c] = 5;
    for (var t = 0; t < 2; t++) {
      c = rnd(1 + t * 7, 5 + t * 7);
      for (r = 0; r < H && !g[r * W + c]; r++);
      if (r >= 4 && g[r * W + c] === 1) {
        g[(r - 1) * W + c] = 6; g[(r - 2) * W + c] = 6;
        [[-3, -1], [-3, 0], [-3, 1], [-4, 0], [-2, -1], [-2, 1]].forEach(function (q) { var R = r + q[0], C = c + q[1]; if (R >= 0 && C >= 0 && C < W && !g[R * W + C]) g[R * W + C] = 7; });
      }
    }
    for (c = 0; c < W; c++) { for (r = 0; r < H && !g[r * W + c]; r++); if (r > 0 && r < H && g[r * W + c] === 1 && Math.random() < 0.2) g[(r - 1) * W + c] = 20; }
    return g;
  }
  function bwCell(v) { return EMO[v] || ''; }
  reg('world', 'game', 'games', function () {
    if (!Array.isArray(S.world) || S.world.length !== W * H) { S.world = bwGen(); K.save(); }
    var cells = '';
    for (var i = 0; i < W * H; i++) cells += '<div class="bw b' + S.world[i] + '" data-i="' + i + '">' + bwCell(S.world[i]) + '</div>';
    show(bar('Block World') + '<main><div class="bw-grid' + (BW.night ? ' night' : '') + '" id="bw-grid" style="grid-template-columns:repeat(' + W + ',1fr)">' + cells + '</div>' +
      '<div class="bw-pal">' + BLK.map(function (b) { return '<button class="b' + b[0] + (BW.tool === b[0] ? ' on' : '') + '" data-a="bwTool" data-v="' + b[0] + '" title="' + b[2] + '">' + b[1] + '</button>'; }).join('') + '</div>' +
      '<p class="hint center">Selected: <b>' + BLK.filter(function (b) { return b[0] === BW.tool; })[0][2] + '</b> — tap or drag on the world to build.</p>' +
      '<div class="row4"><button class="btn" data-a="bwFall">⬇️ Gravity</button><button class="btn" data-a="bwNight">' + (BW.night ? '☀️ Day' : '🌙 Night') + '</button>' +
      '<button class="btn" data-a="bwNew">🌍 New world</button><button class="btn" data-a="bwClear">⬜ Empty</button></div></main>');
    var grid = $('bw-grid'), down = false;
    function paint(e) {
      var el = document.elementFromPoint(e.clientX, e.clientY);
      if (!el || !el.dataset || el.dataset.i == null || el.parentNode !== grid) return;
      var i = +el.dataset.i;
      if (S.world[i] === BW.tool) return;
      S.world[i] = BW.tool; el.className = 'bw b' + BW.tool; el.textContent = bwCell(BW.tool);
      clearTimeout(BW.saveT); BW.saveT = setTimeout(K.save, 800);
    }
    grid.onpointerdown = function (e) { down = true; try { grid.setPointerCapture(e.pointerId); } catch (x) { } paint(e); };
    grid.onpointermove = function (e) { if (down) paint(e); };
    grid.onpointerup = grid.onpointercancel = function () { down = false; };
  });
  A.bwTool = function (d) { BW.tool = +d.v; K.screens.world(); };
  A.bwNight = function () { BW.night = !BW.night; K.screens.world(); };
  A.bwNew = function () { S.world = bwGen(); K.save(); K.screens.world(); say('A brand new world!'); };
  A.bwClear = function () { S.world = S.world.map(function () { return 0; }); K.save(); K.screens.world(); };
  A.bwFall = function () {
    var g = S.world, moved = true, n = 0;
    while (moved && n++ < 40) {
      moved = false;
      for (var r = H - 2; r >= 0; r--) for (var c = 0; c < W; c++) {
        var v = g[r * W + c];
        if (v !== 4 && v !== 5 && v !== 12 && v < 20) continue;
        if (!g[(r + 1) * W + c]) { g[(r + 1) * W + c] = v; g[r * W + c] = 0; moved = true; }
        else if (v === 5 || v === 12) {
          var d = Math.random() < 0.5 ? -1 : 1, C = c + d;
          if (C >= 0 && C < W && !g[r * W + C] && !g[(r + 1) * W + C]) { g[(r + 1) * W + C] = v; g[r * W + c] = 0; moved = true; }
        }
      }
    }
    K.save(); K.screens.world();
  };

  /* ================= Feed the Monster: reading game ================= */
  var MCOL = ['#8B5CF6', '#06A77D', '#EF476F', '#118AB2', '#F78C3B'];
  var GIFTS = [[5, '🎀', 'a bow'], [12, '🕶️', 'cool glasses'], [25, '🧢', 'a cap'], [45, '🎩', 'a top hat'], [70, '👑', 'a crown']];
  var FM = { stage: 1, round: 0, right: 0, q: null, busy: false };
  function fmState() { if (!S.monster || typeof S.monster !== 'object') S.monster = { color: MCOL[0], treats: 0 }; return S.monster; }
  function monsterSVG(m, mouthOpen) {
    var sc = Math.min(1.35, 1 + m.treats / 200), g = GIFTS.filter(function (x) { return m.treats >= x[0]; }), hat = '', glasses = '', bow = '';
    g.forEach(function (x) { if (x[1] === '🕶️') glasses = x[1]; else if (x[1] === '🎀') bow = x[1]; else hat = x[1]; });
    return '<div class="monster" id="fm-mon" style="transform:scale(' + sc + ')"><svg viewBox="0 0 160 150">' +
      '<path d="M20 140 C10 90 20 30 80 22 C140 30 150 90 140 140 C120 128 105 144 92 132 C80 146 66 128 52 140 C40 128 30 146 20 140 Z" fill="' + m.color + '"/>' +
      '<circle cx="58" cy="66" r="15" fill="#fff"/><circle cx="104" cy="66" r="15" fill="#fff"/><circle cx="61" cy="69" r="7" fill="#222"/><circle cx="101" cy="69" r="7" fill="#222"/>' +
      '<ellipse id="fm-mouth" cx="80" cy="105" rx="26" ry="' + (mouthOpen ? 16 : 6) + '" fill="#3A0D2E"/><path d="M62 101 l5 7 l5 -7 M88 101 l5 7 l5 -7" fill="#fff"/>' +
      '<path d="M40 30 L30 8 L54 24 Z M120 30 L130 8 L106 24 Z" fill="' + m.color + '"/></svg>' +
      (hat ? '<span class="m-hat">' + hat + '</span>' : '') + (glasses ? '<span class="m-glass">' + glasses + '</span>' : '') + (bow ? '<span class="m-bow">' + bow + '</span>' : '') + '</div>';
  }
  var LETTERS = 'abcdefghijklmnoprstuvwyz'.split('');
  function fmNewQ() {
    var q = { opts: [], ans: '' }, cls = S.cls, n = cls <= 1 ? 3 : 4;
    if (FM.stage === 1) {
      q.ans = pick(LETTERS); q.prompt = 'Find the letter that says…'; q.speak = 'Find the letter that says. ' + K.soundOf(q.ans); q.speakRate = 0.7; q.pic = '🔊';
      q.opts = shuffle([q.ans].concat(shuffle(LETTERS.filter(function (l) { return l !== q.ans; })).slice(0, n - 1)));
    } else if (FM.stage === 2) {
      var w = pick(K.wordsFor(3, cls).concat(K.wordsFor(4, cls)).filter(function (x) { return 'aeiou'.indexOf(x[0][0]) < 0 && x[0][0] !== 'q'; }));
      q.ans = w[0][0]; q.pic = w[1]; q.prompt = 'Which sound does ' + w[0] + ' start with?'; q.speak = q.prompt; q.word = w[0];
      q.opts = shuffle([q.ans].concat(shuffle(LETTERS.filter(function (l) { return l !== q.ans; })).slice(0, n - 1)));
    } else {
      var len = cls <= 2 ? pick([3, 4]) : pick([4, 5]), list = K.wordsFor(len, cls), wd = pick(list);
      q.ans = wd[0]; q.pic = wd[1]; q.prompt = 'Feed me the word for this picture!'; q.speak = q.prompt;
      q.opts = shuffle([wd[0]].concat(shuffle(list.filter(function (x) { return x[0] !== wd[0]; })).slice(0, n - 1).map(function (x) { return x[0]; })));
    }
    FM.q = q; FM.busy = false;
  }
  function fmDraw() {
    var m = fmState(), q = FM.q, next = GIFTS.filter(function (x) { return m.treats < x[0]; })[0];
    show(bar('Feed the Monster') + '<main><div class="chips">' + [[1, 'Letter sounds'], [2, 'First sounds'], [3, 'Read words']].map(function (s) { return '<button class="chip' + (FM.stage === s[0] ? ' on' : '') + '" data-a="fmStage" data-v="' + s[0] + '">' + s[1] + '</button>'; }).join('') + '</div>' +
      '<div class="fm-top"><span>🍬 Treats <b>' + m.treats + '</b></span><span>' + (next ? 'Next gift at ' + next[0] + ' ' + next[1] : 'All gifts unlocked! 🎉') + '</span></div>' +
      '<div class="fm-stage">' + monsterSVG(m, false) + '<div class="fm-q"><div class="pic small">' + q.pic + '</div><p>' + esc(q.prompt) + '</p><button class="chip" data-a="fmHear">🔊 Hear again</button></div></div>' +
      '<div class="prog"><i style="width:' + FM.round * 10 + '%"></i></div>' +
      '<div class="fm-opts">' + q.opts.map(function (o, i) { return '<button class="treat" data-a="fmPick" data-v="' + i + '">' + esc(o) + '</button>'; }).join('') + '</div>' +
      '<div class="chips center-chips">' + MCOL.map(function (c) { return '<button class="dot' + (m.color === c ? ' on' : '') + '" style="background:' + c + '" data-a="fmColor" data-v="' + c + '" aria-label="Colour"></button>'; }).join('') + '</div></main>');
  }
  function fmSay() { var q = FM.q; say(q.speak, { rate: q.speakRate || 0.85 }); }
  reg('monster', 'game', 'games', function () { FM.round = 0; FM.right = 0; fmNewQ(); fmDraw(); fmSay(); });
  A.fmStage = function (d) { FM.stage = +d.v; FM.round = 0; FM.right = 0; fmNewQ(); fmDraw(); fmSay(); };
  A.fmHear = function () { fmSay(); };
  A.fmColor = function (d) { fmState().color = d.v; K.save(); fmDraw(); };
  A.fmPick = function (d, el) {
    if (FM.busy) return;
    var q = FM.q, val = q.opts[+d.v];
    if (val !== q.ans) {
      el.classList.add('shake'); var mon = $('fm-mon'); if (mon) { mon.classList.remove('no'); void mon.offsetWidth; mon.classList.add('no'); }
      say('Hmm, not that one!');
      setTimeout(function () { el.classList.remove('shake'); }, 500);
      return;
    }
    FM.busy = true;
    var m = fmState(), mouth = $('fm-mouth');
    el.classList.add('eaten'); if (mouth) mouth.setAttribute('ry', 16);
    m.treats++; FM.round++; K.save();
    var gift = GIFTS.filter(function (x) { return x[0] === m.treats; })[0];
    say(gift ? 'Yum! I got ' + gift[2] + '!' : pick(['Yum!', 'Yummy!', 'Num num num!', 'Delicious!']) + (q.word ? ' ' + q.word + '!' : FM.stage === 3 ? ' ' + q.ans + '!' : ''));
    setTimeout(function () {
      if (K.cur() !== 'monster') return;
      if (FM.round >= 10) {
        K.addStars(2); K.confetti();
        show(bar('Feed the Monster') + '<main class="center">' + monsterSVG(m, true) + '<h2>Your monster is full and happy! 💜</h2><p class="got3">+2 ⭐</p>' +
          '<button class="btn go" data-a="fmStage" data-v="' + FM.stage + '">Play again</button>' + (FM.stage < 3 ? '<button class="btn" data-a="fmStage" data-v="' + (FM.stage + 1) + '">Next level ▶</button>' : '') + '</main>');
        return;
      }
      fmNewQ(); fmDraw(); fmSay();
    }, 1300);
  };
})();
