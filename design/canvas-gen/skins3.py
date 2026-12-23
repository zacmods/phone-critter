from skins2 import SPINE
SK = {}

SK['owl'] = SPINE + r'''
      let flapP = 0, turn = 0, wink = 0;
      const BODY = '#857967', DISC = '#CDC2B0', BAR = 'rgba(60,50,40,0.35)', EYE = '#E7A83A';
      function owlFace(g, R, turn, open, blinkL, blinkR, beakOpen, look) {
        g.fillStyle = DISC; g.beginPath(); g.ellipse(turn * R * 0.25, 0, R * 1.0 * (1 - Math.abs(turn) * 0.25), R * 0.85, 0, 0, 6.283); g.fill();
        g.strokeStyle = 'rgba(90,75,60,0.4)'; g.lineWidth = Math.max(1, R * 0.03); g.beginPath(); g.moveTo(turn * R * 0.25, -R * 0.75); g.lineTo(turn * R * 0.25, -R * 0.1); g.stroke();
        for (const sd of [-1, 1]) {
          const ex = turn * R * 0.3 + sd * R * 0.42 * (1 - Math.abs(turn) * 0.3), ey = -R * 0.05, er = R * 0.3 * (sd === Math.sign(turn) ? 1 : 1 - Math.abs(turn) * 0.25);
          const b = sd < 0 ? blinkL : blinkR;
          g.fillStyle = '#2A231C'; g.beginPath(); g.arc(ex, ey, er * 1.12, 0, 6.283); g.fill();
          g.fillStyle = EYE; g.beginPath(); g.ellipse(ex, ey, er, er * open * b, 0, 0, 6.283); g.fill();
          if (open * b > 0.25) { g.fillStyle = '#0E0B08'; g.beginPath(); g.arc(ex + look.x * er * 0.25, ey + look.y * er * 0.2, er * 0.52, 0, 6.283); g.fill(); g.fillStyle = 'rgba(255,250,235,0.8)'; g.beginPath(); g.arc(ex - er * 0.25, ey - er * 0.3, er * 0.13, 0, 6.283); g.fill(); }
          g.fillStyle = BODY; g.beginPath(); g.ellipse(ex, ey - er * (0.2 + (1 - open * b) * 0.9), er * 1.15, er * (1 - open * b) * 0.95 + 0.01, 0, Math.PI, 6.283); g.fill();
        }
        const bx = turn * R * 0.35;
        g.fillStyle = '#5A4A36'; g.beginPath(); g.moveTo(bx - R * 0.09, R * 0.18); g.lineTo(bx + R * 0.09, R * 0.18); g.lineTo(bx, R * 0.38 - beakOpen * R * 0.05); g.closePath(); g.fill();
        if (beakOpen > 0.05) { g.fillStyle = '#3B2E20'; g.beginPath(); g.moveTo(bx - R * 0.06, R * 0.26 + beakOpen * R * 0.05); g.lineTo(bx + R * 0.06, R * 0.26 + beakOpen * R * 0.05); g.lineTo(bx, R * 0.36 + beakOpen * R * 0.2); g.closePath(); g.fill(); }
      }
      return function (g, g2, S, dt) {
        const bg = g.createLinearGradient(0, 0, 0, H); bg.addColorStop(0, '#1B2028'); bg.addColorStop(1, '#101318');
        g.fillStyle = bg; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(230,235,255,0.6)'; for (let i = 0; i < 24; i++) g.fillRect((i * 131.7) % W, (i * 71.3) % 600 + 160, 1, 1);
        const t = S.talk, body = 1 - t, flying = S.speed > 60;
        flapP += dt * (flying ? 9 : 0);
        let want = 0; if (S.look) want = clamp((S.look.x - S.x) / 120, -1, 1); else if (Math.abs(S.vx) > 10) want = clamp(S.vx / 90, -0.8, 0.8);
        turn = lerp(turn, want, clamp(dt * 7, 0, 1));
        wink = S.sleepy > 0.6 ? (Math.sin(S.t * 0.4) > 0.92 ? 1 : 0) : 0;
        let look = { x: 0, y: 0 }; if (S.look) { const a = Math.atan2(S.look.y - S.y, S.look.x - S.x); look = { x: Math.cos(a), y: Math.sin(a) }; }
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y + Math.sin(S.t * 2) * (flying ? 3 : 0.8));
          const R = 22;
          if (flying) {
            const fl = Math.sin(flapP);
            g.fillStyle = '#6E6354';
            for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 10, -4); g.quadraticCurveTo(sd * 40, -10 - fl * 26, sd * 64, -2 - fl * 34); g.quadraticCurveTo(sd * 44, 10 - fl * 8, sd * 12, 14); g.closePath(); g.fill(); g.strokeStyle = BAR; g.lineWidth = 1; for (let k = 1; k < 4; k++) { g.beginPath(); g.moveTo(sd * (14 + k * 10), 8 - fl * k * 3); g.lineTo(sd * (20 + k * 11), -4 - fl * (6 + k * 7)); g.stroke(); } }
          }
          g.fillStyle = BODY; g.beginPath(); g.ellipse(0, 10, R * 0.95, R * 1.25, 0, 0, 6.283); g.fill();
          g.strokeStyle = BAR; g.lineWidth = 1;
          for (let k = 0; k < 4; k++) { g.beginPath(); g.moveTo(-10 + k * 1.5, 14 + k * 6); g.quadraticCurveTo(0, 17 + k * 6, 10 - k * 1.5, 14 + k * 6); g.stroke(); }
          g.fillStyle = BODY; g.beginPath(); g.ellipse(0, -14, R * 0.95, R * 0.8, 0, 0, 6.283); g.fill();
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 12 + turn * 5, -26); g.lineTo(sd * 18 + turn * 5, -38); g.lineTo(sd * 5 + turn * 5, -28); g.closePath(); g.fill(); }
          g.translate(0, -12);
          const open = 1 - S.sleepy * 0.85;
          owlFace(g, R * 0.8, turn, open, S.blink * (wink ? 1 / Math.max(open, 0.2) : 1), S.blink, S.pokeT > 0.4 ? 0.6 : 0, look);
          if (!flying) { g.strokeStyle = '#4A3F33'; g.lineWidth = 2; for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 6, 40); g.lineTo(sd * 6, 46); g.moveTo(sd * 6, 46); g.lineTo(sd * 9, 49); g.moveTo(sd * 6, 46); g.lineTo(sd * 3, 49); g.stroke(); } }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.fillStyle = BODY; g.beginPath(); g.ellipse(0, 0, 150, 140, 0, 0, 6.283); g.fill();
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 80, -110); g.lineTo(sd * 120, -170); g.lineTo(sd * 40, -120); g.closePath(); g.fill(); }
          owlFace(g, 118, turn * 0.4, 1, S.blink, S.blink, S.mouth, look);
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['manta'] = SPINE + r'''
      return function (g, g2, S, dt) {
        g.fillStyle = '#062230'; g.fillRect(0, 0, W, H);
        g.strokeStyle = 'rgba(160,220,235,0.05)'; g.lineWidth = 2;
        for (let i = 0; i < 9; i++) { g.beginPath(); for (let x = 0; x <= W; x += 15) { const y = i * 100 + 40 + Math.sin(x * 0.03 + S.t * 0.8 + i) * 14 + Math.sin(x * 0.07 - S.t * 0.5) * 6; if (x === 0) g.moveTo(x, y); else g.lineTo(x, y); } g.stroke(); }
        const t = S.talk, body = 1 - t;
        const flap = Math.sin(S.t * (S.sleepy > 0.5 ? 0.8 : 1.8 + S.speed * 0.012));
        if (body > 0.01) {
          g.save(); g.globalAlpha = body;
          g.fillStyle = 'rgba(0,0,0,0.25)'; g.beginPath(); g.ellipse(S.x + 14, S.y + 22, 40, 26, S.hd, 0, 6.283); g.fill();
          g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          const span = 52 * (1 - S.sleepy * 0.1), tipY = 6 + flap * 10;
          g.fillStyle = '#132E3A';
          g.beginPath(); g.moveTo(0, -24);
          g.quadraticCurveTo(span * 0.5, -22, span, tipY - 4); g.quadraticCurveTo(span * 0.65, tipY + 10, 10, 22);
          g.lineTo(-10, 22); g.quadraticCurveTo(-span * 0.65, tipY + 10, -span, tipY - 4); g.quadraticCurveTo(-span * 0.5, -22, 0, -24); g.fill();
          g.fillStyle = 'rgba(214,228,230,0.75)';
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 6, -14); g.quadraticCurveTo(sd * 22, -12, sd * 30, -2 + flap * 4); g.quadraticCurveTo(sd * 18, -4, sd * 8, -6); g.closePath(); g.fill(); }
          g.fillStyle = '#132E3A';
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(sd * 8, -27, 3, 7, sd * 0.3, 0, 6.283); g.fill(); }
          g.strokeStyle = '#132E3A'; g.lineWidth = 1.5; g.beginPath(); g.moveTo(0, 22); g.quadraticCurveTo(Math.sin(S.t * 2) * 6, 40, Math.sin(S.t * 2 - 1) * 4, 56); g.stroke();
          g.fillStyle = 'rgba(214,228,230,0.9)'; for (const sd of [-1, 1]) { g.beginPath(); g.arc(sd * 13, -18, S.blink < 0.5 ? 0.5 : 1.4, 0, 6.283); g.fill(); }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 380);
          const fl = Math.sin(S.t * 1.2) * 8;
          g.fillStyle = '#DCE6E8';
          g.beginPath(); g.moveTo(-170, -10 + fl); g.quadraticCurveTo(-100, -90, 0, -80); g.quadraticCurveTo(100, -90, 170, -10 + fl); g.quadraticCurveTo(100, 70, 0, 90); g.quadraticCurveTo(-100, 70, -170, -10 + fl); g.fill();
          g.strokeStyle = 'rgba(20,46,58,0.35)'; g.lineWidth = 2;
          for (const sd of [-1, 1]) for (let k = 0; k < 5; k++) { g.beginPath(); g.moveTo(sd * (40 + k * 12), 30 + k * 4); g.quadraticCurveTo(sd * (46 + k * 12), 46 + k * 4, sd * (40 + k * 12), 60 + k * 2); g.stroke(); }
          g.fillStyle = '#132E3A';
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 30, -78); g.quadraticCurveTo(sd * 60, -130 - S.mouth * 10, sd * 26, -150); g.quadraticCurveTo(sd * 44, -120, sd * 16, -82); g.closePath(); g.fill(); }
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 60, -3, 3);
          for (const sd of [-1, 1]) { g.beginPath(); g.ellipse(sd * 72 + lx, -40, 7, 7 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth; g.fillStyle = '#0B1F28';
          const mw = 66, mh = 6 + m * 34; g.beginPath(); g.roundRect ? g.roundRect(-mw / 2, -14 - mh / 2, mw, mh, 8) : g.rect(-mw / 2, -14 - mh / 2, mw, mh); g.fill();
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['octopus'] = SPINE + r'''
      let hue = 0;
      return function (g, g2, S, dt) {
        g.fillStyle = '#10191B'; g.fillRect(0, 0, W, H);
        g.fillStyle = 'rgba(200,190,170,0.04)'; for (let i = 0; i < 70; i++) { const x = (i * 53.1) % W, y = (i * 97.7) % H; g.beginPath(); g.arc(x, y, 2 + (i % 4), 0, 6.283); g.fill(); }
        const t = S.talk, body = 1 - t, moving = Math.min(1, S.speed / 50);
        const flush = clamp(S.alert + (S.pose === 'sniff' ? 0.4 : 0), 0, 1), hide = S.sleepy;
        const col = (a) => { const r = lerp(lerp(178, 214, flush), 38, hide * 0.75), gg = lerp(lerp(104, 72, flush), 52, hide * 0.75), b = lerp(lerp(84, 58, flush), 54, hide * 0.75); return 'rgba(' + r.toFixed(0) + ',' + gg.toFixed(0) + ',' + b.toFixed(0) + ',' + a + ')'; };
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y);
          for (let j = 0; j < 8; j++) {
            const spreadA = S.hd + Math.PI + (j - 3.5) * lerp(0.75, 0.16, moving);
            g.strokeStyle = col(0.95); g.lineCap = 'round';
            let px = 0, py = 0, a = spreadA; const segs = 12, L = lerp(5, 6.5, moving);
            const pts = [{ x: 0, y: 0 }];
            for (let k = 1; k <= segs; k++) { a += Math.sin(S.t * 2.2 + j * 1.3 + k * 0.5) * 0.18 * (1 - moving * 0.5) + (k > segs - 4 ? (j % 2 ? 0.35 : -0.35) * (1 - moving) : 0); px += Math.cos(a) * L; py += Math.sin(a) * L; pts.push({ x: px, y: py }); }
            for (let k = 0; k < segs; k++) { g.lineWidth = 7 * (1 - k / segs) + 0.8; g.beginPath(); g.moveTo(pts[k].x, pts[k].y); g.lineTo(pts[k + 1].x, pts[k + 1].y); g.stroke(); }
            g.fillStyle = 'rgba(240,215,195,' + (0.5 * (1 - hide * 0.8)).toFixed(2) + ')'; for (let k = 2; k < segs - 2; k += 2) { g.beginPath(); g.arc(pts[k].x, pts[k].y, 1.1, 0, 6.283); g.fill(); }
          }
          g.rotate(S.hd + Math.PI / 2);
          const pulse = 1 + Math.sin(S.t * 2.5) * 0.04;
          g.fillStyle = col(1); g.beginPath(); g.ellipse(0, -10, 14 * pulse, 20 / pulse, 0, 0, 6.283); g.fill();
          g.fillStyle = col(1); g.globalAlpha = body * 0.5; g.fillStyle = 'rgba(255,230,210,0.25)'; g.beginPath(); g.ellipse(-4, -18, 4, 7, -0.3, 0, 6.283); g.fill(); g.globalAlpha = body;
          let la = 0; if (S.look) la = clamp(Math.atan2(S.look.y - S.y, S.look.x - S.x) - S.hd, -0.6, 0.6);
          for (const sd of [-1, 1]) {
            g.fillStyle = '#E8D9B8'; g.beginPath(); g.arc(sd * 10, 2, 4.2, 0, 6.283); g.fill();
            g.fillStyle = '#121416'; g.beginPath(); g.ellipse(sd * 10 + la * 1.5, 2, 2.8, S.blink < 0.5 || hide > 0.6 ? 0.4 : 1.1, 0, 0, 6.283); g.fill();
          }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 360);
          g.strokeStyle = col(0.9); g.lineCap = 'round';
          for (let j = 0; j < 8; j++) { let a = Math.PI * 0.12 + j / 7 * Math.PI * 0.76, x = Math.cos(a) * 70, y = 60 + Math.sin(a) * 30; for (let k = 0; k < 12; k++) { const na = a + Math.sin(S.t * 1.5 + j + k * 0.4) * 0.12 + (k > 7 ? (j < 4 ? 0.4 : -0.4) : 0); const nx = x + Math.cos(na) * 14, ny = y + Math.sin(na) * 14; g.lineWidth = 18 * (1 - k / 12) + 2; g.beginPath(); g.moveTo(x, y); g.lineTo(nx, ny); g.stroke(); x = nx; y = ny; a = na; } }
          g.fillStyle = col(1); g.beginPath(); g.ellipse(0, -40, 110, 130, 0, 0, 6.283); g.fill();
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const sd of [-1, 1]) { g.fillStyle = '#E8D9B8'; g.beginPath(); g.arc(sd * 48, 20, 22, 0, 6.283); g.fill(); g.fillStyle = '#121416'; g.beginPath(); g.ellipse(sd * 48 + lx, 20, 15, 5.5 * S.blink, 0, 0, 6.283); g.fill(); }
          const m = S.mouth; g.fillStyle = 'rgba(60,24,20,0.85)'; g.beginPath(); g.ellipse(0, 70, 9 + m * 4, 3 + m * 11, 0, 0, 6.283); g.fill();
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['chameleon'] = SPINE + r'''
      let dist = 0, eyeL = 0, eyeR = 0, eyeRTarget = 0, eyeRT = 0, tongue = 0, mood = 0;
      return function (g, g2, S, dt) {
        g.fillStyle = '#E2E0D8'; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t, f = face(), moving = S.speed > 6 ? 1 : 0;
        dist += S.speed * dt;
        mood = lerp(mood, clamp(S.alert + (S.pose === 'sniff' ? 0.5 : 0), 0, 1), clamp(dt * 2, 0, 1));
        const base = [lerp(96, 64, mood), lerp(130, 150, mood), lerp(86, 150, mood)], band = [lerp(70, 220, mood), lerp(100, 120, mood), lerp(60, 50, mood)];
        const rgb = (c, a) => 'rgba(' + c.map((v) => v.toFixed(0)).join(',') + ',' + a + ')';
        eyeRT -= dt; if (eyeRT <= 0) { eyeRTarget = (rnd() - 0.5) * 2.4; eyeRT = 0.6 + rnd() * 1.6; }
        const lookA = S.look ? Math.atan2(S.look.y - S.y, (S.look.x - S.x) * f) : eyeRTarget * 0.6;
        eyeL = lerp(eyeL, lookA, clamp(dt * 6, 0, 1)); eyeR = lerp(eyeR, eyeRTarget, clamp(dt * 4, 0, 1));
        if (S.pokeT > 0.95) tongue = 1; tongue = Math.max(0, tongue - dt * 2.2);
        if (body > 0.01) {
          const rock = moving ? Math.sin(dist * 0.12) * 0.05 : Math.sin(S.t * 0.9) * 0.015;
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.scale(f * 1.1, 1.1); g.rotate(rock);
          g.strokeStyle = rgb(base, 1); g.lineCap = 'round';
          let tx = -22, ty = 2, ta = Math.PI * 0.95; g.beginPath(); g.moveTo(tx, ty);
          for (let k = 0; k < 14; k++) { ta += 0.32 + (S.sleepy * 0.1); tx += Math.cos(ta) * (4.4 - k * 0.22); ty += Math.sin(ta) * (4.4 - k * 0.22); g.lineTo(tx, ty); }
          g.lineWidth = 3.4; g.stroke();
          g.lineWidth = 3;
          for (const [x, ph] of [[-12, 0], [-8, Math.PI], [9, Math.PI], [13, 0]]) { const sw = moving ? Math.sin(dist * 0.12 + ph) * 5 : 0; g.beginPath(); g.moveTo(x, 6); g.lineTo(x + sw * 0.5 + 3, 13); g.lineTo(x + sw, 19); g.stroke(); }
          g.fillStyle = rgb(base, 1); g.beginPath(); g.moveTo(-24, 4); g.quadraticCurveTo(-20, -16, 4, -14); g.quadraticCurveTo(14, -13, 18, -6); g.quadraticCurveTo(16, 8, -2, 9); g.quadraticCurveTo(-18, 10, -24, 4); g.fill();
          g.fillStyle = rgb(band, 0.85); for (let k = 0; k < 4; k++) { g.beginPath(); g.ellipse(-14 + k * 8, -2, 2.4, 6, 0.2, 0, 6.283); g.fill(); }
          g.strokeStyle = rgb(band, 0.9); g.lineWidth = 1.2; g.beginPath(); g.moveTo(-20, -10); for (let k = 0; k < 8; k++) g.lineTo(-18 + k * 4, -14 - (k % 2) * 2); g.stroke();
          g.fillStyle = rgb(base, 1); g.beginPath(); g.moveTo(12, -12); g.lineTo(20, -20); g.lineTo(32, -4); g.quadraticCurveTo(28, 4, 16, 4); g.closePath(); g.fill();
          if (tongue > 0) { g.strokeStyle = '#C8607A'; g.lineWidth = 2; g.beginPath(); g.moveTo(31, -2); g.lineTo(31 + Math.sin(tongue * Math.PI) * 44, -2); g.stroke(); g.fillStyle = '#C8607A'; g.beginPath(); g.arc(31 + Math.sin(tongue * Math.PI) * 44, -2, 3, 0, 6.283); g.fill(); }
          g.fillStyle = rgb(base, 1); g.beginPath(); g.arc(22, -9, 6, 0, 6.283); g.fill();
          const ea = eyeL; g.fillStyle = '#16140F';
          if (S.blink > 0.5 && S.sleepy < 0.6) { g.beginPath(); g.arc(22 + Math.cos(ea) * 2.6, -9 + Math.sin(ea) * 2.6, 1.8, 0, 6.283); g.fill(); } else g.fillRect(19, -9.5, 6, 1);
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          g.fillStyle = rgb(base, 1);
          g.beginPath(); g.moveTo(0, -170); g.quadraticCurveTo(110, -120, 120, 10); g.quadraticCurveTo(110, 110, 0, 130); g.quadraticCurveTo(-110, 110, -120, 10); g.quadraticCurveTo(-110, -120, 0, -170); g.fill();
          g.strokeStyle = rgb(band, 0.85); g.lineWidth = 3; for (let k = 0; k < 5; k++) { g.beginPath(); g.moveTo(-70 + k * 35, -100 + Math.abs(k - 2) * 18); g.lineTo(-60 + k * 30, -40); g.stroke(); }
          for (const [sd, a] of [[-1, eyeL], [1, eyeR]]) {
            g.fillStyle = rgb(base, 1); g.beginPath(); g.arc(sd * 78, 0, 44, 0, 6.283); g.fill();
            g.strokeStyle = rgb(band, 0.7); g.lineWidth = 2; for (const r of [30, 38]) { g.beginPath(); g.arc(sd * 78, 0, r, 0, 6.283); g.stroke(); }
            g.fillStyle = '#16140F'; g.beginPath(); g.ellipse(sd * 78 + Math.cos(a + (sd > 0 ? 0 : Math.PI)) * 14, Math.sin(a) * 14, 9, 9 * S.blink, 0, 0, 6.283); g.fill();
          }
          const m = S.mouth; g.strokeStyle = '#2E2A20'; g.lineWidth = 3; g.lineCap = 'round';
          g.beginPath(); g.moveTo(-70, 70); g.quadraticCurveTo(0, 96 + m * 22, 70, 70); g.stroke();
          if (m > 0.2) { g.fillStyle = 'rgba(200,96,122,0.8)'; g.beginPath(); g.ellipse(0, 86 + m * 8, 14, 4 + m * 5, 0, 0, 6.283); g.fill(); }
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['hummingbird'] = SPINE + r'''
      let tilt = 0, sip = 0;
      return function (g, g2, S, dt) {
        g.fillStyle = '#121419'; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t, f = face();
        const perched = S.sleepy > 0.5;
        tilt = lerp(tilt, clamp(S.vx * f / 260, -0.15, 0.55) + (S.pose === 'sniff' ? 0.5 : 0), clamp(dt * 8, 0, 1));
        sip = S.pose === 'sniff' ? Math.sin(S.t * 10) * 2 : 0;
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x + sip * f, S.y + Math.sin(S.t * 4) * (perched ? 0 : 1.5)); g.scale(f * 1.15, 1.15); g.rotate(tilt);
          if (!perched) {
            g.fillStyle = 'rgba(190,210,220,0.16)';
            for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(-2, -4); g.quadraticCurveTo(-6, -4 + sd * 30, -22, -2 + sd * 28); g.quadraticCurveTo(-12, -4 + sd * 10, -2, -4); g.fill(); }
            const w = Math.sin(S.t * 70); g.strokeStyle = 'rgba(200,220,230,0.35)'; g.lineWidth = 1; g.beginPath(); g.moveTo(-2, -4); g.lineTo(-18, -4 + w * 26); g.stroke();
          }
          g.fillStyle = '#2E5E4E'; g.beginPath(); g.moveTo(-14, 2); g.lineTo(-26, 6 + (perched ? 6 : 0)); g.lineTo(-24, 10 + (perched ? 6 : 0)); g.lineTo(-12, 5); g.closePath(); g.fill();
          const gr = g.createLinearGradient(-10, -8, 8, 8); gr.addColorStop(0, '#3E8F6E'); gr.addColorStop(1, '#1F4A3D');
          g.fillStyle = gr; g.beginPath(); g.ellipse(-3, 0, 12, 6.5, -0.15, 0, 6.283); g.fill();
          if (perched) { g.fillStyle = '#1F4A3D'; g.beginPath(); g.ellipse(-5, -1, 10, 4, -0.1, 0, 6.283); g.fill(); g.strokeStyle = '#555'; g.lineWidth = 1; g.beginPath(); g.moveTo(-4, 6); g.lineTo(-4, 10); g.stroke(); }
          const sheen = 0.5 + 0.5 * Math.sin(S.t * 2 + S.x * 0.03);
          g.fillStyle = 'rgba(' + (170 + sheen * 70).toFixed(0) + ',30,' + (90 + sheen * 60).toFixed(0) + ',1)';
          g.beginPath(); g.ellipse(6, 2, 4.5, 3.6, 0.3, 0, 6.283); g.fill();
          g.fillStyle = '#2A5A4A'; g.beginPath(); g.arc(8, -3, 5, 0, 6.283); g.fill();
          g.strokeStyle = '#1A1A1A'; g.lineWidth = 1.4; g.beginPath(); g.moveTo(12, -3); g.lineTo(28, -1); g.stroke();
          g.fillStyle = S.blink > 0.5 && !perched ? '#0A0A0A' : '#1F4A3D'; g.beginPath(); g.arc(9, -4, 1.4, 0, 6.283); g.fill();
          if (S.blink > 0.5 && !perched) { g.fillStyle = 'rgba(255,255,255,0.7)'; g.fillRect(9.2, -5, 0.8, 0.8); }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 360);
          const sheen = 0.5 + 0.5 * Math.sin(S.t * 1.5);
          g.fillStyle = 'rgba(' + (170 + sheen * 70).toFixed(0) + ',30,' + (90 + sheen * 60).toFixed(0) + ',1)';
          g.beginPath(); g.moveTo(-110, 40); g.quadraticCurveTo(0, 200, 110, 40); g.quadraticCurveTo(0, 90, -110, 40); g.fill();
          const gr = g.createRadialGradient(-30, -40, 10, 0, 0, 130); gr.addColorStop(0, '#4FA582'); gr.addColorStop(1, '#1F4A3D');
          g.fillStyle = gr; g.beginPath(); g.arc(0, -10, 112, 0, 6.283); g.fill();
          let lx = 0, ly = 0; if (S.look) { const a = Math.atan2(S.look.y - 360, S.look.x - 195); lx = Math.cos(a) * 3; ly = Math.sin(a) * 3; }
          for (const sd of [-1, 1]) { g.fillStyle = '#0A0A0A'; g.beginPath(); g.ellipse(sd * 52 + lx, -30 + ly, 15, 15 * S.blink, 0, 0, 6.283); g.fill(); g.fillStyle = 'rgba(255,255,255,0.75)'; g.beginPath(); g.arc(sd * 52 + lx - 5, -36 + ly, 3 * S.blink, 0, 6.283); g.fill(); }
          const m = S.mouth; g.fillStyle = '#1A1A1A';
          g.beginPath(); g.moveTo(-7, 18); g.lineTo(7, 18); g.lineTo(1.5 + m * 6, 150); g.lineTo(-1.5, 150); g.closePath(); g.fill();
          g.beginPath(); g.moveTo(-6, 26); g.lineTo(-1, 26); g.lineTo(-3 - m * 12, 146); g.lineTo(-5 - m * 12, 146); g.closePath(); g.fill();
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['wolf'] = SPINE + r'''
      let dist = 0, ears = 0;
      const G1 = '#9DA5AF', G2 = '#5E6773', G3 = '#D7DBDF', DARK = '#2A2F37';
      return function (g, g2, S, dt) {
        const bg = g.createLinearGradient(0, 0, 0, H); bg.addColorStop(0, '#171C25'); bg.addColorStop(1, '#0E1117');
        g.fillStyle = bg; g.fillRect(0, 0, W, H);
        const mg = g.createRadialGradient(300, 210, 0, 300, 210, 90); mg.addColorStop(0, 'rgba(230,234,240,0.10)'); mg.addColorStop(1, 'rgba(230,234,240,0)'); g.fillStyle = mg; g.fillRect(200, 110, 200, 200);
        g.fillStyle = 'rgba(232,236,242,0.85)'; g.beginPath(); g.arc(300, 210, 16, 0, 6.283); g.fill();
        const t = S.talk, body = 1 - t, f = face(), moving = S.speed > 8 ? 1 : 0, run = S.speed > 90;
        dist += S.speed * dt; ears = lerp(ears, S.alert > 0.2 || S.look ? 1 : 0, clamp(dt * 6, 0, 1));
        if (body > 0.01) {
          g.save(); g.globalAlpha = body; g.translate(S.x, S.y); g.scale(f * 1.15, 1.15);
          const curl = S.sleepy, ph = dist * (run ? 0.11 : 0.15), bob = moving ? Math.sin(ph * 2) * 1.5 : 0;
          if (curl > 0.5) {
            g.fillStyle = G2; g.beginPath(); g.ellipse(0, 6, 26, 13, 0, 0, 6.283); g.fill();
            g.fillStyle = G1; g.beginPath(); g.ellipse(4, 3, 20, 9, 0, 0, 6.283); g.fill();
            g.fillStyle = G3; g.beginPath(); g.moveTo(-26, 8); g.quadraticCurveTo(-10, 20, 14, 14); g.quadraticCurveTo(-6, 12, -26, 8); g.fill();
            g.fillStyle = G1; g.beginPath(); g.ellipse(18, 6, 9, 7, 0, 0, 6.283); g.fill(); g.beginPath(); g.moveTo(22, 2); g.lineTo(30, 8); g.lineTo(22, 10); g.fill();
            g.fillStyle = DARK; g.fillRect(17, 5, 4, 0.9);
          } else {
            g.strokeStyle = G2; g.lineWidth = 3.4; g.lineCap = 'round';
            const legs = [[-14, 0], [-10, Math.PI * (run ? 0.15 : 1)], [12, Math.PI], [16, run ? Math.PI * 1.15 : 0]];
            for (const [x, o] of legs) { const sw = moving ? Math.sin(ph + o) * (run ? 9 : 6) : 0; g.beginPath(); g.moveTo(x, 4 + bob); g.lineTo(x + sw * 0.6, 13); g.lineTo(x + sw, 22); g.stroke(); }
            const wag = Math.sin(S.t * (S.alert > 0.3 ? 8 : 2)) * 0.15;
            g.fillStyle = G2; g.beginPath(); g.moveTo(-20, -4 + bob); g.quadraticCurveTo(-36, -2 + wag * 20, -40, 10 + wag * 10); g.quadraticCurveTo(-30, 6, -20, 3 + bob); g.fill();
            g.fillStyle = G1; g.beginPath(); g.moveTo(-22, -3 + bob); g.quadraticCurveTo(-18, -12 + bob, 6, -12 + bob); g.quadraticCurveTo(18, -12 + bob, 22, -2 + bob); g.quadraticCurveTo(18, 8 + bob, 4, 7 + bob); g.lineTo(-18, 6 + bob); g.closePath(); g.fill();
            g.fillStyle = G2; g.beginPath(); g.moveTo(-18, -9 + bob); g.quadraticCurveTo(0, -15 + bob, 16, -10 + bob); g.lineTo(10, -6 + bob); g.quadraticCurveTo(-4, -9 + bob, -18, -4 + bob); g.closePath(); g.fill();
            let ha = S.look ? clamp(Math.atan2(S.look.y - S.y, (S.look.x - S.x) * f) * 0.4, -0.35, 0.35) : (moving ? 0.15 : -0.05);
            g.save(); g.translate(20, -8 + bob); g.rotate(ha);
            g.fillStyle = G3; g.beginPath(); g.moveTo(-6, 4); g.quadraticCurveTo(4, 12, 10, 4); g.lineTo(0, 0); g.fill();
            g.fillStyle = G1; g.beginPath(); g.moveTo(-6, -6); g.lineTo(4, -8); g.lineTo(18, -2); g.lineTo(19, 2); g.lineTo(8, 5); g.lineTo(-6, 5); g.closePath(); g.fill();
            g.fillStyle = G2; g.beginPath(); g.moveTo(-4, -6); g.lineTo(-2, -16 + (1 - ears) * 6); g.lineTo(3, -7); g.closePath(); g.fill(); g.beginPath(); g.moveTo(1, -7); g.lineTo(4, -15 + (1 - ears) * 6); g.lineTo(7, -6); g.closePath(); g.fill();
            g.fillStyle = DARK; g.beginPath(); g.arc(18.5, 0, 1.6, 0, 6.283); g.fill();
            g.fillStyle = S.blink > 0.5 ? '#E8C46A' : G2; g.beginPath(); g.ellipse(6, -3, 1.8, 1, -0.2, 0, 6.283); g.fill();
            g.restore();
          }
          g.restore();
        }
        if (t > 0.01) {
          g.save(); g.globalAlpha = t; g.translate(195, 370);
          const tri = (pts, c) => { g.fillStyle = c; g.beginPath(); g.moveTo(pts[0], pts[1]); g.lineTo(pts[2], pts[3]); g.lineTo(pts[4], pts[5]); g.closePath(); g.fill(); };
          for (const sd of [-1, 1]) {
            tri([sd * 40, -100, sd * 110, -190, sd * 120, -60], G2); tri([sd * 60, -105, sd * 104, -165, sd * 108, -80], '#3B424C');
            tri([0, -120, sd * 120, -60, sd * 60, 0], G1); tri([sd * 120, -60, sd * 130, 30, sd * 60, 0], G2);
            tri([sd * 60, 0, sd * 130, 30, sd * 70, 90], G1); tri([0, 40, sd * 60, 0, sd * 70, 90], G3);
            tri([0, -120, sd * 60, 0, 0, 40], sd < 0 ? '#AAB2BB' : '#8F98A3');
          }
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 60, -3, 3);
          for (const sd of [-1, 1]) { g.fillStyle = '#E8C46A'; g.beginPath(); g.moveTo(sd * 30 + lx, -30); g.lineTo(sd * 62 + lx, -42 * S.blink - 30 * (1 - S.blink)); g.lineTo(sd * 58 + lx, -22); g.closePath(); g.fill(); g.fillStyle = DARK; g.beginPath(); g.arc(sd * 48 + lx, -30, 3.5 * S.blink, 0, 6.283); g.fill(); }
          tri([-20, 40, 20, 40, 0, 62], DARK);
          const m = S.mouth; g.fillStyle = DARK;
          g.beginPath(); g.moveTo(-34, 82); g.lineTo(0, 74); g.lineTo(34, 82); g.lineTo(0, 88 + m * 30); g.closePath(); g.fill();
          if (m > 0.15) { g.fillStyle = G3; for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(sd * 18, 80); g.lineTo(sd * 13, 80); g.lineTo(sd * 15, 88 + m * 6); g.closePath(); g.fill(); } }
          g.restore(); g.globalAlpha = 1;
        }
      };
'''

SK['phoenix'] = SPINE + r'''
      let flapP = 0; const sparks = [];
      const fire = (k, a) => { const r = 255, gg = lerp(214, 70, k), b = lerp(122, 30, k); return 'rgba(' + r + ',' + gg.toFixed(0) + ',' + b.toFixed(0) + ',' + a.toFixed(3) + ')'; };
      return function (g, g2, S, dt) {
        g.fillStyle = '#130A08'; g.fillRect(0, 0, W, H);
        const t = S.talk, body = 1 - t, ember = S.sleepy;
        flapP += dt * (ember > 0.5 ? 0 : 5 + Math.min(1, S.speed / 80) * 4);
        const heat = 1 - ember * 0.75;
        g.save(); g.globalCompositeOperation = 'lighter';
        if (body > 0.01) {
          g.globalAlpha = body;
          const n = 22, pts = spineOf(n, 7), nm = normals(pts);
          for (let k = 0; k < 3; k++) {
            const off = (k - 1) * 6;
            for (let i = 2; i < n - 1; i++) { const u = i / n, fl = Math.sin(S.t * 9 + i * 0.8 + k * 2) * 3 * u; const a = pts[i], b = pts[i + 1]; g.strokeStyle = fire(u, (0.5 - u * 0.4) * heat); g.lineWidth = (k === 1 ? 6 : 4) * (1 - u) + 1; g.lineCap = 'round'; g.beginPath(); g.moveTo(a.x + nm[i].x * (off * u * 2 + fl), a.y + nm[i].y * (off * u * 2 + fl)); g.lineTo(b.x + nm[i + 1].x * (off * u * 2 + fl), b.y + nm[i + 1].y * (off * u * 2 + fl)); g.stroke(); }
          }
          if (rnd() < dt * 20 * heat) sparks.push({ x: S.x + (rnd() - 0.5) * 16, y: S.y + (rnd() - 0.5) * 16, vx: (rnd() - 0.5) * 20, vy: -10 - rnd() * 30, a: 0.9 });
          g.save(); g.translate(S.x, S.y); g.rotate(S.hd + Math.PI / 2);
          const fl = Math.sin(flapP), span = 46 * (1 - ember * 0.8);
          for (const sd of [-1, 1]) {
            g.fillStyle = fire(0.4, 0.55 * heat);
            g.beginPath(); g.moveTo(sd * 4, -4); g.quadraticCurveTo(sd * span * 0.6, -18 - fl * 14, sd * span, -6 - fl * 22); g.quadraticCurveTo(sd * span * 0.7, 4, sd * 6, 8); g.closePath(); g.fill();
            g.fillStyle = fire(0.1, 0.35 * heat); g.beginPath(); g.moveTo(sd * 4, -2); g.quadraticCurveTo(sd * span * 0.45, -10 - fl * 8, sd * span * 0.7, -4 - fl * 14); g.quadraticCurveTo(sd * span * 0.4, 2, sd * 5, 5); g.closePath(); g.fill();
          }
          const cg = g.createRadialGradient(0, 0, 0, 0, 0, 14); cg.addColorStop(0, fire(0, 0.95 * Math.max(heat, 0.5))); cg.addColorStop(1, fire(0.9, 0));
          g.fillStyle = cg; g.beginPath(); g.ellipse(0, 0, 8, 14, 0, 0, 6.283); g.fill();
          for (let k = -1; k <= 1; k++) { g.strokeStyle = fire(0.3, 0.6 * heat); g.lineWidth = 1.4; g.beginPath(); g.moveTo(k * 2, -12); g.quadraticCurveTo(k * 6, -22 + Math.sin(S.t * 6 + k) * 2, k * 4, -28); g.stroke(); }
          if (S.blink > 0.5 && ember < 0.6) { g.fillStyle = 'rgba(255,255,240,0.95)'; for (const sd of [-1, 1]) { g.beginPath(); g.arc(sd * 3, -8, 1.2, 0, 6.283); g.fill(); } }
          g.restore();
        }
        for (let i = sparks.length - 1; i >= 0; i--) { const s = sparks[i]; s.x += s.vx * dt; s.y += s.vy * dt; s.a -= dt * 0.8; if (s.a <= 0) { sparks.splice(i, 1); continue; } g.fillStyle = fire(1 - s.a, s.a); g.fillRect(s.x, s.y, 1.6, 1.6); }
        if (t > 0.01) {
          g.globalAlpha = t; const cx = 195, cy = 370;
          for (let k = 0; k < 9; k++) { const a = -Math.PI / 2 + (k - 4) * 0.22; g.strokeStyle = fire(k / 9, 0.45); g.lineWidth = 10; g.lineCap = 'round'; g.beginPath(); g.moveTo(cx + Math.cos(a) * 80, cy - 40 + Math.sin(a) * 80); g.quadraticCurveTo(cx + Math.cos(a) * 150 + Math.sin(S.t * 3 + k) * 10, cy - 40 + Math.sin(a) * 150, cx + Math.cos(a) * 210, cy - 40 + Math.sin(a) * 210); g.stroke(); }
          const cg = g.createRadialGradient(cx, cy - 10, 10, cx, cy, 140); cg.addColorStop(0, fire(0.05, 0.9)); cg.addColorStop(0.7, fire(0.5, 0.6)); cg.addColorStop(1, fire(1, 0));
          g.fillStyle = cg; g.beginPath(); g.arc(cx, cy, 140, 0, 6.283); g.fill();
          g.globalCompositeOperation = 'source-over';
          let lx = 0; if (S.look) lx = clamp((S.look.x - cx) / 50, -4, 4);
          for (const sd of [-1, 1]) { g.fillStyle = '#2A0E06'; g.beginPath(); g.ellipse(cx + sd * 44 + lx, cy - 24, 12, 9 * S.blink, sd * 0.25, 0, 6.283); g.fill(); g.fillStyle = 'rgba(255,250,230,0.95)'; g.beginPath(); g.arc(cx + sd * 44 + lx, cy - 24, 3 * S.blink, 0, 6.283); g.fill(); }
          const m = S.mouth; g.fillStyle = '#3A1406';
          g.beginPath(); g.moveTo(cx - 14, cy + 20); g.lineTo(cx + 14, cy + 20); g.lineTo(cx, cy + 50 - m * 6); g.closePath(); g.fill();
          g.fillStyle = '#5A200A'; g.beginPath(); g.moveTo(cx - 9, cy + 30 + m * 6); g.lineTo(cx + 9, cy + 30 + m * 6); g.lineTo(cx, cy + 52 + m * 20); g.closePath(); g.fill();
        }
        g.restore(); g.globalAlpha = 1;
      };
'''

SK['golem'] = SPINE + r'''
      const shards = [];
      for (let i = 0; i < 13; i++) {
        const a = (i / 13) * 6.283 + rnd() * 0.3, r = i === 0 ? 0 : 12 + rnd() * 16;
        const pts = []; const sides = 4 + Math.floor(rnd() * 3), sz = i === 0 ? 14 : 6 + rnd() * 7;
        for (let k = 0; k < sides; k++) { const aa = k / sides * 6.283 + rnd() * 0.5; pts.push({ x: Math.cos(aa) * sz * (0.7 + rnd() * 0.5), y: Math.sin(aa) * sz * (0.7 + rnd() * 0.5) }); }
        const fa = (i - 1) / 12 * 6.283;
        shards.push({ a, r, pts, rot: rnd() * 6.283, spin: (rnd() - 0.5) * 0.6, x: 0, y: 0, ph: rnd() * 6.283, fx: Math.cos(fa) * 110, fy: Math.sin(fa) * 125, tone: 0.8 + rnd() * 0.4 });
      }
      const CORE = '130,210,255';
      return function (g, g2, S, dt) {
        g.fillStyle = '#1C1C1A'; g.fillRect(0, 0, W, H);
        g.strokeStyle = 'rgba(255,255,255,0.03)'; g.lineWidth = 1; for (let i = 0; i < 12; i++) { g.beginPath(); g.moveTo(0, 70 * i + 20); g.lineTo(W, 70 * i + 50); g.stroke(); }
        const t = S.talk, spread = 1 + S.alert * 0.7 + (S.pokeT > 0 ? 0.5 : 0) - S.sleepy * 0.35;
        const glow = clamp(0.5 + S.alert * 0.5 - S.sleepy * 0.4 + t * 0.3, 0.08, 1);
        const cx = lerp(S.x, 195, t), cy = lerp(S.y, 370, t);
        const cg = g.createRadialGradient(cx, cy, 0, cx, cy, lerp(40, 170, t)); cg.addColorStop(0, 'rgba(' + CORE + ',' + (0.4 * glow).toFixed(3) + ')'); cg.addColorStop(1, 'rgba(' + CORE + ',0)');
        g.fillStyle = cg; g.fillRect(0, 0, W, H);
        for (let i = 0; i < shards.length; i++) {
          const s = shards[i];
          const orbit = s.a + S.t * 0.15 * (1 - S.sleepy) + (S.pokeT > 0 ? S.pokeT * 2 : 0);
          let tx = cx + Math.cos(orbit) * s.r * spread + Math.sin(S.t * 1.3 + s.ph) * 2, ty = cy + Math.sin(orbit) * s.r * spread * 0.9 + Math.cos(S.t * 1.1 + s.ph) * 2;
          if (i > 0) { const lag = 0.04 + (i % 4) * 0.03; tx -= S.vx * lag; ty -= S.vy * lag; }
          if (t > 0 && i > 0) { tx = lerp(tx, 195 + s.fx, t); ty = lerp(ty, 370 + s.fy, t); }
          if (i === 0 && t > 0) { tx = lerp(tx, 195, t); ty = lerp(ty, 470, t); }
          s.x = lerp(s.x || tx, tx, clamp(dt * 6, 0, 1)); s.y = lerp(s.y || ty, ty, clamp(dt * 6, 0, 1));
          s.rot += s.spin * dt * (1 + S.pokeT * 6);
          const sc = lerp(1, i === 0 ? 2.4 : 3.6, t);
          g.save(); g.translate(s.x, s.y); g.rotate(s.rot * (1 - t)); g.scale(sc, sc);
          const v = (n) => Math.round(n * s.tone);
          g.fillStyle = 'rgb(' + v(98) + ',' + v(94) + ',' + v(88) + ')'; g.beginPath(); s.pts.forEach((p, k) => (k ? g.lineTo(p.x, p.y) : g.moveTo(p.x, p.y))); g.closePath(); g.fill();
          g.fillStyle = 'rgba(200,195,185,0.22)'; g.beginPath(); g.moveTo(s.pts[0].x, s.pts[0].y); g.lineTo(s.pts[1].x, s.pts[1].y); g.lineTo(0, 0); g.closePath(); g.fill();
          g.strokeStyle = 'rgba(' + CORE + ',' + (0.35 * glow).toFixed(3) + ')'; g.lineWidth = 1 / sc; g.stroke();
          g.restore();
        }
        g.save(); g.shadowColor = 'rgba(' + CORE + ',0.9)'; g.shadowBlur = 10 + glow * 10; g.fillStyle = 'rgba(210,240,255,' + (0.9 * glow * S.blink).toFixed(3) + ')';
        if (t < 0.5) {
          let ea = S.hd; if (S.look) ea = Math.atan2(S.look.y - S.y, S.look.x - S.x);
          const ex = cx + Math.cos(ea) * 5, ey = cy + Math.sin(ea) * 5 - 2;
          for (const sd of [-1, 1]) g.fillRect(ex + sd * 5 - 2.5, ey - 0.9 * (S.sleepy > 0.6 ? 0.4 : 1), 5, 1.8 * (S.sleepy > 0.6 ? 0.4 : 1));
        } else {
          g.globalAlpha = (t - 0.5) * 2;
          let lx = 0; if (S.look) lx = clamp((S.look.x - 195) / 50, -4, 4);
          for (const sd of [-1, 1]) { g.beginPath(); g.moveTo(195 + sd * 24 + lx, 340); g.lineTo(195 + sd * 72 + lx, 326); g.lineTo(195 + sd * 70 + lx, 326 + 14 * S.blink); g.lineTo(195 + sd * 26 + lx, 340 + 6 * S.blink); g.closePath(); g.fill(); }
          const m = S.mouth; g.fillRect(150, 418 - m * 10, 90, 4 + m * 20);
          g.globalAlpha = 1;
        }
        g.restore();
      };
'''
