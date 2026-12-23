    const self = this;
    const W = 390, H = 844;
    const dpr = Math.min(2, (typeof window !== 'undefined' && window.devicePixelRatio) || 1);
    function fit(c) { c.width = W * dpr; c.height = H * dpr; const x = c.getContext('2d'); x.setTransform(dpr, 0, 0, dpr, 0, 0); return x; }
    const g = fit(this.cv);
    const g2 = this.cv2 ? fit(this.cv2) : null;
    let seed = (__SEED__ + Math.floor(Math.random() * 100000)) | 0;
    function rnd() { seed = (seed + 0x6D2B79F5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }
    const pick = (a) => a[Math.floor(rnd() * a.length)];
    const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
    const lerp = (a, b, t) => a + (b - a) * t;
    const noise = (t, s) => Math.sin(t * 1.3 + s) * 0.5 + Math.sin(t * 2.7 + s * 1.7) * 0.3 + Math.sin(t * 5.1 + s * 3.1) * 0.2;
    const P = __PERSONALITY__;
    const marks = {
      clock: { x: 28, y: 58, w: 190, h: 90, label: 'the clock' },
      apps: { x: 40, y: 700, w: 310, h: 48, label: 'the pinned apps' },
      ask: { x: 20, y: 768, w: 350, h: 50, label: 'the ask bar' },
    };
    const S = {
      x: 80 + rnd() * 230, y: 250 + rnd() * 300, vx: 0, vy: 0, hd: rnd() * 6.28, speed: 0,
      energy: 0.75, alert: 0, sleepy: 0, curious: 0.5 + rnd() * 0.3, social: 0.5, play: 0.4 + rnd() * 0.3,
      plan: null, step: 0, dwell: 0, look: null, lookT: 0, talk: 0, mouth: 0, blink: 1, t: 0,
      hist: [], recent: [], pose: 'move', pokeAt: null, pokeT: 0, pause: 0, awayFor: 0, justLooked: 0,
      log: [], combos: {}, candidates: [],
    };
    for (let i = 0; i < 60; i++) S.hist.push({ x: S.x - Math.cos(S.hd) * i * 2, y: S.y - Math.sin(S.hd) * i * 2 });
    const manners = [
      { id: 'amble', label: 'unhurried', speed: 0.55, hes: 0.15 },
      { id: 'brisk', label: 'briskly', speed: 1.05, hes: 0.05 },
      { id: 'dart', label: 'in a dart', speed: 2.1, hes: 0 },
      { id: 'wary', label: 'warily', speed: 0.42, hes: 0.6 },
      { id: 'drift', label: 'drifting', speed: 0.32, hes: 0 },
    ];
    const paths = ['straight', 'in an arc', 'along the wall', 'meandering'];
    function spotIn() { return { x: 40 + rnd() * 310, y: 170 + rnd() * 500 }; }
    function nearMark(m) {
      const k = rnd();
      if (m === marks.clock) return k < 0.5 ? { x: m.x + rnd() * m.w, y: m.y + m.h + 18 } : { x: m.x + m.w + 26, y: m.y + 20 + rnd() * 50 };
      return { x: m.x + 10 + rnd() * (m.w - 20), y: m.y - 26 };
    }
    function edgeOut(side, along) {
      if (side === 'left') return { x: -70, y: along };
      if (side === 'right') return { x: W + 70, y: along };
      if (side === 'top') return { x: along * 0.46, y: -70 };
      return { x: along * 0.46, y: H + 70 };
    }
    function edgeIn(side, along) {
      if (side === 'left') return { x: 16, y: along };
      if (side === 'right') return { x: W - 16, y: along };
      if (side === 'top') return { x: along * 0.46, y: 18 };
      return { x: along * 0.46, y: 690 };
    }
    const sides = ['left', 'right', 'top', 'left', 'right'];
    function route(from, to, path) {
      if (path === 'in an arc') {
        const mx = (from.x + to.x) / 2, my = (from.y + to.y) / 2, dx = to.x - from.x, dy = to.y - from.y, d = Math.hypot(dx, dy) || 1;
        const bend = (rnd() < 0.5 ? -1 : 1) * (60 + rnd() * 110);
        return [{ x: clamp(mx - dy / d * bend, 20, W - 20), y: clamp(my + dx / d * bend, 30, H - 30) }, to];
      }
      if (path === 'along the wall') {
        const dl = from.x, dr = W - from.x, dt = from.y;
        const m = Math.min(dl, dr, dt);
        if (m === dt) return [{ x: from.x, y: 16 }, { x: to.x, y: 16 }, to];
        const wx = m === dl ? 14 : W - 14;
        return [{ x: wx, y: from.y }, { x: wx, y: to.y }, to];
      }
      if (path === 'meandering') return [{ x: lerp(from.x, to.x, 0.33) + (rnd() - 0.5) * 140, y: lerp(from.y, to.y, 0.33) + (rnd() - 0.5) * 140 }, { x: lerp(from.x, to.x, 0.66) + (rnd() - 0.5) * 140, y: lerp(from.y, to.y, 0.66) + (rnd() - 0.5) * 140 }, to];
      return [to];
    }
    function steps(pts, manner, extra) { return pts.map((p) => Object.assign({ x: p.x, y: p.y, speed: manner.speed, hes: manner.hes, dwell: 0, pose: 'move' }, p)).concat(extra || []); }
    // Everything it might do next, with a reason to do it. Scores are wants, not rules.
    function candidates(looking) {
      const c = [];
      const add = (verb, target, want, build) => c.push({ verb, target, want, build });
      const tired = 1 - S.energy;
      if (looking) {
        add('wander', 'somewhere', 0.35 + S.play * 0.35, () => ({ to: spotIn(), act: [] }));
        for (const k of ['clock', 'apps', 'ask']) {
          add('investigate', marks[k].label, 0.25 + S.curious * 0.8 * P.curious, () => ({ to: nearMark(marks[k]), act: [{ dwell: 1.2 + rnd() * 2, pose: 'sniff', poke: k }] }));
        }
        add('circle', 'the clock', 0.12 + S.play * 0.6 * P.play, () => {
          const m = marks.clock, cx = m.x + m.w / 2, cy = m.y + m.h / 2, r = 120;
          const o = []; const a0 = rnd() * 6.28; const n = 7;
          for (let i = 0; i <= n; i++) o.push({ x: clamp(cx + Math.cos(a0 + i * 0.9) * r, 14, W - 14), y: clamp(cy + Math.sin(a0 + i * 0.9) * r * 0.7, 16, H - 160) });
          return { to: o[0], act: o.slice(1).map((p) => ({ x: p.x, y: p.y, pose: 'move' })) };
        });
        add('peek', 'from the edge', 0.18 + (1 - P.social) * 0.45 + S.curious * 0.2, () => {
          const side = pick(sides), along = 160 + rnd() * 480, back = pick(sides), along2 = 160 + rnd() * 480;
          return { to: edgeOut(side, along), act: [{ dwell: 1 + rnd() * 3, pose: 'hidden' }, Object.assign(edgeIn(back, along2), { speed: 0.5, pose: 'move' }), { dwell: 1.5 + rnd() * 2, pose: 'watch' }] };
        });
        add('spin', 'in place', 0.08 + S.play * 0.35 * P.play, () => {
          const o = []; for (let i = 1; i <= 8; i++) o.push({ x: S.x + Math.cos(i * 0.8) * 26, y: S.y + Math.sin(i * 0.8) * 26, speed: 1.6 });
          return { to: o[0], act: o.slice(1) };
        });
        add('stretch', 'where it is', 0.08 + tired * 0.2, () => ({ to: { x: S.x, y: S.y }, act: [{ dwell: 1.6 + rnd(), pose: 'stretch' }] }));
        if (S.justLooked > 0) add('greet', 'you', 0.9 + P.social * 1.2, () => ({ to: { x: 120 + rnd() * 150, y: 380 + rnd() * 120 }, act: [{ dwell: 2.2, pose: 'watch' }] }));
      }
      const restAt = pick(['beside the clock', 'in a corner', 'along the top', 'above the apps']);
      add('rest', restAt, 0.05 + tired * 1.2 * P.rest + (looking ? 0 : 0.5), () => {
        const k = restAt;
        const to = k === 'beside the clock' ? { x: marks.clock.x + marks.clock.w + 30, y: 108 } : k === 'in a corner' ? pick([{ x: 26, y: 640 }, { x: W - 26, y: 640 }, { x: W - 28, y: 30 }]) : k === 'along the top' ? { x: 60 + rnd() * 270, y: 22 } : { x: 60 + rnd() * 270, y: 672 };
        return { to, act: [{ dwell: 6 + rnd() * 9, pose: 'sleep' }] };
      });
      add('leave', 'for a while', 0.06 + (1 - P.social) * 0.25 + (looking ? 0 : 0.9), () => ({ to: edgeOut(pick(sides), 160 + rnd() * 480), act: [{ dwell: looking ? 4 + rnd() * 8 : 1e9, pose: 'hidden' }] }));
      return c;
    }
    function choose() {
      const looking = !self.away;
      const list = candidates(looking);
      for (const k of list) {
        let w = k.want;
        const last2 = S.recent.slice(-2);
        if (last2.some((r) => r.verb === k.verb)) w *= 0.4;
        if (S.recent.slice(-6).some((r) => r.verb === k.verb && r.target === k.target)) w *= 0.35;
        k.score = w * (0.65 + rnd() * 0.7);
      }
      list.sort((a, b) => b.score - a.score);
      S.candidates = list.slice(0, 4).map((k) => ({ what: k.verb + ' ' + k.target, score: k.score }));
      const top = list[0];
      const built = top.build();
      const manner = top.verb === 'rest' ? pick([manners[0], manners[4]]) : top.verb === 'leave' && !looking ? manners[0] : pick(manners);
      const path = top.verb === 'spin' || top.verb === 'stretch' ? 'straight' : pick(paths);
      const pts = route({ x: S.x, y: S.y }, built.to, path);
      S.plan = steps(pts, manner, built.act.map((a) => Object.assign({ x: undefined, y: undefined, speed: manner.speed, dwell: 0, pose: 'move' }, a)));
      S.step = 0; S.dwell = 0;
      S.recent.push({ verb: top.verb, target: top.target }); if (S.recent.length > 12) S.recent.shift();
      const thought = (top.verb === 'investigate' ? 'investigating ' : top.verb === 'rest' ? 'resting ' : top.verb === 'wander' ? 'wandering ' : top.verb === 'leave' ? 'leaving ' : top.verb === 'greet' ? 'coming to say hi to ' : top.verb === 'circle' ? 'circling ' : top.verb === 'peek' ? 'peeking ' : top.verb === 'spin' ? 'spinning ' : 'stretching ') + top.target + (top.verb === 'spin' || top.verb === 'stretch' ? '' : ' · ' + manner.label + (path === 'straight' ? '' : ', ' + path));
      const key = top.verb + '|' + top.target + '|' + manner.id + '|' + path;
      S.combos[key] = (S.combos[key] || 0) + 1;
      S.log.unshift({ t: S.t, text: thought }); if (S.log.length > 9) S.log.pop();
      S.justLooked = 0;
      self.think(thought);
    }
    function onTap(x, y) {
      S.look = { x, y }; S.lookT = 2.8; S.alert = 1; S.sleepy = Math.min(S.sleepy, 0.3);
      if (self.talking) return;
      const r = rnd();
      if (r < 0.25 + P.social * 0.45) {
        S.plan = steps([{ x: clamp(x + (rnd() - 0.5) * 50, 20, W - 20), y: clamp(y + 40, 40, 680) }], manners[1], [{ dwell: 1.4, pose: 'watch' }]); S.step = 0;
        self.think('came to see what you touched');
      } else if (r > 1 - (1 - P.boldness) * 0.4) {
        const a = Math.atan2(S.y - y, S.x - x);
        S.plan = steps([{ x: clamp(S.x + Math.cos(a) * 140, 20, W - 20), y: clamp(S.y + Math.sin(a) * 140, 30, 680) }], manners[2], [{ dwell: 1, pose: 'watch' }]); S.step = 0;
        self.think('startled, and kept its distance');
      } else {
        self.think('looked up at your finger');
      }
    }
    this.tap = onTap;
    this.lookChanged = () => {
      if (self.away) { S.plan = null; } else { S.justLooked = 1; S.plan = null; }
    };
    this.engine = S;
    let sentence = 0;
    function update(dt) {
      S.t += dt;
      const talking = !!self.talking;
      const cx = 195, cy = 370;
      if (talking) {
        const d = Math.hypot(cx - S.x, cy - S.y);
        S.plan = null;
        tgt = { x: cx, y: cy, speed: 1.7 };
        S.talk = clamp(S.talk + (d < 140 ? 1 : 0.2) * dt * 1.8, 0, 1);
        sentence = (sentence + dt) % 3.4;
        const on = sentence < 2.5 && S.talk > 0.7;
        const m = on ? Math.max(0, Math.sin(S.t * 9.3) * 0.6 + Math.sin(S.t * 14.7 + 1) * 0.4) : 0;
        S.mouth = lerp(S.mouth, m, clamp(dt * 18, 0, 1));
      } else {
        S.talk = clamp(S.talk - dt * 2.2, 0, 1);
        S.mouth = lerp(S.mouth, 0, clamp(dt * 10, 0, 1));
        if (!S.plan || S.step >= S.plan.length) { if (S.talk <= 0) choose(); }
      }
      let tgt2 = null, pose = 'move';
      if (talking) tgt2 = tgt;
      else if (S.plan && S.step < S.plan.length) {
        const st = S.plan[S.step];
        if (st.x === undefined) { st.x = S.x; st.y = S.y; }
        tgt2 = st; pose = st.pose;
      }
      let moving = true;
      if (tgt2) {
        const dx = tgt2.x - S.x, dy = tgt2.y - S.y, d = Math.hypot(dx, dy);
        if (!talking && d < 9) {
          moving = false;
          S.dwell += dt;
          if (tgt2.poke && S.dwell < dt * 1.5) { S.pokeAt = tgt2.poke; S.pokeT = 1; S.curious = Math.max(0, S.curious - 0.35); if (self.poke) self.poke(tgt2.poke); }
          if (S.dwell >= (tgt2.dwell || 0)) { S.step++; S.dwell = 0; }
        }
        if (S.pause > 0) { S.pause -= dt; moving = false; }
        else if (moving && !talking && S.plan && S.plan[S.step] && rnd() < (tgt2.hes || 0) * dt) S.pause = 0.3 + rnd() * 0.7;
        const max = 78 * (tgt2.speed || 1) * (0.55 + 0.45 * S.energy) * P.pace;
        let dvx = 0, dvy = 0;
        if (moving && d > 0.5) {
          const sp = Math.min(max, d * 2.2);
          dvx = dx / d * sp; dvy = dy / d * sp;
          const wob = noise(S.t * 0.9, 3.1) * 0.45 * sp;
          dvx += -dy / d * wob; dvy += dx / d * wob;
        }
        const k = clamp(dt * (talking ? 4 : 3.2), 0, 1);
        S.vx += (dvx - S.vx) * k; S.vy += (dvy - S.vy) * k;
      } else { S.vx *= 0.9; S.vy *= 0.9; }
      S.x += S.vx * dt; S.y += S.vy * dt;
      S.speed = Math.hypot(S.vx, S.vy);
      if (S.speed > 6) { let a = Math.atan2(S.vy, S.vx) - S.hd; while (a > Math.PI) a -= 6.283; while (a < -Math.PI) a += 6.283; S.hd += a * clamp(dt * 6, 0, 1); }
      const last = S.hist[S.hist.length - 1];
      if (Math.hypot(S.x - last.x, S.y - last.y) > 1.5) { S.hist.push({ x: S.x, y: S.y }); if (S.hist.length > 140) S.hist.shift(); }
      S.pose = talking ? 'talk' : pose;
      S.sleepy = lerp(S.sleepy, pose === 'sleep' && !moving ? 1 : 0, clamp(dt * 1.2, 0, 1));
      S.energy = clamp(S.energy - dt * 0.007 * (S.speed / 70) + (pose === 'sleep' && !moving ? dt * 0.06 : 0), 0, 1);
      S.curious = clamp(S.curious + dt * 0.012, 0, 1);
      S.play = clamp(S.play + dt * 0.008, 0, 1);
      S.alert = Math.max(0, S.alert - dt * 0.6);
      S.lookT = Math.max(0, S.lookT - dt); if (S.lookT <= 0) S.look = null;
      S.pokeT = Math.max(0, S.pokeT - dt * 1.4);
      const blinkPhase = (S.t * 0.31 + seed % 7) % 1;
      S.blink = blinkPhase < 0.035 ? 0.1 : 1;
    }
    let tgt = null;
    const skin = (function () {
__SKIN__
    })();
    let prev = 0;
    const frame = (now) => {
      if (!self.alive) return;
      const dt = prev ? Math.min(0.05, (now - prev) / 1000) : 0.016; prev = now;
      update(dt);
      skin(g, g2, S, dt);
      self.raf = requestAnimationFrame(frame);
    };
    this.alive = true;
    this.raf = requestAnimationFrame(frame);
