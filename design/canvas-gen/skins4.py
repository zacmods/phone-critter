from skins2 import SPINE
SK = {}

SK['tortoise'] = SPINE + r'''
      let dist = 0, headOut = 1;
      const SHELL = '#6B5A3E', SCUTE = '#3F3424', SKIN = '#8C8061';
      function hexes(g, r) {
        g.strokeStyle = SCUTE; g.lineWidth = Math.max(1, r * 0.06);
        const cells = [[0, 0], [0, -0.55], [0, 0.55], [-0.5, -0.27], [0.5, -0.27], [-0.5, 0.27], [0.5, 0.27]];
        for (const [cx, cy] of cells) { g.beginPath(); for (let k = 0; k < 6; k++) { const a = k / 6 * 6.283; const x = (cx + Math.cos(a) * 0.27) * r, y = (cy + Math.sin(a) * 0.27) * r * 1.1; if (k) g.lineTo(x, y); else g.moveTo(x, y); } g.closePath(); g.stroke(); }
      }
      return function (g, g2, S, dt) {
        g.fillStyle = '#CFC6B4'; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(90,75,55,0.06)'; for (let i = 0; i < 60; i++) { g.beginPath(); g.arc((i * 61.7) % W, (i * 113.3) % H, 1 + (i % 3), 0, 6.283); g.fill(); }
        const t = S.talk, body = 1 - t, moving = S.speed > 4 ? 1 : 0;
        dist += S.speed * dt;
        headOut = lerp(headOut, S.sleepy > 0.5 || S.alert > 0.85 ? 0 : 1, clamp(dt * 3, 0, 1));
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          g.fillStyle = SKIN;
          for (const [sx, sy, o] of [[-1, -1, 0], [1, -1, Math.PI], [-1, 1, Math.PI], [1, 1, 0]]) { const sw = moving ? Math.sin(dist * 0.12 + o) * 0.45 : 0; g.save(); g.translate(sx * 15, sy * 12); g.rotate(sx * (0.9 + sw) * (sy < 0 ? 1 : -1)); g.beginPath(); g.ellipse(0, sy * 5 * headOut + sy * 2, 4.5, 6 * (0.5 + headOut * 0.5), 0, 0, 6.283); g.fill(); g.restore(); }
          g.beginPath(); g.moveTo(-2, 18); g.lineTo(0, 24 * (0.6 + headOut * 0.4)); g.lineTo(2, 18); g.fill();
          const hx = S.look ? clamp((Math.atan2(S.look.y - S.y, S.look.x - S.x) - S.hd) * 4, -4, 4) : 0;
          g.beginPath(); g.ellipse(hx * headOut, -22 * (0.55 + headOut * 0.45) - 2, 6, 7.5, 0, 0, 6.283); g.fill();
          if (headOut > 0.6) { g.fillStyle = S.blink > 0.5 ? '#1F1A12' : SKIN; for (const sd of [-1, 1]) { g.beginPath(); g.arc(hx + sd * 3.6, -25, 1.1, 0, 6.283); g.fill(); } }
          g.fillStyle = SHELL; g.beginPath(); g.ellipse(0, 0, 18, 21, 0, 0, 6.283); g.fill();
          g.fillStyle = 'rgba(255,240,210,0.10)'; g.beginPath(); g.ellipse(-5, -7, 7, 9, -0.3, 0, 6.283); g.fill();
          hexes(g, 19);
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 380);
          g.fillStyle = SHELL; g.beginPath(); g.ellipse(0, 150, 190, 90, 0, Math.PI, 6.283); g.fill();
          g.fillStyle = SKIN; g.beginPath(); g.ellipse(0, -10, 100, 116, 0, 0, 6.283); g.fill();
          g.strokeStyle = 'rgba(60,50,35,0.25)'; g.lineWidth = 2; for (let k = 0; k < 6; k++) { g.beginPath(); g.moveTo(-70 + k * 28, 80); g.lineTo(-60 + k * 24, 100); g.stroke(); }
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 60, -3, 3);
          for (const sd of [-1, 1]) { g.fillStyle = '#1F1A12'; g.beginPath(); g.ellipse(sd * 44 + lx, -36, 10, 10 * S.blink, 0, 0, 6.283); g.fill(); g.fillStyle = SKIN; g.beginPath(); g.ellipse(sd * 44, -48 + (1 - S.blink) * 8, 16, 6, 0, 0, Math.PI); g.fill(); }
          const m = S.mouth; g.fillStyle = '#3A3022';
          g.beginPath(); g.moveTo(-40, 40); g.quadraticCurveTo(0, 30, 40, 40); g.quadraticCurveTo(0, 54 + m * 26, -40, 40); g.fill();
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['leopard'] = SPINE + r'''
      let dist = 0; const flakes = []; for (let i = 0; i < 40; i++) flakes.push({ x: rnd() * W, y: rnd() * H, s: 0.6 + rnd() * 1.4, v: 8 + rnd() * 14 });
      const FUR = '#CDD0CF', DARK = '#4A4E52', BELLY = '#EEF0EF';
      function rosette(g, x, y, r) { g.strokeStyle = DARK; g.lineWidth = r * 0.45; g.beginPath(); g.arc(x, y, r, 0.3, 5.6); g.stroke(); }
      return function (g, g2, S, dt) {
        g.fillStyle = '#E7EAED'; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(255,255,255,0.95)'; for (const f of flakes) { f.y += f.v * dt; f.x += Math.sin(S.t + f.y * 0.02) * 4 * dt; if (f.y > H) { f.y = -4; f.x = rnd() * W; } g.beginPath(); g.arc(f.x, f.y, f.s, 0, 6.283); g.fill(); }
        g.fillStyle = 'rgba(150,160,170,0.12)'; for (const f of flakes.slice(0, 20)) { g.beginPath(); g.arc((f.x * 1.7) % W, (f.y * 1.3) % H, f.s * 0.8, 0, 6.283); g.fill(); }
        const t = S.talk, body = 1 - t, f = face(), moving = S.speed > 8 ? 1 : 0, run = S.speed > 100;
        dist += S.speed * dt;
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.scale(f * 1.15, 1.15);
          const curl = S.sleepy, crouch = S.pose === 'watch' || S.pose === 'sniff' ? 4 : 0, ph = dist * (run ? 0.1 : 0.13);
          if (curl > 0.5) {
            g.fillStyle = FUR; g.beginPath(); g.ellipse(0, 6, 24, 12, 0, 0, 6.283); g.fill();
            g.strokeStyle = FUR; g.lineWidth = 8; g.lineCap = 'round'; g.beginPath(); g.arc(0, 6, 24, 0.2, 2.6); g.stroke();
            rosette(g, -8, 2, 3); rosette(g, 4, 6, 2.6); rosette(g, -14, 10, 2.4);
            g.fillStyle = FUR; g.beginPath(); g.ellipse(18, 4, 9, 7, 0, 0, 6.283); g.fill(); g.fillStyle = DARK; g.fillRect(17, 4, 5, 0.9);
          } else {
            g.strokeStyle = FUR; g.lineCap = 'round';
            const tw = Math.sin(S.t * 1.6) * 0.3;
            g.lineWidth = 7; g.beginPath(); g.moveTo(-20, -2 + crouch); g.quadraticCurveTo(-44, 2 + tw * 10, -46, -16 + tw * 16); g.stroke();
            g.lineWidth = 3.6;
            for (const [x, o] of [[-14, 0], [-9, run ? Math.PI * 0.2 : Math.PI], [11, Math.PI], [15, run ? Math.PI * 1.2 : 0]]) { const sw = moving ? Math.sin(ph + o) * (run ? 10 : 6) : 0; g.beginPath(); g.moveTo(x, 4 + crouch); g.lineTo(x + sw * 0.6, 13); g.lineTo(x + sw, 21); g.stroke(); }
            g.fillStyle = FUR; g.beginPath(); g.ellipse(0, -2 + crouch, 23, 9.5 - crouch * 0.3, 0, 0, 6.283); g.fill();
            g.fillStyle = BELLY; g.beginPath(); g.ellipse(2, 4 + crouch, 16, 4, 0, 0, 6.283); g.fill();
            for (const [x, y, r] of [[-14, -5, 2.6], [-6, -7, 2.8], [3, -6, 2.6], [11, -6, 2.4], [-10, 1, 2.2], [6, 0, 2.2]]) rosette(g, x, y + crouch, r);
            let ha = S.look ? clamp(Math.atan2(S.look.y - S.y, (S.look.x - S.x) * f) * 0.4, -0.35, 0.35) : 0;
            g.save(); g.translate(22, -6 + crouch); g.rotate(ha);
            g.fillStyle = FUR; g.beginPath(); g.ellipse(2, 0, 8.5, 7, 0, 0, 6.283); g.fill();
            g.beginPath(); g.ellipse(8, 2, 5, 4, 0, 0, 6.283); g.fill();
            for (const ex of [-2, 3]) { g.beginPath(); g.arc(ex, -6, 2.6, 0, 6.283); g.fill(); }
            g.fillStyle = DARK; g.beginPath(); g.arc(11.5, 1.5, 1.2, 0, 6.283); g.fill();
            g.fillStyle = S.blink > 0.5 ? '#8FA39A' : FUR; g.beginPath(); g.ellipse(5, -1.5, 1.8, 1.2, 0, 0, 6.283); g.fill();
            g.restore();
          }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.fillStyle = FUR;
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 60, -90); g.quadraticCurveTo(sd * 110, -150, sd * 118, -70); g.closePath(); g.fill(); }
          g.beginPath(); g.ellipse(0, 0, 130, 118, 0, 0, 6.283); g.fill();
          g.fillStyle = BELLY; g.beginPath(); g.ellipse(0, 54, 66, 50, 0, 0, 6.283); g.fill();
          for (const [x, y, r] of [[-70, -50, 10], [70, -50, 10], [-40, -80, 8], [40, -80, 8], [0, -92, 7], [-96, 0, 9], [96, 0, 9]]) rosette(g, x, y, r);
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const sd of [-1, 1]) { g.fillStyle = '#8FA39A'; g.beginPath(); g.ellipse(sd * 44, -14, 17, 12 * S.blink, sd * 0.15, 0, 6.283); g.fill(); g.fillStyle = '#121416'; g.beginPath(); g.ellipse(sd * 44 + lx, -14, 4, 10 * S.blink, 0, 0, 6.283); g.fill(); }
          g.fillStyle = DARK; g.beginPath(); g.moveTo(-12, 24); g.lineTo(12, 24); g.lineTo(0, 36); g.closePath(); g.fill();
          const m = S.mouth; g.strokeStyle = DARK; g.lineWidth = 3; g.lineCap = 'round';
          g.beginPath(); g.moveTo(0, 36); g.lineTo(0, 46); g.moveTo(-24, 52); g.quadraticCurveTo(-10, 56, 0, 46); g.quadraticCurveTo(10, 56, 24, 52); g.stroke();
          if (m > 0.1) { g.fillStyle = '#6E4B4E'; g.beginPath(); g.ellipse(0, 58 + m * 6, 14, 3 + m * 12, 0, 0, 6.283); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['seahorse'] = SPINE + r'''
      const motes = []; for (let i = 0; i < 50; i++) motes.push({ x: rnd() * W, y: rnd() * H, s: 0.5 + rnd(), v: 3 + rnd() * 6 });
      const OCH = '#D99A55', RIDGE = 'rgba(120,70,30,0.55)';
      function horse(g, sc, tailCurl, finP, snout) {
        g.save(); g.scale(sc, sc);
        g.fillStyle = OCH;
        g.beginPath(); g.moveTo(2, -26); g.quadraticCurveTo(12, -22, 10, -12); g.quadraticCurveTo(14, 2, 6, 12); g.quadraticCurveTo(2, 18, -2, 16); g.quadraticCurveTo(-6, 4, -4, -8); g.quadraticCurveTo(-6, -20, 2, -26); g.fill();
        g.strokeStyle = OCH; g.lineWidth = 5; g.lineCap = 'round';
        let x = 1, y = 15, a = Math.PI / 2; g.beginPath(); g.moveTo(x, y);
        for (let k = 0; k < 12; k++) { a += 0.14 + tailCurl * 0.28; x += Math.cos(a) * (3.4 - k * 0.15); y += Math.sin(a) * (3.4 - k * 0.15); g.lineTo(x, y); g.lineWidth = 5 - k * 0.3; }
        g.stroke();
        g.strokeStyle = RIDGE; g.lineWidth = 1; for (let k = 0; k < 6; k++) { g.beginPath(); g.moveTo(-3 + k * 0.3, -14 + k * 5); g.lineTo(7 + k * 0.1, -14 + k * 5); g.stroke(); }
        g.fillStyle = 'rgba(245,215,170,0.6)'; g.beginPath(); g.moveTo(-4, -6); g.lineTo(-11 - Math.sin(finP) * 2, -10); g.lineTo(-12 + Math.sin(finP + 1) * 2, -2); g.lineTo(-11 - Math.sin(finP + 2) * 2, 5); g.lineTo(-4, 4); g.closePath(); g.fill();
        g.fillStyle = OCH; g.beginPath(); g.moveTo(6, -24); g.quadraticCurveTo(14, -26, 22, -22 + snout); g.lineTo(22, -19 - snout); g.quadraticCurveTo(14, -17, 8, -17); g.closePath(); g.fill();
        g.beginPath(); g.moveTo(0, -27); g.lineTo(2, -33); g.lineTo(5, -27); g.fill();
        g.restore();
      }
      return function (g, g2, S, dt) {
        const bg = g.createLinearGradient(0, 0, 0, H); bg.addColorStop(0, '#0F2E3B'); bg.addColorStop(1, '#081A23'); g.fillStyle = bg; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(200,230,235,0.25)'; for (const m of motes) { m.y -= m.v * dt; if (m.y < 0) m.y = H; g.fillRect(m.x + Math.sin(S.t * 0.5 + m.y * 0.01) * 6, m.y, m.s, m.s); }
        const t = S.talk, body = 1 - t, f = face();
        const finP = S.t * 30;
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y + Math.sin(S.t * 1.4) * 3); g.scale(f, 1); g.rotate(clamp(S.vx * f / 400, -0.15, 0.25));
          horse(g, 1.1, S.sleepy > 0.5 ? 1 : 0.35 + Math.sin(S.t) * 0.1, finP, S.pokeT > 0.3 ? 1.5 : 0);
          g.fillStyle = S.blink > 0.5 && S.sleepy < 0.6 ? '#1B120B' : OCH; g.beginPath(); g.arc(8 * 1.1, -22 * 1.1, 1.5, 0, 6.283); g.fill();
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(170, 400);
          horse(g, 5.2, 0.6 + Math.sin(S.t) * 0.05, S.t * 12, S.mouth * 2.5);
          g.fillStyle = '#F6E3C6'; g.beginPath(); g.arc(8 * 5.2, -22 * 5.2, 13, 0, 6.283); g.fill();
          let lx = 0; if (S.look) lx = clamp((S.look.x - 210) / 50, -4, 4);
          g.fillStyle = '#1B120B'; g.beginPath(); g.ellipse(8 * 5.2 + lx, -22 * 5.2, 7, 7 * S.blink, 0, 0, 6.283); g.fill();
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['axolotl'] = SPINE + r'''
      let dist = 0;
      const SKIN = '#E8D6CF', GILL = '#C24F65', SPOT = 'rgba(140,110,105,0.25)';
      return function (g, g2, S, dt) {
        g.fillStyle = '#1D2226'; g.fillRect(0, 0, W, H);
        g.strokeStyle = 'rgba(160,190,180,0.06)'; g.lineWidth = 6; for (let i = 0; i < 6; i++) { g.beginPath(); g.moveTo(30 + i * 70, H); g.quadraticCurveTo(10 + i * 70 + Math.sin(S.t * 0.6 + i) * 20, H - 200, 40 + i * 70, H - 330 - i * 20); g.stroke(); }
        const t = S.talk, body = 1 - t, moving = S.speed > 6 ? 1 : 0;
        dist += S.speed * dt;
        if (body > 0.01) {
          const n = 16; let pts = spineOf(n, 4.4);
          const nm0 = normals(pts);
          pts = pts.map((p, i) => { const s = Math.sin(S.t * (moving ? 7 : 1.5) - i * 0.5) * (1 + moving * 3) * (i / n); return { x: p.x + nm0[i].x * s, y: p.y + nm0[i].y * s }; });
          const nm = normals(pts), wd = (i) => (i < 4 ? 9 + i * 0.3 : 8 * (1 - (i - 4) / (n - 3)) + 1.2);
          g.globalAlpha = body;
          g.fillStyle = 'rgba(232,214,207,0.5)';
          g.beginPath(); for (let i = 6; i < n; i++) { const w = wd(i) + 5 * Math.sin(Math.PI * (i - 6) / (n - 6)); const x = pts[i].x + nm[i].x * w, y = pts[i].y + nm[i].y * w; if (i === 6) g.moveTo(x, y); else g.lineTo(x, y); } for (let i = n - 1; i >= 6; i--) { const w = wd(i) + 5 * Math.sin(Math.PI * (i - 6) / (n - 6)); g.lineTo(pts[i].x - nm[i].x * w, pts[i].y - nm[i].y * w); } g.fill();
          g.strokeStyle = SKIN; g.lineWidth = 3; g.lineCap = 'round';
          for (const li of [4, 9]) for (const sd of [-1, 1]) { const sw = moving ? Math.sin(dist * 0.15 + li + (sd > 0 ? Math.PI : 0)) * 0.5 : 0.2; const p = pts[li], q = nm[li]; const a = Math.atan2(q.y * sd, q.x * sd) + sw * (li === 4 ? -1 : 1); g.beginPath(); g.moveTo(p.x + q.x * sd * 6, p.y + q.y * sd * 6); g.lineTo(p.x + q.x * sd * 6 + Math.cos(a) * 9, p.y + q.y * sd * 6 + Math.sin(a) * 9); g.stroke(); }
          g.fillStyle = SKIN; g.beginPath(); for (let i = 0; i < n; i++) { const x = pts[i].x + nm[i].x * wd(i), y = pts[i].y + nm[i].y * wd(i); if (i === 0) g.moveTo(x, y); else g.lineTo(x, y); } for (let i = n - 1; i >= 0; i--) g.lineTo(pts[i].x - nm[i].x * wd(i), pts[i].y - nm[i].y * wd(i)); g.closePath(); g.fill();
          g.fillStyle = SPOT; for (let i = 3; i < n - 2; i += 3) { g.beginPath(); g.arc(pts[i].x + nm[i].x * 2, pts[i].y + nm[i].y * 2, 1.4, 0, 6.283); g.fill(); }
          const h = pts[0], hd = Math.atan2(pts[0].y - pts[2].y, pts[0].x - pts[2].x);
          g.save(); g.translate(h.x, h.y); g.rotate(hd);
          g.fillStyle = SKIN; g.beginPath(); g.ellipse(2, 0, 9, 11, 0, 0, 6.283); g.fill();
          g.strokeStyle = GILL; g.lineWidth = 2.2;
          for (const sd of [-1, 1]) for (let k = 0; k < 3; k++) { const a = sd * (1.9 + k * 0.38) + Math.sin(S.t * 3 + k + sd) * 0.12 * (1 + S.alert); g.beginPath(); g.moveTo(-3, sd * 8); const ex = -3 + Math.cos(a) * 12, ey = sd * 8 + Math.sin(a) * 12; g.lineTo(ex, ey); g.stroke(); for (let j = 1; j < 4; j++) { const fx = -3 + Math.cos(a) * j * 3.5, fy = sd * 8 + Math.sin(a) * j * 3.5; g.beginPath(); g.moveTo(fx, fy); g.lineTo(fx - Math.sin(a) * 2.5, fy + Math.cos(a) * 2.5); g.stroke(); } }
          g.fillStyle = S.blink > 0.5 && S.sleepy < 0.6 ? '#2A1E22' : SKIN; for (const sd of [-1, 1]) { g.beginPath(); g.arc(5, sd * 6, 1.4, 0, 6.283); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.strokeStyle = GILL; g.lineWidth = 8; g.lineCap = 'round';
          for (const sd of [-1, 1]) for (let k = 0; k < 3; k++) { const a = -Math.PI / 2 + sd * (0.75 + k * 0.42) + Math.sin(S.t * 2 + k) * 0.05; const bx = sd * 110, by = -20; g.beginPath(); g.moveTo(bx, by); g.lineTo(bx + Math.cos(a) * 70, by + Math.sin(a) * 70); g.stroke(); g.lineWidth = 4; for (let j = 1; j < 5; j++) { const fx = bx + Math.cos(a) * j * 14, fy = by + Math.sin(a) * j * 14; g.beginPath(); g.moveTo(fx, fy); g.lineTo(fx + Math.cos(a + 1.3) * 12, fy + Math.sin(a + 1.3) * 12); g.stroke(); g.beginPath(); g.moveTo(fx, fy); g.lineTo(fx + Math.cos(a - 1.3) * 12, fy + Math.sin(a - 1.3) * 12); g.stroke(); } g.lineWidth = 8; }
          g.fillStyle = SKIN; g.beginPath(); g.ellipse(0, 10, 130, 104, 0, 0, 6.283); g.fill();
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const sd of [-1, 1]) { g.fillStyle = '#2A1E22'; g.beginPath(); g.ellipse(sd * 66 + lx, -6, 9, 9 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth; g.strokeStyle = '#7A5A5A'; g.lineWidth = 3;
          g.beginPath(); g.moveTo(-82, 30); g.quadraticCurveTo(0, 74 + m * 10, 82, 30); g.stroke();
          if (m > 0.1) { g.fillStyle = 'rgba(122,70,80,0.8)'; g.beginPath(); g.moveTo(-50, 46); g.quadraticCurveTo(0, 70 + m * 30, 50, 46); g.quadraticCurveTo(0, 62, -50, 46); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['fireflies'] = r'''
      const N = 26, flies = [];
      for (let i = 0; i < N; i++) flies.push({ x: S.x, y: S.y, vx: 0, vy: 0, ox: (rnd() - 0.5) * 60, oy: (rnd() - 0.5) * 50, ph: rnd() * 6.283, k: 2 + rnd() * 3, fx: 0, fy: 0, eye: i < 8 ? (i < 4 ? -1 : 1) : 0, mu: (i - 8) / (N - 9) });
      return function (g, g2, S, dt) {
        g.fillStyle = '#0D130F'; g.fillRect(0, 0, W, H);
        g.fillStyle = '#070B08';
        g.beginPath(); g.moveTo(0, H); for (let x = 0; x <= W; x += 6) g.lineTo(x, H - 120 - Math.abs(Math.sin(x * 0.11)) * 30 - Math.sin(x * 0.033 + 1) * 14); g.lineTo(W, H); g.fill();
        const t = S.talk, wave = S.t * (S.sleepy > 0.5 ? 0.6 : 1.6);
        g.save(); g.globalCompositeOperation = 'lighter';
        for (let i = 0; i < N; i++) {
          const f = flies[i];
          const spread = (1 + S.alert * 0.6) * (1 - S.sleepy * 0.6);
          let tx = S.x + f.ox * spread + Math.sin(S.t * 0.9 + f.ph) * 14, ty = S.y + f.oy * spread + Math.cos(S.t * 0.7 + f.ph * 1.3) * 12;
          if (t > 0) {
            let fx, fy;
            if (f.eye) { const a = f.ph + S.t * 0.5, r = 8 + (i % 4) * 3; fx = 195 + f.eye * 52 + Math.cos(a) * r; fy = 330 + Math.sin(a) * r * S.blink; }
            else { const u = f.mu; fx = 195 - 70 + u * 140; fy = 410 + Math.sin(Math.PI * u) * (8 + S.mouth * 34) * (i % 2 ? 1 : -0.3); }
            tx = lerp(tx, fx, t); ty = lerp(ty, fy, t);
          }
          f.vx += ((tx - f.x) * f.k - f.vx * 1.6) * dt; f.vy += ((ty - f.y) * f.k - f.vy * 1.6) * dt;
          f.x += f.vx * dt; f.y += f.vy * dt;
          const sync = t > 0.5 ? 0.8 + 0.2 * Math.sin(S.t * 3) : Math.max(0, Math.sin(wave - Math.hypot(f.ox, f.oy) * 0.05 + (S.sleepy > 0.5 ? f.ph : 0)));
          const a = clamp(0.15 + sync * 0.85 + S.alert * 0.3, 0, 1) * (1 - S.sleepy * 0.5);
          const gr = g.createRadialGradient(f.x, f.y, 0, f.x, f.y, 10); gr.addColorStop(0, 'rgba(230,240,140,' + (a * 0.55).toFixed(3) + ')'); gr.addColorStop(1, 'rgba(230,240,140,0)');
          g.fillStyle = gr; g.fillRect(f.x - 10, f.y - 10, 20, 20);
          g.fillStyle = 'rgba(250,255,200,' + a.toFixed(3) + ')'; g.fillRect(f.x - 1, f.y - 1, 2, 2);
        }
        g.restore();
      };
'''

SK['griffin'] = SPINE + r'''
      let dist = 0, flapP = 0;
      const BRONZE = '#6B4A2A', GOLD = '#C9A456', LIGHT = '#E4DCC8';
      return function (g, g2, S, dt) {
        g.fillStyle = LIGHT; g.fillRect(0, 0, W, H);
        g.strokeStyle = 'rgba(107,74,42,0.10)'; g.lineWidth = 1; for (let i = 0; i < 4; i++) { g.beginPath(); g.arc(195, 420, 150 + i * 70, 0, 6.283); g.stroke(); }
        const t = S.talk, body = 1 - t, f = face(), flying = S.speed > 75, moving = S.speed > 8 ? 1 : 0;
        dist += S.speed * dt; flapP += dt * (flying ? 8 : 0);
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.scale(f * 1.2, 1.2);
          const ph = dist * 0.13, sl = S.sleepy;
          g.fillStyle = BRONZE; g.strokeStyle = BRONZE; g.lineCap = 'round';
          g.lineWidth = 2.4; g.beginPath(); g.moveTo(-18, -2); g.quadraticCurveTo(-34, -6, -36, -18 + Math.sin(S.t * 2) * 3); g.stroke();
          g.beginPath(); g.ellipse(-37, -19 + Math.sin(S.t * 2) * 3, 3, 4, 0, 0, 6.283); g.fill();
          if (!flying && sl < 0.5) {
            g.lineWidth = 3.2;
            for (const [x, o] of [[-14, 0], [-10, Math.PI], [9, Math.PI], [13, 0]]) { const sw = moving ? Math.sin(ph + o) * 6 : 0; g.beginPath(); g.moveTo(x, 4); g.lineTo(x + sw * 0.5, 12); g.lineTo(x + sw, 19); g.stroke(); }
          }
          g.beginPath(); g.ellipse(-4, sl > 0.5 ? 6 : 0, 20, sl > 0.5 ? 9 : 9, 0, 0, 6.283); g.fill();
          const fl = flying ? Math.sin(flapP) : -0.2 - sl * 0.3;
          g.fillStyle = GOLD;
          g.beginPath(); g.moveTo(6, -6); g.quadraticCurveTo(-4, -10 - fl * 26, -26, -16 - fl * 32); g.lineTo(-22, -10 - fl * 24); g.lineTo(-28, -8 - fl * 18); g.lineTo(-20, -4 - fl * 12); g.quadraticCurveTo(-8, -2, 2, -1); g.closePath(); g.fill();
          let ha = S.look ? clamp(Math.atan2(S.look.y - S.y, (S.look.x - S.x) * f) * 0.4, -0.4, 0.4) : 0;
          g.save(); g.translate(16, sl > 0.5 ? 2 : -9); g.rotate(ha);
          g.fillStyle = BRONZE; g.beginPath(); g.ellipse(0, 0, 7, 6.5, 0, 0, 6.283); g.fill();
          g.beginPath(); g.moveTo(-5, -4); g.lineTo(-10, -10); g.lineTo(-2, -6); g.fill();
          g.fillStyle = GOLD; g.beginPath(); g.moveTo(5, -3); g.quadraticCurveTo(13, -3, 13, 4); g.lineTo(6, 2); g.closePath(); g.fill();
          g.fillStyle = S.blink > 0.5 && sl < 0.6 ? LIGHT : BRONZE; g.beginPath(); g.arc(2, -1.5, 1.4, 0, 6.283); g.fill();
          g.restore(); g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.fillStyle = GOLD; for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 70, 20); g.quadraticCurveTo(sd * 180, -40, sd * 170, -180); g.quadraticCurveTo(sd * 150, -60, sd * 60, -40); g.closePath(); g.fill(); }
          g.fillStyle = BRONZE; g.beginPath(); g.ellipse(0, 0, 100, 112, 0, 0, 6.283); g.fill();
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 40, -90); g.lineTo(sd * 70, -150); g.lineTo(sd * 72, -80); g.fill(); }
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const sd of [-1, 1]) { g.fillStyle = GOLD; g.beginPath(); g.ellipse(sd * 40, -30, 15, 10 * S.blink, sd * -0.2, 0, 6.283); g.fill(); g.fillStyle = '#20150B'; g.beginPath(); g.arc(sd * 40 + lx, -30, 5 * S.blink, 0, 6.283); g.fill(); }
          const m = S.mouth; g.fillStyle = GOLD;
          g.beginPath(); g.moveTo(-26, 0); g.lineTo(26, 0); g.quadraticCurveTo(10, 50, 0, 70 - m * 10); g.quadraticCurveTo(-10, 50, -26, 0); g.fill();
          g.fillStyle = '#A4823F'; g.beginPath(); g.moveTo(-16, 30 + m * 10); g.lineTo(16, 30 + m * 10); g.lineTo(0, 62 + m * 22); g.closePath(); g.fill();
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['wisp'] = SPINE + r'''
      let split = 0, splitT = 4;
      const C = '150,240,215';
      function flame(g, x, y, r, a, t, ph) {
        const gr = g.createRadialGradient(x, y, 0, x, y, r * 3.2); gr.addColorStop(0, 'rgba(' + C + ',' + (0.5 * a).toFixed(3) + ')'); gr.addColorStop(1, 'rgba(' + C + ',0)');
        g.fillStyle = gr; g.fillRect(x - r * 3.2, y - r * 3.2, r * 6.4, r * 6.4);
        g.fillStyle = 'rgba(225,255,245,' + (0.9 * a).toFixed(3) + ')';
        const fl = Math.sin(t * 13 + ph) * 0.15 + Math.sin(t * 7.3 + ph) * 0.1;
        g.beginPath(); g.moveTo(x, y - r * (2 + fl)); g.quadraticCurveTo(x + r * 1.1, y - r * 0.2, x, y + r); g.quadraticCurveTo(x - r * 1.1, y - r * 0.2, x, y - r * (2 + fl)); g.fill();
      }
      return function (g, g2, S, dt) {
        g.fillStyle = '#0A100F'; g.fillRect(0, 0, W, H);
        for (let i = 0; i < 5; i++) { g.fillStyle = 'rgba(140,170,160,0.035)'; const y = 260 + i * 110 + Math.sin(S.t * 0.2 + i) * 20; g.beginPath(); g.ellipse((S.t * (6 + i * 2) + i * 140) % (W + 300) - 150, y, 180, 26, 0, 0, 6.283); g.fill(); }
        const t = S.talk, body = 1 - t;
        splitT -= dt; if (splitT <= 0) { split = split > 0.5 ? 0 : 1; splitT = split ? 2 + rnd() * 2 : 6 + rnd() * 8; }
        const sp = (S.talk > 0 || S.sleepy > 0.5) ? 0 : split;
        S._sp = lerp(S._sp || 0, sp, clamp(dt * 2, 0, 1));
        g.save(); g.globalCompositeOperation = 'lighter';
        if (body > 0.01) {
          const a = body * (1 - S.sleepy * 0.6) * (0.85 + S.alert * 0.3);
          const tr = spineOf(10, 9);
          for (let i = 1; i < tr.length; i++) { g.fillStyle = 'rgba(' + C + ',' + (0.12 * (1 - i / 10) * a).toFixed(3) + ')'; g.beginPath(); g.arc(tr[i].x, tr[i].y, 4 * (1 - i / 12), 0, 6.283); g.fill(); }
          const r = 7 * (1 - S.sleepy * 0.3);
          if (S._sp > 0.02) { for (let k = 0; k < 3; k++) { const an = S.t * 1.4 + k * 2.09; flame(g, S.x + Math.cos(an) * 30 * S._sp, S.y + Math.sin(an) * 22 * S._sp, r * 0.7, a, S.t, k * 2); } }
          else flame(g, S.x, S.y, r, a, S.t, 0);
          if (S._sp < 0.3 && S.sleepy < 0.6) { g.globalCompositeOperation = 'source-over'; g.fillStyle = 'rgba(10,30,28,' + (0.7 * S.blink * (1 - S._sp * 3)).toFixed(3) + ')'; let ea = S.look ? Math.atan2(S.look.y - S.y, S.look.x - S.x) : S.hd; for (const sd of [-1, 1]) { g.beginPath(); g.arc(S.x + Math.cos(ea) * 1.5 + sd * 2.6, S.y - 2 + Math.sin(ea) * 1.5, 1.1, 0, 6.283); g.fill(); } g.globalCompositeOperation = 'lighter'; }
        }
        if (t > 0.01) {
          g.globalAlpha = t; flame(g, 195, 400, 64, 1, S.t, 0);
          g.globalCompositeOperation = 'source-over';
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          g.fillStyle = 'rgba(10,30,28,0.85)';
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(195 + sd * 26 + lx, 360, 9, 13 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth; g.beginPath(); g.ellipse(195, 410, 12 + m * 4, 3 + m * 14, 0, 0, 6.283); g.fill();
        }
        g.restore(); g.globalAlpha = 1;
      };
'''

SK['clockwork'] = r'''
      let dist = 0, tick = 0, key = 0;
      const BRASS = '#B8893F', COPPER = '#8A5A33', STEEL = '#8C8F91', DARK = '#1A1410';
      function gear(g, x, y, r, teeth, a, col) {
        g.save(); g.translate(x, y); g.rotate(a); g.fillStyle = col; g.beginPath();
        for (let i = 0; i < teeth * 2; i++) { const rr = i % 2 ? r : r * 0.78, aa = i / (teeth * 2) * 6.283; g.lineTo(Math.cos(aa) * rr, Math.sin(aa) * rr); }
        g.closePath(); g.fill(); g.fillStyle = DARK; g.beginPath(); g.arc(0, 0, r * 0.28, 0, 6.283); g.fill(); g.restore();
      }
      return function (g, g2, S, dt) {
        g.fillStyle = '#1C1612'; g.fillRect(0, 0, W, H);
        g.strokeStyle = 'rgba(184,137,63,0.06)'; g.lineWidth = 1; for (let x = 0; x < W; x += 26) { g.beginPath(); g.moveTo(x, 0); g.lineTo(x, H); g.stroke(); } for (let y = 0; y < H; y += 26) { g.beginPath(); g.moveTo(0, y); g.lineTo(W, y); g.stroke(); }
        const t = S.talk, body = 1 - t, moving = S.speed > 6 ? 1 : 0;
        dist += S.speed * dt; tick += dt; const step = Math.floor(tick * (S.sleepy > 0.5 ? 1 : 4)) / (S.sleepy > 0.5 ? 1 : 4); key += dt * (moving ? 3 : 0.5);
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          g.strokeStyle = STEEL; g.lineWidth = 1.6; g.lineCap = 'butt';
          const ph = Math.floor(dist * 0.25) % 2;
          for (const s of [-1, 1]) for (let k = 0; k < 3; k++) { const up = (k + (s > 0 ? 1 : 0) + ph) % 2; const bx = s * 9, by = -6 + k * 8, ang = (-0.7 + k * 0.7) + (moving ? (up ? 0.25 : -0.25) : 0); const kx = bx + s * Math.cos(ang) * 11, ky = by + Math.sin(ang) * 11; g.beginPath(); g.moveTo(bx, by); g.lineTo(kx, ky); g.lineTo(kx + s * 4, ky + (k - 1) * 5); g.stroke(); g.fillStyle = BRASS; g.beginPath(); g.arc(kx, ky, 1.3, 0, 6.283); g.fill(); }
          g.fillStyle = COPPER; g.beginPath(); g.ellipse(0, -14, 7, 5, 0, 0, 6.283); g.fill();
          g.fillStyle = S.blink > 0.5 && S.sleepy < 0.6 ? '#F2C76B' : '#5A4022'; for (const s of [-1, 1]) { g.beginPath(); g.arc(s * 3.5, -16, 1.6, 0, 6.283); g.fill(); }
          g.fillStyle = BRASS; g.beginPath(); g.ellipse(0, 3, 11, 14, 0, 0, 6.283); g.fill();
          const open = 0.25 + S.alert * 0.3;
          gear(g, -2, 2, 5.5, 8, step * 0.8, '#D9B062'); gear(g, 4, 8, 3.6, 6, -step * 1.2, '#A6783A');
          g.fillStyle = BRASS; for (const s of [-1, 1]) { g.save(); g.translate(s * 0.5, -9); g.rotate(s * open * 0.4); g.beginPath(); g.ellipse(s * 5.5, 12, 5.8, 13, 0, 0, 6.283); g.fill(); g.strokeStyle = 'rgba(40,25,10,0.6)'; g.lineWidth = 0.8; g.beginPath(); g.arc(s * 5.5, 12, 3, 0, 6.283); g.stroke(); g.restore(); }
          g.save(); g.translate(0, 18); g.rotate(key); g.strokeStyle = STEEL; g.lineWidth = 1.6; g.beginPath(); g.moveTo(-5, 0); g.lineTo(5, 0); g.stroke(); g.fillStyle = STEEL; for (const s of [-1, 1]) { g.beginPath(); g.arc(s * 5, 0, 2, 0, 6.283); g.fill(); } g.restore();
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.fillStyle = BRASS; g.beginPath(); g.arc(0, 0, 130, 0, 6.283); g.fill();
          g.strokeStyle = COPPER; g.lineWidth = 6; g.beginPath(); g.arc(0, 0, 122, 0, 6.283); g.stroke();
          for (let i = 0; i < 12; i++) { const a = i / 12 * 6.283; g.strokeStyle = 'rgba(40,25,10,0.5)'; g.lineWidth = 3; g.beginPath(); g.moveTo(Math.cos(a) * 106, Math.sin(a) * 106); g.lineTo(Math.cos(a) * 116, Math.sin(a) * 116); g.stroke(); }
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const s of [-1, 1]) { g.fillStyle = STEEL; g.beginPath(); g.arc(s * 46, -24, 24, 0, 6.283); g.fill(); g.fillStyle = DARK; g.beginPath(); g.arc(s * 46, -24, 18, 0, 6.283); g.fill(); g.fillStyle = '#F2C76B'; g.beginPath(); g.ellipse(s * 46 + lx, -24, 8, 8 * S.blink, 0, 0, 6.283); g.fill(); g.strokeStyle = 'rgba(242,199,107,0.4)'; g.lineWidth = 1.5; g.beginPath(); g.arc(s * 46, -24, 13, 0, 6.283); g.stroke(); }
          const m = S.mouth, mh = 8 + m * 26;
          g.fillStyle = DARK; g.fillRect(-48, 52 - mh / 2, 96, mh);
          gear(g, -26, 52, 10 + m * 4, 10, S.t * 4, '#D9B062'); gear(g, 0, 52, 9 + m * 3, 9, -S.t * 4.4, '#A6783A'); gear(g, 26, 52, 10 + m * 4, 10, S.t * 4, '#D9B062');
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['storm'] = r'''
      const puffs = []; for (let i = 0; i < 7; i++) puffs.push({ ox: (i - 3) * 9 + (rnd() - 0.5) * 6, oy: (rnd() - 0.5) * 8 - Math.abs(i - 3) * -1.5, r: 12 + rnd() * 8 - Math.abs(i - 3) * 1.5, ph: rnd() * 6.283 });
      const drops = []; let flash = 0, bolt = null;
      return function (g, g2, S, dt) {
        const bg = g.createLinearGradient(0, 0, 0, H); bg.addColorStop(0, '#C3CBD4'); bg.addColorStop(1, '#AEB8C3'); g.fillStyle = bg; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t, mist = S.sleepy;
        if ((S.pokeT > 0.97 || (S.alert > 0.95)) && flash <= 0) { flash = 1; bolt = []; let x = 0, y = 10; for (let k = 0; k < 6; k++) { x += (rnd() - 0.5) * 14; y += 8 + rnd() * 6; bolt.push({ x, y }); } }
        if (t > 0.5 && S.mouth > 0.8 && flash <= 0 && rnd() < 0.05) { flash = 0.6; bolt = null; }
        flash = Math.max(0, flash - dt * 3);
        if (flash > 0) { g.fillStyle = 'rgba(255,255,255,' + (flash * 0.25).toFixed(3) + ')'; g.fillRect(0, 0, W, H); }
        const cx = lerp(S.x, 195, t), cy = lerp(S.y, 360, t), sc = lerp(1, 4.2, t);
        if (body > 0.2 && mist < 0.5 && rnd() < dt * (6 + S.alert * 20)) drops.push({ x: cx + (rnd() - 0.5) * 50, y: cy + 14, v: 160 + rnd() * 80 });
        g.strokeStyle = 'rgba(80,95,115,0.45)'; g.lineWidth = 1.2;
        for (let i = drops.length - 1; i >= 0; i--) { const d = drops[i]; d.y += d.v * dt; if (d.y > cy + 140 || d.y > H) { drops.splice(i, 1); continue; } g.beginPath(); g.moveTo(d.x, d.y); g.lineTo(d.x - 1, d.y + 7); g.stroke(); }
        if (bolt && flash > 0.3 && t < 0.5) { g.strokeStyle = 'rgba(255,250,220,' + flash.toFixed(3) + ')'; g.lineWidth = 2; g.beginPath(); g.moveTo(cx, cy + 6); for (const p of bolt) g.lineTo(cx + p.x, cy + p.y); g.stroke(); }
        for (const pf of puffs) {
          const wob = Math.sin(S.t * 1.1 + pf.ph) * 1.5;
          const px = cx + pf.ox * sc * (1 + mist * 0.8), py = cy + (pf.oy + wob) * sc * (1 - mist * 0.4), r = pf.r * sc * (1 - mist * 0.35);
          const inner = flash > 0 ? flash * 0.6 : 0;
          const gr = g.createRadialGradient(px, py - r * 0.4, r * 0.2, px, py, r);
          gr.addColorStop(0, 'rgba(' + Math.round(lerp(110, 250, inner)) + ',' + Math.round(lerp(122, 245, inner)) + ',' + Math.round(lerp(140, 220, inner)) + ',' + (0.95 * (1 - mist * 0.6)).toFixed(3) + ')');
          gr.addColorStop(1, 'rgba(70,82,100,' + (0.9 * (1 - mist * 0.6)).toFixed(3) + ')');
          g.fillStyle = gr; g.beginPath(); g.arc(px, py, r, 0, 6.283); g.fill();
        }
        if (mist < 0.6) {
          let ea = S.look ? Math.atan2(S.look.y - cy, S.look.x - cx) : S.hd;
          const es = lerp(1, 4, t), ex = cx + Math.cos(ea) * 3 * (1 - t), ey = cy + lerp(-2, -10, t);
          g.fillStyle = 'rgba(235,240,250,' + (0.9 * S.blink).toFixed(3) + ')';
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(ex + sd * 8 * es, ey, 2.2 * es, 3 * es * S.blink, 0, 0, 6.283); g.fill(); }
          if (t > 0.05) { g.globalAlpha = t; g.fillStyle = 'rgba(40,48,60,0.9)'; g.beginPath(); g.ellipse(cx, cy + 34, 16 + S.mouth * 6, 3 + S.mouth * 14, 0, 0, 6.283); g.fill(); g.globalAlpha = 1; }
        }
      };
'''
