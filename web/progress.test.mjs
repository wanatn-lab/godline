import test from 'node:test';
import assert from 'node:assert/strict';
import {loadProgress,saveProgress} from './progress.mjs';
const memory=()=>{const m=new Map();return {getItem:k=>m.has(k)?m.get(k):null,setItem:(k,v)=>m.set(k,v)};};
test('round trip is separate for each mode on the same device',()=>{
  const device=memory();assert.deepEqual(loadProgress(device,'abc'),{ok:true,value:null});
  assert.equal(saveProgress(device,'abc',{letter:4}).ok,true);
  assert.equal(saveProgress(device,'thai',{letter:2}).ok,true);
  assert.deepEqual(loadProgress(device,'abc').value,{letter:4});
  assert.deepEqual(loadProgress(device,'thai').value,{letter:2});
  assert.equal(loadProgress(device,'rail').value,null);
});
test('a different device does not receive saved data',()=>{
  const first=memory(),second=memory();saveProgress(first,'battle',{level:2});
  assert.equal(loadProgress(second,'battle').value,null);
});
test('damaged data is reported and not overwritten while reading',()=>{
  const device=memory();device.setItem('godline.web.progress.v1.abc','{bad');
  assert.equal(loadProgress(device,'abc').error,'invalid_data');
  assert.equal(device.getItem('godline.web.progress.v1.abc'),'{bad');
});
test('storage errors and invalid snapshots do not pretend to save',()=>{
  const broken={getItem(){throw new Error('disabled')},setItem(){throw new Error('quota')}};
  assert.equal(loadProgress(broken,'rail').error,'unavailable');
  assert.equal(saveProgress(broken,'rail',{number:2}).error,'unavailable');
  assert.equal(saveProgress(memory(),'abc',null).error,'invalid_data');
  const cyclic={};cyclic.self=cyclic;assert.equal(saveProgress(memory(),'abc',cyclic).ok,false);
  assert.throws(()=>loadProgress(memory(),'words'),/Unknown game mode/);
});
