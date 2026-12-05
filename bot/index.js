import {createAvatarHandler} from './avatar.mjs';
import {readEmojiIds,stripEmoji,emojiProbe} from './emoji.js';
import {bannerImport,importMp4} from './banner-import.js';
import {loadBanner,animationPayload,bannerReference,fileIdPayload} from './banner.js';
import {screen,isDevBot,route} from './menu.js';
const token=process.env.BOT_TOKEN;
const url=process.env.MINI_APP_URL;
if(!token||!url||new URL(url).protocol!=='https:') throw new Error('Set BOT_TOKEN and HTTPS MINI_APP_URL');
async function apiRaw(method,body={}) {
 const response=await fetch(`https://api.telegram.org/bot${token}/${method}`,{method:'POST',headers:body instanceof FormData?undefined:{'Content-Type':'application/json'},body:body instanceof FormData?body:JSON.stringify(body),signal:AbortSignal.timeout(45000)});
 const data=await response.json();
 if(!response.ok||!data.ok) {const err=new Error('Telegram API failure: '+method);err.code=data.error_code;err.unchanged=['editMessageText','editMessageCaption'].includes(method)&&data.description?.includes('message is not modified');err.retryAfter=data.parameters?.retry_after;throw err;}
 return data.result;
}
async function api(method,body={}){
 try{return await apiRaw(method,body);}
 catch(e){
  const plain=e.code===400?stripEmoji(body):null;
  if(!plain)throw e;
  console.warn('DEV custom emoji rejected; retrying without icons');
  return apiRaw(method,plain);
 }
}
async function download(path,maxBytes){
 const res=await fetch(`https://api.telegram.org/file/bot${token}/${path}`,{redirect:'error',signal:AbortSignal.timeout(20000)});
 if(!res.ok||!res.body||Number(res.headers.get('content-length'))>maxBytes) throw new Error('Media download failed');
 const chunks=[];let size=0;
 for await(const chunk of res.body){size+=chunk.length;if(size>maxBytes)throw new Error('Media too large');chunks.push(Buffer.from(chunk));}
 return Buffer.concat(chunks);
}
async function main(){
 const me=await api('getMe');
 if(!isDevBot(me)) throw new Error('DEV bot identity mismatch');
 const handleAvatar=createAvatarHandler();
 const banner=await loadBanner(process.env.BANNER_PATH);
 const bannerId=process.env.BANNER_FILE_ID?.trim();
 const emojiIds=readEmojiIds(process.env.BUTTON_EMOJI_IDS);
 const webhook=await api('getWebhookInfo');
 if(webhook.url) throw new Error('DEV webhook active; polling not started');
 console.log('Fidenta DEV polling ready');
 let offset=0;
 while(true){
  try{
   const updates=await api('getUpdates',{offset,timeout:30,allowed_updates:['message','callback_query']});
   for(const update of updates){
    const q=update.callback_query, m=update.message;
    if(q){
     await api('answerCallbackQuery',{callback_query_id:q.id});
     if(q.message?.chat?.type==='private'&&q.message.chat.id===q.from.id&&q.data?.startsWith('nav:')){
      try{const s=screen(q.data.slice(4),url,emojiIds);const {text,...rest}=s;await api(q.message.animation?'editMessageCaption':'editMessageText',{chat_id:q.message.chat.id,message_id:q.message.message_id,...rest,...(q.message.animation?{caption:text}:{text})});}catch(e){if(!e.unchanged)throw e;}
     }
    }else if(m?.chat?.type==='private'&&m.from?.id===m.chat.id&&!m.from.is_bot&&/^\/myid(?:@fidenta_dev_bot)?\s*$/i.test(m.text??'')){
     await api('sendMessage',{chat_id:m.chat.id,text:'Ваш Telegram ID: '+m.from.id});
    }else if(await handleAvatar(m)){
     // Consumed: avatar commands must not reach the ordinary menu/media handlers.
    }else if(bannerReference(m)){
     await api('sendMessage',{chat_id:m.chat.id,text:'Идентификатор анимации для настройки DEV:\n'+bannerReference(m)});
     }else if(bannerImport(m)){
     const media=bannerImport(m);
     if(media.kind==='instructions'){
      await api('sendMessage',{chat_id:m.chat.id,text:'Для импорта HD-баннера отправьте MP4 как файл (без сжатия) с подписью /banner.'});
     }else if(media.kind==='invalid'){
      await api('sendMessage',{chat_id:m.chat.id,text:'Нужен MP4 без звука, размером до 5 МБ.'});
     }else{
      let id;
      try{id=await importMp4({api,download,chatId:m.chat.id,media});}
      catch{console.warn('DEV banner import failed');}
      await api('sendMessage',{chat_id:m.chat.id,text:id?'Идентификатор HD-анимации для настройки DEV:\n'+id:'Не удалось импортировать MP4. Отправьте исходный файл без сжатия и без звука.'});
     }
    }else if(m?.chat?.type==='private'&&typeof m.text==='string'){
     const probe=emojiProbe(m);
     if(probe!==null){
      if(!probe.length){await api('sendMessage',{chat_id:m.chat.id,text:'Отправьте /emoji и один кастомный эмодзи Telegram в том же сообщении.'});}
      else{
       const payload={chat_id:m.chat.id,text:'Проверка фирменных иконок DEV. ID: '+probe.join(', '),reply_markup:{inline_keyboard:probe.map((id,i)=>[{text:'Тест '+(i+1),icon_custom_emoji_id:id,callback_data:'nav:home'}])}};
       try{await apiRaw('sendMessage',payload);}catch(e){if(e.code!==400)throw e;await api('sendMessage',{chat_id:m.chat.id,text:'Telegram не принял иконки кнопок. Проверьте Premium владельца и тип эмодзи. ID: '+probe.join(', ')});}
      }
      offset=update.update_id+1;continue;
     }
     const page=route(m.text);
     if(page==='home'&&(bannerId||banner)){
       try{await api('sendAnimation',bannerId?fileIdPayload(m.chat.id,screen(page,url,emojiIds),bannerId):animationPayload(m.chat.id,screen(page,url,emojiIds),banner));}
       catch(e){if(e.code!==400)throw e;await api('sendMessage',{chat_id:m.chat.id,...screen(page,url,emojiIds)});}
     }else{await api('sendMessage',{chat_id:m.chat.id,...(page?screen(page,url,emojiIds):{text:'Интеллектуальный помощник ещё не подключён. Воспользуйтесь меню /menu или разделом /help.'})});}
    }
    offset=update.update_id+1;
   }
  }catch(e){console.error('Telegram request failed; retrying');await new Promise(r=>setTimeout(r,Math.max(5000,(Number(e.retryAfter)||0)*1000)));}
 }
}
main().catch(()=>{console.error('DEV startup failed; check configuration and bot identity');process.exitCode=1;});
