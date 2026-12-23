const fs = require('fs');
const file = process.argv[2];
const html = fs.readFileSync(file, 'utf8');
const js = html.split("data-dc-script")[1].split('>').slice(1).join('>').split('</script>')[0];
const handler = { get: (t, k) => { if (k in t) return t[k]; return (...a) => ({ addColorStop() {} }); }, set: (t, k, v) => { t[k] = v; return true; } };
function fakeCtx() { return new Proxy({ arc(x,y,r){ if(!(r>=0)) throw new Error('arc r '+r); }, ellipse(x,y,a,b){ if(!(a>=0&&b>=0)) throw new Error('ellipse '+a+','+b); }, setLineDash() {}, createRadialGradient() { return { addColorStop() {} }; }, createLinearGradient() { return { addColorStop() {} }; } }, handler); }
function fakeCanvas() { return { width: 0, height: 0, getContext: () => fakeCtx() }; }
let rafCb = null; let now = 0;
global.window = { devicePixelRatio: 2 };
global.requestAnimationFrame = (cb) => { rafCb = cb; return 1; };
global.cancelAnimationFrame = () => {};
global.setInterval = (f) => { global._iv = f; return 1; };
global.clearInterval = () => {};
class DCLogic { constructor(props) { this.props = props || {}; } setState(s) { this.state = Object.assign({}, this.state, s); } }
global.DCLogic = DCLogic;
const Component = eval(js + '; Component');
const c = new Component({});
const h = c.handlers();
h.setCanvas(fakeCanvas()); h.setCanvas2(fakeCanvas());
c.componentDidMount();
const thoughts = new Set();
function run(sec) { for (let i = 0; i < sec * 60; i++) { now += 16.7; const cb = rafCb; rafCb = null; cb(now); if (c.state.thought) thoughts.add(c.state.thought); const S = c.engine; if (!isFinite(S.x) || !isFinite(S.y)) throw new Error('NaN at ' + S.t); } }
run(120);
h.onTap({ clientX: 200, clientY: 300, currentTarget: { getBoundingClientRect: () => ({ left: 0, top: 0, width: 390, height: 844 }) } });
run(5);
h.toggleTalk(); run(4); const S = c.engine; const talkPos = [S.x.toFixed(0), S.y.toFixed(0), S.talk.toFixed(2)];
h.toggleTalk(); run(3);
h.toggleLook(); run(15); const awayPos = [S.x.toFixed(0), S.y.toFixed(0)];
h.toggleLook(); run(60);
if (global._iv) global._iv();
c.renderVals();
console.log(file.split('/').pop(), 'ok. distinct thoughts:', thoughts.size, 'combos:', Object.keys(S.combos).length, 'talk at', talkPos, 'away at', awayPos);
console.log('  e.g.', [...thoughts].slice(0, 6).join(' | '));
