import json, os
import build as B
from skins4 import SK
ROOT = B.ROOT
SET = [
  dict(file='Tortoise.dc.html', title='W · Tortoise', skin='tortoise', seed=307, bg='#CFC6B4', ink='#2E2619', ink2='rgba(46,38,25,0.6)', app='rgba(46,38,25,0.08)', ask='rgba(46,38,25,0.06)', font='Lora', fontq='Lora:wght@400;500', clockw='400', clocksize=66,
       pers=dict(curious=0.9, social=0.7, play=0.4, rest=1.4, boldness=0.5, pace=0.35), name='Tortoise'),
  dict(file='SnowLeopard.dc.html', title='X · Snow leopard', skin='leopard', seed=311, bg='#E7EAED', ink='#2C3136', ink2='rgba(44,49,54,0.6)', app='rgba(44,49,54,0.07)', ask='rgba(44,49,54,0.06)', font='Josefin Sans', fontq='Josefin+Sans:wght@200;400', clockw='200', clocksize=70,
       pers=dict(curious=1.1, social=0.5, play=0.9, rest=1.1, boldness=0.9, pace=1.0), name='Snow leopard'),
  dict(file='Seahorse.dc.html', title='Y · Seahorse', skin='seahorse', seed=313, bg='#0C2631', ink='#F2D9B3', ink2='rgba(242,217,179,0.55)', app='rgba(242,217,179,0.07)', ask='rgba(242,217,179,0.06)', font='Spectral', fontq='Spectral:wght@300;400', clockw='300', clocksize=68,
       pers=dict(curious=0.9, social=0.7, play=0.6, rest=1.1, boldness=0.6, pace=0.45), name='Seahorse'),
  dict(file='Axolotl.dc.html', title='Z · Axolotl', skin='axolotl', seed=317, bg='#1D2226', ink='#EBD9D3', ink2='rgba(235,217,211,0.55)', app='rgba(235,217,211,0.07)', ask='rgba(235,217,211,0.06)', font='Nunito Sans', fontq='Nunito+Sans:wght@300;500', clockw='300', clocksize=66,
       pers=dict(curious=1.0, social=0.8, play=0.8, rest=1.1, boldness=0.7, pace=0.7), name='Axolotl'),
  dict(file='Fireflies.dc.html', title='AA · Firefly swarm', skin='fireflies', seed=331, bg='#0D130F', ink='#EEF3C4', ink2='rgba(238,243,196,0.5)', app='rgba(238,243,196,0.06)', ask='rgba(238,243,196,0.05)', font='Karla', fontq='Karla:wght@300;500', clockw='300', clocksize=66,
       pers=dict(curious=1.0, social=0.8, play=1.0, rest=0.9, boldness=0.8, pace=0.8), name='Fireflies'),
  dict(file='Griffin.dc.html', title='AB · Griffin (imaginary)', skin='griffin', seed=337, bg='#E4DCC8', ink='#3E2A16', ink2='rgba(62,42,22,0.6)', app='rgba(62,42,22,0.07)', ask='rgba(62,42,22,0.06)', font='Cormorant SC', fontq='Cormorant+SC:wght@400;500', clockw='500', clocksize=64,
       pers=dict(curious=1.1, social=0.6, play=0.7, rest=0.9, boldness=1.1, pace=1.0), name='Griffin'),
  dict(file='Wisp.dc.html', title='AC · Will-o’-the-wisp (imaginary)', skin='wisp', seed=347, bg='#0A100F', ink='#BFF3E3', ink2='rgba(191,243,227,0.5)', app='rgba(191,243,227,0.06)', ask='rgba(191,243,227,0.05)', font='Quicksand', fontq='Quicksand:wght@300;500', clockw='300', clocksize=66,
       pers=dict(curious=1.2, social=0.5, play=1.1, rest=0.8, boldness=0.5, pace=0.95), name='Wisp'),
  dict(file='Clockwork.dc.html', title='AD · Clockwork beetle (imaginary)', skin='clockwork', seed=349, bg='#1C1612', ink='#E2C48C', ink2='rgba(226,196,140,0.55)', app='rgba(226,196,140,0.07)', ask='rgba(226,196,140,0.06)', font='Oswald', fontq='Oswald:wght@300;400', clockw='300', clocksize=70,
       pers=dict(curious=1.2, social=0.6, play=0.8, rest=0.8, boldness=0.9, pace=1.05), name='Clockwork beetle'),
  dict(file='StormCloud.dc.html', title='AE · Storm cloud (imaginary)', skin='storm', seed=353, bg='#BCC5CF', ink='#26303C', ink2='rgba(38,48,60,0.6)', app='rgba(38,48,60,0.08)', ask='rgba(38,48,60,0.06)', font='Figtree', fontq='Figtree:wght@300;500', clockw='300', clocksize=68,
       pers=dict(curious=0.9, social=0.6, play=0.8, rest=1.0, boldness=0.9, pace=0.7), name='Storm cloud'),
]
c = json.load(open(os.path.join(ROOT, 'canvas.json')))
y0 = 4260 + 1000 + 120 + 300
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
c['notes']['t5'] = {"x": 0, "y": y0 - 300, "text": "And more", "kind": "title1", "maxW": x - 80}
json.dump(c, open(os.path.join(ROOT, 'canvas.json'), 'w'), indent=1)
print('ok', y0)
