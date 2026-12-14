from pathlib import Path
import base64
p=Path(__file__).parent/'public'
h=(p/'index.html').read_text().replace('<link rel="stylesheet" href="app.css">','<style>'+(p/'app.css').read_text()+'</style>')
for f in p.iterdir():
 if f.suffix in ['.jpg','.woff2','.svg']:
  mime={'.jpg':'image/jpeg','.woff2':'font/woff2','.svg':'image/svg+xml'}[f.suffix]
  h=h.replace(f.name,'data:'+mime+';base64,'+base64.b64encode(f.read_bytes()).decode())
h=h.replace('<script src="contour.js"></script>','<script>'+(p/'contour.js').read_text().replace('</script','<\\/script')+'</script>')
h=h.replace('<meta charset="utf-8">','<meta charset="utf-8"><meta http-equiv="Content-Security-Policy" content="default-src \'none\'; script-src \'unsafe-inline\'; style-src \'unsafe-inline\'; img-src data:; font-src data:; connect-src \'none\'">')
(p.parent.parent/'Fidenta-Contour-KotlinJS.html').write_text(h)
