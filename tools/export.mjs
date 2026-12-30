// Writes app/src/main/assets/knots.json. Stops if a layout is not the knot it claims to be.
import fs from 'node:fs'; import {KNOTS,line} from './knots.mjs'; import {close,alexander,determinant} from './invariant.mjs'; import {clearance,relax} from './geom.mjs'; import {crossings} from './invariant.mjs'; import {tighten} from './tighten.mjs';
const unit=x=>{while (x>1.5 && x%2<1e-6) x/=2; return Math.round(x);}, S=0.045, R=0.0085, out={}; // metres per layout unit, rope radius in metres
for (const k in KNOTS) {
  const l=relax(line(k,240),2.7*R/S,12), type=unit(alexander(close(l,KNOTS[k].far),2)), gap=clearance(l,12).best*S;
  const checkDet=f=>{ if (KNOTS[k].det && determinant(close(f,KNOTS[k].far))!==KNOTS[k].det) throw Error(k+': wrong determinant'); };
  checkDet(l);
  if (type!==KNOTS[k].alex) throw Error(`${k}: expected ${KNOTS[k].alex}, got ${type}`);
  if (gap<2*R) throw Error(`${k}: strands ${(gap*1000).toFixed(1)} mm apart, rope is ${(2000*R).toFixed(0)} mm`);
  // Pull it tight, and check that no frame lets the rope pass through itself or become another knot.
  const {frames,worst}=tighten(l,{width:2*R/S,...KNOTS[k].tight});
  if (worst<0.95*2*R/S) throw Error(`${k}: rope overlaps itself while tightening`);
  for (const f of frames) if (unit(alexander(close(f,KNOTS[k].far),2))!==type) throw Error(`${k}: knot changed while tightening`);
  frames.forEach(checkDet);
  // Each time the tail passes another strand: where, and whether it goes in front or behind.
  const passes=crossings(l,[1e-4,1e-4]).filter(c=>Math.max(c.over,c.under)<239).map(c=>({at:Math.max(c.over,c.under)/239,other:Math.min(c.over,c.under)/239,front:c.over>c.under})).sort((a,b)=>a.at-b.at);
  const flat=f=>f.flat().map(v=>+(v*S).toFixed(4)), {name,use,steps,finish}=KNOTS[k];
  out[k]={name,use,finish,steps:steps.map(([to,text])=>({to,text})),passes,points:flat(l),tight:frames.slice(1).map(flat)};
  console.log(k,'type',type,'loose gap mm',(gap*1000).toFixed(1),'tight frames',frames.length-1,'passes',passes.map(p=>p.at.toFixed(2)+(p.front?'F':'B')).join(' '));
}
fs.mkdirSync('../app/src/main/assets',{recursive:true}); fs.writeFileSync('../app/src/main/assets/knots.json',JSON.stringify({radius:R,knots:out}));
