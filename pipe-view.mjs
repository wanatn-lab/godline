export function pipeLayout(level,portrait=false){
 const width=portrait?800:1280,height=portrait?1180:800,gap=6;
 const cs=Math.min(150,((portrait?540:710)-(level.cols-1)*gap)/level.cols,((portrait?650:430)-(level.rows-1)*gap)/level.rows);
 const bw=level.cols*cs+(level.cols-1)*gap,bh=level.rows*cs+(level.rows-1)*gap,bx=(width-bw)/2,by=(portrait?150:160)+((portrait?650:430)-bh)/2;
 const plants=[level.plantRow,level.plantRow2,level.plantRow3].filter(r=>Number.isInteger(r)&&r>=0).sort((a,b)=>a-b);
 const tray=portrait?{x:16,y:910,w:768,h:230}:{x:48,y:612,w:1056,h:140};
 const perRow=portrait?Math.min(6,Math.max(1,level.tray.length)):Math.max(1,level.tray.length),rows=Math.ceil(Math.max(1,level.tray.length)/perRow);
 const slot=Math.min(108,(tray.w-32-(perRow-1)*8)/perRow,(tray.h-16-(rows-1)*8)/rows);
 const sx=tray.x+(tray.w-(perRow*slot+(perRow-1)*8))/2,sy=tray.y+(tray.h-(rows*slot+(rows-1)*8))/2;
 const plantWidth=portrait?Math.min(110,(width-bx-bw-20)/(1+.35*(plants.length-1))):100;
 const tankWidth=portrait?Math.min(180,bx-18):285,tankHeight=tankWidth*340/285,tankX=portrait?Math.max(0,bx-tankWidth-24):Math.max(15,bx-310);
 const tapY=by+level.tapRow*(cs+gap)+cs/2,tankY=portrait?tapY-tankHeight*.38:247;
 return {width,height,portrait,cs,bw,bh,bx,by,plants,plantWidth,plantStep:portrait?plantWidth*.35:54,plantOffset:portrait?12:18,baseY:portrait?860:590,tankX,tankY,tankWidth,tankHeight,slot,perRow,sx,sy,tray};
}
export function traySlot(g,id){return {x:g.sx+(id%g.perRow)*(g.slot+8),y:g.sy+Math.floor(id/g.perRow)*(g.slot+8)}}
export function canvasPoint(bounds,width,height,clientX,clientY){const scale=Math.min(bounds.width/width,bounds.height/height);return {x:(clientX-bounds.left-(bounds.width-width*scale)/2)/scale,y:(clientY-bounds.top-(bounds.height-height*scale)/2)/scale}}
