// Makes emulator drags for Bight.
// Along a knot:  drag-path.mjs bowline 0.16 0.43 out.json [ms]
// Between two points in metres:  drag-path.mjs line x0,y0 x1,y1 out.json [ms]
// CAM="right,back" matches `pico-cli camera move` when the view is not at the origin.
import fs from 'node:fs';
const [,,k,from,to,file,ms='6000']=process.argv, HOME=[-0.16,1.66,-1.0], [CX,CZ]=(process.env.CAM||'0,0').split(',').map(Number);
const EX=0.033+CX, EYE=1.649, F=1009, W=1920, H=1080, steps=60, out=[];
const knot=k==='line'?null:JSON.parse(fs.readFileSync(new URL('../app/src/main/assets/knots.json',import.meta.url))).knots[k];
function at(s) {
  if (!knot) { const a=from.split(',').map(Number), b=to.split(',').map(Number), e=s*s*(3-2*s); return [a[0]+(b[0]-a[0])*e, a[1]+(b[1]-a[1])*e, HOME[2]]; }
  const P=knot.points, n=P.length/3, t=(+from+(to-from)*s)*(n-1), i=Math.min(n-2,Math.floor(t)), f=t-i;
  return [0,1,2].map(x=>P[i*3+x]*(1-f)+P[i*3+3+x]*f+HOME[x]);
}
for (let i=0;i<=steps;i++) { const p=at(i/steps), d=CZ-p[2];
  out.push({x:+(0.5+F*(p[0]-EX)/d/W).toFixed(4),y:+(0.5-F*(p[1]-EYE)/d/H).toFixed(4),atMs:Math.round(ms*i/steps)}); }
fs.writeFileSync(file,JSON.stringify(out)); console.log(out[0],out.at(-1));
