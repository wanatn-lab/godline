import test from 'node:test';
import assert from 'node:assert/strict';
import {fitSprite,pointOnRoute,animationProgress} from './motion.mjs';
test('sprite fitting preserves source ratio and feet anchor',()=>{
 for(const [w,h] of [[1000,500],[500,1000],[600,600]]){const r=fitSprite(w,h,700,600,300,320);assert.ok(Math.abs(r.w/r.h-w/h)<1e-9);assert.ok(Math.abs(r.y+r.h-600)<1e-9);assert.ok(r.w<=300&&r.h<=320);}
 assert.equal(fitSprite(0,1,0,0,1,1),null);
});
test('route movement is continuous and based on distance',()=>{const pts=[[0,0],[100,0],[100,300]];assert.deepEqual(pointOnRoute(pts,0),[0,0]);assert.deepEqual(pointOnRoute(pts,.5),[100,100]);assert.deepEqual(pointOnRoute(pts,1),[100,300]);});
test('animation progress stays in range',()=>{assert.equal(animationProgress(-1,2),0);assert.equal(animationProgress(1,2),.5);assert.equal(animationProgress(3,2),1);});
