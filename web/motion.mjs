/** Fit an image without stretching, centred on a bottom anchor. */
export function fitSprite(width,height,centerX,groundY,maxWidth,maxHeight) {
  if (!(width>0 && height>0 && maxWidth>0 && maxHeight>0)) return null;
  const scale=Math.min(maxWidth/width,maxHeight/height), w=width*scale, h=height*scale;
  return {x:centerX-w/2,y:groundY-h,w,h};
}
/** Position along a line by distance, not by vertex count. */
export function pointOnRoute(points,progress) {
  if(!points.length) return [0,0];
  if(progress<=0) return points[0].slice();
  if(progress>=1) return points.at(-1).slice();
  const lengths=[];let total=0;
  for(let i=1;i<points.length;i++){const d=Math.hypot(points[i][0]-points[i-1][0],points[i][1]-points[i-1][1]);lengths.push(d);total+=d;}
  if(!total)return points[0].slice();
  let target=Math.max(0,Math.min(1,progress))*total;
  for(let i=0;i<lengths.length;i++){if(target<=lengths[i]&&lengths[i]>0){const t=target/lengths[i];return [points[i][0]+(points[i+1][0]-points[i][0])*t,points[i][1]+(points[i+1][1]-points[i][1])*t]}target-=lengths[i]}
  return points.at(-1).slice();
}
export function animationProgress(elapsed,duration){return Math.max(0,Math.min(1,elapsed/duration));}
