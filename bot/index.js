const token = process.env.BOT_TOKEN;
const appUrl = process.env.MINI_APP_URL;
if (!token || !appUrl || new URL(appUrl).protocol !== 'https:') {
  throw new Error('Set BOT_TOKEN and HTTPS MINI_APP_URL on the host');
}
async function api(method, body) {
  const res = await fetch(`https://api.telegram.org/bot${token}/${method}`, {
    method: 'POST', headers: {'Content-Type':'application/json'},
    body: JSON.stringify(body), signal: AbortSignal.timeout(45000)
  });
  const data = await res.json();
  if (!res.ok || !data.ok) throw new Error('Telegram API request failed: ' + method);
  return data.result;
}
let offset = 0;
while (true) {
  try {
    const updates = await api('getUpdates', {offset, timeout:30, allowed_updates:['message']});
    for (const update of updates) {
      const msg = update.message;
      if (msg?.chat?.type === 'private' && /^\/start(?:\s|$)/.test(msg.text ?? '')) {
        await api('sendMessage', {chat_id:msg.chat.id, text:'Фидента — Архитектура капитала', reply_markup:{inline_keyboard:[[{text:'Открыть Фидента',web_app:{url:appUrl}}]]}});
      }
      offset = update.update_id + 1;
    }
  } catch {
    console.error('Telegram request failed; retrying');
    await new Promise(resolve => setTimeout(resolve,5000));
  }
}
