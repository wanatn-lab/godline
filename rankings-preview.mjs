import {OnlineRun,formatTime} from './leaderboard.mjs';
import {leaderboardEndpoint} from './leaderboard-preview-config.mjs';
const select=document.getElementById('board'),status=document.getElementById('status'),results=document.getElementById('results');
const boards=[['abc-52','เขียน A–Z และ a–z ครบ 52 ตัว'],['rail-1-10','รถราง 1–10'],['rail-11-20','รถราง 11–20'],...Array.from({length:77},(_,i)=>[`pipe-${i+1}`,`ต่อท่อน้ำ ด่าน ${i+1}`])];
for(const [value,label] of boards){const option=document.createElement('option');option.value=value;option.textContent=label;select.append(option)}
let request=0;
async function load(){const id=++request;status.textContent='กำลังโหลดผลออนไลน์…';results.replaceChildren();try{const data=await new OnlineRun({endpoint:leaderboardEndpoint,board:select.value}).list();if(id!==request)return;for(const row of data.rows){const li=document.createElement('li');li.textContent=`${row.name} — ${formatTime(row.elapsed_ms)}`;results.append(li)}status.textContent=data.rows.length?'':'ยังไม่มีผู้เล่นบันทึกผลในชุดนี้'}catch(e){if(id===request)status.textContent=e.message}}
select.onchange=load;document.getElementById('refresh').onclick=load;load();
