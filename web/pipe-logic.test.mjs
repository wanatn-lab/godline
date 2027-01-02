import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {openings,pathFor} from './pipe-logic.mjs';
const levels=JSON.parse(readFileSync(new URL('./pipe-levels.json',import.meta.url)));
test('APK 77 levels connect using their provided solutions',()=>{assert.equal(levels.length,77);for(const l of levels){const grid=new Map([...l.fixed,...l.solution].map(p=>[`${p.r},${p.c}`,p]));assert.ok(pathFor(l,grid),`level ${l.id}`)}});
test('disconnected or incorrectly rotated pipes cannot win',()=>{const l=levels[0],grid=new Map(l.fixed.map(p=>[`${p.r},${p.c}`,p]));assert.equal(pathFor(l,grid),null);grid.set('1,1',{type:'STRAIGHT',rot:1});assert.equal(pathFor(l,grid),null);assert.deepEqual(openings({type:'CURVE',rot:1}),[1,2]);});
test('three-flower stages require the third outlet too',()=>{for(const l of levels.filter(l=>Number.isInteger(l.plantRow3)&&l.plantRow3>=0)){const grid=new Map([...l.fixed,...l.solution].map(p=>[`${p.r},${p.c}`,p]));grid.delete(`${l.plantRow3},${l.cols-1}`);assert.equal(pathFor(l,grid),null,`third flower at level ${l.id}`)}});
