SK = {}

SPINE = r'''
      function spineOf(n, gap) {
        const pts = [{ x: S.x, y: S.y }]; let acc = 0;
        for (let i = S.hist.length - 1; i > 0 && pts.length < n; i--) {
          const a = S.hist[i], b = S.hist[i - 1]; acc += Math.hypot(a.x - b.x, a.y - b.y);
          if (acc >= gap) { pts.push({ x: b.x, y: b.y }); acc = 0; }
        }
        while (pts.length < n) { const l = pts[pts.length - 1], p = pts[pts.length - 2] || { x: l.x + Math.cos(S.hd), y: l.y + Math.sin(S.hd) }; const dx = l.x - p.x, dy = l.y - p.y, d = Math.hypot(dx, dy) || 1; pts.push({ x: l.x + dx / d * gap, y: l.y + dy / d * gap }); }
        return pts;
      }
      function curlTo(pts, amt, r0, dr, da) {
        if (amt <= 0.001) return pts;
        return pts.map((p, i) => { const a = S.hd + Math.PI + i * da, r = r0 + i * dr; return { x: lerp(p.x, S.x + Math.cos(a) * r, amt), y: lerp(p.y, S.y + Math.sin(a) * r, amt) }; });
      }
      function normals(pts) {
        return pts.map((p, i) => { const a = pts[Math.max(0, i - 1)], b = pts[Math.min(pts.length - 1, i + 1)]; const dx = b.x - a.x, dy = b.y - a.y, d = Math.hypot(dx, dy) || 1; return { x: -dy / d, y: dx / d }; });
      }
      let facing = 1;
      function face() { if (Math.abs(S.vx) > 8) facing = S.vx > 0 ? 1 : -1; return facing; }
'''

SK['koi'] = SPINE + r'''
      const ripples = []; let rippleT = 0;
      return function (g, g2, S, dt) {
        const bg = g.createLinearGradient(0, 0, 0, H); bg.addColorStop(0, '#0D2026'); bg.addColorStop(1, '#081418');
        g.fillStyle = bg; g.fillRect(0, 0, W, H);
        rippleT -= dt;
        if ((S.speed > 20 && rippleT <= 0) || S.pokeT > 0.97) { ripples.push({ x: S.x, y: S.y, r: 6, a: 0.22 }); rippleT = 0.9; }
        if (S.look && S.lookT > 2.75) ripples.push({ x: S.look.x, y: S.look.y, r: 4, a: 0.35 });
        g.lineWidth = 1;
        for (let i = ripples.length - 1; i >= 0; i--) { const r = ripples[i]; r.r += dt * 34; r.a -= dt * 0.09; if (r.a <= 0) { ripples.splice(i, 1); continue; } g.strokeStyle = 'rgba(220,240,240,' + r.a.toFixed(3) + ')'; g.beginPath(); g.arc(r.x, r.y, r.r, 0, 6.283); g.stroke(); }
        const t = S.talk, body = 1 - t;
        if (body > 0.01) {
          const n = 15; let pts = spineOf(n, 5.2);
          const sw = 1.5 + Math.min(1, S.speed / 70) * 4;
          const nm0 = normals(pts);
          pts = pts.map((p, i) => { const k = i / n, s = Math.sin(S.t * (S.sleepy > 0.5 ? 2 : 6) - i * 0.55) * sw * k; return { x: p.x + nm0[i].x * s, y: p.y + nm0[i].y * s }; });
          const nm = normals(pts);
          const wd = (i) => 11 * Math.pow(Math.sin(Math.PI * (i + 1.2) / (n + 1.4)), 0.75) * (i < 3 ? 0.75 + i * 0.09 : 1);
          g.globalAlpha = body;
          // fins
          g.fillStyle = 'rgba(240,236,226,0.45)';
          for (const sd of [-1, 1]) { const p = pts[4], q = nm[4]; const fs = Math.sin(S.t * 3 + sd) * 0.3; g.beginPath(); g.ellipse(p.x + q.x * sd * 14, p.y + q.y * sd * 14, 9, 4, Math.atan2(q.y, q.x) * 1 + sd * (0.6 + fs), 0, 6.283); g.fill(); }
          const tl = pts[n - 1], tn = nm[n - 1], tsw = Math.sin(S.t * 6 - n * 0.55) * 6;
          g.beginPath(); g.moveTo(pts[n - 3].x, pts[n - 3].y);
          g.quadraticCurveTo(tl.x + tn.x * (12 + tsw), tl.y + tn.y * (12 + tsw), tl.x + (tl.x - pts[n - 3].x) * 0.9 + tn.x * 10, tl.y + (tl.y - pts[n - 3].y) * 0.9 + tn.y * 10);
          g.lineTo(tl.x + (tl.x - pts[n - 3].x) * 0.9 - tn.x * 10, tl.y + (tl.y - pts[n - 3].y) * 0.9 - tn.y * 10);
          g.quadraticCurveTo(tl.x - tn.x * (12 - tsw), tl.y - tn.y * (12 - tsw), pts[n - 3].x, pts[n - 3].y); g.fill();
          // body
          const path = () => { g.beginPath(); for (let i = 0; i < n; i++) { const w = wd(i); const x = pts[i].x + nm[i].x * w, y = pts[i].y + nm[i].y * w; if (i === 0) g.moveTo(x, y); else g.lineTo(x, y); } for (let i = n - 1; i >= 0; i--) { const w = wd(i); g.lineTo(pts[i].x - nm[i].x * w, pts[i].y - nm[i].y * w); } g.closePath(); };
          path(); g.fillStyle = '#EEEAE1'; g.fill();
          g.save(); path(); g.clip(); g.fillStyle = '#D4522A';
          for (const [i, r, o] of [[1.4, 7, 0], [6, 8, 3], [9.5, 6, -4]]) { const k = Math.floor(i), p = pts[k], q = nm[k]; g.beginPath(); g.ellipse(p.x + q.x * o, p.y + q.y * o, r * 1.3, r, Math.atan2(q.y, q.x) + 1.571, 0, 6.283); g.fill(); }
          g.restore();
          g.fillStyle = '#0D2026';
          for (const sd of [-1, 1]) { const p = pts[1], q = nm[1]; g.beginPath(); g.arc(p.x + q.x * sd * 6, p.y + q.y * sd * 6, S.blink < 0.5 ? 0.6 : 1.5, 0, 6.283); g.fill(); }
          g.globalAlpha = 1;
        }
        if (t > 0.01) {
          g.globalAlpha = t; const cx = 195, cy = 370;
          g.fillStyle = '#EEEAE1'; g.beginPath(); g.ellipse(cx, cy, 118, 128, 0, 0, 6.283); g.fill();
          g.fillStyle = '#D4522A'; g.beginPath(); g.arc(cx, cy - 74, 30, 0, 6.283); g.fill();
          let lx = 0, ly = 0; if (S.look) { const a = Math.atan2(S.look.y - cy, S.look.x - cx); lx = Math.cos(a) * 3; ly = Math.sin(a) * 3; }
          for (const sd of [-1, 1]) { g.fillStyle = '#0D2026'; g.beginPath(); g.ellipse(cx + sd * 50 + lx, cy - 14 + ly, 9, 9 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth; g.fillStyle = '#B8A48F'; g.beginPath(); g.ellipse(cx, cy + 50, 17 + m * 5, 7 + m * 17, 0, 0, 6.283); g.fill();
          g.fillStyle = '#0D2026'; g.beginPath(); g.ellipse(cx, cy + 50, 11 + m * 4, 3 + m * 13, 0, 0, 6.283); g.fill();
          g.globalAlpha = 1;
        }
      };
'''

SK['moth'] = r'''
      let flapP = 0, dust = [];
      function wings(g, sx, spread, fore, hind, eye) {
        for (const s of [-1, 1]) {
          g.save(); g.scale(s * sx, 1);
          g.fillStyle = hind; g.beginPath(); g.moveTo(1, 2); g.quadraticCurveTo(36, 2, 40, 26); g.quadraticCurveTo(20, 40, 2, 16); g.closePath(); g.fill();
          g.fillStyle = fore; g.beginPath(); g.moveTo(1, -6); g.quadraticCurveTo(28, -36, 58, -22); g.quadraticCurveTo(52, 4, 4, 5); g.closePath(); g.fill();
          g.strokeStyle = 'rgba(60,44,34,0.35)'; g.lineWidth = 1;
          for (const k of [0.35, 0.6, 0.82]) { g.beginPath(); g.moveTo(8 + k * 10, -10 + k * 12); g.quadraticCurveTo(26 * k + 14, -30 * k + 6, 52 * k + 4, -20 * k + 2); g.stroke(); }
          if (eye) { g.fillStyle = '#E8DCC6'; g.beginPath(); g.arc(26, 20, 6.5, 0, 6.283); g.fill(); g.fillStyle = '#33271F'; g.beginPath(); g.arc(26, 20, 4.2, 0, 6.283); g.fill(); g.fillStyle = '#E8DCC6'; g.beginPath(); g.arc(27.2, 18.8, 1.1, 0, 6.283); g.fill(); }
          g.restore();
        }
      }
      return function (g, g2, S, dt) {
        const bg = g.createRadialGradient(195, 300, 40, 195, 420, 620); bg.addColorStop(0, '#2A2630'); bg.addColorStop(1, '#141217');
        g.fillStyle = bg; g.fillRect(0, 0, W, H);
        if (S.look) { const lg = g.createRadialGradient(S.look.x, S.look.y, 0, S.look.x, S.look.y, 110); lg.addColorStop(0, 'rgba(255,236,200,' + (0.18 * S.lookT / 2.8).toFixed(3) + ')'); lg.addColorStop(1, 'rgba(255,236,200,0)'); g.fillStyle = lg; g.fillRect(0, 0, W, H); }
        const moving = S.speed > 12 ? 1 : 0;
        flapP += dt * (moving ? 26 : 1.4);
        const sx = moving ? 0.35 + 0.65 * Math.abs(Math.cos(flapP)) : 0.94 + 0.06 * Math.sin(flapP);
        const t = S.talk, body = 1 - t;
        if (moving && Math.random() < dt * 8) dust.push({ x: S.x, y: S.y, a: 0.5 });
        for (let i = dust.length - 1; i >= 0; i--) { const d = dust[i]; d.y += dt * 12; d.a -= dt * 0.5; if (d.a <= 0) { dust.splice(i, 1); continue; } g.fillStyle = 'rgba(220,205,180,' + d.a.toFixed(2) + ')'; g.fillRect(d.x, d.y, 1.2, 1.2); }
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          const sc = 0.62 * (1 - S.sleepy * 0.1); g.scale(sc, sc);
          wings(g, sx, 1, '#CBBBA5', '#B39E86', true);
          g.fillStyle = '#7E6B58'; g.beginPath(); g.ellipse(0, 4, 4.5, 15, 0, 0, 6.283); g.fill();
          g.fillStyle = '#9C8770'; g.beginPath(); g.ellipse(0, -9, 5, 5, 0, 0, 6.283); g.fill();
          g.strokeStyle = '#A8927A'; g.lineWidth = 1.4;
          for (const s of [-1, 1]) { g.beginPath(); g.moveTo(s * 2, -13); g.quadraticCurveTo(s * 10, -26, s * 16, -28); g.stroke(); for (let k = 0; k < 5; k++) { const u = 0.3 + k * 0.15; g.beginPath(); g.moveTo(s * (2 + u * 13), -13 - u * 14); g.lineTo(s * (5 + u * 13), -16 - u * 13); g.stroke(); } }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 380); g.scale(3.1, 3.1);
          wings(g, 1, 1, 'rgba(203,187,165,0.92)', 'rgba(179,158,134,0.92)', false);
          g.fillStyle = '#8A7662'; g.beginPath(); g.ellipse(0, 6, 7, 20, 0, 0, 6.283); g.fill();
          g.restore();
          g.globalAlpha = t; const cx = 195, cy = 370;
          let lx = 0; if (S.look) lx = clamp((S.look.x - cx) / 60, -3, 3);
          for (const sd of [-1, 1]) {
            g.fillStyle = '#EBDFC9'; g.beginPath(); g.ellipse(cx + sd * 60, cy + 4, 20, 20 * S.blink, 0, 0, 6.283); g.fill();
            g.fillStyle = '#2E231C'; g.beginPath(); g.ellipse(cx + sd * 60 + lx, cy + 4, 13, 13 * S.blink, 0, 0, 6.283); g.fill();
          }
          g.strokeStyle = '#3A2C23'; g.lineWidth = 3; g.lineCap = 'round';
          const m = S.mouth; g.beginPath(); g.moveTo(cx - 14, cy + 58); g.quadraticCurveTo(cx, cy + 62 + m * 16, cx + 14, cy + 58); g.stroke();
          g.globalAlpha = 1;
        }
      };
'''

SK['raven'] = SPINE + r'''
      let dist = 0, flapP = 0, tilt = 0;
      const INK = '#121214';
      return function (g, g2, S, dt) {
        g.fillStyle = '#D8D7D2'; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t, f = face();
        const flying = S.speed > 70;
        dist += S.speed * dt; flapP += dt * (flying ? 13 : 0);
        tilt = lerp(tilt, flying ? clamp(Math.atan2(S.vy, Math.abs(S.vx)) * 0.6, -0.6, 0.6) : 0, clamp(dt * 5, 0, 1));
        if (body > 0.01) {
          const hop = !flying && S.speed > 8 ? Math.abs(Math.sin(dist * 0.09)) * 7 : 0;
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y - hop); g.scale(f * 1.05, 1.05); g.rotate(tilt * f);
          if (!flying) { g.fillStyle = 'rgba(0,0,0,0.10)'; g.beginPath(); g.ellipse(0, 24 + hop, 18, 3, 0, 0, 6.283); g.fill(); }
          g.fillStyle = INK; g.strokeStyle = INK;
          g.beginPath(); g.moveTo(-16, 2); g.lineTo(-40, 4); g.lineTo(-37, 12); g.closePath(); g.fill();
          g.beginPath(); g.ellipse(0, 0, 22, 13, -0.15, 0, 6.283); g.fill();
          if (!flying) { g.lineWidth = 2; const st = S.speed > 8 ? Math.sin(dist * 0.18) * 4 : 0; g.beginPath(); g.moveTo(-2, 10); g.lineTo(-4 + st, 24); g.moveTo(4, 10); g.lineTo(3 - st, 24); g.stroke(); }
          const tuck = S.sleepy;
          let hx = lerp(20, 13, tuck), hy = lerp(-11, -4, tuck), ha = 0;
          if (S.look) { ha = clamp(Math.atan2(S.look.y - S.y, (S.look.x - S.x) * f) * 0.5, -0.5, 0.5); }
          g.save(); g.translate(hx, hy); g.rotate(ha + (S.pose === 'sniff' ? Math.sin(S.t * 9) * 0.25 : 0));
          g.beginPath(); g.arc(0, 0, 9.5, 0, 6.283); g.fill();
          const open = S.pokeT > 0.3 ? 0.25 : 0;
          g.beginPath(); g.moveTo(6, -4); g.lineTo(22, -1 + open * 4); g.lineTo(7, 2); g.closePath(); g.fill();
          g.beginPath(); g.moveTo(7, 2); g.lineTo(19, 3 + open * 14); g.lineTo(6, 5); g.closePath(); g.fill();
          if (tuck < 0.6 && S.blink > 0.5) { g.fillStyle = '#C9C8C2'; g.beginPath(); g.arc(3, -2.5, 1.7, 0, 6.283); g.fill(); }
          g.restore();
          if (flying) {
            const fl = Math.sin(flapP);
            for (const back of [1, 0]) {
              g.fillStyle = back ? '#2A2A2D' : INK;
              const k = back ? -0.8 : 1;
              g.beginPath(); g.moveTo(6, -6); g.quadraticCurveTo(-4, -8 - 26 * fl * k, -30, -12 - 34 * fl * k); g.lineTo(-34, -6 - 30 * fl * k); g.lineTo(-26, -2 - 22 * fl * k); g.quadraticCurveTo(-14, 0, -8, 2); g.closePath(); g.fill();
            }
          } else { g.fillStyle = '#26262A'; g.beginPath(); g.ellipse(-4, -2, 16, 7, -0.2, 0, 6.283); g.fill(); }
          g.restore();
        }
        if (t > 0.01) {
          g.globalAlpha = t; const cx = 195, cy = 360;
          g.fillStyle = INK;
          g.beginPath(); g.moveTo(cx - 110, cy + 40);
          for (let i = 0; i <= 12; i++) { const a = Math.PI + i / 12 * Math.PI, r = 118 + (i % 2) * 10; g.lineTo(cx + Math.cos(a) * r, cy + 10 + Math.sin(a) * r); }
          g.quadraticCurveTo(cx + 116, cy + 120, cx, cy + 150); g.quadraticCurveTo(cx - 116, cy + 120, cx - 110, cy + 40); g.fill();
          let lx = 0, ly = 0; if (S.look) { const a = Math.atan2(S.look.y - cy, S.look.x - cx); lx = Math.cos(a) * 3; ly = Math.sin(a) * 2; }
          for (const sd of [-1, 1]) { g.fillStyle = '#E4E3DD'; g.beginPath(); g.ellipse(cx + sd * 42 + lx, cy - 18 + ly, 8, 8 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth;
          g.fillStyle = '#36363B'; g.beginPath(); g.moveTo(cx - 13, cy + 22 + m * 4); g.lineTo(cx + 13, cy + 22 + m * 4); g.lineTo(cx, cy + 62 + m * 26); g.closePath(); g.fill();
          g.fillStyle = '#2B2B30'; g.beginPath(); g.moveTo(cx - 24, cy + 6); g.lineTo(cx + 24, cy + 6); g.lineTo(cx, cy + 58 - m * 6); g.closePath(); g.fill();
          g.globalAlpha = 1;
        }
      };
'''

SK['jelly'] = r'''
      let pulse = 0;
      function bell(g, w, h, glow) {
        g.beginPath(); g.moveTo(-w, 0);
        g.bezierCurveTo(-w, -h * 1.35, w, -h * 1.35, w, 0);
        for (let i = 8; i >= 0; i--) { const x = -w + (i / 8) * 2 * w; g.lineTo(x, (i % 2) * 3); }
        g.closePath();
        const gr = g.createRadialGradient(0, -h * 0.5, 0, 0, -h * 0.4, w * 1.2);
        gr.addColorStop(0, 'rgba(190,225,255,' + (0.42 * glow).toFixed(3) + ')'); gr.addColorStop(1, 'rgba(120,170,255,' + (0.07 * glow).toFixed(3) + ')');
        g.fillStyle = gr; g.fill();
        g.strokeStyle = 'rgba(200,230,255,' + (0.7 * glow).toFixed(3) + ')'; g.lineWidth = 1.2; g.stroke();
      }
      return function (g, g2, S, dt) {
        g.fillStyle = '#040A16'; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(160,200,255,0.05)'; for (let i = 0; i < 40; i++) { const x = (i * 97.3 + S.t * 3) % W, y = (i * 211.7 + S.t * (4 + i % 5)) % H; g.fillRect(x, H - y, 1.2, 1.2); }
        const t = S.talk, body = 1 - t;
        pulse += dt * (S.sleepy > 0.5 ? 1.1 : 2.4 + S.speed * 0.02);
        const p = 0.5 + 0.5 * Math.sin(pulse);
        const glow = 1 - S.sleepy * 0.5 + S.alert * 0.4;
        g.save(); g.shadowColor = 'rgba(140,200,255,0.7)'; g.shadowBlur = 14 * glow;
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          const w = 24 * (1 + 0.14 * p), h = 20 * (1 - 0.12 * p);
          const len = 8 + Math.min(1, S.speed / 60) * 3;
          g.strokeStyle = 'rgba(190,220,255,' + (0.45 * glow).toFixed(3) + ')'; g.lineWidth = 0.9;
          for (let j = 0; j < 7; j++) { const bx = -w + (j + 0.5) / 7 * 2 * w; g.beginPath(); g.moveTo(bx, 2); for (let k = 1; k < 14; k++) g.lineTo(bx * (1 - k * 0.02) + Math.sin(S.t * 2 + k * 0.55 + j) * k * 0.9, 2 + k * len); g.stroke(); }
          g.strokeStyle = 'rgba(215,170,255,' + (0.55 * glow).toFixed(3) + ')'; g.lineWidth = 2.2;
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 4, 0); for (let k = 1; k < 9; k++) g.lineTo(sd * 4 + Math.sin(S.t * 1.7 + k * 0.8 + sd) * 4, k * len * 0.8); g.stroke(); }
          bell(g, w, h, glow);
          g.strokeStyle = 'rgba(220,170,255,' + (0.5 * glow).toFixed(3) + ')'; g.lineWidth = 1.2;
          for (let k = 0; k < 4; k++) { const a = k / 4 * 6.283 + 0.4; g.beginPath(); g.arc(Math.cos(a) * 7, -h * 0.55 + Math.sin(a) * 3, 3.2, 0, 6.283); g.stroke(); }
          g.restore();
        }
        if (t > 0.01) {
          g.globalAlpha = t; g.save(); g.translate(195, 380);
          const w = 120 * (1 + 0.05 * p), h = 100 * (1 - 0.04 * p);
          g.strokeStyle = 'rgba(190,220,255,0.35)'; g.lineWidth = 1;
          for (let j = 0; j < 11; j++) { const bx = -w + (j + 0.5) / 11 * 2 * w; g.beginPath(); g.moveTo(bx, 2); for (let k = 1; k < 16; k++) g.lineTo(bx + Math.sin(S.t * 1.5 + k * 0.5 + j) * k * 1.4, 2 + k * 18); g.stroke(); }
          bell(g, w, h, 1);
          g.restore();
          g.fillStyle = 'rgba(235,248,255,0.95)'; g.shadowColor = 'rgba(160,220,255,0.9)'; g.shadowBlur = 16;
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(195 + sd * 38, 330, 8, 10 * S.blink, 0, 0, 6.283); g.fill(); }
          g.strokeStyle = 'rgba(235,248,255,0.9)'; g.lineWidth = 3; g.lineCap = 'round'; const m = S.mouth;
          g.beginPath(); g.moveTo(170, 362); g.quadraticCurveTo(195, 368 + m * 22, 220, 362); g.stroke();
          g.globalAlpha = 1;
        }
        g.restore();
      };
'''

SK['scarab'] = r'''
      let dist = 0;
      function shell(g, rx, ry, hd, talk) {
        const sh = Math.sin(hd * 1.3) * 0.25;
        const gr = g.createLinearGradient(-rx, -ry, rx, ry);
        gr.addColorStop(0, '#163F33'); gr.addColorStop(clamp(0.35 + sh, 0.05, 0.9), '#2F8E6A'); gr.addColorStop(clamp(0.55 + sh, 0.1, 0.95), '#C9A54B'); gr.addColorStop(1, '#1A3A30');
        g.fillStyle = gr; g.beginPath(); g.ellipse(0, 0, rx, ry, 0, 0, 6.283); g.fill();
        g.fillStyle = 'rgba(255,255,240,0.16)'; g.beginPath(); g.ellipse(-rx * 0.35, -ry * 0.4, rx * 0.22, ry * 0.35, -0.3, 0, 6.283); g.fill();
        if (!talk) { g.strokeStyle = 'rgba(10,20,16,0.65)'; g.lineWidth = 1; g.beginPath(); g.moveTo(0, -ry); g.lineTo(0, ry); g.stroke(); }
      }
      return function (g, g2, S, dt) {
        g.fillStyle = '#121313'; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(255,255,255,0.025)'; for (let y = 0; y < H; y += 6) g.fillRect(0, y, W, 1);
        const t = S.talk, body = 1 - t, moving = S.speed > 6 ? 1 : 0;
        dist += S.speed * dt; const ph = dist * 0.22;
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          const tuck = S.sleepy;
          g.strokeStyle = '#4A514C'; g.lineWidth = 1.8; g.lineCap = 'round';
          for (const s of [-1, 1]) for (let k = 0; k < 3; k++) {
            const sw = Math.sin(ph + (k % 2 ? Math.PI : 0) + (s > 0 ? Math.PI : 0)) * 0.38 * moving;
            const base = (-0.9 + k * 0.85) + sw; const L = (11 + (k === 2 ? 3 : 0)) * (1 - tuck * 0.6);
            const bx = s * 8, by = -6 + k * 8;
            const kx = bx + s * Math.cos(base) * L, ky = by + Math.sin(base) * L;
            g.beginPath(); g.moveTo(bx, by); g.lineTo(kx, ky); g.lineTo(kx + s * 5 * (1 - tuck), ky + (k - 1) * 6); g.stroke();
          }
          let ha = 0; if (S.look) { ha = Math.atan2(S.look.y - S.y, S.look.x - S.x) - S.hd; while (ha > Math.PI) ha -= 6.283; while (ha < -Math.PI) ha += 6.283; ha = clamp(ha, -0.5, 0.5); }
          g.save(); g.translate(0, -15); g.rotate(ha);
          g.fillStyle = '#1D2421'; g.beginPath(); g.ellipse(0, -4, 6, 5, 0, 0, 6.283); g.fill();
          g.strokeStyle = '#7C6B35'; g.lineWidth = 1.4; const mo = S.pokeT > 0.2 ? 3 : 0;
          for (const s of [-1, 1]) { g.beginPath(); g.moveTo(s * 2.5, -8); g.quadraticCurveTo(s * (6 + mo), -12, s * (2 - mo * 0.3), -15); g.stroke(); g.beginPath(); g.moveTo(s * 4, -7); g.lineTo(s * 9, -13); g.stroke(); g.fillStyle = '#7C6B35'; g.beginPath(); g.arc(s * 9.5, -13.5, 1.5, 0, 6.283); g.fill(); }
          g.restore();
          g.fillStyle = '#1E2A25'; g.beginPath(); g.ellipse(0, -10, 8.5, 5.5, 0, 0, 6.283); g.fill();
          g.translate(0, 4); shell(g, 10, 13, S.hd, false);
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.strokeStyle = '#7C6B35'; g.lineWidth = 6; g.lineCap = 'round'; const m = S.mouth;
          for (const s of [-1, 1]) { g.beginPath(); g.moveTo(s * 10, 104); g.quadraticCurveTo(s * (26 + m * 20), 120, s * (8 + m * 14), 146); g.stroke(); }
          shell(g, 100, 122, 0.4 + S.t * 0.2, true);
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const s of [-1, 1]) { g.fillStyle = '#0E1311'; g.beginPath(); g.ellipse(s * 38 + lx, -26, 13, 17 * S.blink, 0, 0, 6.283); g.fill(); g.fillStyle = 'rgba(255,255,240,0.5)'; g.beginPath(); g.arc(s * 38 + lx - 4, -32, 2.6 * S.blink, 0, 6.283); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['dragon'] = SPINE + r'''
      const GOLD = '#D9B45E', EMBER = '#C2412D';
      return function (g, g2, S, dt) {
        const bg = g.createRadialGradient(195, 420, 50, 195, 420, 640); bg.addColorStop(0, '#2B1213'); bg.addColorStop(1, '#170909');
        g.fillStyle = bg; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t;
        if (body > 0.01) {
          const n = 34; let pts = spineOf(n, 7);
          const nm0 = normals(pts), amp = 2 + Math.min(1, S.speed / 60) * 5;
          pts = pts.map((p, i) => { const s = Math.sin(S.t * 3.6 - i * 0.42) * amp * (i / n) * (1 - S.sleepy); return { x: p.x + nm0[i].x * s, y: p.y + nm0[i].y * s }; });
          pts = curlTo(pts, S.sleepy, 10, 1.25, 0.42);
          const nm = normals(pts), wd = (i) => 7.5 * (1 - i / n) + 1;
          g.globalAlpha = body; g.strokeStyle = GOLD; g.lineWidth = 1.3; g.lineJoin = 'round';
          for (const sd of [-1, 1]) { g.beginPath(); for (let i = 1; i < n; i++) { const x = pts[i].x + nm[i].x * wd(i) * sd, y = pts[i].y + nm[i].y * wd(i) * sd; if (i === 1) g.moveTo(x, y); else g.lineTo(x, y); } g.stroke(); }
          g.lineWidth = 1;
          for (let i = 2; i < n - 1; i += 2) { const p = pts[i], q = nm[i], b = pts[i + 1], w = wd(i) * 0.7; g.beginPath(); g.moveTo(p.x + q.x * w, p.y + q.y * w); g.lineTo(b.x, b.y); g.lineTo(p.x - q.x * w, p.y - q.y * w); g.stroke(); }
          for (const li of [6, 17]) { const p = pts[li], q = nm[li]; for (const sd of [-1, 1]) { const st = Math.sin(S.t * 6 + li + sd) * 3 * Math.min(1, S.speed / 40); const kx = p.x + q.x * sd * (wd(li) + 8), ky = p.y + q.y * sd * (wd(li) + 8); g.beginPath(); g.moveTo(p.x + q.x * sd * wd(li), p.y + q.y * sd * wd(li)); g.lineTo(kx + st, ky + st); g.stroke(); for (const c of [-0.5, 0, 0.5]) { g.beginPath(); g.moveTo(kx + st, ky + st); g.lineTo(kx + st + Math.cos(Math.atan2(q.y * sd, q.x * sd) + c) * 4, ky + st + Math.sin(Math.atan2(q.y * sd, q.x * sd) + c) * 4); g.stroke(); } } }
          const hd = Math.atan2(pts[0].y - pts[2].y, pts[0].x - pts[2].x), h = pts[0];
          g.save(); g.translate(h.x, h.y); g.rotate(hd);
          g.fillStyle = '#2B1213'; g.lineWidth = 1.4;
          g.beginPath(); g.moveTo(16, 0); g.lineTo(6, -8); g.lineTo(-6, -9); g.lineTo(-10, 0); g.lineTo(-6, 9); g.lineTo(6, 8); g.closePath(); g.fill(); g.stroke();
          g.beginPath(); g.moveTo(-6, -8); g.lineTo(-17, -13); g.moveTo(-6, 8); g.lineTo(-17, 13); g.stroke();
          g.strokeStyle = 'rgba(217,180,94,0.75)'; g.lineWidth = 1;
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(10, sd * 5); for (let k = 1; k <= 10; k++) g.lineTo(10 - k * 4.5, sd * (6 + k * 2.2) + Math.sin(S.t * 3 + k * 0.6 + sd) * k * 0.9); g.stroke(); }
          g.fillStyle = S.blink < 0.5 || S.sleepy > 0.6 ? GOLD : EMBER;
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(2, sd * 4.5, 2.2, S.blink < 0.5 || S.sleepy > 0.6 ? 0.5 : 1.4, 0, 0, 6.283); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
        if (t > 0.01) {
          g.globalAlpha = t; const cx = 195, cy = 370;
          g.save(); g.translate(cx, cy); g.rotate(S.t * 0.15);
          g.strokeStyle = GOLD; g.lineWidth = 1.3;
          for (const r of [150, 168]) { g.beginPath(); g.arc(0, 0, r, 0, 6.283); g.stroke(); }
          for (let i = 0; i < 48; i++) { const a = i / 48 * 6.283, a2 = a + 0.07; g.beginPath(); g.moveTo(Math.cos(a) * 152, Math.sin(a) * 152); g.lineTo(Math.cos(a2) * 159, Math.sin(a2) * 159); g.lineTo(Math.cos(a) * 166, Math.sin(a) * 166); g.stroke(); }
          g.restore();
          for (const sd of [-1, 1]) {
            g.fillStyle = GOLD; g.beginPath(); g.ellipse(cx + sd * 50, cy - 26, 22, 11 * S.blink, sd * 0.22, 0, 6.283); g.fill();
            let lx = 0; if (S.look) lx = clamp((S.look.x - cx) / 40, -5, 5);
            g.fillStyle = EMBER; g.beginPath(); g.ellipse(cx + sd * 50 + lx, cy - 26, 2.6, 9 * S.blink, 0, 0, 6.283); g.fill();
          }
          g.strokeStyle = GOLD; g.lineWidth = 2.2; g.lineCap = 'round'; const m = S.mouth;
          g.beginPath(); g.moveTo(cx - 46, cy + 46); g.quadraticCurveTo(cx, cy + 50 + m * 28, cx + 46, cy + 46); g.stroke();
          g.beginPath(); g.moveTo(cx - 46, cy + 46); g.quadraticCurveTo(cx, cy + 44 - m * 4, cx + 46, cy + 46); g.stroke();
          g.lineWidth = 1;
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(cx + sd * 30, cy + 20); for (let k = 1; k <= 14; k++) g.lineTo(cx + sd * (30 + k * 7), cy + 20 + k * 6 + Math.sin(S.t * 2 + k * 0.5) * k * 1.2); g.stroke(); }
          g.globalAlpha = 1;
        }
      };
'''

SK['kitsune'] = SPINE + r'''
      const TAILS = 3 + Math.floor(rnd() * 7);
      const embers = []; let dist = 0;
      const glow = (a) => 'rgba(255,222,170,' + a.toFixed(3) + ')';
      return function (g, g2, S, dt) {
        g.fillStyle = '#0D0F1E'; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t, f = face(), moving = S.speed > 10 ? 1 : 0;
        dist += S.speed * dt;
        g.save(); g.shadowColor = 'rgba(255,200,130,0.85)'; g.shadowBlur = 16;
        if (body > 0.01) {
          g.globalAlpha = body;
          const n = 16, pts0 = spineOf(n, 6);
          for (let k = 0; k < TAILS; k++) {
            const spread = (k - (TAILS - 1) / 2) * 0.35;
            let pts = pts0.map((p, i) => ({ x: p.x, y: p.y }));
            const nm = normals(pts);
            pts = pts.map((p, i) => { const s = (spread * i * 2.2) + Math.sin(S.t * 3 - i * 0.4 + k) * i * 0.5; return { x: p.x + nm[i].x * s - f * 12 * (1 - i / n) * 0, y: p.y + nm[i].y * s }; });
            pts = curlTo(pts, S.sleepy, 10 + k * 2, 0.9, 0.38 + k * 0.03);
            for (let i = 3; i < n - 1; i++) { const a = pts[i], b = pts[i + 1], u = i / n; g.strokeStyle = glow(0.55 * (1 - u) + 0.1); g.lineWidth = 9 * Math.sin(Math.PI * (u - 0.1)) + 0.8; g.lineCap = 'round'; g.beginPath(); g.moveTo(a.x, a.y); g.lineTo(b.x, b.y); g.stroke(); }
            const tip = pts[n - 1]; if (Math.random() < dt * 3) embers.push({ x: tip.x, y: tip.y, a: 0.8, vx: (Math.random() - 0.5) * 10, vy: -12 - Math.random() * 14 });
          }
          g.save(); g.translate(S.x, S.y); g.scale(f, 1);
          const curl = S.sleepy; const gait = moving ? Math.sin(dist * 0.16) : 0;
          g.fillStyle = glow(0.9);
          g.beginPath(); g.ellipse(-2, lerp(0, 3, curl), lerp(20, 13, curl), lerp(9, 11, curl), 0, 0, 6.283); g.fill();
          if (curl < 0.7) {
            g.strokeStyle = glow(0.9); g.lineWidth = 3; g.lineCap = 'round';
            for (const [x, ph] of [[-14, 0], [-10, Math.PI], [10, Math.PI], [14, 0]]) { const sw = gait * Math.cos(ph) * 7; g.beginPath(); g.moveTo(x, 4); g.lineTo(x + sw, 18 - Math.abs(sw) * 0.2); g.stroke(); }
          }
          let ha = 0; if (S.look) ha = clamp(Math.atan2(S.look.y - S.y, (S.look.x - S.x) * f) * 0.4, -0.4, 0.4);
          g.save(); g.translate(lerp(20, 12, curl), lerp(-8, 2, curl)); g.rotate(ha);
          g.fillStyle = glow(0.95);
          g.beginPath(); g.moveTo(-6, -4); g.lineTo(-3, -17); g.lineTo(2, -6); g.lineTo(5, -16); g.lineTo(8, -4); g.lineTo(17, 1); g.lineTo(6, 6); g.lineTo(-7, 4); g.closePath(); g.fill();
          g.shadowBlur = 0; g.fillStyle = '#0D0F1E';
          if (curl < 0.6 && S.blink > 0.5) { g.beginPath(); g.ellipse(5, -1, 2.2, 1, -0.3, 0, 6.283); g.fill(); } else { g.fillRect(3, -1.2, 4, 0.9); }
          g.restore(); g.restore();
        }
        g.shadowBlur = 8;
        for (let i = embers.length - 1; i >= 0; i--) { const e = embers[i]; e.x += e.vx * dt; e.y += e.vy * dt; e.a -= dt * 0.7; if (e.a <= 0) { embers.splice(i, 1); continue; } g.fillStyle = glow(e.a); g.fillRect(e.x, e.y, 1.6, 1.6); }
        if (t > 0.01) {
          g.globalAlpha = t; const cx = 195, cy = 370; g.shadowBlur = 22;
          for (let k = 0; k < TAILS; k++) { const a = -Math.PI / 2 + (k - (TAILS - 1) / 2) * (2.4 / Math.max(1, TAILS - 1)) + Math.sin(S.t * 1.2 + k) * 0.05; g.strokeStyle = glow(0.35); g.lineWidth = 22; g.lineCap = 'round'; g.beginPath(); g.moveTo(cx, cy + 20); g.quadraticCurveTo(cx + Math.cos(a) * 120 + Math.sin(S.t + k) * 12, cy + 20 + Math.sin(a) * 120, cx + Math.cos(a) * 210, cy + 20 + Math.sin(a) * 210); g.stroke(); }
          g.fillStyle = glow(0.95);
          g.beginPath(); g.moveTo(cx - 96, cy - 120); g.lineTo(cx - 40, cy - 70); g.lineTo(cx + 40, cy - 70); g.lineTo(cx + 96, cy - 120); g.lineTo(cx + 92, cy - 20); g.quadraticCurveTo(cx + 60, cy + 60, cx, cy + 96); g.quadraticCurveTo(cx - 60, cy + 60, cx - 92, cy - 20); g.closePath(); g.fill();
          g.shadowBlur = 0; g.fillStyle = '#0D0F1E';
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(cx + sd * 40, cy - 14, 15, 5 * S.blink, sd * 0.35, 0, 6.283); g.fill(); }
          const m = S.mouth; g.beginPath(); g.ellipse(cx, cy + 50, 10 + m * 4, 1.5 + m * 9, 0, 0, 6.283); g.fill();
          g.globalAlpha = 1;
        }
        g.restore();
      };
'''

SK['abyss'] = SPINE + r'''
      const LIGHT = '110,242,218';
      return function (g, g2, S, dt) {
        g.fillStyle = '#010305'; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t;
        const dim = 1 - S.sleepy * 0.8;
        if (body > 0.01) {
          const n = 40; let pts = spineOf(n, 7);
          const nm0 = normals(pts), amp = 1.5 + Math.min(1, S.speed / 60) * 4;
          pts = pts.map((p, i) => { const s = Math.sin(S.t * 2.2 - i * 0.3) * amp * (i / n); return { x: p.x + nm0[i].x * s, y: p.y + nm0[i].y * s }; });
          const nm = normals(pts), wd = (i) => 15 * Math.pow(Math.sin(Math.PI * (i + 2) / (n + 2)), 0.7);
          g.globalAlpha = body;
          g.beginPath(); for (let i = 0; i < n; i++) { const x = pts[i].x + nm[i].x * wd(i), y = pts[i].y + nm[i].y * wd(i); if (i === 0) g.moveTo(x, y); else g.lineTo(x, y); } for (let i = n - 1; i >= 0; i--) g.lineTo(pts[i].x - nm[i].x * wd(i), pts[i].y - nm[i].y * wd(i)); g.closePath();
          g.fillStyle = 'rgba(16,34,38,0.55)'; g.fill();
          g.save(); g.shadowColor = 'rgba(' + LIGHT + ',0.9)'; g.shadowBlur = 8;
          for (let i = 2; i < n - 2; i += 2) { const wave = 0.5 + 0.5 * Math.sin(S.t * 3 - i * 0.35); const a = (0.15 + 0.7 * wave) * dim * (1 - i / n * 0.5); g.fillStyle = 'rgba(' + LIGHT + ',' + a.toFixed(3) + ')'; for (const sd of [-1, 1]) { g.beginPath(); g.arc(pts[i].x + nm[i].x * wd(i) * 0.75 * sd, pts[i].y + nm[i].y * wd(i) * 0.75 * sd, 1.6, 0, 6.283); g.fill(); } }
          const h = pts[0], hd = Math.atan2(pts[0].y - pts[2].y, pts[0].x - pts[2].x);
          let la = hd; if (S.look) la = Math.atan2(S.look.y - h.y, S.look.x - h.x);
          const bob = Math.sin(S.t * 1.8) * 4;
          const lx = h.x + Math.cos(la) * (34 + S.alert * 10) + bob, ly = h.y + Math.sin(la) * (34 + S.alert * 10) - 18 + bob;
          g.strokeStyle = 'rgba(' + LIGHT + ',' + (0.25 * dim).toFixed(3) + ')'; g.lineWidth = 1; g.shadowBlur = 0;
          g.beginPath(); g.moveTo(h.x + Math.cos(hd) * 6, h.y + Math.sin(hd) * 6); g.quadraticCurveTo(h.x + Math.cos(hd) * 10, h.y - 26, lx, ly); g.stroke();
          const lg = g.createRadialGradient(lx, ly, 0, lx, ly, 40); lg.addColorStop(0, 'rgba(' + LIGHT + ',' + (0.35 * dim).toFixed(3) + ')'); lg.addColorStop(1, 'rgba(' + LIGHT + ',0)'); g.fillStyle = lg; g.fillRect(lx - 40, ly - 40, 80, 80);
          g.shadowBlur = 14; g.fillStyle = 'rgba(220,255,248,' + (0.95 * dim).toFixed(3) + ')'; g.beginPath(); g.arc(lx, ly, 3.2, 0, 6.283); g.fill();
          if (S.alert > 0.2 || S.look) { g.shadowBlur = 6; g.fillStyle = 'rgba(200,250,240,' + (0.7 * Math.max(S.alert, 0.4) * S.blink).toFixed(3) + ')'; for (const sd of [-1, 1]) { g.beginPath(); g.arc(h.x + nm[0].x * 6 * sd, h.y + nm[0].y * 6 * sd, 1.8, 0, 6.283); g.fill(); } }
          g.restore(); g.globalAlpha = 1;
        }
        if (t > 0.01) {
          g.globalAlpha = t; const cx = 195, cy = 380;
          const lx = cx + Math.sin(S.t * 0.9) * 10, ly = 210 + Math.sin(S.t * 1.6) * 6;
          const lg = g.createRadialGradient(lx, ly, 0, lx, ly + 120, 320); lg.addColorStop(0, 'rgba(' + LIGHT + ',0.20)'); lg.addColorStop(1, 'rgba(' + LIGHT + ',0)'); g.fillStyle = lg; g.fillRect(0, 0, W, H);
          g.strokeStyle = 'rgba(' + LIGHT + ',0.3)'; g.lineWidth = 1; g.beginPath(); g.moveTo(cx, cy - 70); g.quadraticCurveTo(cx - 20, ly - 30, lx, ly); g.stroke();
          g.save(); g.shadowColor = 'rgba(' + LIGHT + ',0.9)'; g.shadowBlur = 18; g.fillStyle = 'rgba(220,255,248,0.95)'; g.beginPath(); g.arc(lx, ly, 6, 0, 6.283); g.fill();
          let px = 0; if (S.look) px = clamp((S.look.x - cx) / 50, -5, 5);
          for (const sd of [-1, 1]) { g.shadowBlur = 10; g.fillStyle = 'rgba(200,250,240,0.85)'; g.beginPath(); g.ellipse(cx + sd * 54, cy - 14, 20, 13 * S.blink, sd * -0.1, 0, 6.283); g.fill(); g.shadowBlur = 0; g.fillStyle = '#010305'; g.beginPath(); g.ellipse(cx + sd * 54 + px, cy - 14, 6, 9 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth; g.shadowBlur = 8; g.fillStyle = 'rgba(' + LIGHT + ',0.85)';
          for (let i = 0; i <= 12; i++) { const u = i / 12, x = cx - 80 + u * 160, arc = Math.sin(Math.PI * u); g.beginPath(); g.arc(x, cy + 54 - arc * 6, 2, 0, 6.283); g.fill(); g.beginPath(); g.arc(x, cy + 58 + arc * (6 + m * 34), 2, 0, 6.283); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
      };
'''
