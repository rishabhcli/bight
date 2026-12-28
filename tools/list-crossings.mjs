import {line} from './knots.mjs'; import {crossings} from './invariant.mjs';
const k=process.argv[2], l=line(k,220); const at=x=>{const i=Math.floor(x),f=x-i;return l[i].map((v,q)=>v+(l[Math.min(i+1,l.length-1)][q]-v)*f)};
for (const c of crossings(l,[0.0001,0.0001]).filter(c=>Math.max(c.over,c.under)<219)) console.log('over',c.over.toFixed(0).padStart(4),'under',c.under.toFixed(0).padStart(4),'at',at(c.over).slice(0,2).map(v=>v.toFixed(2)).join(','),'z gap',(at(c.over)[2]-at(c.under)[2]).toFixed(2));
