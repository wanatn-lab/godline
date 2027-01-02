import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {TraceStroke,samplePolyline} from './tracing.mjs';
const glyphs=JSON.parse(await readFile(new URL('./glyphs.json',import.meta.url)));
test('complete real source content is present with ordered nonempty strokes',()=>{
  assert.deepEqual(Object.fromEntries(Object.entries(glyphs).map(([k,v])=>[k,v.length])),{abc:52,thai:44,numbers:20});
  assert.equal(glyphs.abc.map(x=>x.label).join(''),'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz');
  assert.equal(glyphs.thai[0].label,'ก');assert.equal(glyphs.thai.at(-1).label,'ฮ');
  assert.deepEqual(glyphs.numbers.map(x=>x.label),Array.from({length:20},(_,i)=>String(i+1)));
  for(const group of Object.values(glyphs)) for(const g of group) for(const s of g.strokes) {assert.ok(s.length>=2);for(const p of s)assert.ok(p.length===2&&p.every(Number.isFinite));}
});
test('lift and resume retains progress and off-path does not complete',()=>{
  const s=new TraceStroke([[0,0],[500,0]]);assert.equal(s.down([0,0]),true);s.move([100,0]);const saved=s.progress;s.up();assert.equal(s.down([500,500]),false);assert.equal(s.progress,saved);assert.equal(s.down([100,0]),true);assert.equal(s.move([100,200]).becameInvalid,true);assert.equal(s.completed,false);s.move([200,0]);s.move([300,0]);s.move([400,0]);s.move([500,0]);assert.equal(s.completed,true);
});
test('jumping far ahead cannot finish a long line',()=>{const s=new TraceStroke([[0,0],[1000,0]]);s.down([0,0]);s.move([1000,0]);assert.equal(s.completed,false);assert.equal(s.progress,0);});
test('sampling retains final point even when length is not a multiple of step',()=>{assert.deepEqual(samplePolyline([[0,0],[7,0]]).points.at(-1),[7,0]);});
test('each existing glyph stroke can be completed by following its sampled path',()=>{
  for(const [group,items] of Object.entries(glyphs)) for(const glyph of items) for(const [index,stroke] of glyph.strokes.entries()){
    const trace=new TraceStroke(stroke);trace.down(trace.path.points[0]);
    for(const point of trace.path.points) trace.move(point);
    assert.equal(trace.completed,true,`${group} ${glyph.label} stroke ${index+1}`);
  }
});
