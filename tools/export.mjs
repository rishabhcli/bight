// Writes app/src/main/assets/knots.json. Stops if a layout is not the knot it claims to be.
import fs from 'node:fs'; import {KNOTS,line} from './knots.mjs'; import {close,alexander} from './invariant.mjs'; import {clearance,relax} from './geom.mjs';
const unit=x=>{while (x>1.5 && x%2<1e-6) x/=2; return Math.round(x);}, S=0.045, R=0.0085, out={}; // metres per layout unit, rope radius in metres
for (const k in KNOTS) {
  const l=relax(line(k,240),2.7*R/S,12), type=unit(alexander(close(l,KNOTS[k].far),2)), gap=clearance(l,12).best*S;
  if (type!==KNOTS[k].alex) throw Error(`${k}: expected ${KNOTS[k].alex}, got ${type}`);
  if (gap<2*R) throw Error(`${k}: strands ${(gap*1000).toFixed(1)} mm apart, rope is ${(2000*R).toFixed(0)} mm`);
  out[k]={points:l.flat().map(v=>+(v*S).toFixed(5))}; console.log(k,'type',type,'gap mm',(gap*1000).toFixed(1));
}
fs.mkdirSync('../app/src/main/assets',{recursive:true}); fs.writeFileSync('../app/src/main/assets/knots.json',JSON.stringify({radius:R,knots:out}));
