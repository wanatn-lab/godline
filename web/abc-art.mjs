// The God Line Android garden palette and tower, adapted from Art.kt and Building.kt.
function circle(ctx, x, y, r, fill) {
  ctx.fillStyle=fill;
  ctx.beginPath();
  ctx.arc(x,y,r,0,Math.PI*2);
  ctx.fill();
}

function cloud(ctx,x,y,r) {
  const white='rgba(255,255,255,.9)';
  circle(ctx,x-r*.6,y,r*.6,white);
  circle(ctx,x,y-r*.2,r*.8,white);
  circle(ctx,x+r*.7,y,r*.6,white);
}

export function garden(ctx,w,h) {
  const sky=ctx.createLinearGradient(0,0,0,h*.82);
  sky.addColorStop(0,'#79d0ff');
  sky.addColorStop(1,'#ddf5ff');
  ctx.fillStyle=sky;
  ctx.fillRect(0,0,w,h);
  const sunX=w*.9, sunY=h*.14;
  const halo=ctx.createRadialGradient(sunX,sunY,h*.035,sunX,sunY,h*.3);
  halo.addColorStop(0,'#fff3b099');
  halo.addColorStop(1,'#fff3b000');
  circle(ctx,sunX,sunY,h*.3,halo);
  circle(ctx,sunX,sunY,h*.07,'#ffe680');
  cloud(ctx,w*.18,h*.18,h*.07);
  cloud(ctx,w*.62,h*.1,h*.05);

  ctx.beginPath();
  ctx.moveTo(0,h*.8);
  ctx.quadraticCurveTo(w*.3,h*.68,w*.6,h*.8);
  ctx.quadraticCurveTo(w*.85,h*.88,w,h*.78);
  ctx.lineTo(w,h);
  ctx.lineTo(0,h);
  ctx.fillStyle='#a3d892';
  ctx.fill();

  const grass=ctx.createLinearGradient(0,h*.78,0,h);
  grass.addColorStop(0,'#5cc24a');
  grass.addColorStop(1,'#3f9e32');
  ctx.beginPath();
  ctx.moveTo(0,h*.86);
  ctx.quadraticCurveTo(w*.25,h*.76,w*.5,h*.86);
  ctx.quadraticCurveTo(w*.75,h*.95,w,h*.84);
  ctx.lineTo(w,h);
  ctx.lineTo(0,h);
  ctx.fillStyle=grass;
  ctx.fill();
  ctx.fillStyle='#3f9e32';
  ctx.fillRect(0,h*.95,w,h*.05);
  const petals=['#ff7bac','#ffe680','#fff'];
  for(let i=0;i<14;i++){
    const x=w*(.04+.07*i),y=h*(.93+.025*((i*5)%3)),r=h*.012;
    for(let k=0;k<5;k++){
      const angle=k*Math.PI*2/5;
      circle(ctx,x+Math.cos(angle)*r*1.4,y+Math.sin(angle)*r*1.4,r,petals[i%3]);
    }
    circle(ctx,x,y,r*.9,'#ffb300');
  }
}

export function towerSize(index) {
  const tier=(index%26)/25;
  return {right:1170,base:686,width:170+92*tier,height:286+164*tier};
}

export function drawTower(ctx,{right,base,width,height},collapse,time) {
  const shake=collapse>.02 && collapse<.98 ? Math.sin(time*60)*4*(1-collapse) : 0;
  const left=right-width+shake;
  const visible=height*(1-collapse*.94);
  const top=base-visible;
  ctx.save();
  ctx.beginPath();
  ctx.rect(left-15,base-height-16,width+30,height+16);
  ctx.clip();
  ctx.fillStyle='#31415d26';
  ctx.beginPath();
  ctx.ellipse(left+width*.5,base-2,width*.66,13,0,0,Math.PI*2);
  ctx.fill();
  const wall=ctx.createLinearGradient(left,top,left+width,base);
  wall.addColorStop(0,'#e0e8f1');
  wall.addColorStop(.8,'#a0b2ca');
  wall.addColorStop(1,'#8296b2');
  ctx.beginPath();
  ctx.roundRect(left,top,width,visible,10);
  ctx.fillStyle=wall;
  ctx.fill();
  ctx.strokeStyle='#3d4a66';
  ctx.lineWidth=5;
  ctx.stroke();

  ctx.fillStyle='#526683';
  ctx.fillRect(left-7,top-12,width+14,16);
  const windowWidth=width/6, windowHeight=height/13.2;
  for(let row=0;row<6;row++)for(let col=0;col<3;col++){
    const x=left+windowWidth*(.5+col*2);
    const y=base-height+height*.07+row*windowHeight*2.1;
    if(y<top+8)continue;
    ctx.fillStyle=collapse<.1&&(row+col)%2===0?'#ffe680':'#4a5b7c';
    ctx.beginPath();
    ctx.roundRect(x,y,windowWidth,windowHeight,4);
    ctx.fill();
    ctx.fillStyle='#ffffff3d';
    ctx.fillRect(x+3,y+3,windowWidth-6,3);
  }
  ctx.fillStyle='#3d4a66';
  ctx.fillRect(left+width*.41,base-height*.09,width*.18,height*.09);
  ctx.restore();

  if(collapse>0){
    const size=height*.18*collapse;
    for(const [i,offset] of [-.35,-.15,.05,.25,.4,-.05].entries()){
      circle(ctx,right-width/2+offset*width,base-size*(.35+.1*(i%2)),size*(.55+.1*(i%3)),i%2?'#5e6c86':'#7a879e');
    }
    const dust=Math.sin(collapse*Math.PI);
    for(let i=0;i<6;i++){
      circle(ctx,left+i*width/5,base-30-collapse*45,15+collapse*21,`rgba(221,229,222,${dust*.38})`);
    }
  }
}
