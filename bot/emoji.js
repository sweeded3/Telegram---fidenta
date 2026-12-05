const keys=new Set(['open','objects','investor','owner','about','faq','contact','cabinet','home']);
const valid=id=>typeof id==='string'&&/^\d{1,20}$/.test(id);
export function readEmojiIds(raw){
 try{const data=JSON.parse(raw||'{}');if(!data||typeof data!=='object'||Array.isArray(data))return {};return Object.fromEntries(Object.entries(data).filter(([k,v])=>keys.has(k)&&valid(v)));}catch{return {};}
}
export function withEmoji(markup,ids){
 return {...markup,inline_keyboard:markup.inline_keyboard.map(row=>row.map(b=>{
  const key=b.web_app?'open':b.callback_data?.startsWith('nav:')?b.callback_data.slice(4):'';
  return valid(ids[key])?{...b,icon_custom_emoji_id:ids[key]}:b;
 }))};
}
export function stripEmoji(body){
 const form=body instanceof FormData;
 let markup;
 try{markup=form?JSON.parse(body.get('reply_markup')||'null'):body?.reply_markup;}catch{return null;}
 if(!markup?.inline_keyboard?.some(row=>row.some(b=>b.icon_custom_emoji_id)))return null;
 const clean={...markup,inline_keyboard:markup.inline_keyboard.map(row=>row.map(({icon_custom_emoji_id,...b})=>b))};
 if(!form)return {...body,reply_markup:clean};
 const copy=new FormData();for(const [k,v] of body.entries())copy.append(k,v);copy.set('reply_markup',JSON.stringify(clean));return copy;
}
export function emojiProbe(message){
 if(message?.chat?.type!=='private'||!/^\/emoji(?:\s|$)/i.test(message.text||''))return null;
 return [...new Set((message.entities||[]).filter(e=>e.type==='custom_emoji'&&valid(e.custom_emoji_id)).map(e=>e.custom_emoji_id))].slice(0,8);
}
