import {TraceStroke} from './tracing.mjs';
import {loadProgress,saveProgress,browserStorage} from './progress.mjs';
import {fitSprite,pointOnRoute,animationProgress} from './motion.mjs';
import {routes} from './rail.mjs';
const $=id=>document.getElementById(id), c=$('canvas'), ctx=c.getContext('2d'), menu=$('menu'), game=$('game'), msg=$('message');
const asset=name=>'assets/'+name;
const names=['monster.png','monster_bird.png','monster_dragon.png','monster_stone.png','monster_gorilla.png','monster_emerald.png','monster_violet.png','monster_abyss.png','monster_lava.png','monster_tidal.png','monster_crystal.png'];
const scenes=['rail_mine.png','rail_woodland.png','rail_desert.png','rail_park.png','rail_volcano.png','rail_ruins.png'];
const cache=new Map();function img(name){if(!cache.has(name)){let i=new Image();i.src=asset(name);cache.set(name,i)}return cache.get(name)}
const rand=n=>Math.floor(Math.random()*n);let data=null,state=null,strokes=[],paths=[],stroke=0,trace=null,offSince=0,paused=false,storage=browserStorage(),storageSafe=true,last=0,anim=null,sceneClock=0,walker=null;
async function init(){try{let r=await fetch('glyphs.json');if(!r.ok)throw Error();data=await r.json()}catch{msg.textContent='โหลดข้อมูลเกมไม่สำเร็จ กรุณาเปิดหน้านี้ใหม่';document.querySelectorAll('[data-mode]').forEach(b=>b.disabled=true)}}
function storageKey(mode,range){return mode==='rail'?'rail_'+range:mode}
function save(){if(!storage.ok||!storageSafe)return;const r=saveProgress(storage.value,storageKey(state.mode,state.range),state);if(!r.ok){storageSafe=false;msg.textContent='บันทึกในเบราว์เซอร์ไม่ได้ ความคืบหน้าอาจหายเมื่อปิดหน้า'}}
function valid(s,mode){return s&&s.mode===mode&&Number.isInteger(s.index)&&s.index>=0&&s.index<(mode==='thai'?44:mode==='rail'?20:52)&&Number.isInteger(s.stroke)&&s.stroke>=0&&Array.isArray(s.done)&&s.done.length===s.stroke&&s.done.length<=8&&s.done.every(n=>Number.isFinite(n)&&n>=0)&&Number.isInteger(s.hp)&&s.hp>=0&&s.hp<=5&&Number.isInteger(s.enemyHp)&&s.enemyHp>=0&&s.enemyHp<=5&&Number.isInteger(s.scene)&&s.scene>=0&&s.scene<scenes.length&&Number.isInteger(s.track)&&s.track>=0&&s.track<routes.length&&Number.isInteger(s.hero)&&s.hero>=0&&s.hero<names.length&&Number.isInteger(s.enemy)&&s.enemy>=0&&s.enemy<names.length&&Number.isFinite(s.seconds)&&s.seconds>=0&&(mode!=='rail'||s.seconds<=90)&&(mode!=='rail'||((s.range===1&&s.index<10)||(s.range===11&&s.index>=10)));}
function setup(mode,range){const length=mode==='thai'?44:mode==='rail'?20:52;state={mode,index:mode==='rail'&&range===11?10:0,stroke:0,done:[],scene:rand(6),track:rand(7),hero:mode==='abc'?0:rand(11),enemy:rand(11),hp:5,enemyHp:5,seconds:0,mistakes:0,range:range||1};if(state.enemy===state.hero)state.enemy=(state.enemy+1)%11;}
function start(mode,range){if(!data)return;storageSafe=storage.ok;msg.textContent='';let saved=storage.ok?loadProgress(storage.value,storageKey(mode,range||1)):{ok:false};if(saved.ok&&saved.value&&valid(saved.value,mode)&&!(mode==='rail'&&range&&saved.value.range!==range))state=saved.value;else{if(!saved.ok||(saved.value&&!valid(saved.value,mode))){storageSafe=false;msg.textContent='ไม่สามารถอ่านข้อมูลเดิมได้ จึงยังไม่เขียนทับข้อมูลที่บันทึกไว้'}setup(mode,range)}if(mode==='abc'){state.hero=0;if(!Number.isInteger(state.mistakes)||state.mistakes<0)state.mistakes=0}menu.hidden=true;game.hidden=false;$('overlay').hidden=true;paused=false;anim=null;loadLetter();if(state.pending==='success'){delete state.pending;success()}else if(state.pending==='mistake'){retryABC()}else save()}
function chooseMode(mode){if(!['abc','rail','battle'].includes(mode))return;if(mode==='rail'){menu.innerHTML='<h1>เลือกชุดตัวเลข</h1><div class="choices"><button id="r1">1–10</button><button id="r11">11–20</button></div><p><button id="back">← กลับ</button></p>';$('r1').onclick=()=>start('rail',1);$('r11').onclick=()=>start('rail',11);$('back').onclick=()=>location.reload();}else start(mode)}
document.querySelectorAll('[data-mode]').forEach(b=>b.onclick=()=>chooseMode(b.dataset.mode));
function loadLetter(){const mode=state.mode, source=mode==='thai'?data.thai:mode==='rail'?data.numbers:data.abc;const item=source[state.index];const shift=mode==='thai'?0:-275;strokes=item.strokes.map(s=>s.map(([x,y])=>[x+shift,y]));if(!Number.isInteger(state.stroke)||state.stroke>=strokes.length||state.stroke<0||state.done.length>state.stroke){state.stroke=0;state.done=[]}paths=strokes.map(path=>new TraceStroke(path).path);stroke=state.stroke;trace=new TraceStroke(strokes[stroke]);if(Number.isFinite(state.partial)&&state.partial>=0&&state.partial<trace.path.length)trace.progress=state.partial;offSince=0;const pos=trace.position();walker=[pos[0]-34,pos[1]+64];$('title').textContent=({'abc':'ฝึกเขียน ABC','thai':'สวน ก–ฮ','rail':'รถรางตัวเลข','battle':'ประลองไคจู'})[mode]+' · '+item.label;}
function overlay(title,text,button,action){paused=true;$('overlayTitle').textContent=title;$('overlayText').textContent=text;$('continue').textContent=button;$('overlay').hidden=false;$('continue').onclick=()=>{$('overlay').hidden=true;paused=false;last=0;action()}}
function beginSuccess(){trace.up();offSince=0;const failed=state.mode==='abc'&&state.mistakes>0;state.stroke=Math.max(0,strokes.length-1);state.done=state.done.slice(0,state.stroke);state.partial=0;state.pending=failed?'mistake':'success';save();anim={kind:failed?'mistake':'success',elapsed:0,duration:failed?3.8:state.mode==='abc'?5.4:state.mode==='rail'?2.5:1.6,launch:walker?walker.slice():[130,620]};$('reset').disabled=true;}
function retryABC(){delete state.pending;state.stroke=0;state.done=[];state.partial=0;state.mistakes=0;loadLetter();save();msg.textContent='ลองลากตามเส้นอีกครั้งนะ'}
function success(){delete state.pending;state.mistakes=0;state.partial=0;state.stroke=0;state.done=[];if(state.mode==='battle'){state.enemyHp=Math.max(0,state.enemyHp-1);state.index++;if(state.enemyHp===0||state.index===52){const finish=state.index>=52;if(finish)state.index=0;save();overlay('ชนะรอบนี้!','พักสายตาได้ แล้วค่อยเล่นต่อ',finish?'กลับเมนู':'รอบต่อไป',()=>{if(finish){state.index=0;state.hp=5;state.enemyHp=5;save();back()}else{state.hp=5;state.enemyHp=Math.min(5,26-state.index%26);state.hero=rand(11);state.enemy=(state.hero+1+rand(10))%11;loadLetter();save()}});return;}}else{state.index++;if(state.mode==='rail'){const end=state.range===11?20:10;if(state.index>=end){state.index=state.range===11?10:0;state.seconds=0;save();overlay('ออกจากอุโมงค์สำเร็จ!','เขียนครบชุดแล้ว พักสายตากันนะ','กลับเมนู',()=>{state.index=state.range===11?10:0;save();back()});return}state.track=(state.track+1+rand(6))%7;state.scene=rand(6);state.enemy=(state.enemy+1+rand(10))%11;state.seconds=0;}else if(state.index>=(state.mode==='thai'?44:52)){state.index=0;save();overlay('เขียนครบแล้ว!','เก่งมาก พักสายตากันนะ','กลับเมนู',()=>{state.index=0;save();back()});return;}}loadLetter();save()}
function failBattle(){if(paused||anim||state.mode!=='battle')return;offSince=0;trace.up();anim={kind:'counter',elapsed:0,duration:1.6};$('reset').disabled=true;}
function finishCounter(){state.hp=Math.max(0,state.hp-1);state.stroke=0;state.done=[];state.partial=0;if(!state.hp){save();overlay('ลองอีกครั้งนะ','พักก่อนก็ได้ แล้วค่อยกลับมาเขียนตัวเดิม','ลองอีกครั้ง',()=>{state.hp=5;loadLetter();save()})}else{loadLetter();save();msg.textContent='ลองลากตามเส้นอีกครั้งนะ'}}
function pointer(e){const b=c.getBoundingClientRect();return [(e.clientX-b.left)*1280/b.width,(e.clientY-b.top)*800/b.height]}
c.addEventListener('pointerdown',e=>{if(paused||anim||!state)return;e.preventDefault();c.setPointerCapture(e.pointerId);trace.down(pointer(e))});
c.addEventListener('pointermove',e=>{if(!state||paused||anim||!trace.active)return;e.preventDefault();const events=e.getCoalescedEvents?.();for(const p of (events?.length?events:[e])){const update=trace.move(pointer(p));if(update.becameInvalid&&state.mode==='abc')state.mistakes++;if(trace.offPath){if(!offSince)offSince=performance.now()}else offSince=0;if(trace.completed){state.done.push(trace.path.length);state.stroke++;state.partial=0;if(state.stroke>=strokes.length){beginSuccess();return}stroke=state.stroke;trace=new TraceStroke(strokes[stroke]);offSince=0;save();break}}});
function up(){if(!state||paused||anim)return;offSince=0;trace.up();state.partial=trace.progress;save()};c.addEventListener('pointerup',up);c.addEventListener('pointercancel',up);
$('hint').onclick=()=>{msg.textContent='เริ่มที่จุดสีส้ม หรือจุดที่ลากค้างไว้'};$('reset').onclick=()=>{state.stroke=0;state.done=[];state.partial=0;state.mistakes=0;loadLetter();save()};function back(){anim=null;game.hidden=true;menu.hidden=false;state=null;location.reload()}$('home').onclick=back;
function line(points,color,width,dash=[]){ctx.beginPath();points.forEach((p,i)=>i?ctx.lineTo(...p):ctx.moveTo(...p));ctx.lineCap='round';ctx.lineJoin='round';ctx.lineWidth=width;ctx.strokeStyle=color;ctx.setLineDash(dash);ctx.stroke();ctx.setLineDash([])}
function portion(path,progress){const p=path.points,cs=path.cumulative;let out=[p[0]];for(let i=1;i<p.length;i++){if(cs[i]<=progress)out.push(p[i]);else{let t=(progress-cs[i-1])/(cs[i]-cs[i-1]||1);if(t>0)out.push([p[i-1][0]+(p[i][0]-p[i-1][0])*t,p[i-1][1]+(p[i][1]-p[i-1][1])*t]);break}}return out}
function cover(name,x,y,w,h){const i=img(name);if(!i.complete||!i.naturalWidth)return;const scale=Math.max(w/i.naturalWidth,h/i.naturalHeight);const sw=w/scale,sh=h/scale;ctx.drawImage(i,(i.naturalWidth-sw)/2,(i.naturalHeight-sh)/2,sw,sh,x,y,w,h)}
function character(name,cx,ground,w,h,flip=false,alpha=1){const i=img(name);if(!i.complete||!i.naturalWidth)return;const box=fitSprite(i.naturalWidth,i.naturalHeight,cx,ground,w,h);ctx.save();ctx.globalAlpha=alpha;if(flip){ctx.translate(box.x+box.w,box.y);ctx.scale(-1,1);ctx.drawImage(i,0,0,box.w,box.h)}else ctx.drawImage(i,box.x,box.y,box.w,box.h);ctx.restore()}
function pose(n,action){if(n===0||n===10)return `battle_${n===0?'main':'crystal'}_${action}.webp`;return names[n]}
function fraction(){let sum=0,done=0;for(let i=0;i<strokes.length;i++){const length=paths[i].length;sum+=length;if(i<stroke)done+=length;else if(i===stroke)done+=trace.progress}return sum?Math.max(0,Math.min(1,done/sum)):0}
function beam(from,to,t,hue){if(t<.18||t>.86)return;const progress=Math.min(1,(t-.18)/.45);const x=from+(to-from)*progress;ctx.save();ctx.strokeStyle=`hsla(${hue},85%,70%,.65)`;ctx.lineWidth=11;ctx.lineCap='round';ctx.beginPath();ctx.moveTo(from,400);ctx.lineTo(x,400+Math.sin(t*9)*8);ctx.stroke();ctx.fillStyle=`hsla(${hue},90%,72%,.9)`;ctx.beginPath();ctx.arc(x,400+Math.sin(t*9)*8,14,0,Math.PI*2);ctx.fill();ctx.restore()}
const segment=(v,a,b)=>Math.max(0,Math.min(1,(v-a)/(b-a)));
const smooth=v=>v*v*(3-2*v);
function fireBreath(fromX,fromY,toX,toY,progress){const reach=segment(progress,.34,.5),alpha=Math.min(segment(progress,.34,.38),1-segment(progress,.74,.8));if(reach<=.01||alpha<=.01)return;for(let i=23;i>=0;i--){const u=i/23,along=u*reach,x=fromX+(toX-fromX)*along,y=fromY+(toY-fromY)*along+Math.sin(sceneClock*15+i*.9)*(5+16*u)-26*along*(1-along),r=(11+28*u)*(.88+.12*Math.sin(sceneClock*22+i*1.7));const grad=ctx.createRadialGradient(x,y,0,x,y,r);grad.addColorStop(0,`rgba(255,237,161,${.9*alpha})`);grad.addColorStop(.5,`rgba(255,130,36,${.5*alpha})`);grad.addColorStop(1,'rgba(226,59,20,0)');ctx.fillStyle=grad;ctx.beginPath();ctx.arc(x,y,r,0,Math.PI*2);ctx.fill()}}
function guideMonster(){if(state.mode!=='abc')return;let cx=walker[0],ground=walker[1],w=100,h=110,poseName='idle',flip=false;if(anim){const a=anim.kind==='mistake'?animationProgress(anim.elapsed,anim.duration):Math.min(1,anim.elapsed/4.2),origin=anim.launch||walker;const rise=smooth(segment(a,0,.2));ground=origin[1]+(620-origin[1])*rise;w=100+200*rise;h=110+240*rise;if(anim.kind==='mistake'){const approach=smooth(segment(a,0,.45)),retreat=smooth(segment(a,.55,1));cx=origin[0]+(530-origin[0])*approach;cx=cx+(130-cx)*retreat;flip=a>.5}else{cx=origin[0]+(690-origin[0])*smooth(segment(a,0,.3));poseName=a<.25?'idle':a<.34?'windup':a<.75?'release':'victory'}}character(pose(0,poseName),cx,ground+Math.sin(sceneClock*8)*2,w,h,flip)}
function building(progress){
 ctx.save();const tier=(state.index%26)/25;ctx.translate(1020,600);ctx.scale(1+tier*.3,1+tier*.5);ctx.translate(-1020,-600);const impact=smooth(segment(progress,.5,.85));
 if(!impact){ctx.fillStyle='#773c36';ctx.fillRect(1012,370,135,230);ctx.fillStyle='#be6d51';ctx.fillRect(1020,380,110,210);ctx.fillStyle='#e7a16a';ctx.fillRect(1020,380,110,14);ctx.fillStyle='#ffd47d';for(let y=400;y<570;y+=48)for(let x=1035;x<1120;x+=35)ctx.fillRect(x,y,18,25);ctx.restore();return;}
 for(let row=0;row<4;row++)for(let col=0;col<3;col++){ctx.save();const x=1020+col*37+(col-1)*impact*95,y=380+row*52+impact*(100+row*20);ctx.translate(x+17,y+22);ctx.rotate((col-1)*impact*.6);ctx.globalAlpha=1-impact*.75;ctx.fillStyle=(row+col)%2?'#a45b46':'#c47c56';ctx.fillRect(-17,-22,34,48);ctx.fillStyle='#ffd47d';ctx.fillRect(-8,-12,15,20);ctx.restore();}
 ctx.save();ctx.fillStyle=`rgba(196,170,142,${Math.sin(impact*Math.PI)*.55})`;for(let i=0;i<6;i++){ctx.beginPath();ctx.arc(1005+i*27,595-impact*18,17+impact*22,0,Math.PI*2);ctx.fill()}ctx.restore();ctx.restore();
}
function railBoard(escape) {
 const points=routes[state.track], rails=[[],[]];
 cover(scenes[state.scene],470,90,810,650);
 line(points,'#70513e',22);
 let distance=0;
 for(let i=0;i<points.length;i++){
   const p=points[i], a=points[Math.max(0,i-1)], b=points[Math.min(points.length-1,i+1)];
   const angle=Math.atan2(b[1]-a[1],b[0]-a[0]), nx=-Math.sin(angle), ny=Math.cos(angle);
   if(i>0)distance+=Math.hypot(p[0]-a[0],p[1]-a[1]);
   if(distance>=17){line([[p[0]-nx*15,p[1]-ny*15],[p[0]+nx*15,p[1]+ny*15]],'#b98555',6);distance%=17;}
   rails[0].push([p[0]-nx*7,p[1]-ny*7]);rails[1].push([p[0]+nx*7,p[1]+ny*7]);
 }
 for(const rail of rails)line(rail,'#d8dde0',4);
 const writing=.26+.25*fraction(), chasing=Math.max(0,writing-Math.max(.015,.13-.115*state.seconds/90));
 const train=pointOnRoute(points,writing+(1-writing)*Math.min(1,escape/.85));
 const chaser=pointOnRoute(points,chasing), ahead=pointOnRoute(points,chasing+.015);
 const [exitX,exitY]=points.at(-1);
 character('rail_tunnel.png',exitX,exitY+14,180,120);
 if(!anim && !paused){
   const attack=(state.seconds%6)/6;
   if(attack>.68){
     const t=segment(attack,.68,1), direction=ahead[0]>=chaser[0]?1:-1;
     ctx.save();
     ctx.globalAlpha=Math.sin(t*Math.PI)*.66;
     line([[chaser[0]+direction*34,chaser[1]-57],[chaser[0]+(train[0]-chaser[0])*t, chaser[1]-57+(train[1]-chaser[1]+22)*t]],state.enemy===10?'#e4adff':state.enemy===9?'#79e1f9':'#ffc064',9);
     ctx.restore();
   }
 }
 character(names[state.enemy],chaser[0],chaser[1]+14-(anim||paused?0:3*Math.abs(Math.sin(sceneClock*5))),116,100,ahead[0]<chaser[0]);
 const entering=segment(escape,.78,1), size=100*(1-.55*entering);
 character('rail_cart_child.png',train[0],train[1]+12-35*entering,size*1.7,size,false,1-entering);
 if(escape>.87){ctx.fillStyle=`rgba(30,23,32,${smooth(segment(escape,.87,1))})`;ctx.fillRect(470,90,810,650);}
}
function sprite(mode){const a=anim?(state.mode==='abc'&&anim.kind==='success'?Math.min(1,anim.elapsed/4.2):animationProgress(anim.elapsed,anim.duration)):0,bob=Math.sin(sceneClock*2)*4;ctx.save();ctx.beginPath();ctx.rect(470,90,810,650);ctx.clip();if(mode==='rail'){
 railBoard(anim?.kind==='success'?a:0);
 }else{
 cover('battle_arena_back.webp',470,90,810,650);cover('battle_arena_mid.webp',470,90,810,650);cover('battle_arena_ground.webp',470,90,810,650);if(mode==='battle'){
 const t=anim?.elapsed??0, playerAttacks=anim?.kind==='success';
 const step=36*segment(t,.3,.5)*(1-segment(t,1,1.6)), recoil=16*segment(t,1.03,1.05)*(1-segment(t,1.05,1.55));
 const playerX=690+(playerAttacks?step:-recoil), enemyX=1080+(playerAttacks?recoil:-step);
 const attackerPose=t<.35?'windup':'release', defenderPose=t>=1.05?'hit':'idle';
 character(pose(state.hero,anim?(playerAttacks?attackerPose:defenderPose):'idle'),playerX,620+bob,300,350);
 character(pose(state.enemy,anim?(playerAttacks?defenderPose:attackerPose):'idle'),enemyX,620-bob,300,350,true);
 if(t>=.35&&t<=1.05)beam(playerAttacks?playerX+100:enemyX-100,playerAttacks?enemyX-75:playerX+75,.18+segment(t,.35,1.05)*.66,[28,190,280,42,12,120,285,220,15,180,270][playerAttacks?state.hero:state.enemy]);
 }else{const successful=anim?.kind==='success';building(successful?a:0);if(successful){const box=fitSprite(564,431,690,620+Math.sin(sceneClock*8)*2,300,350),tier=(state.index%26)/25;fireBreath(box.x+box.w*519/564,box.y+box.h*228/431,1020,600-210*(1+tier*.5)*.55,a)}}
 }ctx.restore();if(mode==='battle'){
 const hit=anim?.elapsed>=1.05, hp=Math.max(0,state.hp-Number(hit&&anim?.kind==='counter')), enemyHp=Math.max(0,state.enemyHp-Number(hit&&anim?.kind==='success'));
 ctx.font='bold 30px system-ui';ctx.fillStyle='#fff';
 ctx.fillText('YOU  '+'●'.repeat(hp)+'○'.repeat(5-hp),510,155);
 ctx.fillText('COM  '+'●'.repeat(enemyHp)+'○'.repeat(5-enemyHp),945,155);
 }}
function render(t){if(state){const dt=last&&!document.hidden?Math.min((t-last)/1000,.1):0;last=t;if(!document.hidden&&!paused){sceneClock+=dt;if(anim){anim.elapsed+=dt;if(anim.elapsed>=anim.duration){const kind=anim.kind;anim=null;$('reset').disabled=false;if(kind==='success')success();else if(kind==='mistake')retryABC();else finishCounter();}}else{if(state.mode==='abc'){const pos=trace.position(),k=Math.min(1,dt*9);walker[0]+=(pos[0]-34-walker[0])*k;walker[1]+=(pos[1]+64-walker[1])*k}if(state.mode==='rail')state.seconds=(state.seconds||0)+dt;if(state.mode==='battle'&&offSince&&t-offSince>=1200)failBattle();if(state.mode==='rail'&&state.seconds>=90){state.seconds=0;state.stroke=0;state.done=[];state.partial=0;loadLetter();save();overlay('ลองอีกครั้งนะ','รถรางพร้อมออกเดินทางอีกครั้ง','เริ่มใหม่',()=>{})}}}ctx.clearRect(0,0,1280,800);ctx.fillStyle='#fff4db';ctx.fillRect(0,0,1280,800);sprite(state.mode);ctx.fillStyle='#fffdf5';ctx.fillRect(20,145,445,500);ctx.strokeStyle='#e5c9a5';ctx.lineWidth=4;ctx.strokeRect(20,145,445,500);for(let i=0;i<strokes.length;i++){const path=paths[i];line(path.points,'#e0d8d4',24,[3,17]);if(i<stroke)line(path.points,'#4ca694',18);else if(i===stroke)line(portion(trace.path,trace.progress),'#4ca694',18)}guideMonster();const p=trace.position();ctx.beginPath();ctx.arc(p[0],p[1],15,0,Math.PI*2);ctx.fillStyle='#f28530';ctx.fill();ctx.font='bold 25px system-ui';ctx.fillStyle='#6b4d44';ctx.fillText('ลากตามเส้น · '+(stroke+1)+' / '+strokes.length,35,125);if(state.mode==='rail'){ctx.fillText('เวลา '+Math.max(0,Math.ceil(90-state.seconds))+' วินาที',980,205)}}else last=0;requestAnimationFrame(render)}
document.addEventListener('visibilitychange',()=>{last=0;if(document.hidden&&state&&!anim){offSince=0;trace.up();state.partial=trace.progress;save()}});init();requestAnimationFrame(render);
