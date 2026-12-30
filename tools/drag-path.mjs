// Makes an emulator drag that leads the tail along part of a knot. usage: drag-path.mjs bowline 0.16 0.43 out.json [ms]
import fs from 'node:fs';
const [,,k,from,to,file,ms='6000']=process.argv, {points}=JSON.parse(fs.readFileSync(new URL('../app/src/main/assets/knots.json',import.meta.url))).knots[k];
const HOME=[-0.16,1.66,-1.0], EX=0.033, EYE=1.649, F=1009, W=1920, H=1080, n=points.length/3, steps=60, out=[];
for (let i=0;i<=steps;i++) { const t=(+from+(to-from)*i/steps)*(n-1), a=Math.min(n-2,Math.floor(t)), f=t-a, p=[0,1,2].map(x=>points[a*3+x]*(1-f)+points[a*3+3+x]*f+HOME[x]);
  out.push({x:+(0.5+F*(p[0]-EX)/-p[2]/W).toFixed(4),y:+(0.5-F*(p[1]-EYE)/-p[2]/H).toFixed(4),atMs:Math.round(ms*i/steps)}); }
fs.writeFileSync(file,JSON.stringify(out)); console.log(out[0],out.at(-1));
