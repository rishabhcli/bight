import {spline} from './geom.mjs';
// The bowline follows the crossings in https://commons.wikimedia.org/wiki/File:Palstek_innen.jpg. Joining its
// ends behind the eye gives two trefoils, as in Kauffman's notes (homepages.math.uic.edu/~kauffman/Tots/Knots.htm).
// Joining them in front gives 6_3.
// Loose layouts, viewed from the front with +z toward the viewer. Units are rope-relative, scaled later.
// "far" closes the open rope well away from the knot so its type can be checked.
export const hitch=u=>{
 const h=1.45-.55*u, r=1.8-.43*u, d=.6-.18*u;
 const half=[[-6-u,d,r],[-2,d,r],[0,d,r],[.76*r,.8*h,.78*r],[r,h,0],[.71*r,h,-.71*r],[0,h,-r],[-.71*r,h,-.71*r],[-r,h,0],[-.8*r,h,.82*r],[-1.05,.9*h,r+.65],[-.5,.4*h,r+.7]];
 return [...half,[0,0,r+.7],...half.reverse().map(([x,y,z])=>[-x,-y,z])];
};

export const KNOTS={
  overhand:{ctrl:[[0,7,0],[0,4,0],[0,2.4,-0.1],[-0.25,1.3,-0.45],[-1.1,-0.1,-0.1],[-0.9,-1.4,0],[0.3,-1.75,-0.3],[1.5,-0.9,0.1],[1.45,0.6,0.4],[0.3,1.35,0.5],[-0.9,1.15,0.1],[-1.75,0.35,-0.6],[-1.2,-0.45,-0.95],[-0.2,-0.75,-0.1],[0.35,-1.6,0.65],[0.6,-3,0.3],[0.6,-5,0]],
    far:[[0.6,-60,0],[60,-60,3],[60,60,3],[0,60,0]],alex:3,
    name:'Overhand knot',use:'Stops a rope end from pulling through a hole. Every other knot here starts from it.',
    tight:{pull:[[0,1,0],[0,-1,0]],reach:9},
    steps:[[0.67,'Make a loop. The tail crosses in front of the standing part.'],[0.80,'Take the tail behind the loop.'],[1,'Bring it through the loop to the front.']],
    finish:'Pull both ends.'},
  // animatedknots.com/figure-8-knot: front loop, behind the standing part, down through the eye.
  eight:{ctrl:[[0,7,0],[0,3,0],[0,1,0],[-.35,-1.1,0],[.3,-2.6,.3],[1.9,-2.3,.2],[2.35,-1,0],[1.4,-.1,-.25],[0,.4,.6],[-1.4,1,.15],[-1.6,2.3,0],[0,2.6,-.7],[1.45,2,0],[1.65,.85,.55],[1.2,-.35,.6],[.8,-1.5,0],[.7,-2.6,-.55],[.5,-5,0]],
    far:[[.5,-60,0],[60,-60,3],[60,60,3],[0,60,0]],alex:1,det:5,
    name:'Figure eight',use:'A stopper for the end of a line. Easier to untie than an overhand knot.',
    tight:{pull:[[0,1,0],[0,-1,0]],reach:6},
    steps:[[.58,'Make a loop with the tail in front of the standing part.'],[.75,'Wrap the tail behind the standing part.'],[.86,'Bring it forward over the top of the loop.'],[1,'Feed it down through the loop, away from you.']],
    finish:'Pull the ends apart to set the stopper.'},
  bowline:{ctrl:[
    [0,7,0],[0,4,0],[0,2.2,0],[-0.02,1.0,-0.05],[0.05,0,-0.35],[0.8,-1.0,-0.2],[1.9,-0.1,0.1],[1.1,1.05,0.1],[0.1,0.3,0.4],[-0.6,-0.9,0.2],
    [-1.6,-3.2,0],[-0.6,-5.6,0],[1.4,-5.9,0],[2.6,-4,0],[1.7,-2,-0.5],[1.15,-0.8,-0.75],[1.0,0.1,0.1],[0.95,1.1,0.75],[0.6,2.1,0],[0,2.35,-0.75],[-0.75,1.8,0],[-0.3,1.05,0.8],[0.45,0.45,0.6],[0.65,-0.2,-0.2],[0.5,-1.2,-0.8],[0.5,-2.6,-0.5]],
    far:[[0.5,-3,-6],[0.5,-3,-60],[60,60,-60],[0,60,0]],alex:9,
    name:'Bowline',use:'A fixed loop that will not slip, and still comes undone after a heavy pull.',
    tight:{pull:[[0,1,0],[0,-0.6,0]],reach:5,hold:[118,119,120,121,122]},
    steps:[[0.43,'Make a small loop. The rope crosses in front of the standing part.'],[0.735,'Leave a big loop below, as wide as you need.'],[0.82,'Come up through the small loop from behind.'],[0.86,'Go behind the standing part.'],[0.91,'Come round to the front.'],[1,'Go back down through the small loop.']],
    finish:'Hold the big loop and pull the standing part.'},
  reef:reef(false), granny:reef(true),
  // animatedknots.com/clove-hitch-knot-rope-end, cloveendR6.jpg turned a quarter turn.
  clove:{ctrl:hitch(0),tight:hitch,post:1.12,alex:1,det:1,far:[[60,-1,3],[60,60,3],[-60,60,3],[-60,1,3]],
    name:'Clove hitch',use:'A temporary tie around a post. It can slip if the pull changes direction.',
    steps:[[.45,'Wind the tail around the back of the post. Return on the left.'],[.55,'Cross in front of the standing part, slanting down to the right.'],[.79,'Take a second turn behind the post, below the first.'],[1,'Slide the tail under the diagonal and out to the right.']],
    finish:'Pull the two ends in opposite directions.'},
};
export const line=(k,n=160)=>spline(KNOTS[k].ctrl,n);
export function bend(granny) {
  const s=granny?-1:1;
  const path=[[6,-1,0],[3,-1,0],[1.6,-1,.4],[.85,-1.1,.05],[0,-1.8,-.43],[-.9,-2.45,0],[-1.65,-1.95,.5],[-1.75,0,0],[-1.65,1.95,s*.5],[-.9,2.45,0],[0,1.8,-s*.43],[.85,1.1,s*.05],[1.6,1,s*.4],[3,1,0],[6,1,0]];
  return [path,path.map(([x,y,z])=>[-x,y,-z])];
}
// Island Barn Reservoir Sailing Club, reef_2.gif. Orange starts on the right.
function reef(granny) {
  const [ctrl,mate]=bend(granny);
  return {ctrl,mate,alex:9,signs:granny?[1,1,1,1,1,1]:[1,1,1,-1,-1,-1],tight:{squeeze:.35,pull:1.03},
    name:granny?'Granny knot':'Reef knot',use:'For tying a bundle. Never join two loaded lines with this knot.',
    steps:[[.24,'Cross the orange end in front of the blue bend.'],[.37,'Tuck it behind the lower blue strand.'],[.50,'Bring orange in front on the left, then turn up.'],[.62,granny?'Pass behind the upper blue strand.':'Keep orange in front of the upper blue strand.'],[.75,granny?'Bring it forward at the middle.':'Tuck it behind blue at the middle.'],[1,granny?'Exit behind the blue bend.':'Bring it forward through the bend. Both orange ends point right.']],
    finish:'Pull both pairs of ends apart.'};
}
