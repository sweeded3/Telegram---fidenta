from playwright.sync_api import sync_playwright
from pathlib import Path
import os
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv('CHROME'),args=['--no-sandbox','--disable-gpu'])
 p=b.new_page(viewport={'width':390,'height':844},offline=True)
 p.set_default_timeout(1200)
 errors=[]
 p.on('pageerror',lambda e:errors.append(str(e)))
 p.on('request',lambda r:errors.append('external') if r.url.startswith('http') else None)
 p.goto((Path(__file__).resolve().parent.parent/'Fidenta-Contour-KotlinJS.html').as_uri())
 print(errors,p.inner_text('body')[:270])
 p.screenshot(path='dir05.png')
 def click(s):p.locator('main button').filter(has_text=s).first.click()
 def role(s):
  p.click('#role');p.locator('main button').filter(has_text=s).first.click()
 role('Арендатор');click('Новая заявка');p.fill('textarea','Тест освещения');click('Создать заявку')
 role('Диспетчер');p.click('#nav1');click('Тест освещения');click('Назначить исполнителя');click('Назначить');click('Работа выполнена')
 role('Арендатор');p.click('#nav1');click('Тест освещения');click('Подтвердить и закрыть')
 assert 'Закрыта' in p.inner_text('main')
 role('Гость');click('Автоцентр на Богатырском')
 for _ in range(2):p.locator('.primary').click()
 click('Обсудить похожий проект');click('Создать демо-обращение')
 role('Управляющий');click('Обращения');click('Взять в работу');click('Предложить встречу')
 role('Гость');p.click('#nav2');click('Подтвердить встречу');p.reload();p.click('#nav2');assert 'Встреча подтверждена' in p.inner_text('main')
 for width in [320,390,768]:
  p.set_viewport_size({'width':width,'height':800})
  for name in ['Собственник','Управляющий','Гость','Директор','Арендатор','Диспетчер']:
   role(name)
   for i in range(4):
    p.click('#nav'+str(i))
    assert p.evaluate('document.documentElement.scrollWidth<=innerWidth'),(width,name,i)
 role('Собственник');p.click('#alerts');p.locator('.off').first.click();assert 'После расходов' in p.inner_text('main')
 p.add_init_script('window.Telegram={WebApp:{initData:"mock",ready(){},expand(){},BackButton:{show(){},hide(){},onClick(callback){window.demoBack=callback}}}}')
 p.reload();p.click('#role');p.evaluate('demoBack()');assert 'Мои активы' in p.inner_text('body')
 assert not errors,errors
 print('PASS')
