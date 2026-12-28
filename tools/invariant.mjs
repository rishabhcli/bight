import {sub} from './geom.mjs';
// Knot type check. Close the open rope far outside the knot, read the crossings from a projection and
// evaluate the Alexander polynomial at t. |A(-1)| is the determinant: 1 unknot, 3 overhand, 5 figure eight.
export function crossings(loop, dir) {
  const [ca,sa,cb,sb]=[Math.cos(dir[0]),Math.sin(dir[0]),Math.cos(dir[1]),Math.sin(dir[1])];
  const p=loop.map(([x,y,z])=>{const x1=ca*x+sa*z,z1=-sa*x+ca*z;return [x1,cb*y+sb*z1,-sb*y+cb*z1];}), n=p.length, out=[];
  for (let i=0;i<n;i++) for (let j=i+2;j<n;j++) {
    if (i===0 && j===n-1) continue;
    const a=p[i],b=p[(i+1)%n],c=p[j],d=p[(j+1)%n], u=sub(b,a), v=sub(d,c), w=sub(c,a), den=u[0]*v[1]-u[1]*v[0];
    if (Math.abs(den)<1e-14) continue;
    const s=(w[0]*v[1]-w[1]*v[0])/den, t=(w[0]*u[1]-w[1]*u[0])/den;
    if (s<0||s>=1||t<0||t>=1) continue;
    const zi=a[2]+u[2]*s, zj=c[2]+v[2]*t, iOver=zi>zj, sign=Math.sign(den)*(iOver?1:-1);
    out.push({over:iOver?i+s:j+t,under:iOver?j+t:i+s,sign});
  }
  return out;
}
export function alexander(loop, t, dir=[0.31,0.47]) {
  const cr=crossings(loop,dir), n=cr.length; if (n<3) return 1;
  const unders=cr.map(c=>c.under).sort((a,b)=>a-b), arc=x=>{let k=unders.findIndex(u=>u>x);return k<0?0:k;};
  const m=cr.map(c=>{const row=Array(n).fill(0), i=arc(c.over), k=unders.indexOf(c.under), into=k, outof=(k+1)%n;
    row[i]+=1-t; if (c.sign>0) {row[into]+=-1;row[outof]+=t;} else {row[into]+=t;row[outof]+=-1;} return row;});
  const a=m.slice(0,n-1).map(r=>r.slice(0,n-1)); let det=1;
  for (let i=0;i<n-1;i++) {
    let p=i; for (let r=i+1;r<n-1;r++) if (Math.abs(a[r][i])>Math.abs(a[p][i])) p=r;
    if (Math.abs(a[p][i])<1e-9) return 0;
    if (p!==i) {[a[p],a[i]]=[a[i],a[p]];det=-det;} det*=a[i][i];
    for (let r=i+1;r<n-1;r++) {const f=a[r][i]/a[i][i]; for (let c=i;c<n-1;c++) a[r][c]-=f*a[i][c];}
  }
  return Math.abs(det);
}
// Both ends leave the knot; join them through points far away.
export const close=(line,far)=>[...line,...far];
export const determinant=(loop,dir)=>Math.round(alexander(loop,-1,dir));
