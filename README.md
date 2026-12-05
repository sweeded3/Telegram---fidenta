# Fidenta Telegram — DEV

Only @fidenta_dev_bot is allowed by startup identity guard. Node.js 22+. No production token or personal data.

Host environment: BOT_TOKEN (DEV only), MINI_APP_URL (HTTPS, approved public site or DEV app). Never commit .env. Start: npm start. Offline tests: npm test.

Menu and FAQ are implemented. AI, real applications, cabinet authentication, banner and object catalogue are pending. The current catalogue entry links to the configured public site. No real requests are sent. Only one polling process per bot; ensure no webhook is active before starting. Production changes require explicit owner approval.

Optional welcome animation: upload approved Fidenta-Pulse-Reference-Telegram.gif to the DEV host and set BANNER_PATH to its absolute path. If unset, text menu works without animation. Startup refuses to poll when a webhook is active. Do not upload credentials or real client data.

Alternative banner setup: send the approved GIF as an animation to the DEV bot. It replies with the Telegram file_id. Set BANNER_FILE_ID on Railway to that ID and redeploy. This setting overrides BANNER_PATH. Invalid animation references fall back to text. The reference is not a bot token. No uploaded user media is stored in GitHub.

DEV HD import: send an original silent H.264 MP4 as a document with caption /banner (max 5 MiB). The bot reuploads the bytes as an animation to the same private chat and returns its new animation file_id. The active banner is not changed until BANNER_FILE_ID is updated on the host. No media is persisted by the app.

Optional button icons: /emoji followed by a Telegram custom emoji in the same private message probes permission and reports its ID. BUTTON_EMOJI_IDS is an optional JSON object mapping open, objects, investor, owner, about, faq, contact, cabinet and home to custom emoji ID strings. Invalid configuration is ignored; API 400 with icons retries without them. Do not use standard Unicode emoji IDs. DEV only.

DEV animated profile photo: send /myid in the private DEV chat to obtain your own numeric Telegram user ID. Set AVATAR_ADMIN_IDS in the host environment to the authorized numeric user IDs (comma separated). If unset, /avatar is disabled. Send an original MP4 document (up to 10 MiB) with caption /avatar, or reply /avatar to your video. The handler verifies the DEV bot identity and allowlist, downloads the bytes and uploads a new animated profile photo using setMyProfilePhoto. No media or admin IDs are persisted in GitHub. Local tests mock Telegram; live avatar installation must be verified after deployment.
