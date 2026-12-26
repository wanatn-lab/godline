import {OnlineRun,showLeaderboard} from './leaderboard.mjs';
import {leaderboardEndpoint} from './leaderboard-preview-config.mjs';
let onlineRun=null;
import {TraceStroke} from './tracing.mjs';
import {loadProgress,saveProgress,browserStorage} from './progress.mjs';
import {fitSprite,pointOnRoute,animationProgress} from './motion.mjs';
import {routes} from './rail.mjs';
import {garden,drawTower,towerSize} from './abc-art.mjs';
import {BackgroundMusic} from './music-preview.mjs?v=2';
import {SoundEffects} from './sfx.mjs';
const $=id=>document.getElementById(id), c=$('canvas'), screen=c.getContext('2d'), menu=$('menu'), game=$('game'), msg=$('message');
const stage=document.createElement('canvas');
stage.width=1280;stage.height=800;
const ctx=stage.getContext('2d');
const portrait=matchMedia('(orientation: portrait)');
const scene=$('scene').getContext('2d');
const gardenArt=document.createElement('canvas');
gardenArt.width=1280;gardenArt.height=800;
garden(gardenArt.getContext('2d'),1280,800);
const writingCrop={x:0,y:86,w:470,h:588};
const sceneCrop={x:470,y:90,w:790,h:650};
function present(){
  const crop=portrait.matches?writingCrop:{x:0,y:0,w:1280,h:800};
  if(c.width!==crop.w||c.height!==crop.h){c.width=crop.w;c.height=crop.h;}
  screen.drawImage(stage,crop.x,crop.y,crop.w,crop.h,0,0,c.width,c.height);
  if(portrait.matches){
    scene.drawImage(stage,sceneCrop.x,sceneCrop.y,sceneCrop.w,sceneCrop.h,0,0,sceneCrop.w,sceneCrop.h);
  }
}
const asset=name=>'assets/'+name.replace(/\.png$/,'.webp');
const names=['monster.png','monster_bird.png','monster_dragon.png','monster_stone.png','monster_gorilla.png','monster_emerald.png','monster_violet.png','monster_abyss.png','monster_lava.png','monster_tidal.png','monster_crystal.png'];
const scenes=['rail_mine.png','rail_woodland.png','rail_desert.png','rail_park.png','rail_volcano.png','rail_ruins.png'];
const cache=new Map();function img(name){if(!cache.has(name)){let i=new Image();i.src=asset(name);cache.set(name,i)}return cache.get(name)}
const rand=n=>Math.floor(Math.random()*n);let data=null,state=null,strokes=[],paths=[],stroke=0,trace=null,offSince=0,paused=false,storage=browserStorage(),storageSafe=true,last=0,anim=null,sceneClock=0,walker=null;
const sfx=new SoundEffects({storage:storage.ok?storage.value:null});
function updateEffectsButton(){ $('effects').textContent=sfx.enabled?'เอฟเฟกต์ เปิด':'เอฟเฟกต์ ปิด'; $('effects').setAttribute('aria-pressed',String(sfx.enabled)); }
updateEffectsButton();
$('effects').onclick=()=>{sfx.setEnabled(!sfx.enabled);updateEffectsButton();if(sfx.enabled){sfx.play('ui_tap');syncRailSound();}};
function syncRailSound(){if(state?.mode==='rail'&&!paused&&!anim&&!document.hidden)sfx.play('cart_roll_loop',.15,true);else sfx.stopLoop();}
let soundTick=-1, soundStep=-1, soundChase=-1;
const music=new BackgroundMusic({storage:storage.ok?storage.value:null,onBlocked:()=>{msg.textContent='แตะปุ่มเพลงเพื่อเปิดเสียง';}});
function updateMusicButton(){
 $('music').textContent=music.enabled?'เพลง เปิด':'เพลง ปิด';
 $('music').setAttribute('aria-pressed',String(music.enabled));
}
updateMusicButton();
$('music').onclick=()=>{if(music.blocked)music.play();else music.setEnabled(!music.enabled);updateMusicButton();};
async function init(){try{let r=await fetch('glyphs.json');if(!r.ok)throw Error();data=await r.json()}catch{$('loadError').textContent='โหลดข้อมูลเกมไม่สำเร็จ กรุณาเปิดหน้านี้ใหม่';document.querySelectorAll('[data-mode]').forEach(b=>b.disabled=true)}}
function storageKey(mode,range){return mode==='rail'?'rail_'+range:mode}
function save(){if(!storage.ok||!storageSafe)return;const r=saveProgress(storage.value,storageKey(state.mode,state.range),state);if(!r.ok){storageSafe=false;msg.textContent='บันทึกในเบราว์เซอร์ไม่ได้ ความคืบหน้าอาจหายเมื่อปิดหน้า'}}
function valid(s,mode){return s&&s.mode===mode&&Number.isInteger(s.index)&&s.index>=0&&s.index<(mode==='thai'?44:mode==='rail'?20:52)&&Number.isInteger(s.stroke)&&s.stroke>=0&&Array.isArray(s.done)&&s.done.length===s.stroke&&s.done.length<=8&&s.done.every(n=>Number.isFinite(n)&&n>=0)&&Number.isInteger(s.hp)&&s.hp>=0&&s.hp<=5&&Number.isInteger(s.enemyHp)&&s.enemyHp>=0&&s.enemyHp<=5&&Number.isInteger(s.scene)&&s.scene>=0&&s.scene<scenes.length&&Number.isInteger(s.track)&&s.track>=0&&s.track<routes.length&&Number.isInteger(s.hero)&&s.hero>=0&&s.hero<names.length&&Number.isInteger(s.enemy)&&s.enemy>=0&&s.enemy<names.length&&Number.isFinite(s.seconds)&&s.seconds>=0&&(mode!=='rail'||s.seconds<=90)&&(mode!=='rail'||((s.range===1&&s.index<10)||(s.range===11&&s.index>=10)));}
function setup(mode,range){const length=mode==='thai'?44:mode==='rail'?20:52;state={mode,index:mode==='rail'&&range===11?10:0,stroke:0,done:[],scene:rand(6),track:rand(7),hero:mode==='abc'?0:rand(11),enemy:rand(11),hp:5,enemyHp:5,seconds:0,mistakes:0,range:range||1};if(state.enemy===state.hero)state.enemy=(state.enemy+1)%11;}
function start(mode,range){if(!data)return;sfx.resume();soundTick=soundStep=soundChase=-1;music.start(mode);storageSafe=storage.ok;msg.textContent='';let saved=storage.ok?loadProgress(storage.value,storageKey(mode,range||1)):{ok:false};if(saved.ok&&saved.value&&valid(saved.value,mode)&&!(mode==='rail'&&range&&saved.value.range!==range))state=saved.value;else{if(!saved.ok||(saved.value&&!valid(saved.value,mode))){storageSafe=false;msg.textContent='ไม่สามารถอ่านข้อมูลเดิมได้ จึงยังไม่เขียนทับข้อมูลที่บันทึกไว้'}setup(mode,range)}if(mode==='abc'){state.hero=0;if(!Number.isInteger(state.mistakes)||state.mistakes<0)state.mistakes=0}menu.hidden=true;game.hidden=false;game.dataset.mode=mode;document.body.classList.add('playing');window.scrollTo(0,0);$('overlay').hidden=true;paused=false;anim=null;loadLetter();if(leaderboardEndpoint&&['abc','rail'].includes(mode)){const board=mode==='abc'?'abc-52':state.range===11?'rail-11-20':'rail-1-10';onlineRun=new OnlineRun({endpoint:leaderboardEndpoint,board,storage:storage.ok?storage.value:null});const first=mode==='rail'&&state.range===11?10:0;onlineRun.start({resume:state.index!==first||state.stroke>0||state.partial>0}).catch(e=>{msg.textContent=e.message})}if(state.pending==='success'){delete state.pending;success()}else if(state.pending==='mistake'){retryABC()}else save();syncRailSound()}
function chooseMode(mode){if(!['abc','rail','battle'].includes(mode))return;if(mode==='rail'){menu.innerHTML='<h1>เลือกชุดตัวเลข</h1><div class="choices"><button id="r1">1–10</button><button id="r11">11–20</button></div><p><button id="back">← กลับ</button></p>';$('r1').onclick=()=>start('rail',1);$('r11').onclick=()=>start('rail',11);$('back').onclick=()=>location.reload();}else start(mode)}
document.querySelectorAll('[data-mode]').forEach(b=>b.onclick=()=>chooseMode(b.dataset.mode));
function loadLetter(){const mode=state.mode, source=mode==='rail'?data.numbers:data.abc;const item=source[state.index];const shift=-275;strokes=item.strokes.map(s=>s.map(([x,y])=>[x+shift,y]));if(!Number.isInteger(state.stroke)||state.stroke>=strokes.length||state.stroke<0||state.done.length>state.stroke){state.stroke=0;state.done=[]}paths=strokes.map(path=>new TraceStroke(path).path);stroke=state.stroke;trace=new TraceStroke(strokes[stroke]);if(Number.isFinite(state.partial)&&state.partial>=0&&state.partial<trace.path.length)trace.progress=state.partial;offSince=0;const pos=trace.position();walker=[pos[0]-34,pos[1]+64];$('title').textContent=({'abc':'ไคจูถล่มตึก','rail':'รถรางตัวเลข','battle':'ประลองไคจู'})[mode]+' · '+item.label;preloadScene();}
function overlay(title,text,button,action){paused=true;if(onlineRun&&(title==='ออกจากอุโมงค์สำเร็จ!'||title==='เขียนครบแล้ว!'))showLeaderboard(onlineRun);sfx.stopAll();if(title.includes('ชนะ')||title.includes('สำเร็จ')||title.includes('ครบ'))sfx.play('round_win');else sfx.play('round_retry');music.suspend();$('overlayTitle').textContent=title;$('overlayText').textContent=text;$('continue').textContent=button;$('overlay').hidden=false;$('continue').onclick=()=>{$('overlay').hidden=true;paused=false;last=0;music.resume();action();syncRailSound()}}
function beginSuccess(){sfx.stopLoop();trace.up();offSince=0;const failed=state.mode==='abc'&&state.mistakes>0;state.stroke=Math.max(0,strokes.length-1);state.done=state.done.slice(0,state.stroke);state.partial=0;state.pending=failed?'mistake':'success';save();anim={kind:failed?'mistake':'success',elapsed:0,duration:failed?3.8:state.mode==='abc'?5.4:state.mode==='rail'?2.5:1.6,launch:walker?walker.slice():[130,620]};$('reset').disabled=true;sfx.play(failed?'trace_retry':'trace_complete');}
function retryABC(){delete state.pending;state.stroke=0;state.done=[];state.partial=0;state.mistakes=0;loadLetter();save();msg.textContent='ลองลากตามเส้นอีกครั้งนะ'}
function success(){delete state.pending;state.mistakes=0;state.partial=0;state.stroke=0;state.done=[];if(state.mode==='battle'){state.enemyHp=Math.max(0,state.enemyHp-1);state.index++;if(state.enemyHp===0||state.index===52){const finish=state.index>=52;if(finish)state.index=0;save();overlay('ชนะรอบนี้!','พักสายตาได้ แล้วค่อยเล่นต่อ',finish?'กลับเมนู':'รอบต่อไป',()=>{if(finish){state.index=0;state.hp=5;state.enemyHp=5;save();back()}else{state.hp=5;state.enemyHp=Math.min(5,26-state.index%26);state.hero=rand(11);state.enemy=(state.hero+1+rand(10))%11;loadLetter();save()}});return;}}else{state.index++;if(state.mode==='rail'){const end=state.range===11?20:10;if(state.index>=end){state.index=state.range===11?10:0;state.seconds=0;save();overlay('ออกจากอุโมงค์สำเร็จ!','เขียนครบชุดแล้ว พักสายตากันนะ','กลับเมนู',()=>{state.index=state.range===11?10:0;save();back()});return}state.track=(state.track+1+rand(6))%7;state.scene=rand(6);state.enemy=(state.enemy+1+rand(10))%11;state.seconds=0;soundTick=soundStep=soundChase=-1;}else if(state.index>=(state.mode==='thai'?44:52)){state.index=0;save();overlay('เขียนครบแล้ว!','เก่งมาก พักสายตากันนะ','กลับเมนู',()=>{state.index=0;save();back()});return;}}loadLetter();save()}
function failBattle(){if(paused||anim||state.mode!=='battle')return;offSince=0;trace.up();anim={kind:'counter',elapsed:0,duration:1.6};$('reset').disabled=true;}
function finishCounter(){state.hp=Math.max(0,state.hp-1);state.stroke=0;state.done=[];state.partial=0;if(!state.hp){save();overlay('ลองอีกครั้งนะ','พักก่อนก็ได้ แล้วค่อยกลับมาเขียนตัวเดิม','ลองอีกครั้ง',()=>{state.hp=5;loadLetter();save()})}else{loadLetter();save();msg.textContent='ลองลากตามเส้นอีกครั้งนะ'}}
function pointer(event){
  const bounds=c.getBoundingClientRect();
  const scale=Math.min(bounds.width/c.width,bounds.height/c.height);
  const left=bounds.left+(bounds.width-c.width*scale)/2;
  const top=bounds.top+(bounds.height-c.height*scale)/2;
  const crop=portrait.matches?writingCrop:{x:0,y:0};
  return [(event.clientX-left)/scale+crop.x,(event.clientY-top)/scale+crop.y];
}

let activePointer=null;
c.addEventListener('pointerdown',event=>{
  if(paused||anim||!state||activePointer!==null||event.button!==0)return;
  const point=pointer(event);
  const [x,y]=point;
  if(x<0||x>465||y<86||y>660||!trace.down(point))return;
  event.preventDefault();
  sfx.play('trace_start',.25);
  activePointer=event.pointerId;
  c.setPointerCapture(activePointer);
});
c.addEventListener('pointermove',event=>{
  if(event.pointerId!==activePointer||paused||anim||!trace?.active)return;
  event.preventDefault();
  const events=event.getCoalescedEvents?.();
  for(const sample of (events?.length?events:[event])){
    const update=trace.move(pointer(sample));
    if(update.becameInvalid&&state.mode==='abc')state.mistakes++;
    if(trace.offPath){if(!offSince)offSince=performance.now();}
    else offSince=0;
    if(!trace.completed)continue;
    state.done.push(trace.path.length);
    state.stroke++;
    state.partial=0;
    if(state.stroke>=strokes.length){beginSuccess();return;}
    stroke=state.stroke;
    trace=new TraceStroke(strokes[stroke]);
    offSince=0;
    save();
    break;
  }
});
function stopTracing(){
  if(activePointer===null)return;
  const pointerId=activePointer;
  activePointer=null;
  if(c.hasPointerCapture(pointerId))c.releasePointerCapture(pointerId);
  if(!state||paused||anim)return;
  offSince=0;
  trace.up();
  state.partial=trace.progress;
  save();
}
function finishPointer(event){if(event.pointerId===activePointer)stopTracing();}
for(const type of ['pointerup','pointercancel','lostpointercapture']){
  c.addEventListener(type,finishPointer);
}
portrait.addEventListener('change',stopTracing);
$('hint').onclick=()=>{msg.textContent='เริ่มที่จุดสีส้ม หรือจุดที่ลากค้างไว้'};$('reset').onclick=()=>{state.stroke=0;state.done=[];state.partial=0;state.mistakes=0;loadLetter();save()};function back(){sfx.stopAll();music.stop();anim=null;game.hidden=true;menu.hidden=false;state=null;location.reload()}$('home').onclick=back;
function line(points,color,width,dash=[]){ctx.beginPath();points.forEach((p,i)=>i?ctx.lineTo(...p):ctx.moveTo(...p));ctx.lineCap='round';ctx.lineJoin='round';ctx.lineWidth=width;ctx.strokeStyle=color;ctx.setLineDash(dash);ctx.stroke();ctx.setLineDash([])}
function portion(path,progress){const p=path.points,cs=path.cumulative;let out=[p[0]];for(let i=1;i<p.length;i++){if(cs[i]<=progress)out.push(p[i]);else{let t=(progress-cs[i-1])/(cs[i]-cs[i-1]||1);if(t>0)out.push([p[i-1][0]+(p[i][0]-p[i-1][0])*t,p[i-1][1]+(p[i][1]-p[i-1][1])*t]);break}}return out}
function cover(name,x,y,w,h){const i=img(name);if(!i.complete||!i.naturalWidth)return;const scale=Math.max(w/i.naturalWidth,h/i.naturalHeight);const sw=w/scale,sh=h/scale;ctx.drawImage(i,(i.naturalWidth-sw)/2,(i.naturalHeight-sh)/2,sw,sh,x,y,w,h)}
function character(name,cx,ground,w,h,flip=false,alpha=1){const i=img(name);if(!i.complete||!i.naturalWidth)return;const box=fitSprite(i.naturalWidth,i.naturalHeight,cx,ground,w,h);ctx.save();ctx.globalAlpha=alpha;if(flip){ctx.translate(box.x+box.w,box.y);ctx.scale(-1,1);ctx.drawImage(i,0,0,box.w,box.h)}else ctx.drawImage(i,box.x,box.y,box.w,box.h);ctx.restore()}
function pose(n,action){if(n===0||n===10)return `battle_${n===0?'main':'crystal'}_${action}.webp`;return names[n]}
function preloadScene(){
 if(state.mode==='abc'){
   for(const action of ['idle','windup','release','victory'])img(pose(0,action));
 }else if(state.mode==='rail'){
   for(const name of [scenes[state.scene],names[state.enemy],'rail_cart_child.png','rail_tunnel.png'])img(name);
 }else{
   for(const layer of ['back','mid','ground'])img(`battle_arena_${layer}.webp`);
   for(const fighter of [state.hero,state.enemy])
     for(const action of ['idle','windup','release','hit'])img(pose(fighter,action));
 }
}
function fraction(){let sum=0,done=0;for(let i=0;i<strokes.length;i++){const length=paths[i].length;sum+=length;if(i<stroke)done+=length;else if(i===stroke)done+=trace.progress}return sum?Math.max(0,Math.min(1,done/sum)):0}
function beam(from,to,t,hue){if(t<.18||t>.86)return;const progress=Math.min(1,(t-.18)/.45);const x=from+(to-from)*progress;ctx.save();ctx.strokeStyle=`hsla(${hue},85%,70%,.65)`;ctx.lineWidth=11;ctx.lineCap='round';ctx.beginPath();ctx.moveTo(from,400);ctx.lineTo(x,400+Math.sin(t*9)*8);ctx.stroke();ctx.fillStyle=`hsla(${hue},90%,72%,.9)`;ctx.beginPath();ctx.arc(x,400+Math.sin(t*9)*8,14,0,Math.PI*2);ctx.fill();ctx.restore()}
const segment=(v,a,b)=>Math.max(0,Math.min(1,(v-a)/(b-a)));
const smooth=v=>v*v*(3-2*v);
function fireBreath(fromX,fromY,toX,toY,progress){const reach=segment(progress,.34,.5),alpha=Math.min(segment(progress,.34,.38),1-segment(progress,.74,.8));if(reach<=.01||alpha<=.01)return;for(let i=23;i>=0;i--){const u=i/23,along=u*reach,x=fromX+(toX-fromX)*along,y=fromY+(toY-fromY)*along+Math.sin(sceneClock*15+i*.9)*(5+16*u)-26*along*(1-along),r=(11+28*u)*(.88+.12*Math.sin(sceneClock*22+i*1.7));const grad=ctx.createRadialGradient(x,y,0,x,y,r);grad.addColorStop(0,`rgba(255,237,161,${.9*alpha})`);grad.addColorStop(.5,`rgba(255,130,36,${.5*alpha})`);grad.addColorStop(1,'rgba(226,59,20,0)');ctx.fillStyle=grad;ctx.beginPath();ctx.arc(x,y,r,0,Math.PI*2);ctx.fill()}}
function guideMonster(){if(state.mode!=='abc')return;let cx=walker[0],ground=walker[1],w=100,h=110,poseName='idle',flip=false;if(anim){const a=anim.kind==='mistake'?animationProgress(anim.elapsed,anim.duration):Math.min(1,anim.elapsed/4.2),origin=anim.launch||walker;const rise=smooth(segment(a,0,.2));ground=origin[1]+(686-origin[1])*rise;w=100+200*rise;h=110+240*rise;if(anim.kind==='mistake'){const approach=smooth(segment(a,0,.45)),retreat=smooth(segment(a,.55,1));cx=origin[0]+(530-origin[0])*approach;cx=cx+(130-cx)*retreat;flip=a>.5}else{cx=origin[0]+(690-origin[0])*smooth(segment(a,0,.3));poseName=a<.25?'idle':a<.34?'windup':a<.75?'release':'victory'}}character(pose(0,poseName),cx,ground+Math.sin(sceneClock*8)*2,w,h,flip)}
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
 }else if(mode==='battle'){
 cover('battle_arena_back.webp',470,90,810,650);cover('battle_arena_mid.webp',470,90,810,650);cover('battle_arena_ground.webp',470,90,810,650);
 const t=anim?.elapsed??0, playerAttacks=anim?.kind==='success';
 const step=36*segment(t,.3,.5)*(1-segment(t,1,1.6)), recoil=16*segment(t,1.03,1.05)*(1-segment(t,1.05,1.55));
 const playerX=690+(playerAttacks?step:-recoil), enemyX=1080+(playerAttacks?recoil:-step);
 const attackerPose=t<.35?'windup':'release', defenderPose=t>=1.05?'hit':'idle';
 character(pose(state.hero,anim?(playerAttacks?attackerPose:defenderPose):'idle'),playerX,620+bob,300,350);
 character(pose(state.enemy,anim?(playerAttacks?defenderPose:attackerPose):'idle'),enemyX,620-bob,300,350,true);
 if(t>=.35&&t<=1.05)beam(playerAttacks?playerX+100:enemyX-100,playerAttacks?enemyX-75:playerX+75,.18+segment(t,.35,1.05)*.66,[28,190,280,42,12,120,285,220,15,180,270][playerAttacks?state.hero:state.enemy]);
 }else{
 const successful=anim?.kind==='success', tower=towerSize(state.index);
 drawTower(ctx,tower,successful?smooth(segment(a,.5,.85)):0,sceneClock);
 if(successful){
   const box=fitSprite(564,431,690,686+Math.sin(sceneClock*8)*2,300,350);
   fireBreath(box.x+box.w*519/564,box.y+box.h*228/431,tower.right-tower.width+8,tower.base-tower.height*.55,a);
 }
 }
 ctx.restore();if(mode==='battle'){
 const hit=anim?.elapsed>=1.05, hp=Math.max(0,state.hp-Number(hit&&anim?.kind==='counter')), enemyHp=Math.max(0,state.enemyHp-Number(hit&&anim?.kind==='success'));
 drawHealth(500,'คุณ',hp,'#8ee4b8');
 drawHealth(994,'คู่ต่อสู้',enemyHp,'#ffb591');
 }}

function drawHealth(x,label,hp,tone){
 ctx.fillStyle='#211827dd';
 ctx.beginPath();ctx.roundRect(x,108,230,68,14);ctx.fill();
 ctx.font='bold 19px system-ui';
 ctx.fillStyle='#fff8ef';ctx.fillText(label,x+14,135);
 for(let i=0;i<5;i++){
   ctx.fillStyle=i<hp?tone:'#ffffff37';
   ctx.beginPath();ctx.roundRect(x+14+i*41,145,37,13,5);ctx.fill();
 }
}
function animationSounds(before, now){
 const crossed=at=>before<at&&now>=at;
 if(state.mode==='abc'){
   if(anim.kind==='success'){
     if(crossed(.1)||crossed(.55)||crossed(1))sfx.play('kaiju_walk',.25);
     if(crossed(1.43))sfx.play('kaiju_fire');
     if(crossed(2.1)){sfx.play('building_hit');sfx.play('building_collapse',.3);}
   }else if(crossed(.2)||crossed(.7)||crossed(1.2))sfx.play('kaiju_walk',.22);
 }else if(state.mode==='battle'){
   if(crossed(.05))sfx.play('battle_windup',.3);
   if(crossed(.35)){
     const fighter=anim.kind==='success'?state.hero:state.enemy;
     const effect=fighter===9?'battle_water':fighter===10||fighter===6?'battle_crystal':'battle_fire';
     sfx.play(effect,.35);
   }
   if(crossed(1.05))sfx.play('battle_hit',.3);
 }else if(state.mode==='rail'&&anim.kind==='success'&&crossed(.05))sfx.play('cart_escape',.3);
}
function railSounds(){
 const second=Math.floor(state.seconds), step=Math.floor(state.seconds*2), chase=Math.floor(state.seconds/6);
 if(step!==soundStep){soundStep=step;sfx.play('chase_step',.16);}
 if(second!==soundTick){soundTick=second;if(second>=80&&second<90)sfx.play('timer_tick',.17);}
 if(state.seconds%6>=4.08&&chase!==soundChase){soundChase=chase;sfx.play('chase_blast',.23);}
}
let lastPaint=0,needsPaint=true;
window.addEventListener('resize',()=>{needsPaint=true;lastPaint=0});
function render(t){
 if(document.hidden){last=0;requestAnimationFrame(render);return;}
 if(state&&paused&&!needsPaint){last=0;requestAnimationFrame(render);return;}
 if(state&&activePointer===null&&t-lastPaint<32){requestAnimationFrame(render);return;}
 lastPaint=t;
 if(!state){last=0;requestAnimationFrame(render);return;}
 const dt=last&&!document.hidden?Math.min((t-last)/1000,.1):0;last=t;if(!document.hidden&&!paused){sceneClock+=dt;if(anim){const before=anim.elapsed;anim.elapsed+=dt;animationSounds(before,anim.elapsed);if(anim.elapsed>=anim.duration){const kind=anim.kind;anim=null;$('reset').disabled=false;if(kind==='success')success();else if(kind==='mistake')retryABC();else finishCounter();syncRailSound();}}else{if(state.mode==='abc'){const pos=trace.position(),k=Math.min(1,dt*9);walker[0]+=(pos[0]-34-walker[0])*k;walker[1]+=(pos[1]+64-walker[1])*k}if(state.mode==='rail'){state.seconds=(state.seconds||0)+dt;railSounds();}if(state.mode==='battle'&&offSince&&t-offSince>=1200)failBattle();if(state.mode==='rail'&&state.seconds>=90){state.seconds=0;state.stroke=0;state.done=[];state.partial=0;loadLetter();save();overlay('ลองอีกครั้งนะ','รถรางพร้อมออกเดินทางอีกครั้ง','เริ่มใหม่',()=>{})}}}
 ctx.clearRect(0,0,1280,800);
 if(state.mode==='abc')ctx.drawImage(gardenArt,0,0);
 else{
   const color=ctx.createLinearGradient(0,0,1280,800);
   color.addColorStop(0,'#f8ead0');
   color.addColorStop(1,state.mode==='battle'?'#d8c7df':'#d1e1d8');
   ctx.fillStyle=color;
   ctx.fillRect(0,0,1280,800);
 }
 if(state.mode!=='abc'){
   ctx.save();
   ctx.beginPath();ctx.roundRect(470,90,790,650,24);ctx.clip();
   sprite(state.mode);ctx.restore();
 }else sprite(state.mode);
 drawWritingPanel();
 guideMonster();
 drawStart();
 present();
 needsPaint=false;
 requestAnimationFrame(render);
}

function drawWritingPanel(){
 ctx.save();
 ctx.shadowColor='#493b242a';
 ctx.shadowBlur=21;
 ctx.shadowOffsetY=8;
 ctx.beginPath();ctx.roundRect(20,145,425,500,26);
 ctx.fillStyle='#fffdf6';ctx.fill();
 ctx.shadowColor='transparent';
 ctx.strokeStyle='#cdbb95';ctx.lineWidth=3;ctx.stroke();
 // Faint rules sit behind the actual writing path.
 for(let y=175;y<=595;y+=105)line([[42,y],[424,y]],'#e7dfcc',1.5);
 ctx.restore();
 for(let i=0;i<paths.length;i++){
   const path=paths[i];
   line(path.points,i===stroke?'#cabca5':'#ddd3c2',19,[1,18]);
   if(i<stroke)line(path.points,'#247d67',16);
   if(i===stroke)line(portion(trace.path,trace.progress),'#247d67',16);
 }
 ctx.font='bold 25px system-ui';
 ctx.fillStyle='#49352c';
 ctx.fillText('ลากตามเส้น  '+(stroke+1)+' / '+strokes.length,35,125);
 if(state.mode==='rail'){
   ctx.fillStyle='#352820de';
   ctx.beginPath();ctx.roundRect(982,105,248,52,15);ctx.fill();
   ctx.fillStyle='#fff6df';
   ctx.fillText('เวลา '+Math.max(0,Math.ceil(90-state.seconds))+' วินาที',1000,139);
 }
}

function drawStart(){
 const [x,y]=trace.position();
 ctx.beginPath();ctx.arc(x,y,15,0,Math.PI*2);
 ctx.fillStyle='#bd531e';ctx.fill();
 ctx.strokeStyle='#fff4d5';ctx.lineWidth=3;ctx.stroke();
}
document.addEventListener('click',e=>{if(e.target.closest('button')&&e.target.id!=='effects')sfx.play('ui_tap',.25)});
document.addEventListener('visibilitychange',()=>{last=0;if(document.hidden){music.suspend();sfx.suspend();}else if(state&&!paused){music.resume();sfx.resume();syncRailSound();}if(document.hidden&&state&&!anim){stopTracing();offSince=0;trace.up();state.partial=trace.progress;save()}});init();requestAnimationFrame(render);
