SKINS = {}

SKINS['ink'] = r'''
      const INK = '#171615', PAPER = '#E8E3D8', SEAL = '#B8361F';
      function spine(n, gap) {
        const pts = [{ x: S.x, y: S.y }]; let acc = 0;
        for (let i = S.hist.length - 1; i > 0 && pts.length < n; i--) {
          const a = S.hist[i], b = S.hist[i - 1]; acc += Math.hypot(a.x - b.x, a.y - b.y);
          if (acc >= gap) { pts.push({ x: b.x, y: b.y }); acc = 0; }
        }
        while (pts.length < n) { const l = pts[pts.length - 1]; pts.push({ x: l.x - Math.cos(S.hd) * 2, y: l.y - Math.sin(S.hd) * 2 }); }
        return pts;
      }
      return function (g, g2, S, dt) {
        g.fillStyle = PAPER; g.fillRect(0, 0, W, H);
        const n = 30, pts = spine(n, 6.5);
        const curl = S.sleepy, gather = S.talk;
        for (let i = 0; i < n; i++) {
          const a = S.hd + Math.PI + i * 0.5, r = 3 + i * 0.95;
          const cx = S.x + Math.cos(a) * r, cy = S.y + Math.sin(a) * r;
          const br = Math.sin(S.t * 1.6 - i * 0.35) * 1.2 * (1 - curl);
          const nx = -Math.sin(S.hd), ny = Math.cos(S.hd);
          pts[i] = { x: lerp(pts[i].x + nx * br, cx, curl), y: lerp(pts[i].y + ny * br, cy, curl) };
          pts[i].x = lerp(pts[i].x, S.x, gather); pts[i].y = lerp(pts[i].y, S.y, gather);
        }
        const body = 1 - S.talk;
        if (body > 0.01) {
          g.globalAlpha = body; g.strokeStyle = INK; g.lineCap = 'round'; g.lineJoin = 'round';
          for (let i = 0; i < n - 2; i++) {
            const p0 = pts[i], p1 = pts[i + 1], p2 = pts[i + 2];
            const f = i / (n - 2);
            g.lineWidth = Math.max(0.8, 10.5 * Math.pow(1 - f, 1.4) + noise(S.t + i, 2) * 0.6);
            g.beginPath();
            g.moveTo((p0.x + p1.x) / 2, (p0.y + p1.y) / 2);
            g.quadraticCurveTo(p1.x, p1.y, (p1.x + p2.x) / 2, (p1.y + p2.y) / 2);
            g.stroke();
          }
          g.fillStyle = INK; g.beginPath(); g.arc(S.x, S.y, 6.8 + S.alert * 1.5, 0, 6.283); g.fill();
          let ea = S.hd; if (S.look) ea = Math.atan2(S.look.y - S.y, S.look.x - S.x);
          const ex = S.x + Math.cos(ea) * 3.2, ey = S.y + Math.sin(ea) * 3.2;
          if (S.sleepy > 0.6 || S.blink < 0.5) { g.strokeStyle = PAPER; g.lineWidth = 1.4; g.beginPath(); g.moveTo(ex - 2.4, ey); g.lineTo(ex + 2.4, ey); g.stroke(); }
          else { g.fillStyle = SEAL; g.beginPath(); g.arc(ex, ey, 2.3, 0, 6.283); g.fill(); }
          if (S.pokeT > 0 && S.pokeAt) {
            g.fillStyle = INK; g.globalAlpha = body * S.pokeT * 0.8;
            for (let i = 0; i < 5; i++) { const a = i * 1.3 + 0.4; g.beginPath(); g.arc(S.x + Math.cos(a) * (14 + (1 - S.pokeT) * 18), S.y + Math.sin(a) * (14 + (1 - S.pokeT) * 18), 1.6 - i * 0.2, 0, 6.283); g.fill(); }
          }
          g.globalAlpha = 1;
        }
        if (S.talk > 0.01) {
          const a = S.talk; g.globalAlpha = a;
          const cx = 195, cy = 370, sc = lerp(0.6, 1, a);
          g.fillStyle = INK;
          for (const sx of [-1, 1]) {
            g.beginPath(); g.ellipse(cx + sx * 52 * sc, cy - 34 * sc, 8.5 * sc, 24 * sc * S.blink, sx * 0.08, 0, 6.283); g.fill();
          }
          const m = S.mouth, w = 54 * sc, my = cy + 52 * sc;
          g.beginPath();
          g.moveTo(cx - w, my);
          g.quadraticCurveTo(cx, my + (10 + m * 46) * sc, cx + w, my);
          g.quadraticCurveTo(cx, my + (4 + m * 8) * sc, cx - w, my);
          g.fill();
          g.lineWidth = 3 * sc; g.strokeStyle = INK; g.lineCap = 'round';
          g.beginPath(); g.moveTo(cx - w - 6, my - 4); g.lineTo(cx - w + 2, my + 1); g.stroke();
          g.fillStyle = SEAL; g.fillRect(W - 58, 640, 22, 22);
          g.globalAlpha = 1;
        }
      };
'''

SKINS['swarm'] = r'''
      const N = 260, ps = [];
      for (let i = 0; i < N; i++) {
        const along = rnd() * 2 - 1, gs = (rnd() + rnd() + rnd() - 1.5) / 1.5;
        const r = rnd();
        let fx, fy;
        if (r < 0.3) { const a = rnd() * 6.283, q = Math.sqrt(rnd()); fx = -56 + Math.cos(a) * 15 * q; fy = -34 + Math.sin(a) * 26 * q; }
        else if (r < 0.6) { const a = rnd() * 6.283, q = Math.sqrt(rnd()); fx = 56 + Math.cos(a) * 15 * q; fy = -34 + Math.sin(a) * 26 * q; }
        else { fx = rnd(); fy = rnd() < 0.5 ? -1 : 1; }
        ps.push({ x: S.x, y: S.y, vx: 0, vy: 0, lx: along * 30 - (along < 0 ? along * along * 14 : 0), ly: gs * 12 * (1 - Math.abs(along) * 0.45), fx, fy, mouth: r >= 0.6, k: 5 + rnd() * 9, b: 0.35 + rnd() * 0.65, s: rnd() < 0.08 ? 2.2 : 1.3, ph: rnd() * 6.283, lag: rnd() });
      }
      let first = true;
      return function (g, g2, S, dt) {
        g.fillStyle = first ? '#0A0C11' : 'rgba(10,12,17,0.42)'; g.fillRect(0, 0, W, H); first = false;
        const c = Math.cos(S.hd), s = Math.sin(S.hd);
        const tight = 1 - S.sleepy * 0.45 + S.alert * 0.15;
        for (let i = 0; i < N; i++) {
          const p = ps[i];
          const wig = (2.2 + S.alert * 4) * (1 - S.sleepy * 0.7);
          const lx = p.lx * tight + Math.sin(S.t * 2.1 + p.ph) * wig, ly = p.ly * tight + Math.cos(S.t * 1.7 + p.ph * 1.3) * wig;
          let tx = S.x + lx * c - ly * s, ty = S.y + lx * s + ly * c;
          const tp = clamp(S.talk * 1.5 - p.lag * 0.5, 0, 1);
          if (tp > 0) {
            let fx, fy;
            if (p.mouth) { const u = p.fx, half = Math.sin(Math.PI * u); fx = -62 + u * 124; fy = 54 + (p.fy < 0 ? -S.mouth * 8 : S.mouth * 38 + 3) * half + Math.sin(p.ph) * 1.5; }
            else { fx = p.fx; fy = -34 + (p.fy + 34) * S.blink; }
            tx = lerp(tx, 195 + fx, tp); ty = lerp(ty, 370 + fy, tp);
          }
          const k = p.k * (1 + S.talk);
          p.vx += ((tx - p.x) * k - p.vx * Math.sqrt(k) * 1.6) * dt;
          p.vy += ((ty - p.y) * k - p.vy * Math.sqrt(k) * 1.6) * dt;
          p.x += p.vx * dt; p.y += p.vy * dt;
          const fl = 0.75 + 0.25 * Math.sin(S.t * 6 + p.ph * 3);
          g.fillStyle = 'rgba(214,226,255,' + (p.b * fl).toFixed(3) + ')';
          g.fillRect(p.x, p.y, p.s, p.s);
        }
        if (S.talk < 0.5) {
          const a = (1 - S.talk * 2) * (S.sleepy > 0.6 ? 0.25 : 1) * S.blink;
          g.fillStyle = 'rgba(255,255,255,' + a.toFixed(3) + ')';
          for (const sd of [-1, 1]) { g.beginPath(); g.arc(S.x + c * 22 - s * 6 * sd, S.y + s * 22 + c * 6 * sd, 2, 0, 6.283); g.fill(); }
        }
      };
'''

SKINS['mercury'] = r'''
      return function (g, g2, S, dt) {
        g.fillStyle = '#000'; g.fillRect(0, 0, W, H);
        g.fillStyle = '#fff';
        const t = S.talk, cx = lerp(S.x, 195, t), cy = lerp(S.y, 370, t);
        const R = lerp(30, 118, t) * (1 - S.sleepy * 0.18);
        const st = Math.min(1, S.speed / 160) * (1 - t);
        g.beginPath(); g.ellipse(cx, cy + S.sleepy * 6, R * (1 + st * 0.35 + S.sleepy * 0.3), R * (1 - st * 0.22 - S.sleepy * 0.25), S.hd * (1 - S.sleepy), 0, 6.283); g.fill();
        const drops = [18, 14, 11, 8, 6];
        let idx = S.hist.length - 1, acc = 0;
        for (let d = 0; d < drops.length; d++) {
          const gap = 16 + d * 7;
          while (idx > 0 && acc < gap) { acc += Math.hypot(S.hist[idx].x - S.hist[idx - 1].x, S.hist[idx].y - S.hist[idx - 1].y); idx--; }
          acc = 0;
          const h = S.hist[idx];
          const pull = clamp(1 - S.speed / 30, 0, 1) * 0.6 + t + S.sleepy * 0.4;
          g.beginPath(); g.arc(lerp(h.x, cx, clamp(pull, 0, 1)), lerp(h.y, cy, clamp(pull, 0, 1)), drops[d] * (1 - t * 0.5), 0, 6.283); g.fill();
        }
        if (S.look && t < 0.5) {
          const a = Math.atan2(S.look.y - cy, S.look.x - cx), reach = R + 10 + S.alert * 26;
          g.beginPath(); g.arc(cx + Math.cos(a) * reach, cy + Math.sin(a) * reach, 12 + S.alert * 5, 0, 6.283); g.fill();
        }
        if (S.pokeT > 0) { g.beginPath(); g.arc(cx + Math.cos(S.hd) * (R + 22 * S.pokeT), cy + Math.sin(S.hd) * (R + 22 * S.pokeT), 9 * S.pokeT, 0, 6.283); g.fill(); }
        if (!g2) return;
        g2.clearRect(0, 0, W, H);
        const grd = g2.createLinearGradient(0, cy - R * 1.2, 0, cy + R * 1.2);
        grd.addColorStop(0, '#E9ECF0'); grd.addColorStop(0.45, '#9AA1AA'); grd.addColorStop(0.55, '#5D646D'); grd.addColorStop(1, '#C2C8CF');
        g2.fillStyle = grd; g2.fillRect(0, 0, W, H);
        const hl = g2.createRadialGradient(cx - R * 0.35, cy - R * 0.45, 0, cx - R * 0.35, cy - R * 0.45, R * 0.55);
        hl.addColorStop(0, '#fff'); hl.addColorStop(1, 'rgba(255,255,255,0)');
        g2.fillStyle = hl; g2.fillRect(0, 0, W, H);
        g2.fillStyle = '#05070A';
        let ea = S.hd; if (S.look) ea = Math.atan2(S.look.y - cy, S.look.x - cx);
        const es = lerp(1, 3.4, t), ey = lerp(0, -30, t);
        const fwd = lerp(9, 0, t);
        const ox = cx + Math.cos(ea) * fwd, oy = cy + Math.sin(ea) * fwd + ey;
        const open = (S.sleepy > 0.6 ? 0.15 : 1) * S.blink;
        for (const sd of [-1, 1]) {
          const px = ox + (t > 0.5 ? sd * 42 : -Math.sin(ea) * 8 * sd), py = oy + (t > 0.5 ? 0 : Math.cos(ea) * 8 * sd);
          g2.beginPath(); g2.ellipse(px, py, 2.6 * es, 5.5 * es * open, t > 0.5 ? 0 : ea, 0, 6.283); g2.fill();
        }
        if (t > 0.05) {
          g2.globalAlpha = t;
          g2.beginPath(); g2.ellipse(cx, cy + 48, 28 + S.mouth * 6, 2.5 + S.mouth * 16, 0, 0, 6.283); g2.fill();
          g2.globalAlpha = 1;
        }
      };
'''

SKINS['kinetic'] = r'''
      const INK = '#151515', ORANGE = '#FF5A1F';
      let hop = 0, dist = 0, ring = 0, ringAt = null;
      return function (g, g2, S, dt) {
        g.fillStyle = '#E7E5E0'; g.fillRect(0, 0, W, H);
        g.strokeStyle = 'rgba(21,21,21,0.07)'; g.lineWidth = 1;
        for (let y = 24; y < H; y += 24) { g.beginPath(); g.moveTo(0, y); g.lineTo(W, y); g.stroke(); }
        dist += S.speed * dt; hop = dist * 0.055;
        const t = S.talk, moving = S.speed > 10 ? 1 : 0;
        const lift = Math.abs(Math.sin(hop)) * 9 * moving * (1 - t);
        const land = moving ? 1 - Math.abs(Math.sin(hop)) : 0;
        const cx = lerp(S.x, 195, t), cy = lerp(S.y, 370, t) - lift;
        if (S.pokeT > 0.98) { ring = 1; ringAt = { x: S.x + Math.cos(S.hd) * 30, y: S.y + Math.sin(S.hd) * 30 }; }
        if (ring > 0 && ringAt) { g.strokeStyle = ORANGE; g.lineWidth = 2; g.globalAlpha = ring; g.beginPath(); g.arc(ringAt.x, ringAt.y, 8 + (1 - ring) * 40, 0, 6.283); g.stroke(); g.globalAlpha = 1; ring -= dt * 1.6; }
        g.fillStyle = 'rgba(0,0,0,0.12)';
        g.beginPath(); g.ellipse(S.x * (1 - t) + 195 * t + 5, lerp(S.y, 370, t) + 9, lerp(26, 120, t) * (1 - lift / 40), lerp(13, 112, t), (1 - t) * S.hd, 0, 6.283); g.fill();
        g.save(); g.translate(cx, cy);
        if (t < 0.99) {
          g.globalAlpha = 1 - t;
          g.rotate(S.hd);
          const sq = 1 + land * 0.16 * moving, sl = S.sleepy;
          const bw = lerp(46, 30, sl) * sq, bh = lerp(24, 30, sl) / sq;
          g.fillStyle = INK;
          const rr = bh / 2;
          g.beginPath(); g.moveTo(-bw / 2 + rr, -bh / 2); g.lineTo(bw / 2 - rr, -bh / 2); g.arc(bw / 2 - rr, 0, rr, -1.571, 1.571); g.lineTo(-bw / 2 + rr, bh / 2); g.arc(-bw / 2 + rr, 0, rr, 1.571, 4.712); g.fill();
          const hr = (15 + S.alert * 2) * (1 - sl * 0.25);
          g.beginPath(); g.arc(bw / 2 - 2 - sl * 10, 0, hr, 0, 6.283); g.fill();
          let ea = 0; if (S.look) ea = Math.atan2(S.look.y - S.y, S.look.x - S.x) - S.hd;
          const ex = bw / 2 - 2 - sl * 10 + Math.cos(ea) * 6, ey = Math.sin(ea) * 6;
          g.fillStyle = ORANGE;
          if (sl > 0.6 || S.blink < 0.5) g.fillRect(ex - 4, ey - 1, 8, 2); else { g.beginPath(); g.arc(ex, ey, 3.6, 0, 6.283); g.fill(); }
          if (S.alert > 0.3) { g.strokeStyle = ORANGE; g.lineWidth = 2; for (const a of [-0.5, 0, 0.5]) { g.beginPath(); g.moveTo(bw / 2 + 16 + Math.cos(a) * 6, Math.sin(a) * 22); g.lineTo(bw / 2 + 24 + Math.cos(a) * 6, Math.sin(a) * 28); g.stroke(); } }
          g.rotate(-S.hd);
        }
        if (t > 0.01) {
          g.globalAlpha = t; const R = lerp(20, 118, t);
          g.fillStyle = INK; g.beginPath(); g.arc(0, 0, R, 0, 6.283); g.fill();
          g.fillStyle = '#E7E5E0'; const eh = 40 * S.blink;
          for (const sd of [-1, 1]) { g.beginPath(); g.roundRect ? g.roundRect(sd * 36 - 9, -40 - eh / 2 + 10, 18, eh, 9) : g.rect(sd * 36 - 9, -40 - eh / 2 + 10, 18, eh); g.fill(); }
          g.fillStyle = ORANGE; const mw = 70, mh = 6 + S.mouth * 30;
          g.beginPath(); g.roundRect ? g.roundRect(-mw / 2, 34 - mh / 2, mw, mh, 3) : g.rect(-mw / 2, 34 - mh / 2, mw, mh); g.fill();
        }
        g.restore(); g.globalAlpha = 1;
      };
'''

SKINS['shadow'] = r'''
      const glint = 'rgba(242,196,109,';
      return function (g, g2, S, dt) {
        g.fillStyle = '#17181B'; g.fillRect(0, 0, W, H);
        const t = S.talk, cx = lerp(S.x, 195, t), cy = lerp(S.y, 370, t);
        const R = lerp(64, 210, t);
        for (let y = 11; y < H; y += 22) for (let x = 11; x < W; x += 22) {
          const dx = x - cx, dy = y - cy, d = Math.hypot(dx, dy);
          const push = Math.max(0, 1 - d / (R * 1.5));
          const px = x + (d > 0 ? dx / d : 0) * push * 14, py = y + (d > 0 ? dy / d : 0) * push * 14;
          g.fillStyle = 'rgba(255,255,255,' + (0.085 * (1 - push * 0.9)).toFixed(3) + ')';
          g.fillRect(px - 0.75, py - 0.75, 1.5, 1.5);
        }
        g.fillStyle = 'rgba(255,255,255,0.03)';
        for (let i = 0; i < 260; i++) g.fillRect(rnd() * W, rnd() * H, 1, 1);
        const st = Math.min(1, S.speed / 150) * (1 - t);
        let idx = S.hist.length - 1;
        for (let k = 3; k >= 0; k--) {
          const h = S.hist[Math.max(0, idx - k * 9)];
          const hx = lerp(h.x, cx, t), hy = lerp(h.y, cy, t);
          const r = R * (0.55 + (3 - k) * 0.15);
          const gr = g.createRadialGradient(hx, hy, 0, hx, hy, r);
          gr.addColorStop(0, 'rgba(4,4,5,0.55)'); gr.addColorStop(0.6, 'rgba(4,4,5,0.25)'); gr.addColorStop(1, 'rgba(4,4,5,0)');
          g.fillStyle = gr; g.beginPath(); g.ellipse(hx, hy, r * (1 + st * 0.4), r * (1 - st * 0.2), S.hd, 0, 6.283); g.fill();
        }
        let ea = S.hd; if (S.look) ea = Math.atan2(S.look.y - cy, S.look.x - cx);
        const bright = clamp(0.55 + S.alert * 0.45 - S.sleepy * 0.45, 0.05, 1) * S.blink;
        g.save(); g.shadowColor = 'rgba(242,196,109,0.8)'; g.shadowBlur = 6 + S.alert * 10 + t * 14;
        g.fillStyle = glint + bright.toFixed(3) + ')';
        if (t < 0.5) {
          const fx = cx + Math.cos(ea) * 12, fy = cy + Math.sin(ea) * 12, nx = -Math.sin(ea), ny = Math.cos(ea);
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(fx + nx * 7 * sd, fy + ny * 7 * sd, 3.2, 1.6 + 1.2 * (1 - S.sleepy), ea + sd * 0.25, 0, 6.283); g.fill(); }
        } else {
          g.globalAlpha = (t - 0.5) * 2;
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(cx + sd * 52, cy - 28, 24, 9 * S.blink, sd * -0.18, 0, 6.283); g.fill(); }
          g.lineWidth = 2.5; g.strokeStyle = glint + '0.85)'; g.lineCap = 'round';
          const m = S.mouth;
          g.beginPath(); g.moveTo(cx - 40, cy + 50); g.quadraticCurveTo(cx, cy + 56 + m * 22, cx + 40, cy + 50); g.quadraticCurveTo(cx, cy + 50 - m * 4, cx - 40, cy + 50); g.stroke();
          g.globalAlpha = 1;
        }
        g.restore();
      };
'''

SKINS['contour'] = r'''
      const LINE = '150,226,190';
      function ring(g, cx, cy, r, k, hd, stretch, amp, t) {
        g.beginPath();
        for (let i = 0; i <= 56; i++) {
          const a = i / 56 * 6.283;
          const rr = r * (1 + stretch * Math.cos(a - hd)) + Math.sin(a * 3 + t * 1.7 + k) * amp + Math.sin(a * 5 - t * 2.3 + k * 2) * amp * 0.5;
          const x = cx + Math.cos(a) * rr, y = cy + Math.sin(a) * rr;
          if (i === 0) g.moveTo(x, y); else g.lineTo(x, y);
        }
        g.stroke();
      }
      return function (g, g2, S, dt) {
        g.fillStyle = '#0D1311'; g.fillRect(0, 0, W, H);
        const t = S.talk, cx = lerp(S.x, 195, t), cy = lerp(S.y, 370, t);
        g.lineWidth = 1; g.strokeStyle = 'rgba(' + LINE + ',0.10)';
        for (let y = 40; y < H; y += 46) {
          g.beginPath();
          for (let x = -10; x <= W + 10; x += 10) {
            const dx = x - cx, dy = y - cy, w = Math.exp(-(dx * dx + dy * dy) / (2 * 90 * 90));
            const yy = y + Math.sin(x * 0.018 + y * 0.01 + S.t * 0.15) * 6 - (dy) * w * 0.55;
            if (x === -10) g.moveTo(x, yy); else g.lineTo(x, yy);
          }
          g.stroke();
        }
        const st = Math.min(1, S.speed / 120) * 0.28 * (1 - t);
        const sc = lerp(1, 2.9, t) * (1 - S.sleepy * 0.3);
        for (let k = 0; k < 7; k++) {
          g.strokeStyle = 'rgba(' + LINE + ',' + (0.95 - k * 0.11).toFixed(2) + ')';
          g.lineWidth = k === 0 ? 1.6 : 1.1;
          ring(g, cx, cy, (6 + k * 7.5) * sc, k, S.hd, st, (0.4 + k * 0.7) * (1 + S.alert * 1.5) * (1 - S.sleepy * 0.6) * (1 - t * 0.6), S.t * (1 - S.sleepy * 0.7));
        }
        if (t < 0.5) {
          let ea = S.hd; if (S.look) ea = Math.atan2(S.look.y - cy, S.look.x - cx);
          g.fillStyle = 'rgba(' + LINE + ',' + ((1 - t * 2) * S.blink * (S.sleepy > 0.6 ? 0.3 : 1)).toFixed(2) + ')';
          const nx = -Math.sin(ea), ny = Math.cos(ea);
          for (const sd of [-1, 1]) { g.beginPath(); g.arc(cx + Math.cos(ea) * 5 + nx * 4.5 * sd, cy + Math.sin(ea) * 5 + ny * 4.5 * sd, 1.7, 0, 6.283); g.fill(); }
        } else {
          const a = (t - 0.5) * 2; g.globalAlpha = a;
          for (const sd of [-1, 1]) for (let k = 0; k < 3; k++) {
            g.strokeStyle = 'rgba(' + LINE + ',' + (0.95 - k * 0.25).toFixed(2) + ')';
            g.beginPath(); g.ellipse(cx + sd * 48, cy - 30, 5 + k * 6, (5 + k * 6) * (0.15 + 0.85 * S.blink), 0, 0, 6.283); g.stroke();
          }
          g.strokeStyle = 'rgba(' + LINE + ',0.95)'; g.lineWidth = 1.6; g.beginPath();
          for (let i = 0; i <= 60; i++) { const u = i / 60, x = cx - 64 + u * 128, env = Math.sin(Math.PI * u); const y = cy + 52 + Math.sin(u * 38 + S.t * 18) * S.mouth * 16 * env + Math.sin(u * 13 - S.t * 7) * 2 * env; if (i === 0) g.moveTo(x, y); else g.lineTo(x, y); }
          g.stroke(); g.globalAlpha = 1;
        }
        if (S.pokeT > 0) { g.strokeStyle = 'rgba(' + LINE + ',' + (S.pokeT * 0.8).toFixed(2) + ')'; g.beginPath(); g.arc(cx, cy, 60 + (1 - S.pokeT) * 60, 0, 6.283); g.stroke(); }
      };
'''
