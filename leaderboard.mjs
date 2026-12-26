export const boards={abc:'abc-52',rail1:'rail-1-10',rail11:'rail-11-20'};
export function formatTime(ms){const seconds=Math.floor(ms/1000);return `${Math.floor(seconds/60)} นาที ${seconds%60} วินาที`}
export class OnlineRun {
 constructor({endpoint='',board,storage,fetcher=(...args)=>fetch(...args)}={}){this.endpoint=endpoint;this.board=board;this.storageKey=`godline.online.${endpoint}.${board}`;this.storage=storage;this.fetcher=fetcher;this.run=null;this.pending=null;this.finished=null}
 async request(action,extra={}){if(!this.endpoint)throw Error('ยังไม่ได้เชื่อมระบบบันทึกออนไลน์');const r=await this.fetcher(this.endpoint,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({action,board:this.board,...extra})});const v=await r.json();if(!r.ok)throw Error(v.error||'ติดต่อระบบออนไลน์ไม่สำเร็จ');return v}
 async start({resume=false}={}){if(resume){try{const saved=JSON.parse(this.storage?.getItem(this.storageKey)||'null');if(saved?.token&&saved?.id)this.run=saved}catch{}}if(this.run)return this.run;if(resume)throw Error('รอบที่บันทึกไว้ก่อนเปิดระบบจับเวลา กรุณาเริ่มชุดใหม่เพื่อส่งผลออนไลน์');this.pending=this.request('start').then(v=>{this.run=v;try{this.storage?.setItem(this.storageKey,JSON.stringify(v))}catch{}return v});return this.pending}
 async finish(){if(this.finished)return this.finished;if(this.pending)await this.pending;if(!this.run)throw Error('รอบนี้ยังไม่ได้เริ่มจับเวลาออนไลน์ กรุณาเริ่มชุดใหม่เพื่อบันทึกผล');this.finished=await this.request('finish',this.run);return this.finished}
 async submit(name){if(!name.trim())throw Error('กรุณาพิมพ์ชื่อเล่น');await this.finish();return this.request('submit',{...this.run,name:name.trim()})}
 async list(){return this.request('list')}
 clear(){try{this.storage?.removeItem(this.storageKey)}catch{}}
}
export function showLeaderboard(run){
 const old=document.getElementById('online-result');old?.remove();const dialog=document.createElement('dialog');dialog.id='online-result';dialog.className='online-dialog';
 const heading=document.createElement('h2');heading.textContent='เล่นจบแล้ว!';const time=document.createElement('p');time.textContent='กำลังสรุปเวลา…';
 const form=document.createElement('form'),label=document.createElement('label'),input=document.createElement('input'),save=document.createElement('button'),status=document.createElement('p'),table=document.createElement('ol'),close=document.createElement('button');label.textContent='ชื่อเล่นที่จะแสดงในตารางออนไลน์';input.maxLength=24;input.required=true;input.placeholder='เช่น น้องแฮน';label.append(input);save.textContent='บันทึกผลออนไลน์';save.type='submit';status.setAttribute('role','status');close.textContent='กลับไปหน้าสรุป';close.type='button';close.onclick=()=>{dialog.close();dialog.remove()};form.append(label,save);dialog.append(heading,time,form,status,table,close);document.body.append(dialog);dialog.showModal();
 let saved=false;const render=rows=>{table.replaceChildren();if(!rows.length){const li=document.createElement('li');li.textContent='ยังไม่มีผลที่บันทึก';table.append(li)}for(const row of rows){const li=document.createElement('li');li.textContent=`${row.name} — ${formatTime(row.elapsed_ms)}`;table.append(li)}};
 run.finish().then(v=>{time.textContent=`ใช้เวลา ${formatTime(v.elapsed_ms)}`;return run.list()}).then(v=>render(v.rows)).catch(e=>{time.textContent=e.message;save.textContent='ลองบันทึกอีกครั้ง'});
 form.onsubmit=async e=>{e.preventDefault();if(saved)return;save.disabled=true;status.textContent='กำลังบันทึก…';try{const v=await run.submit(input.value);saved=true;input.disabled=true;save.textContent='บันทึกแล้ว';status.textContent='บันทึกออนไลน์แล้ว';run.clear();render(v.rows)}catch(e){status.textContent=e.message;save.disabled=false}};
}
