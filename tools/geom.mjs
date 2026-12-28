// Small geometry kit for rope centerlines. A centerline is an array of [x,y,z].
export const sub=(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]], add=(a,b)=>[a[0]+b[0],a[1]+b[1],a[2]+b[2]], mul=(a,s)=>[a[0]*s,a[1]*s,a[2]*s];
export const dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2], len=a=>Math.hypot(...a), dist=(a,b)=>len(sub(a,b));

// Centripetal Catmull-Rom through control points, then even spacing by arc length.
export function spline(ctrl, count) {
  const p=[add(ctrl[0],sub(ctrl[0],ctrl[1])),...ctrl,add(ctrl.at(-1),sub(ctrl.at(-1),ctrl.at(-2)))], out=[];
  for (let i=1;i<p.length-2;i++) {
    const [a,b,c,d]=[p[i-1],p[i],p[i+1],p[i+2]];
    const t1=Math.sqrt(dist(a,b)), t2=t1+Math.sqrt(dist(b,c)), t3=t2+Math.sqrt(dist(c,d));
    for (let k=0;k<24;k++) {
      const t=t1+(t2-t1)*k/24, L=(u,v,x,y)=>add(mul(u,(y-t)/(y-x)),mul(v,(t-x)/(y-x)));
      const A=L(a,b,0,t1),B=L(b,c,t1,t2),C=L(c,d,t2,t3);
      out.push(L(L(A,B,0,t2),L(B,C,t1,t3),t1,t2));
    }
  }
  out.push(ctrl.at(-1));
  return resample(out,count);
}
export function resample(line, count) {
  const s=[0]; for (let i=1;i<line.length;i++) s.push(s[i-1]+dist(line[i],line[i-1]));
  const out=[]; let j=0;
  for (let i=0;i<count;i++) {
    const t=s.at(-1)*i/(count-1); while (j<s.length-2 && s[j+1]<t) j++;
    const f=(t-s[j])/((s[j+1]-s[j])||1); out.push(add(line[j],mul(sub(line[j+1],line[j]),f)));
  }
  return out;
}
// Closest points between two segments. Returns distance and the two parameters.
export function segments(p1,q1,p2,q2) {
  const d1=sub(q1,p1), d2=sub(q2,p2), r=sub(p1,p2), a=dot(d1,d1), e=dot(d2,d2), f=dot(d2,r), c=dot(d1,r), b=dot(d1,d2), den=a*e-b*b;
  const cl=x=>Math.min(1,Math.max(0,x));
  let s=den>1e-12?cl((b*f-c*e)/den):0, t=(b*s+f)/e;
  if (t<0) {t=0;s=cl(-c/a);} else if (t>1) {t=1;s=cl((b-c)/a);}
  return {d:dist(add(p1,mul(d1,s)),add(p2,mul(d2,t))),s,t};
}
// Smallest gap between parts of the rope that are not neighbours along it.
export function clearance(line, skip) {
  let best=Infinity, at=null;
  for (let i=0;i<line.length-1;i++) for (let j=i+skip;j<line.length-1;j++) {
    const {d}=segments(line[i],line[i+1],line[j],line[j+1]); if (d<best) {best=d;at=[i,j];}
  }
  return {best,at};
}
// Push strands apart until they clear `gap`, smoothing as it goes. The first and last few points stay put.
export function relax(line, gap, skip, rounds=600) {
  let p=line.map(a=>[...a]); const n=p.length;
  for (let r=0;r<rounds;r++) {
    const f=p.map(()=>[0,0,0]); let hit=0;
    for (let i=0;i<n-1;i++) for (let j=i+skip;j<n-1;j++) {
      const {d,s,t}=segments(p[i],p[i+1],p[j],p[j+1]); if (d>=gap) continue; hit++;
      const a=add(p[i],mul(sub(p[i+1],p[i]),s)), b=add(p[j],mul(sub(p[j+1],p[j]),t)), u=mul(sub(a,b),(gap-d)*0.12/(d||1));
      for (const [k,w,v] of [[i,1-s,u],[i+1,s,u],[j,t-1,u],[j+1,-t,u]]) f[k]=add(f[k],mul(v,w));
    }
    const step=gap*0.05;
    p=p.map((q,i)=>{ if (i<4||i>n-5) return q; const m=len(f[i]), push=m>step?mul(f[i],step/m):f[i], mid=mul(add(p[i-1],p[i+1]),0.5); return add(add(q,push),mul(sub(mid,q),0.25)); });
    if (!hit && r>20) break;
    if (r%10===9) p=resample(p,n);
  }
  return p;
}
