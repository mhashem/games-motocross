"""Automatic rider: proves the tracks can be finished and reports how hard they are.

  pip install playwright && playwright install chromium
  python3 tests/ride.py levels      # the 12 levels, three bikes
  python3 tests/ride.py mountain    # the 8 mountain parts (80 camps), three bikes
  python3 tests/ride.py endless     # 15 minutes of the endless road: metres / falls per minute
"""
from pathlib import Path
from playwright.sync_api import sync_playwright as P
import sys
ROOT = Path(__file__).resolve().parent.parent
PAGE = ROOT / '.ride.html'   # the game plus a test hook; removed at the end
what = sys.argv[1] if len(sys.argv) > 1 else 'levels'
if what not in ('levels', 'mountain', 'endless'): sys.exit(__doc__)
s=open(ROOT/'index.html').read().replace("load(LV[nextL()],","""window.G={E,go2:(L,b,k)=>{bi=b;cur={k:k||'t',L,p:0};rec=[];lastP=[];lives=1e9;far=0;endT=0;E.build(L);time=falls=0;over=false;run=true;key={}},MT,far:()=>E.state().x/50,obs:()=>E.info().all.length,dayLevel,trackLevel,trackDec,trackEnc,fresh,ghostEnc,ghostDec,LV,st:()=>({run,time,falls}),go:(i,b)=>{bi=b;li=typeof i==='number'?i:0;cur={k:'t',L:typeof i==='number'?LV[i]:i};rec=[];E.build(typeof i==='number'?LV[i]:i);time=falls=0;over=false;run=true;key={}},
bot:(skill,seed,cap)=>{let q=seed*7919+17;const R=()=>(q=(q*16807)%2147483647)/2147483647,cpF={};let pl=null,cp=-1,lastF=falls,hold=0;const wait={};
 while(run&&time<cap){const s=E.state(),nw=s.cpI!==cp||falls!==lastF;if(nw){if(s.cpI!==cp)pl=null;if(falls!==lastF){cpF[s.cpI]=(cpF[s.cpI]||0)+1}lastF=falls;cp=s.cpI;pl={v:6.2+R()*6.6,k:.5+R()*1.2,off:R()*.3-.05,w:R()<.5?R()*3:0};hold=pl.w}
  const I=E.info(),lift=I.all.find(o=>o.k==='lift'&&s.x<o.x1+20&&s.x>o.x0-420);let gas=s.v<pl.v,br=s.v>pl.v+3,ln=0;
  if(hold>0){hold-=1/30;gas=false;br=s.v>.5}
  if(lift){const lx=lift.body.getPosition().x*50;const onb=Math.abs(s.x-lx)<72&&s.y>lift.y+4;if(s.x>lift.x1+8){}else if(onb){const at=lx>lift.x1-6;gas=at||s.x<lx-8;br=!gas&&s.v>.4;if(at)gas=true;if(!at&&s.v>1.2)gas=false}else{const stop=lift.x0-150;if(s.x<stop-40)gas=s.v<Math.min(7,(stop-s.x)/40+1.2),br=s.v>(stop-s.x)/34+2;else{const arr=lx<lift.x0+6;gas=arr&&s.v<4.2;br=!arr&&s.v>.2}}}
  const rel=Math.atan2(Math.sin(s.a-s.s-(s.g?0:0)),Math.cos(s.a-s.s)),err=rel-(s.g?pl.off:.06)+s.w*.16;if(Math.abs(err)>.3/pl.k&&R()<skill)ln=err>0?1:-1;if(R()>skill+.04){gas=R()<.7;ln=R()<.5?1:-1}
  key={gas,brake:br&&!gas,back:ln<0,fwd:ln>0};for(let i=0;i<4&&run;i++){E.step(1/120,true);time+=1/120}}
 return {ok:!run,t:+time.toFixed(1),falls,at:run?E.state().x+'/'+E.state().end+' cp'+E.state().cpI:'',hard:cpF}}};load(LV[nextL()],""")
open(PAGE,'w').write(s)
assert 'window.G=' in s, 'boot line in index.html changed: update the hook above'
bad = 0
try:
    with P() as p:
        b = p.chromium.launch(args=['--allow-file-access-from-files']); g = b.new_page(viewport={'width': 500, 'height': 300}); er = []
        g.on('pageerror', lambda e: er.append(str(e)[:300])); g.route('**/fonts.g*/**', lambda r: r.abort())
        g.goto(PAGE.as_uri()); g.wait_for_function('window.G && document.getElementById("load").hidden')
        for k in range(3):
            if what == 'endless':
                print('bike', k, g.evaluate("""k=>{G.go2({n:'e',w:k,help:1,t:0,endless:1,seed:k*77+5},k,'x');const L=[];let c=0;for(let T=60;T<=900;T+=60){G.bot(.93,T+k,T);const s=G.st();L.push(Math.round(G.far())+'m/'+(s.falls-c));c=s.falls}return L.join(' ')}""", k), flush=True); continue
            for i in range(12 if what == 'levels' else 8):
                r = g.evaluate("([m,i,k])=>{G.go2(m?G.MT.level(i):G.LV[i],k);return G.bot(.93,i*7+k,m?6000:400)}", [what == 'mountain', i, k])
                bad += not r['ok']; print('bike', k, 'level' if what == 'levels' else 'part', i + 1, 'finished' if r['ok'] else 'STUCK at ' + r['at'], f"{r['t']} s, {r['falls']} falls", flush=True)
        bad += len(er); print('page errors:', er or 'none')
finally:
    PAGE.unlink(missing_ok=True)
sys.exit(1 if bad else 0)
