import test from 'node:test';
import assert from 'node:assert/strict';
import {SoundEffects} from './sfx.mjs';

function fixture() {
  const values = new Map();
  const storage = {getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)};
  const clips = [];
  const createAudio = () => {const listeners={}; const clip={listeners, paused:false, addEventListener:(name,fn)=>listeners[name]=fn, play:()=>Promise.resolve(), pause(){this.paused=true}}; clips.push(clip); return clip;};
  return {storage,clips,sfx:new SoundEffects({storage,createAudio})};
}
test('plays named effects and avoids duplicate cart loops',()=>{
 const {sfx,clips}=fixture(); const loop=sfx.play('cart_roll_loop',.15,true);
 assert.equal(loop.src,'sfx/cart_roll_loop.wav'); assert.equal(loop.volume,.15); assert.equal(loop.loop,true);
 assert.equal(sfx.play('cart_roll_loop',.15,true),loop); assert.equal(sfx.play('../bad'),null);
 sfx.stopLoop(); assert.equal(loop.paused,true); assert.equal(clips.length,1);
});
test('mute persists separately and stops active effects',()=>{
 const {sfx,storage,clips}=fixture(); sfx.play('trace_complete'); sfx.setEnabled(false);
 assert.equal(clips[0].paused,true); assert.equal(sfx.play('trace_start'),null);
 assert.equal(new SoundEffects({storage}).enabled,false);
 sfx.setEnabled(true); assert.equal(sfx.play('trace_start').src,'sfx/trace_start.wav');
});
test('suspension stops sounds and allows playback after resume',()=>{
 const {sfx,clips}=fixture(); sfx.play('kaiju_fire'); sfx.suspend();
 assert.equal(clips[0].paused,true); assert.equal(sfx.play('kaiju_fire'),null);
 sfx.resume(); assert.ok(sfx.play('kaiju_fire'));
 clips[1].listeners.ended(); assert.equal(sfx.active.size,0);
});
