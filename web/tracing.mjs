// Browser port of the existing Android polyline tracing rules (design coordinates).
const STEP=6, BEHIND=60, AHEAD=240, RESUME=120, END=50;
const dist=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1]);
export function samplePolyline(waypoints) {
  if (!Array.isArray(waypoints) || waypoints.length<2) throw new Error('A stroke needs at least two points');
  const out=[waypoints[0].slice()]; let carry=0;
  for(let i=1;i<waypoints.length;i++){
    let a=waypoints[i-1].slice(),b=waypoints[i],seg=dist(a,b);
    while(seg+carry>=STEP && seg>0){const need=STEP-carry, t=need/seg; a=[a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t];out.push(a);seg-=need;carry=0;}
    carry+=seg;
  }
  if(dist(out.at(-1),waypoints.at(-1))>0.01)out.push(waypoints.at(-1).slice());
  const cumulative=[0]; for(let i=1;i<out.length;i++) cumulative.push(cumulative[i-1]+dist(out[i-1],out[i]));
  return {points:out,cumulative,length:cumulative.at(-1)};
}
export class TraceStroke {
  constructor(waypoints,tolerance=46){this.path=samplePolyline(waypoints);this.tolerance=tolerance;this.progress=0;this.active=false;this.offPath=false;this.completed=false;}
  position(){const {points,cumulative}=this.path;const i=cumulative.findIndex(v=>v>=this.progress);if(i<=0)return points[0];const t=(this.progress-cumulative[i-1])/(cumulative[i]-cumulative[i-1]||1);return points[i-1].map((v,j)=>v+(points[i][j]-v)*t);}
  down(point){if(!this.completed)this.active=dist(point,this.position())<=RESUME;if(this.active)this.offPath=false;return this.active;}
  move(point){
    if(!this.active||this.completed)return {becameInvalid:false};
    const {points,cumulative,length}=this.path;let best=-1,bestDist=Infinity;
    let lo=cumulative.findIndex(x=>x>=Math.max(0,this.progress-BEHIND));if(lo<0)lo=points.length-1;
    let hi=cumulative.findIndex(x=>x>=Math.min(length,this.progress+AHEAD));if(hi<0)hi=points.length-1;
    for(let i=lo;i<=Math.max(lo,hi);i++){const d=dist(points[i],point);if(d<bestDist){best=i;bestDist=d;}}
    if(bestDist<=this.tolerance){this.progress=Math.max(this.progress,cumulative[best]);this.completed=this.progress>=length-END;if(this.completed)this.progress=length;this.offPath=false;return {becameInvalid:false};}
    const becameInvalid=!this.offPath;this.offPath=true;return {becameInvalid};
  }
  up(){this.active=false;this.offPath=false;}
}
