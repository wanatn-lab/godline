const directions=[[-1,0],[0,1],[1,0],[0,-1]];
export function openings(piece){const base={STRAIGHT:[3,1],CURVE:[0,1],TEE:[3,1,2]}[piece.type]||[];return base.map(d=>(d+piece.rot)%4)}
function singlePath(level,grid){
 const key=(r,c)=>`${r},${c}`, start=key(level.tapRow,0), end=key(level.plantRow,level.cols-1);
 if(!grid.get(start)||!openings(grid.get(start)).includes(3))return null;
 const queue=[[level.tapRow,0]], seen=new Map([[start,null]]);
 for(let i=0;i<queue.length;i++){
  const [r,c]=queue[i],k=key(r,c),p=grid.get(k);
  if(k===end&&openings(p).includes(1)){const path=[];for(let v=k;v!==null;v=seen.get(v))path.push(v);return path.reverse()}
  for(const d of openings(p)){const [dr,dc]=directions[d],nr=r+dr,nc=c+dc,nk=key(nr,nc),next=grid.get(nk);if(nr>=0&&nr<level.rows&&nc>=0&&nc<level.cols&&!seen.has(nk)&&next&&openings(next).includes((d+2)%4)){seen.set(nk,k);queue.push([nr,nc]);}}
 }
 return null;
}

export function pathFor(level,grid){const first=singlePath(level,grid);if(!first)return null;if(Number.isInteger(level.plantRow2)&&level.plantRow2>=0){const second=singlePath({...level,plantRow:level.plantRow2},grid);return second?[...new Set([...first,...second])]:null}return first}
