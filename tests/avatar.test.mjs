import test from 'node:test';
import assert from 'node:assert/strict';
import {createAvatarHandler} from '../bot/avatar.mjs';
// Synthetic ISO BMFF header; tests exercise transport, not video decoding.
const mp4=Buffer.from('000000186674797069736f6d0000000069736f6d6d703432','hex');
const base={chat:{type:'private',id:42},from:{id:42,is_bot:false},caption:'/avatar',document:{file_id:'test',mime_type:'video/mp4',file_name:'avatar.mp4',file_size:mp4.length}};
function mock({username='fidenta_dev_bot',reject=false,bytes=mp4}={}){
  const calls=[];let upload;
  const fetchImpl=async (url,opts)=>{
    const method=url.split('/').at(-1);calls.push(method);
    if(url.includes('/file/'))return new Response(bytes);
    if(method==='setMyProfilePhoto'){
      upload=opts.body;
      if(reject)return Response.json({ok:false,error_code:400},{status:400});
    }
    const result={getMe:{username},getFile:{file_path:'videos/avatar.mp4',file_size:bytes.length},setMyProfilePhoto:true,sendMessage:true}[method];
    return Response.json({ok:true,result});
  };
  return {calls,get upload(){return upload},handler:createAvatarHandler({token:'test-token',adminIds:'42',fetchImpl})};
}
test('authorized private caption: upload bytes, not file_id',async()=>{const m=mock();assert.equal(await m.handler(base),true);assert.deepEqual(m.calls,['getMe','getFile','avatar.mp4','setMyProfilePhoto','sendMessage']);assert.deepEqual(JSON.parse(m.upload.get('photo')),{type:'animated',animation:'attach://avatar',main_frame_timestamp:0});assert.deepEqual(Buffer.from(await m.upload.get('avatar').arrayBuffer()),mp4);});
test('unauthorized and group callers do not trigger network',async()=>{const m=mock();await m.handler({...base,from:{id:99}});await m.handler({...base,chat:{type:'group',id:-42}});assert.deepEqual(m.calls,[]);});
test('production bot rejected',async()=>{const m=mock({username:'fidenta_bot'});await m.handler(base);assert.deepEqual(m.calls,['getMe']);});
test('no command: pass through',async()=>{const m=mock();assert.equal(await m.handler({...base,caption:'hello'}),false);assert.deepEqual(m.calls,[]);});
test('reply to existing video',async()=>{const m=mock();await m.handler({...base,text:'/avatar',caption:undefined,document:undefined,reply_to_message:{video:base.document}});assert.ok(m.upload);});
test('invalid MP4 blocked',async()=>{const m=mock({bytes:Buffer.from('not video')});await m.handler(base);assert.ok(!m.calls.includes('setMyProfilePhoto'));});
test('API failure handled without another write',async()=>{const m=mock({reject:true});await m.handler(base);assert.equal(m.calls.filter(x=>x==='setMyProfilePhoto').length,1);assert.equal(m.calls.at(-1),'sendMessage');});
test('missing admin configuration denies all',async()=>{let calls=0;const h=createAvatarHandler({token:'test-token',adminIds:'',fetchImpl:async()=>{calls++;}});await h(base);assert.equal(calls,0);});
test('private chat id must match caller',async()=>{const m=mock();await m.handler({...base,chat:{type:'private',id:43}});assert.deepEqual(m.calls,[]);});
