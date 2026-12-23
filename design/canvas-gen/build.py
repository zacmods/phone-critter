import json, os
from skins import SKINS
ENGINE = open('engine.js').read()
ROOT = '/home/claude/canvas/root/project'
os.makedirs(ROOT, exist_ok=True)

DIRS = [
  dict(file='Ink.dc.html', title='A · Ink', skin='ink', seed=11, bg='#E8E3D8', ink='#171615', ink2='rgba(23,22,21,0.6)',
       app='rgba(23,22,21,0.10)', ask='rgba(23,22,21,0.07)', font='Instrument Serif', fontq='Instrument+Serif', clockw='400', clocksize=72,
       pers=dict(curious=1.2, social=0.5, play=0.6, rest=1.0, boldness=0.6, pace=0.85),
       name='Ink', blurb='A single living brush stroke with a red seal for an eye. Curls up to sleep.'),
  dict(file='Swarm.dc.html', title='B · Swarm', skin='swarm', seed=23, bg='#0A0C11', ink='#E6ECFF', ink2='rgba(230,236,255,0.55)',
       app='rgba(230,236,255,0.08)', ask='rgba(230,236,255,0.07)', font='Inter', fontq='Inter:wght@200;400', clockw='200', clocksize=68,
       pers=dict(curious=1.0, social=0.9, play=1.1, rest=0.8, boldness=0.8, pace=1.0),
       name='Swarm', blurb='Two hundred and sixty points that move as one, and gather into a face to talk.'),
  dict(file='Mercury.dc.html', title='C · Mercury', skin='mercury', seed=37, bg='#000000', ink='#D9DDE2', ink2='rgba(217,221,226,0.55)',
       app='rgba(217,221,226,0.09)', ask='rgba(217,221,226,0.08)', font='Space Grotesk', fontq='Space+Grotesk:wght@300;400', clockw='300', clocksize=66,
       pers=dict(curious=1.3, social=0.7, play=0.8, rest=0.9, boldness=1.0, pace=0.9),
       name='Mercury', blurb='A drop of liquid metal. Reaches toward your finger, pools when it rests.', two=True),
  dict(file='Kinetic.dc.html', title='D · Kinetic', skin='kinetic', seed=41, bg='#E7E5E0', ink='#151515', ink2='rgba(21,21,21,0.6)',
       app='rgba(21,21,21,0.09)', ask='rgba(21,21,21,0.06)', font='Inter Tight', fontq='Inter+Tight:wght@500;700', clockw='700', clocksize=70,
       pers=dict(curious=1.0, social=0.8, play=1.0, rest=0.8, boldness=0.9, pace=1.2),
       name='Kinetic', blurb='Three shapes and one orange eye, like a well-made object. Hops with precise timing.'),
  dict(file='Shadow.dc.html', title='E · Shadow', skin='shadow', seed=53, bg='#17181B', ink='#C9C6BF', ink2='rgba(201,198,191,0.55)',
       app='rgba(201,198,191,0.08)', ask='rgba(201,198,191,0.07)', font='Manrope', fontq='Manrope:wght@300;500', clockw='300', clocksize=66,
       pers=dict(curious=0.9, social=0.3, play=0.5, rest=1.0, boldness=0.35, pace=0.95),
       name='Shadow', blurb='Only darkness and two amber glints. The dot grid gives way where it is.'),
  dict(file='Contour.dc.html', title='F · Contour', skin='contour', seed=67, bg='#0D1311', ink='#BFE9D3', ink2='rgba(191,233,211,0.55)',
       app='rgba(191,233,211,0.08)', ask='rgba(191,233,211,0.07)', font='IBM Plex Mono', fontq='IBM+Plex+Mono:wght@300;400', clockw='300', clocksize=58,
       pers=dict(curious=1.1, social=0.6, play=0.7, rest=1.1, boldness=0.7, pace=0.8),
       name='Contour', blurb='A living topographic map: rings that breathe, and a mass that bends the lines around it.'),
]

BOARD_SKIN = '''
      const base = (function () {''' + SKINS['kinetic'] + '''
      })();
      return function (g, g2, S, dt) {
        base(g, g2, S, dt);
        g.save();
        g.strokeStyle = 'rgba(30,80,200,0.35)'; g.setLineDash([3, 5]); g.lineWidth = 1;
        for (const k in marks) { const m = marks[k]; g.strokeRect(m.x, m.y, m.w, m.h); }
        if (S.plan) {
          g.strokeStyle = 'rgba(30,80,200,0.8)'; g.beginPath(); g.moveTo(S.x, S.y);
          for (let i = S.step; i < S.plan.length; i++) { const p = S.plan[i]; if (p.x !== undefined) g.lineTo(p.x, p.y); }
          g.stroke(); g.setLineDash([]);
          for (let i = S.step; i < S.plan.length; i++) { const p = S.plan[i]; if (p.x === undefined) continue; g.fillStyle = 'rgba(30,80,200,0.9)'; g.beginPath(); g.arc(p.x, p.y, 3, 0, 6.283); g.fill(); }
        }
        if (S.look) { g.strokeStyle = 'rgba(255,90,31,0.8)'; g.setLineDash([2, 3]); g.beginPath(); g.moveTo(S.x, S.y); g.lineTo(S.look.x, S.look.y); g.stroke(); }
        g.restore();
      };
'''

CLASS = r'''class Component extends DCLogic {
  constructor(...args) {
    super(...args);
    this.state = { talking: false, away: false, thought: 'settling in', snap: null };
    this.talking = false; this.away = false;
  }
  componentDidMount() { this.tryStart(); __BOARD_MOUNT__ }
  componentWillUnmount() { this.alive = false; if (this.raf) cancelAnimationFrame(this.raf); if (this.iv) clearInterval(this.iv); }
  tryStart() { if (this.started || !this.cv || (__TWO__ && !this.cv2)) return; this.started = true; this.run(); }
  think(text) { this.setState({ thought: text }); }
  run() {
__ENGINE__
  }
  handlers() {
    if (this.h) return this.h;
    this.h = {
      setCanvas: (el) => { if (el) { this.cv = el; this.tryStart(); } },
      setCanvas2: (el) => { if (el) { this.cv2 = el; this.tryStart(); } },
      onTap: (e) => {
        const r = e.currentTarget.getBoundingClientRect();
        if (this.tap) this.tap((e.clientX - r.left) * 390 / r.width, (e.clientY - r.top) * 844 / r.height);
      },
      toggleTalk: () => {
        this.talking = !this.talking;
        this.setState({ talking: this.talking, thought: this.talking ? 'talking with you' : 'going back to what it was doing' });
        if (!this.talking && this.engine) this.engine.plan = null;
      },
      toggleLook: () => {
        this.away = !this.away;
        this.setState({ away: this.away });
        if (this.lookChanged) this.lookChanged();
      },
    };
    return this.h;
  }
  renderVals() {
    const h = this.handlers();
    const s = this.state.snap;
    return Object.assign({}, h, {
      talkLabel: this.state.talking ? 'Done talking' : 'Talk to it',
      lookLabel: this.state.away ? 'Look back' : 'Look away',
      thought: this.state.thought,
      chromeOpacity: this.state.talking ? '0.1' : '1',
      veilOpacity: this.state.away ? '0.62' : '0',
      awayNote: this.state.away ? 'You looked away. In the real app the screen would be off, so nothing draws.' : 'Tap the screen to catch its eye.',
      __BOARD_VALS__
    });
  }
}'''

def phone(d, two=False):
    filt = 'filter:blur(7px) contrast(22);' if d['skin'] == 'mercury' else ''
    extra = ''
    if two:
        extra = '<canvas ref="{{setCanvas2}}" aria-hidden="true" style="position:absolute;left:0;top:0;width:390px;height:844px;mix-blend-mode:multiply"></canvas>'
    return f'''<div style="position:relative;width:390px;height:844px;border-radius:44px;overflow:hidden;background:{d['bg']};flex-shrink:0">
<canvas ref="{{{{setCanvas}}}}" aria-hidden="true" style="position:absolute;left:0;top:0;width:390px;height:844px;{filt}"></canvas>
{extra}
<div style="position:absolute;left:0;top:0;width:390px;height:844px;pointer-events:none;opacity:{{{{chromeOpacity}}}};transition:opacity 0.5s">
<div style="position:absolute;left:28px;top:58px;color:{d['ink']}">
<div style="font-family:'{d['font']}',serif;font-size:{d['clocksize']}px;font-weight:{d['clockw']};line-height:1;letter-spacing:-0.01em">10:24</div>
<div style="font-family:'{d['font']}',sans-serif;font-size:15px;margin-top:10px;color:{d['ink2']}">Sunday, November 22</div>
</div>
<div style="position:absolute;left:40px;top:700px;width:310px;display:flex;justify-content:space-between">
<div style="width:48px;height:48px;border-radius:14px;background:{d['app']}"></div>
<div style="width:48px;height:48px;border-radius:14px;background:{d['app']}"></div>
<div style="width:48px;height:48px;border-radius:14px;background:{d['app']}"></div>
<div style="width:48px;height:48px;border-radius:14px;background:{d['app']}"></div>
</div>
<div style="position:absolute;left:20px;top:768px;width:350px;height:50px;box-sizing:border-box;border-radius:25px;background:{d['ask']};display:flex;align-items:center;padding:0 22px;font-family:'{d['font']}',sans-serif;font-size:15px;color:{d['ink2']}">Ask me something</div>
</div>
<div style="position:absolute;left:0;top:0;width:390px;height:844px;background:#000;pointer-events:none;opacity:{{{{veilOpacity}}}};transition:opacity 0.6s"></div>
<button type="button" aria-label="Tap the screen to catch its eye" onPointerDown="{{{{onTap}}}}" style="position:absolute;left:0;top:0;width:390px;height:844px;background:transparent;border:0;padding:0;margin:0;cursor:pointer"></button>
</div>'''

STRIP_BTN = 'font-family:Inter,sans-serif;font-size:14px;font-weight:500;height:44px;padding:0 18px;border-radius:22px;cursor:pointer'

def strip():
    return f'''<div style="display:flex;flex-direction:column;gap:10px;padding:14px 4px 0 4px;font-family:Inter,sans-serif">
<div style="font-size:13px;line-height:1.35;color:#3A3A38;min-height:36px"><span style="color:#8A8780">Now: </span>{{{{thought}}}}</div>
<div style="display:flex;gap:10px;align-items:center">
<button type="button" onClick="{{{{toggleTalk}}}}" style="{STRIP_BTN};border:0;background:#1C1C1B;color:#F4F3F0">{{{{talkLabel}}}}</button>
<button type="button" onClick="{{{{toggleLook}}}}" style="{STRIP_BTN};border:1px solid #C9C6BF;background:transparent;color:#1C1C1B">{{{{lookLabel}}}}</button>
</div>
<div style="font-size:12px;color:#6E6B64">{{{{awayNote}}}}</div>
</div>'''

def page(d, body, cls, w=390, h=1000, fonts=''):
    props = json.dumps({"$preview": {"width": w, "height": h}})
    return f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Critter look: {d['name']}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family={d['fontq']}&amp;family=Inter:wght@400;500;600&amp;display=swap">
<style>
body{{margin:0;background:#F4F3F0}}
button:focus-visible{{outline:2px solid #2B59C3;outline-offset:2px}}
</style>
</helmet>
{body}
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{props}'>
{cls}
</script>
</body>
</html>
'''

def cls_for(skin_js, pers, seed, two, board=False):
    eng = ENGINE.replace('__SKIN__', skin_js).replace('__SEED__', str(seed)).replace('__PERSONALITY__', json.dumps(pers))
    c = CLASS.replace('__ENGINE__', eng).replace('__TWO__', 'true' if two else 'false')
    if board:
        c = c.replace('__BOARD_MOUNT__', '''this.iv = setInterval(() => {
      const S = this.engine; if (!S) return;
      const pct = (v) => Math.round(v * 100) + '%';
      this.setState({ snap: {
        energy: pct(S.energy), curious: pct(S.curious), play: pct(S.play),
        energyW: 'width:' + pct(S.energy), curiousW: 'width:' + pct(S.curious), playW: 'width:' + pct(S.play),
        log: S.log.map((l, i) => ({ key: i, when: Math.round(S.t - l.t) + 's ago', text: l.text })),
        cands: S.candidates.map((c, i) => ({ key: i, what: c.what, score: c.score.toFixed(2), bar: 'width:' + Math.round(Math.min(1, c.score / 1.6) * 100) + '%' })),
        combos: Object.keys(S.combos).length, choices: S.log.length ? Object.values(S.combos).reduce((a, b) => a + b, 0) : 0,
      } });
    }, 300);''').replace('__BOARD_VALS__', '''snap: s || { energy: '', curious: '', play: '', energyW: 'width:0', curiousW: 'width:0', playW: 'width:0', log: [], cands: [], combos: 0, choices: 0 },''')
    else:
        c = c.replace('__BOARD_MOUNT__', '').replace('__BOARD_VALS__', '')
    return c

boards = {}
order = []
x = 0
for d in DIRS:
    two = bool(d.get('two'))
    body = f'''<div style="width:390px;height:1000px;box-sizing:border-box;display:flex;flex-direction:column">
{phone(d, two)}
{strip()}
</div>'''
    html = page(d, body, cls_for(SKINS[d['skin']], d['pers'], d['seed'], two))
    open(os.path.join(ROOT, d['file']), 'w').write(html)
    boards[d['file']] = {"x": x, "y": 0, "w": 390, "h": 1000, "title": d['title'], "is_interactive": True}
    order.append(d['file'])
    x += 470

# Behavior engine board
bd = dict(name='Behavior engine', fontq='Inter+Tight:wght@500;700', bg='#E7E5E0', ink='#151515', ink2='rgba(21,21,21,0.6)',
          app='rgba(21,21,21,0.09)', ask='rgba(21,21,21,0.06)', font='Inter Tight', clocksize=70, clockw='700', skin='kinetic')
bar = lambda label, val, w: f'''<div style="display:flex;flex-direction:column;gap:6px">
<div style="display:flex;justify-content:space-between;font-size:13px;color:#3A3A38"><span>{label}</span><span>{{{{snap.{val}}}}}</span></div>
<div style="height:6px;border-radius:3px;background:#E2E0DA;overflow:hidden"><div style="height:6px;background:#1C1C1B;{{{{snap.{w}}}}}"></div></div>
</div>'''
panel = f'''<div style="flex:1;min-width:0;display:flex;flex-direction:column;gap:28px;font-family:Inter,sans-serif;color:#1C1C1B;padding-top:8px">
<div style="display:flex;flex-direction:column;gap:8px">
<div style="font-size:12px;font-weight:600;letter-spacing:0.08em;text-transform:uppercase;color:#6E6B64">One engine, every look</div>
<div style="font-size:26px;font-weight:600;line-height:1.2;max-width:560px">It picks what to do, where, and how, from what it wants right now.</div>
<div style="font-size:15px;line-height:1.5;color:#4A4843;max-width:560px">No timer and no deck. Each choice weighs its wants, what it did lately and a little chance. Same engine on all six looks above. Dashed lines: its plan. Orange line: where it's looking.</div>
</div>
<div style="display:grid;grid-template-columns:repeat(3, minmax(0, 1fr));gap:20px;max-width:620px">
{bar('Energy', 'energy', 'energyW')}
{bar('Curiosity', 'curious', 'curiousW')}
{bar('Playfulness', 'play', 'playW')}
</div>
<div style="display:flex;flex-direction:column;gap:10px;max-width:620px">
<div style="font-size:13px;font-weight:600;color:#1C1C1B">What it weighed last time</div>
<sc-for list="{{{{snap.cands}}}}" as="c" hint-placeholder-count="4">
<div style="display:grid;grid-template-columns:220px minmax(0, 1fr) 44px;gap:12px;align-items:center;font-size:13px;color:#3A3A38">
<span>{{{{c.what}}}}</span>
<div style="height:6px;border-radius:3px;background:#E2E0DA;overflow:hidden"><div style="height:6px;background:#FF5A1F;{{{{c.bar}}}}"></div></div>
<span style="text-align:right;font-variant-numeric:tabular-nums">{{{{c.score}}}}</span>
</div>
</sc-for>
</div>
<div style="display:flex;flex-direction:column;gap:8px;max-width:620px">
<div style="font-size:13px;font-weight:600">What it chose</div>
<sc-for list="{{{{snap.log}}}}" as="l" hint-placeholder-count="6">
<div style="display:grid;grid-template-columns:64px minmax(0, 1fr);gap:12px;font-size:13px;line-height:1.4;color:#3A3A38">
<span style="color:#8A8780;font-variant-numeric:tabular-nums">{{{{l.when}}}}</span><span>{{{{l.text}}}}</span>
</div>
</sc-for>
</div>
<div style="font-size:13px;color:#4A4843">Different combinations so far: <span style="font-weight:600;color:#1C1C1B">{{{{snap.combos}}}}</span> of {{{{snap.choices}}}} choices</div>
</div>'''
body = f'''<div style="width:1240px;height:1000px;box-sizing:border-box;display:flex;gap:56px">
<div style="display:flex;flex-direction:column;width:390px;flex-shrink:0">
{phone(bd)}
{strip()}
</div>
{panel}
</div>'''
pers = dict(curious=1.1, social=0.7, play=1.0, rest=0.9, boldness=0.8, pace=1.25)
html = page(bd, body, cls_for(BOARD_SKIN, pers, 79, False, board=True), w=1240, h=1000)
open(os.path.join(ROOT, 'Main.dc.html'), 'w').write(html)
boards['Main.dc.html'] = {"x": 0, "y": 1220, "w": 1240, "h": 1000, "title": "The behavior engine", "is_interactive": True}
order.insert(0, 'Main.dc.html')

canvas = {"v": 3, "createdOnFiles": {"v": 1, "at": "2026-11-23T00:20:00Z"}, "title": "Critter: Looks and Behavior Hunt",
  "launch": {"view": "canvas"}, "pages": [], "boards": boards, "order": order,
  "notes": {
    "t1": {"x": 0, "y": -300, "text": "Six looks, one behavior engine", "kind": "title1", "maxW": 2740},
    "t2": {"x": 0, "y": 1000 + 223 - 220 + 0, "text": "How it decides", "kind": "title1", "maxW": 1240},
  }, "designSystems": []}
# place the second title properly: row 2 at y=1220+... make row2 y = 1000+120+223+80
boards['Main.dc.html']['y'] = 1000 + 120 + 300
canvas['notes']['t2']['y'] = 1000 + 120
json.dump(canvas, open(os.path.join(ROOT, 'canvas.json'), 'w'), indent=1)
print('written', os.listdir(ROOT))
