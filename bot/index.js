import {screen,isDevBot,route} from './menu.js';
const token=process.env.BOT_TOKEN;
const url=process.env.MINI_APP_URL;
if(!token||!url||new URL(url).protocol!=='https:') throw new Error('Set BOT_TOKEN and HTTPS MINI_APP_URL');
async function api(method,body={}) {
 const response=await fetch(`https://api.telegram.org/bot${token}/${method}`,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body),signal:AbortSignal.timeout(45000)});
 const data=await response.json();
 if(!response.ok||!data.ok) {const err=new Error('Telegram API failure: '+method);err.code=data.error_code;err.unchanged=method==='editMessageText'&&data.description?.includes('message is not modified');err.retryAfter=data.parameters?.retry_after;throw err;}
 return data.result;
}
async function main(){
 const me=await api('getMe');
 if(!isDevBot(me)) throw new Error('DEV bot identity mismatch');
 let offset=0;
 while(true){
  try{
   const updates=await api('getUpdates',{offset,timeout:30,allowed_updates:['message','callback_query']});
   for(const update of updates){
    const q=update.callback_query, m=update.message;
    if(q){
     await api('answerCallbackQuery',{callback_query_id:q.id});
     if(q.message?.chat?.type==='private'&&q.message.chat.id===q.from.id&&q.data?.startsWith('nav:')){
      try{await api('editMessageText',{chat_id:q.message.chat.id,message_id:q.message.message_id,...screen(q.data.slice(4),url)});}catch(e){if(!e.unchanged)throw e;}
     }
    }else if(m?.chat?.type==='private'&&typeof m.text==='string'){
     const page=route(m.text);
     await api('sendMessage',{chat_id:m.chat.id,...(page?screen(page,url):{text:'Интеллектуальный помощник ещё не подключён. Воспользуйтесь меню /menu или разделом /help.'})});
    }
    offset=update.update_id+1;
   }
  }catch(e){console.error('Telegram request failed; retrying');await new Promise(r=>setTimeout(r,Math.max(5000,(Number(e.retryAfter)||0)*1000)));}
 }
}
main().catch(()=>{console.error('DEV startup failed; check configuration and bot identity');process.exitCode=1;});
