// Prepared bytes live only until prompt admission or timeout, never in ReviewRpc.read.
import { createHash } from 'node:crypto';
const id=/^[0-9a-f-]{36}$/;
export function screenshotStage(){
  const pending=new Map();let bytes=0;
  function drop(key){const item=pending.get(key);if(item){clearTimeout(item.timer);bytes-=item.size;pending.delete(key);}}
  function prepare(session,turns,images=[]){
    if(!Array.isArray(images)||images.length>4)throw Error('Too many screenshots');
    const staged=new Map();
    for(const image of images){
      const {threadID,turnID,sha,data}=image;
      if(!id.test(threadID)||!id.test(turnID)||!turns.some(t=>t.threadID===threadID&&t.id===turnID)||
        typeof data!=='string'||data.length>2796204||!data.length)throw Error('Invalid screenshot');
      const buf=Buffer.from(data,'base64'),png=buf.subarray(0,8).equals(Buffer.from('89504e470d0a1a0a','hex'));
      if(buf.length>2097152||(!png&&buf.readUIntBE(0,3)!==0xffd8ff)||buf.toString('base64')!==data||
        createHash('sha256').update(buf).digest('hex')!==sha)throw Error('Invalid screenshot bytes');
      const key=[session,threadID,turnID,sha].join('/');
      if(staged.has(key))throw Error('Duplicate screenshot');
      staged.set(key,{size:data.length,file:{name:turnID+(png?'.png':'.jpg'),uri:'data:image/'+(png?'png':'jpeg')+';base64,'+data}});
    }
    const extra=[...staged].reduce((sum,[key,item])=>sum+(pending.has(key)?0:item.size),0);
    if(bytes+extra>24000000)throw Error('Screenshot staging limit exceeded');
    for(const [key,item] of staged){drop(key);bytes+=item.size;item.timer=setTimeout(()=>drop(key),120000);item.timer.unref?.();pending.set(key,item);}
  }
  function attach(session,prompt){
    const files=[],keys=[];
    for(const match of prompt.text.matchAll(/^\[OpenCodeReview thread=([0-9a-f-]{36}) turn=([0-9a-f-]{36})\]\n\[Screenshot sha256=([0-9a-f]{64})\]$/gm)){
      const key=[session,...match.slice(1)].join('/'),item=pending.get(key);
      if(!item)throw Error('Screenshot unavailable; resend it from IDEA');
      files.push(item.file);keys.push(key);
    }
    if(files.length){prompt.files=[...(prompt.files??[]),...files];keys.forEach(drop);}
  }
  return {prepare,attach};
}
