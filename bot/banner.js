import {readFile} from 'node:fs/promises';
export async function loadBanner(path) {
 if(!path) return null;
 const bytes=await readFile(path);
 if(bytes.length>50*1024*1024||!['GIF87a','GIF89a'].includes(bytes.subarray(0,6).toString())) throw new Error('Invalid GIF banner');
 return new Blob([bytes],{type:'image/gif'});
}
export function animationPayload(chatId,screen,banner) {
 const form=new FormData();
 form.set('chat_id',String(chatId));
 form.set('animation',banner,'Fidenta-Pulse-Reference-Telegram.gif');
 form.set('caption',screen.text);
 form.set('parse_mode',screen.parse_mode);
 form.set('reply_markup',JSON.stringify(screen.reply_markup));
 return form;
}

export function bannerReference(message) {
 return message?.chat?.type==='private' && message.animation?.file_id ? message.animation.file_id : null;
}
export function fileIdPayload(chatId,screen,fileId) {
 return {chat_id:chatId,animation:fileId,caption:screen.text,parse_mode:screen.parse_mode,reply_markup:screen.reply_markup};
}
