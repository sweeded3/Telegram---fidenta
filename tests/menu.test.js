import test from 'node:test';import assert from 'node:assert/strict';import {screen,isDevBot,route} from '../bot/menu.js';
const url='https://example.com';
test('DEV identity only',()=>{assert.ok(isDevBot({is_bot:true,username:'fidenta_dev_bot'}));assert.ok(!isDevBot({is_bot:true,username:'fidenta_bot'}));assert.ok(!isDevBot({username:'fidenta_dev_bot'}));});
test('only launch button green',()=>{const rows=screen('home',url).reply_markup.inline_keyboard.flat();assert.equal(rows.filter(b=>b.style).length,1);assert.equal(rows[0].style,'success');assert.equal(rows[0].web_app.url,url);});
test('all menu routes have back button',()=>{for(const b of screen('home',url).reply_markup.inline_keyboard.flat().filter(b=>b.callback_data)){const s=screen(b.callback_data.slice(4),url);assert.ok(s.text);assert.equal(s.reply_markup.inline_keyboard.at(-1)[0].callback_data,'nav:home');}});
test('unknown routes safe',()=>{assert.deepEqual(screen('__proto__',url),screen('home',url));assert.equal(route('/start abc'),'home');assert.equal(route('/menu'),'home');assert.equal(route('/help'),'faq');assert.equal(route('hello'),null);});
