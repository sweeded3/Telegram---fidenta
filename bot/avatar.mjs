// FIDENTA DEV only. Node.js 22+, no external dependencies.
const MAX_BYTES = 10 * 1024 * 1024;
const COMMAND = /^\/avatar(?:@fidenta_dev_bot)?(?:\s|$)/i;
const EXPECTED_BOT = 'fidenta_dev_bot';

export function createAvatarHandler({
  token = process.env.BOT_TOKEN,
  adminIds = process.env.AVATAR_ADMIN_IDS ?? '',
  fetchImpl = globalThis.fetch,
} = {}) {
  const allowed = new Set(String(adminIds).split(',').map(x => x.trim()).filter(x => /^\d+$/.test(x)));
  let busy = false;
  async function api(method, payload = {}) {
    if (!token) throw new Error('BOT_TOKEN missing');
    const form = payload instanceof FormData;
    const res = await fetchImpl('https://api.telegram.org/bot'+token+'/'+method, {
      method: 'POST', redirect: 'error',
      ...(form ? {} : {headers:{'Content-Type':'application/json'}}),
      body: form ? payload : JSON.stringify(payload),
      signal: AbortSignal.timeout(30000),
    });
    const body = await res.json();
    if (!res.ok || body.ok !== true) {
      const code = Number(body.error_code || res.status) || 0;
      throw new Error('Telegram '+method+': '+code);
    }
    return body.result;
  }
  const send = (id, text) => api('sendMessage', {chat_id:id,text}).catch(() => {});
  return async function handleAvatar(msg) {
    if (!msg || !COMMAND.test(msg.text ?? msg.caption ?? '')) return false;
    // Fail closed. The bot must never infer admin rights from a username or the first caller.
    if (msg.chat?.type !== 'private' || !msg.from || msg.chat.id !== msg.from.id || msg.from.is_bot || !allowed.has(String(msg.from.id))) return true;
    // Verify identity before any write, even a help or error message.
    try {
      const me = await api('getMe');
      if (me?.username?.toLowerCase() !== EXPECTED_BOT) return true;
    } catch { return true; }
    const chatId = msg.chat.id;
    const media = msg.document ?? msg.video ?? msg.animation ?? msg.reply_to_message?.document ?? msg.reply_to_message?.video ?? msg.reply_to_message?.animation;
    if (!media?.file_id) {
      await send(chatId, 'Пришли MP4 как файл с подписью /avatar или ответь командой /avatar на видео.');
      return true;
    }
    if (media.mime_type && media.mime_type !== 'video/mp4' && media.mime_type !== 'application/octet-stream' || media.file_name && !/\.mp4$/i.test(media.file_name) || media.file_size > MAX_BYTES) {
      await send(chatId, 'Нужен MP4 размером до 10 МБ.');
      return true;
    }
    if (busy) { await send(chatId, 'Обновление аватара уже выполняется.'); return true; }
    busy = true;
    try {
      const file = await api('getFile', {file_id:media.file_id});
      if (file.file_size > MAX_BYTES || !file.file_path || !/^[\w./-]+$/.test(file.file_path) || file.file_path.startsWith('/') || file.file_path.split('/').includes('..')) throw new Error('Invalid file');
      const res = await fetchImpl('https://api.telegram.org/file/bot'+token+'/'+file.file_path, {redirect:'error',signal:AbortSignal.timeout(30000)});
      if (!res.ok || !res.body || Number(res.headers.get('content-length')) > MAX_BYTES) throw new Error('Download failed');
      const reader = res.body.getReader();
      const chunks = []; let size = 0;
      try {
        for (;;) {
          const {done,value} = await reader.read(); if (done) break;
          size += value.length;
          if (size > MAX_BYTES) { await reader.cancel(); throw new Error('File too large'); }
          chunks.push(Buffer.from(value));
        }
      } finally { reader.releaseLock(); }
      const bytes = Buffer.concat(chunks);
      if (bytes.length < 16 || bytes.toString('ascii',4,8) !== 'ftyp') throw new Error('Not MP4');
      const form = new FormData();
      form.append('photo', JSON.stringify({type:'animated',animation:'attach://avatar',main_frame_timestamp:0}));
      form.append('avatar',new Blob([bytes],{type:'video/mp4'}),'avatar.mp4');
      if (await api('setMyProfilePhoto',form) !== true) throw new Error('Update not confirmed');
    } catch (e) {
      // Do not send or log raw exceptions: request URLs may contain the bot token.
      const safe = /^Telegram (getMe|getFile|setMyProfilePhoto): \d+$/.test(e?.message ?? '') ? ' ('+e.message+')' : '';
      await send(chatId, 'Не удалось установить видеоаватар'+safe+'. Проверь формат и повтори.');
      return true;
    } finally { busy = false; }
    await send(chatId, 'Видеоаватар DEV-бота обновлён. Открой профиль, чтобы проверить анимацию.');
    return true;
  };
}
