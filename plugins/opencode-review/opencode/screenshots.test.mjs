import test from 'node:test';
import assert from 'node:assert/strict';
import {createHash,randomUUID} from 'node:crypto';
import {screenshotStage} from './screenshots.mjs';
const data='iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jrWQAAAAASUVORK5CYII=';
function fixture(){
 const turn={threadID:randomUUID(),id:randomUUID()},sha=createHash('sha256').update(Buffer.from(data,'base64')).digest('hex');
 const image={threadID:turn.threadID,turnID:turn.id,sha,data};
 const prompt=()=>({text:`[OpenCodeReview thread=${turn.threadID} turn=${turn.id}]\n[Screenshot sha256=${sha}]`});
 return {turn,image,prompt};
}
test('prompt hook attaches original bytes to the owning session and preserves composer attachments',()=>{
 const s=screenshotStage(),{turn,image,prompt}=fixture();s.prepare('A',[turn],[image]);
 assert.throws(()=>s.attach('B',prompt()));const p=prompt();p.files=[{uri:'existing'}];
 s.attach('A',p);assert.deepEqual(p.files,[{uri:'existing'},{uri:'data:image/png;base64,'+data,name:turn.id+'.png'}]);
 assert.throws(()=>s.attach('A',prompt()));
});
test('corruption, wrong recipient turn and oversize batches reject before staging anything',()=>{
 const s=screenshotStage(),{turn,image,prompt}=fixture();
 for(const invalid of [[{...image,sha:'wrong'}],[{...image,turnID:randomUUID()}],Array(5).fill(image)])
   assert.throws(()=>s.prepare('A',[turn],invalid));
 assert.throws(()=>s.attach('A',prompt()));
});
test('absent second attachment does not partially mutate prompt or consume first image',()=>{
 const s=screenshotStage(),a=fixture(),b=fixture();s.prepare('A',[a.turn],[a.image]);
 const p={text:a.prompt().text+'\n'+b.prompt().text};assert.throws(()=>s.attach('A',p));assert.equal(p.files,undefined);
 s.prepare('A',[b.turn],[b.image]);s.attach('A',p);assert.deepEqual(p.files.map(x=>x.name),[a.turn.id+'.png',b.turn.id+'.png']);
});
