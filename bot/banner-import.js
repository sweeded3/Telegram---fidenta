export const MAX_BANNER_BYTES=5*1024*1024;
export function bannerImport(message){
 if(message?.chat?.type!=='private'||message.animation) return null;
 const media=message.document||message.video;
 if(!media) return null;
 if(message.caption?.trim()!=='/banner') return {kind:'instructions'};
 if(media.mime_type!=='video/mp4'&&!/\.mp4$/i.test(media.file_name||'')) return {kind:'invalid'};
 if(!Number.isSafeInteger(media.file_size)||media.file_size<12||media.file_size>MAX_BANNER_BYTES||typeof media.file_id!=='string') return {kind:'invalid'};
 return {kind:'import',fileId:media.file_id,size:media.file_size};
}
export function validFilePath(path){
 return typeof path==='string'&&/^(?:[A-Za-z0-9_-]+\/)*[A-Za-z0-9_-]+(?:\.[A-Za-z0-9]+)?$/.test(path);
}
export async function importMp4({api,download,chatId,media}){
 const file=await api('getFile',{file_id:media.fileId});
 if(!validFilePath(file?.file_path)||file.file_size>MAX_BANNER_BYTES) throw new Error('Invalid media path or size');
 const bytes=await download(file.file_path,MAX_BANNER_BYTES);
 if(bytes.length!==media.size||bytes.length<12||bytes.subarray(4,8).toString('ascii')!=='ftyp') throw new Error('Invalid MP4 bytes');
 const form=new FormData();
 form.set('chat_id',String(chatId));
 form.set('animation',new Blob([bytes],{type:'video/mp4'}),'Fidenta-banner.mp4');
 form.set('caption','Проверка HD-анимации · DEV');
 const sent=await api('sendAnimation',form);
 if(!sent?.animation?.file_id) throw new Error('Animation reference missing');
 return sent.animation.file_id;
}
