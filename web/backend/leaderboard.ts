// No credentials in this file. Supabase provides these server-side environment variables.
const url=Deno.env.get('SUPABASE_URL')!,key=Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
const allowed=new Set(['https://wanatn-lab.github.io','http://127.0.0.1:4173','http://localhost:4173']);
const validBoard=(s:unknown)=>typeof s==='string'&&(/^(abc-52|rail-1-10|rail-11-20|pipe-([1-9]|[1-6][0-9]|7[0-7]))$/.test(s));
const hash=async(s:string)=>Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(s)))).map(b=>b.toString(16).padStart(2,'0')).join('');
async function db(path:string,method='GET',body?:unknown){const r=await fetch(`${url}/rest/v1/godline_runs${path}`,{method,headers:{apikey:key,Authorization:`Bearer ${key}`,'Content-Type':'application/json',Prefer:'return=representation'},body:body===undefined?undefined:JSON.stringify(body)});if(!r.ok)throw Error('database_unavailable');return r.json()}
const recent=new Map<string,number[]>();
Deno.serve(async req=>{
 const origin=req.headers.get('origin')||'',headers={'Content-Type':'application/json','Cache-Control':'no-store','Access-Control-Allow-Origin':allowed.has(origin)?origin:'https://wanatn-lab.github.io','Access-Control-Allow-Headers':'content-type','Access-Control-Allow-Methods':'POST, OPTIONS','Vary':'Origin'};
 const reply=(body:unknown,status=200)=>new Response(JSON.stringify(body),{status,headers});
 if(origin&&!allowed.has(origin))return reply({error:'ไม่อนุญาตเว็บไซต์นี้'},403);
 if(req.method==='OPTIONS')return new Response(null,{status:204,headers});
 if(req.method!=='POST')return reply({error:'method_not_allowed'},405);
 try{
  if(Number(req.headers.get('content-length')||0)>2048)return reply({error:'request_too_large'},413);
  const text=await req.text();if(text.length>2048)return reply({error:'request_too_large'},413);
  const body=JSON.parse(text),board=body.board;if(!validBoard(board))return reply({error:'เกมหรือด่านไม่ถูกต้อง'},400);
  const list=async()=>{const rows=await db(`?board=eq.${board}&submitted_at=not.is.null&select=player_name,elapsed_ms&order=elapsed_ms.asc,submitted_at.asc&limit=50`);return {rows:rows.map((r:{player_name:string;elapsed_ms:number})=>({name:r.player_name,elapsed_ms:r.elapsed_ms}))}};
  if(body.action==='list')return reply(await list());
  if(body.action==='start'){
   // Best-effort per-instance throttle. No IP or device identifier is stored in the database.
   const ip=req.headers.get('x-forwarded-for')||'unknown',now=Date.now(),hits=(recent.get(ip)||[]).filter(t=>now-t<60000);if(hits.length>=15)return reply({error:'เริ่มรอบถี่เกินไป กรุณารอสักครู่'},429);hits.push(now);recent.set(ip,hits);if(recent.size>2000)recent.clear();
   const token=crypto.randomUUID()+crypto.randomUUID(),rows=await db('','POST',{board,token_hash:await hash(token)});return reply({id:rows[0].id,token});
  }
  if(typeof body.id!=='string'||!/^[0-9a-f-]{36}$/.test(body.id)||typeof body.token!=='string'||body.token.length!==72)return reply({error:'รอบเล่นไม่ถูกต้อง'},400);
  const rows=await db(`?id=eq.${body.id}&token_hash=eq.${await hash(body.token)}&board=eq.${board}&select=*`),run=rows[0];if(!run)return reply({error:'ไม่พบรอบเล่น'},404);
  if(body.action==='finish'){
   if(run.finished_at)return reply({elapsed_ms:run.elapsed_ms});const elapsed=Math.floor(Date.now()-Date.parse(run.started_at));if(elapsed<1000||elapsed>86400000)return reply({error:'รอบนี้ใช้เวลานานเกินกำหนด กรุณาเริ่มใหม่'},400);
   const changed=await db(`?id=eq.${run.id}&finished_at=is.null`,'PATCH',{finished_at:new Date().toISOString(),elapsed_ms:elapsed});return reply({elapsed_ms:changed[0]?.elapsed_ms??(await db(`?id=eq.${run.id}&select=elapsed_ms`))[0].elapsed_ms});
  }
  if(body.action==='submit'){
   const name=typeof body.name==='string'?body.name.normalize('NFC').trim():'';if(name.length<1||[...name].length>24||/[\p{Cc}\p{Cf}<>]/u.test(name))return reply({error:'กรุณาใช้ชื่อเล่น 1–24 ตัวอักษร'},400);
   if(!run.finished_at)return reply({error:'รอบเล่นยังไม่จบ'},400);
   if(!run.submitted_at)await db(`?id=eq.${run.id}&submitted_at=is.null`,'PATCH',{player_name:name,submitted_at:new Date().toISOString()});return reply(await list());
  }
  return reply({error:'คำขอไม่ถูกต้อง'},400);
 }catch{return reply({error:'บันทึกออนไลน์ไม่สำเร็จ กรุณาลองใหม่'},503)}
});
