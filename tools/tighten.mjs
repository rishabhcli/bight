import {segments,sub,add,mul,len,dist,clearance} from './geom.mjs';
// Pull a loose knot tight. The rope keeps its length, strands push each other apart at one rope width, and it
// resists sharp bends. Returns keyframes from loose to tight. `hold` lists points that stay put (the eye of a loop
// knot), `pull` gives each end a direction.
export function tighten(line, {width, hold=[], pull, frames=20, reach, stiff=0.18, steps=900}) {
  const n=line.length, p=line.map(a=>[...a]), rest=dist(p[0],p[1]), skip=Math.ceil(width*1.7/rest), held=new Set(hold), out=[line.map(a=>[...a])];
  const shift=(i,v,s)=>{ if (!held.has(i)) {p[i][0]+=v[0]*s;p[i][1]+=v[1]*s;p[i][2]+=v[2]*s;} };
  const trail=[]; let worst=Infinity;
  for (let step=0;step<steps;step++) {
    const move=reach/steps; shift(0,pull[0],move); shift(n-1,pull[1],move);
    const pairs=[]; for (let i=0;i<n-1;i++) for (let j=i+skip;j<n-1;j++) { const g=dist(p[i],p[j]); if (g<width*1.4+rest) pairs.push([i,j]); else j+=Math.max(0,Math.floor((g-width*1.4-rest)/rest)-1); }
    for (let it=0;it<30;it++) {
      if (it<8) for (let i=1;i<n-1;i++) { const mid=mul(add(p[i-1],p[i+1]),0.5); shift(i,sub(mid,p[i]),stiff*0.5); }
      for (const [i,j] of pairs) { const {d,s,t}=segments(p[i],p[i+1],p[j],p[j+1]); if (d>=width) continue;
        const a=add(p[i],mul(sub(p[i+1],p[i]),s)), b=add(p[j],mul(sub(p[j+1],p[j]),t)), u=mul(sub(a,b),(width-d)*0.5/(d||1e-6));
        shift(i,u,1-s); shift(i+1,u,s); shift(j,u,t-1); shift(j+1,u,-t); }
      for (let q=0;q<n-1;q++) { const i=it%2?n-2-q:q, v=sub(p[i+1],p[i]), l=len(v), c=(l-rest)/l*0.5; const a=held.has(i),b=held.has(i+1); shift(i,v,b?2*c:c); shift(i+1,v,a?-2*c:-c); }
    }
    const gap=clearance(p,skip).best; worst=Math.min(worst,gap); trail.push(gap);
    let stretch=0; for (let i=0;i<n-1;i++) stretch=Math.max(stretch,dist(p[i],p[i+1])/rest-1);
    if ((step+1)%Math.floor(steps/frames)===0) out.push(p.map(a=>[...a]));
    if (stretch>0.06 || gap<width*0.8) { out.push(p.map(a=>[...a])); return {frames:out,worst,stopped:step,why:stretch>0.06?'taut':'packed'}; }
  }
  return {frames:out,worst,stopped:steps,why:'done'};
}
