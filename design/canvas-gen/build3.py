import json, os
import build as B
from skins3 import SK
ROOT = B.ROOT
SET = [
  dict(file='Owl.dc.html', title='O · Owl', skin='owl', seed=211, bg='#161A21', ink='#DCD3C3', ink2='rgba(220,211,195,0.55)', app='rgba(220,211,195,0.08)', ask='rgba(220,211,195,0.07)', font='Libre Baskerville', fontq='Libre+Baskerville', clockw='400', clocksize=60,
       pers=dict(curious=1.0, social=0.6, play=0.5, rest=1.2, boldness=0.9, pace=0.9), name='Owl'),
  dict(file='Manta.dc.html', title='P · Manta ray', skin='manta', seed=223, bg='#062230', ink='#D4E6EA', ink2='rgba(212,230,234,0.55)', app='rgba(212,230,234,0.08)', ask='rgba(212,230,234,0.07)', font='Outfit', fontq='Outfit:wght@200;400', clockw='200', clocksize=70,
       pers=dict(curious=0.9, social=0.7, play=0.8, rest=0.9, boldness=0.8, pace=0.8), name='Manta'),
  dict(file='Octopus.dc.html', title='Q · Octopus', skin='octopus', seed=227, bg='#10191B', ink='#E5D3C2', ink2='rgba(229,211,194,0.55)', app='rgba(229,211,194,0.08)', ask='rgba(229,211,194,0.07)', font='Fraunces', fontq='Fraunces:wght@300;500', clockw='300', clocksize=68,
       pers=dict(curious=1.4, social=0.6, play=1.0, rest=0.9, boldness=0.6, pace=0.85), name='Octopus'),
  dict(file='Chameleon.dc.html', title='R · Chameleon', skin='chameleon', seed=229, bg='#E2E0D8', ink='#2B2A24', ink2='rgba(43,42,36,0.6)', app='rgba(43,42,36,0.08)', ask='rgba(43,42,36,0.06)', font='Work Sans', fontq='Work+Sans:wght@300;500', clockw='300', clocksize=68,
       pers=dict(curious=1.3, social=0.5, play=0.5, rest=1.0, boldness=0.7, pace=0.55), name='Chameleon'),
  dict(file='Hummingbird.dc.html', title='S · Hummingbird', skin='hummingbird', seed=233, bg='#121419', ink='#D7E2DC', ink2='rgba(215,226,220,0.55)', app='rgba(215,226,220,0.07)', ask='rgba(215,226,220,0.06)', font='Plus Jakarta Sans', fontq='Plus+Jakarta+Sans:wght@300;500', clockw='300', clocksize=66,
       pers=dict(curious=1.3, social=0.8, play=1.1, rest=0.6, boldness=0.9, pace=1.5), name='Hummingbird'),
  dict(file='Wolf.dc.html', title='T · Wolf', skin='wolf', seed=239, bg='#141820', ink='#D3D8DE', ink2='rgba(211,216,222,0.55)', app='rgba(211,216,222,0.07)', ask='rgba(211,216,222,0.06)', font='Barlow', fontq='Barlow:wght@300;500', clockw='300', clocksize=68,
       pers=dict(curious=1.0, social=0.7, play=0.8, rest=1.0, boldness=1.0, pace=1.05), name='Wolf'),
  dict(file='Phoenix.dc.html', title='U · Phoenix (imaginary)', skin='phoenix', seed=241, bg='#130A08', ink='#FFD9A8', ink2='rgba(255,217,168,0.55)', app='rgba(255,217,168,0.07)', ask='rgba(255,217,168,0.06)', font='Marcellus', fontq='Marcellus', clockw='400', clocksize=66,
       pers=dict(curious=1.0, social=0.8, play=1.0, rest=1.0, boldness=1.0, pace=1.0), name='Phoenix'),
  dict(file='Golem.dc.html', title='V · Stone golem (imaginary)', skin='golem', seed=251, bg='#1C1C1A', ink='#C9C4BA', ink2='rgba(201,196,186,0.55)', app='rgba(201,196,186,0.07)', ask='rgba(201,196,186,0.06)', font='Rajdhani', fontq='Rajdhani:wght@400;600', clockw='400', clocksize=72,
       pers=dict(curious=0.9, social=0.6, play=0.5, rest=1.1, boldness=1.0, pace=0.65), name='Golem'),
]
c = json.load(open(os.path.join(ROOT, 'canvas.json')))
y0 = 2840 + 1000 + 120 + 300
x = 0
for d in SET:
    body = f'''<div style="width:390px;height:1000px;box-sizing:border-box;display:flex;flex-direction:column">
{B.phone(d)}
{B.strip()}
</div>'''
    open(os.path.join(ROOT, d['file']), 'w').write(B.page(d, body, B.cls_for(SK[d['skin']], d['pers'], d['seed'], False)))
    c['boards'][d['file']] = {"x": x, "y": y0, "w": 390, "h": 1000, "title": d['title'], "is_interactive": True}
    if d['file'] not in c['order']: c['order'].append(d['file'])
    x += 470
c['notes']['t4'] = {"x": 0, "y": y0 - 300, "text": "More animals", "kind": "title1", "maxW": x - 80}
json.dump(c, open(os.path.join(ROOT, 'canvas.json'), 'w'), indent=1)
print('ok', y0)
