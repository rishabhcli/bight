// Writes app/src/main/assets/knots.json. Stops if a layout is not the knot it claims to be.
import fs from 'node:fs'; import {KNOTS,line} from './knots.mjs'; import {close,alexander,determinant} from './invariant.mjs'; import {clearance,relax,spline,segments} from './geom.mjs'; import {crossings} from './invariant.mjs'; import {tighten} from './tighten.mjs';
const unit=x=>{while (x>1.5 && x%2<1e-6) x/=2; return Math.round(x);}, S=0.045, R=0.0085, out={}; // metres per layout unit, rope radius in metres
const flat=f=>f.flat().map(v=>+(v*S).toFixed(4));
for (const k in KNOTS) {
  if(KNOTS[k].mate) {out[k]=compileBend(k,KNOTS[k]);continue;}
  const l=KNOTS[k].post?line(k,240):relax(line(k,240),2.7*R/S,12), type=unit(alexander(close(l,KNOTS[k].far),2)), gap=clearance(l,12).best*S;
  const checkDet=f=>{ if (KNOTS[k].det && determinant(close(f,KNOTS[k].far))!==KNOTS[k].det) throw Error(k+': wrong determinant'); };
  checkDet(l);
  if (type!==KNOTS[k].alex) throw Error(`${k}: expected ${KNOTS[k].alex}, got ${type}`);
  if (gap<2*R) throw Error(`${k}: strands ${(gap*1000).toFixed(1)} mm apart, rope is ${(2000*R).toFixed(0)} mm`);
  // Pull it tight, and check that no frame lets the rope pass through itself or become another knot.
  const {frames,worst}=KNOTS[k].post?aroundPost(KNOTS[k]):tighten(l,{width:2*R/S,...KNOTS[k].tight});
  if (worst<0.95*2*R/S) throw Error(`${k}: rope overlaps itself while tightening`);
  for (const f of frames) if (unit(alexander(close(f,KNOTS[k].far),2))!==type) throw Error(`${k}: knot changed while tightening`);
  frames.forEach(checkDet);
  // Each time the tail passes another strand: where, and whether it goes in front or behind.
  const passes=crossings(l,[1e-4,1e-4]).filter(c=>Math.max(c.over,c.under)<239).map(c=>({at:Math.max(c.over,c.under)/239,other:Math.min(c.over,c.under)/239,front:c.over>c.under})).sort((a,b)=>a.at-b.at);
  const {name,use,steps,finish}=KNOTS[k];
  out[k]={name,use,post:(KNOTS[k].post||0)*S,finish,steps:steps.map(([to,text])=>({to,text})),passes,points:flat(l),tight:frames.slice(1).map(flat)};
  console.log(k,'type',type,'loose gap mm',(gap*1000).toFixed(1),'tight frames',frames.length-1,'passes',passes.map(p=>p.at.toFixed(2)+(p.front?'F':'B')).join(' '));
}
fs.mkdirSync('../app/src/main/assets',{recursive:true}); fs.writeFileSync('../app/src/main/assets/knots.json',JSON.stringify({radius:R,knots:out}));
// Join the two upper ends above the knot and the two lower ends below it.
// Both closures give 9. Only the reef changes handedness at the second half.
// An open hitch alone can untie: check its wraps around the post as well as its closure.
function aroundPost(spec) {
  const frames=[];
  let worst=Infinity;
  for (let i=0;i<=20;i++) {
    const p=spline(spec.tight(i/20),240);
    let turn=0;
    for(let j=1;j<p.length;j++) {
      const [x,,z]=p[j-1], [u,,v]=p[j];
      turn+=Math.atan2(z*u-x*v,x*u+z*v);
      if(segments(p[j-1],p[j],[0,-5,0],[0,5,0]).d < spec.post+R/S) throw Error('post collision');
    }
    const cr=crossings(p,[.0001,.0001]).filter(c=>Math.max(c.over,c.under)<239);
    if(turn<4*Math.PI || turn>5*Math.PI || cr.length!==4 || cr.filter(c=>c.sign===1).length!==2)
      throw Error('wrong hitch wraps');
    worst=Math.min(worst,clearance(p,12).best);
    frames.push(p);
  }
  return {frames,worst};
}

function compileBend(k, spec) {
  const {ctrl,mate,name,use,finish,steps,tight}=spec, a=[], b=[];
  let passes;
  for(let i=0; i<=20; i++) {
    const u=i/20;
    const form=path=>spline(path.map(([x,y,z])=>[
      x*(1-u*tight.squeeze)+Math.sign(x)*Math.max(0,Math.abs(x)-2)*u*tight.pull, y*(1-.4*u), z]),240);
    const p=form(ctrl), q=form(mate);
    const loop=[...p,[9,60,0],[-9,60,0],...q.slice().reverse(),[-9,-60,0],[9,-60,0]];
    const cuts=crossings(loop,[.0001,.0001]).sort((a,b)=>Math.min(a.over,a.under)-Math.min(b.over,b.under));
    if(unit(alexander(loop,2))!==spec.alex || determinant(loop)!==9 || cuts.map(c=>c.sign).join()!==spec.signs.join())
      throw Error(`${k}: incorrect crossings at frame ${i}`);
    if(Math.min(clearance(p,12).best,clearance(q,12).best)<2*R/S) throw Error(`${k}: folded strand`);
    for(let x=0;x<239;x++) for(let y=0;y<239;y++)
      if(segments(p[x],p[x+1],q[y],q[y+1]).d<2*R/S) throw Error(`${k}: ropes touch at ${i}`);
    if(!i) passes=cuts.map(c=>({at:Math.min(c.over,c.under)/239,other:(481-Math.max(c.over,c.under))/239,front:c.over<c.under,mate:true,sign:c.sign}));
    a.push(flat(p)); b.push(flat(q));
  }
  console.log(k,'verified 21 frames',spec.signs);
  return {name,use,finish,steps:steps.map(([to,text])=>({to,text})),passes,points:a.shift(),tight:a,mate:b.shift(),mateTight:b};
}
