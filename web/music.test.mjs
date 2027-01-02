import test from 'node:test';
import assert from 'node:assert/strict';
import {BackgroundMusic} from './music.mjs';
function fakeAudio(){return {pauseCount:0,playCount:0,pause(){this.pauseCount++},play(){this.playCount++;return Promise.resolve()}}}
test('uses a quiet looping track for each mode and pauses on exit',()=>{
 const audio=fakeAudio(),music=new BackgroundMusic({audio});
 music.start('abc');assert.equal(audio.src,'audio/giggles-stomp.m4a');assert.equal(audio.volume,.12);assert.equal(audio.loop,true);
 music.start('rail');assert.equal(audio.src,'audio/sunny-tram.m4a');
 music.start('battle');assert.equal(audio.src,'audio/monster-chalk.m4a');
 const count=audio.pauseCount;music.stop();assert.equal(audio.pauseCount,count+1);
});
test('muting is remembered and visibility pause does not bypass it',()=>{
 const map=new Map(),storage={getItem:k=>map.get(k),setItem:(k,v)=>map.set(k,v)},audio=fakeAudio(),music=new BackgroundMusic({audio,storage});
 music.start('abc');music.setEnabled(false);music.suspend();music.resume();assert.equal(audio.playCount,1);
 const restored=new BackgroundMusic({audio:fakeAudio(),storage});assert.equal(restored.enabled,false);
});
test('blocked autoplay can be retried after a gesture',async()=>{
 const audio=fakeAudio();let notified=false;audio.play=()=>Promise.reject(new Error('blocked'));
 const music=new BackgroundMusic({audio,onBlocked:()=>{notified=true}});music.start('abc');await Promise.resolve();
 assert.equal(notified,true);assert.equal(music.blocked,true);
 audio.play=()=>Promise.resolve();music.play();assert.equal(music.blocked,false);
});
