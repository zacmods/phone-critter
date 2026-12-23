import json, os
import build as B
from skins2 import SK
ROOT = B.ROOT
ANIMALS = [
  dict(file='Koi.dc.html', title='G · Koi', skin='koi', seed=101, bg='#0B1C21', ink='#E9E6DE', ink2='rgba(233,230,222,0.55)', app='rgba(233,230,222,0.08)', ask='rgba(233,230,222,0.07)', font='Cormorant Garamond', fontq='Cormorant+Garamond:wght@300;500', clockw='300', clocksize=74,
       pers=dict(curious=1.0, social=0.8, play=0.6, rest=0.9, boldness=0.7, pace=0.8), name='Koi'),
  dict(file='Moth.dc.html', title='H · Moth', skin='moth', seed=113, bg='#1B191E', ink='#DCD1C0', ink2='rgba(220,209,192,0.55)', app='rgba(220,209,192,0.08)', ask='rgba(220,209,192,0.07)', font='EB Garamond', fontq='EB+Garamond:wght@400', clockw='400', clocksize=70,
       pers=dict(curious=1.3, social=1.0, play=0.9, rest=0.8, boldness=0.8, pace=1.05), name='Moth'),
  dict(file='Raven.dc.html', title='I · Raven', skin='raven', seed=127, bg='#D8D7D2', ink='#121214', ink2='rgba(18,18,20,0.6)', app='rgba(18,18,20,0.08)', ask='rgba(18,18,20,0.06)', font='Archivo', fontq='Archivo:wght@300;600', clockw='300', clocksize=70,
       pers=dict(curious=1.4, social=0.6, play=0.8, rest=0.7, boldness=1.0, pace=1.1), name='Raven'),
  dict(file='Jellyfish.dc.html', title='J · Jellyfish', skin='jelly', seed=131, bg='#040A16', ink='#CFE3FF', ink2='rgba(207,227,255,0.55)', app='rgba(207,227,255,0.07)', ask='rgba(207,227,255,0.06)', font='Sora', fontq='Sora:wght@200;400', clockw='200', clocksize=66,
       pers=dict(curious=0.8, social=0.6, play=0.5, rest=1.3, boldness=0.6, pace=0.6), name='Jellyfish'),
  dict(file='Scarab.dc.html', title='K · Scarab', skin='scarab', seed=139, bg='#121313', ink='#D6CFAE', ink2='rgba(214,207,174,0.55)', app='rgba(214,207,174,0.08)', ask='rgba(214,207,174,0.07)', font='DM Sans', fontq='DM+Sans:wght@300;500', clockw='300', clocksize=66,
       pers=dict(curious=1.2, social=0.5, play=0.7, rest=0.8, boldness=0.9, pace=1.15), name='Scarab'),
  dict(file='Dragon.dc.html', title='L · Dragon (imaginary)', skin='dragon', seed=149, bg='#1F0D0D', ink='#E3C887', ink2='rgba(227,200,135,0.6)', app='rgba(227,200,135,0.08)', ask='rgba(227,200,135,0.07)', font='Cinzel', fontq='Cinzel:wght@400', clockw='400', clocksize=62,
       pers=dict(curious=1.0, social=0.6, play=0.6, rest=1.0, boldness=1.0, pace=0.85), name='Dragon'),
  dict(file='Kitsune.dc.html', title='M · Kitsune (imaginary)', skin='kitsune', seed=157, bg='#0D0F1E', ink='#F3DDB8', ink2='rgba(243,221,184,0.55)', app='rgba(243,221,184,0.07)', ask='rgba(243,221,184,0.06)', font='Shippori Mincho', fontq='Shippori+Mincho:wght@400', clockw='400', clocksize=66,
       pers=dict(curious=1.0, social=0.9, play=1.2, rest=0.8, boldness=0.8, pace=1.1), name='Kitsune'),
  dict(file='Abyss.dc.html', title='N · Abyss (imaginary)', skin='abyss', seed=163, bg='#010305', ink='#9FEFE0', ink2='rgba(159,239,224,0.5)', app='rgba(159,239,224,0.06)', ask='rgba(159,239,224,0.05)', font='JetBrains Mono', fontq='JetBrains+Mono:wght@200;400', clockw='200', clocksize=60,
       pers=dict(curious=0.9, social=0.35, play=0.4, rest=1.1, boldness=0.4, pace=0.75), name='Abyss'),
]
c = json.load(open(os.path.join(ROOT, 'canvas.json')))
y0 = 1420 + 1000 + 120 + 300
x = 0
for d in ANIMALS:
    body = f'''<div style="width:390px;height:1000px;box-sizing:border-box;display:flex;flex-direction:column">
{B.phone(d)}
{B.strip()}
</div>'''
    html = B.page(d, body, B.cls_for(SK[d['skin']], d['pers'], d['seed'], False))
    open(os.path.join(ROOT, d['file']), 'w').write(html)
    c['boards'][d['file']] = {"x": x, "y": y0, "w": 390, "h": 1000, "title": d['title'], "is_interactive": True}
    c['order'].append(d['file'])
    x += 470
c['notes']['t3'] = {"x": 0, "y": y0 - 300, "text": "Animals, real and imaginary", "kind": "title1", "maxW": x - 80}
json.dump(c, open(os.path.join(ROOT, 'canvas.json'), 'w'), indent=1)
print('ok', y0, x)
