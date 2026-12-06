import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const sourceDir = dirname(fileURLToPath(import.meta.url));
const content = JSON.parse(readFileSync(join(sourceDir, 'content.json'), 'utf8'));
const mark = readFileSync(resolve(sourceDir, '../../../scaniqo-mark.svg'), 'utf8');
const html = `<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="color-scheme" content="light">
<title>Scaniqo — imagens para Google Play</title>
<style>
:root { font-family: "Segoe UI", Arial, sans-serif; color: #06364a; background: #f8faf7; font-synthesis: none; }
* { box-sizing: border-box; }
body { margin: 0; background: radial-gradient(ellipse at 12% 0, #dcf4e9, transparent 60%); min-height: 100vh; }
a { color: inherit; }
button, a { -webkit-tap-highlight-color: transparent; }
button { font: inherit; }
button, .download, .zip { cursor: pointer; }
button:focus-visible, a:focus-visible { outline: 3px solid #168b72; outline-offset: 4px; }
.shell { max-width: 1640px; padding: 38px 40px 48px; margin: auto; }
.top { display: flex; justify-content: space-between; align-items: center; gap: 24px; }
.brand { display: flex; align-items: center; gap: 10px; font-size: 25px; font-weight: 750; letter-spacing: -.8px; }
.mark { width: 44px; height: 44px; background: #06364a; border-radius: 12px; padding: 4px; }
.mark svg { width: 100%; height: 100%; display: block; }
.zip { text-decoration: none; display: inline-flex; align-items: center; justify-content: center; background: #06364a; color: white; padding: 13px 20px; border-radius: 100px; font-size: 14px; font-weight: 650; white-space: nowrap; }
h1 { margin: 40px 0 12px; font-size: clamp(30px, 4vw, 48px); line-height: 1.08; letter-spacing: -1.8px; }
.intro { color: #536970; margin: 0 0 26px; font-size: 17px; max-width: 780px; line-height: 1.6; }
.toolbar { display: flex; flex-wrap: wrap; align-items: center; gap: 16px; }
.group { display: inline-flex; flex-wrap: wrap; gap: 5px; padding: 5px; background: #e8eeea; border-radius: 100px; }
.filter { border: 0; border-radius: 100px; padding: 10px 17px; color: #405b64; background: transparent; font-size: 14px; font-weight: 600; }
.filter[aria-pressed="true"] { color: #06364a; background: white; box-shadow: 0 2px 8px #06364a0c; }
.context { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: baseline; gap: 10px; margin: 25px 0 18px; }
#count { font-size: 14px; color: #526a73; white-space: nowrap; }
#note { margin: 0; font-size: 14px; line-height: 1.5; color: #526a73; }
.grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 18px; align-items: start; }
.grid.landscape { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.card { background: white; border-radius: 19px; overflow: hidden; border: 1px solid #dfe7e2; box-shadow: 0 6px 25px #06364a05; }
.preview { display: block; padding: 0; width: 100%; border: 0; background: #edf2ec; position: relative; }
.preview img { display: block; width: 100%; height: auto; }
.preview::after { content: "Ampliar"; position: absolute; right: 10px; bottom: 10px; color: #06364a; background: #fffffff0; border: 1px solid #ffffff; padding: 7px 11px; border-radius: 30px; font-size: 11px; font-weight: 650; opacity: 0; transform: translateY(4px); transition: opacity .16s, transform .16s; }
.preview:hover::after, .preview:focus-visible::after { opacity: 1; transform: none; }
.card-body { padding: 15px; }
.card h2 { font-size: 15px; font-weight: 650; letter-spacing: -.2px; line-height: 1.35; margin: 0 0 14px; min-height: 41px; }
.download { display: block; padding: 10px 14px; border-radius: 10px; text-align: center; font-size: 13px; font-weight: 650; text-decoration: none; background: #e0f4eb; }
.download:hover { background: #c8ecdf; }
footer { padding-top: 30px; color: #5d737a; font-size: 13px; line-height: 1.6; }
dialog { border: 0; padding: 0; width: min(1400px, 96vw); max-height: 96vh; background: #f8faf7; color: #06364a; border-radius: 20px; box-shadow: 0 20px 100px #0005; }
dialog::backdrop { background: #06272de0; backdrop-filter: blur(5px); }
.modal-top { display: flex; padding: 18px 22px; gap: 18px; align-items: center; justify-content: space-between; border-bottom: 1px solid #dfe7e2; }
.modal-title { font-size: 15px; font-weight: 650; }
.close { border: 0; background: #e8eeea; border-radius: 100px; padding: 10px 17px; font-size: 13px; }
.modal-picture { height: min(78vh, 1000px); padding: 20px; background: #e9eeea; display: flex; justify-content: center; }
.modal-picture img { max-height: 100%; max-width: 100%; object-fit: contain; box-shadow: 0 6px 20px #06364a15; }
.modal-bottom { padding: 16px 22px; display: flex; align-items: center; justify-content: space-between; gap: 20px; }
.modal-bottom small { color: #5d737a; }
.modal-bottom .download { min-width: 150px; }
@media (max-width: 1120px) { .grid { grid-template-columns: repeat(3, minmax(0,1fr)); } .grid.landscape { grid-template-columns: repeat(2,minmax(0,1fr)); } }
@media (max-width: 720px) { .shell { padding: 22px 18px 30px; } h1 { margin-top: 34px; } .intro { font-size: 15px; } .group { border-radius: 22px; } .filter { padding: 9px 13px; font-size: 12px; } .grid { grid-template-columns: repeat(2,minmax(0,1fr)); gap: 12px; } .grid.landscape { grid-template-columns: 1fr; } .card-body { padding: 12px; } .card h2 { font-size: 13px; min-height: 36px; } .zip { font-size: 12px; padding: 11px 14px; } .brand { font-size: 22px; } .modal-picture { height: 72vh; padding: 8px; } .modal-bottom { padding: 13px; } .modal-top { padding: 13px; } .modal-title { font-size: 13px; } }
@media (prefers-reduced-motion: reduce) { * { transition: none !important; } }
</style>
</head>
<body>
<div class="shell">
<header>
<div class="top"><div class="brand"><div class="mark">${mark}</div><span>Scaniqo</span></div><a class="zip" href="scaniqo-promotional-pt-en.zip" download>Baixar pacote ZIP</a></div>
<h1>Imagens prontas para mostrar o Scaniqo.</h1>
<p class="intro">Escolha o idioma e o formato. Abra uma imagem para conferir os detalhes ou baixe o PNG que vai usar.</p>
<div class="toolbar" aria-label="Escolher imagens">
<div class="group" aria-label="Idioma">
<button class="filter" type="button" data-language="pt-BR" aria-pressed="true">Português</button>
<button class="filter" type="button" data-language="en-US" aria-pressed="false">English</button>
</div>
<div class="group" aria-label="Formato">
<button class="filter" type="button" data-device="phone" aria-pressed="true">Celular</button>
<button class="filter" type="button" data-device="tablet" aria-pressed="false">Tablet · divulgação</button>
<button class="filter" type="button" data-device="tablet-clean" aria-pressed="false">Tablet · Google Play</button>
</div>
</div>
</header>
<div class="context"><span id="count"></span><p id="note"></p></div>
<main id="gallery" class="grid" aria-label="Imagens disponíveis"></main>
<footer>Os arquivos são PNG. Para enviar, selecione as imagens no campo de capturas de tela correspondente no Google Play Console.</footer>
</div>
<dialog id="previewDialog" aria-labelledby="modalTitle">
<div class="modal-top"><div class="modal-title" id="modalTitle"></div><button class="close" type="button" id="closePreview">Fechar</button></div>
<div class="modal-picture"><img id="modalImage" alt=""></div>
<div class="modal-bottom"><small id="modalInfo"></small><a class="download" id="modalDownload" download>Baixar PNG</a></div>
</dialog>
<script>
const content = ${JSON.stringify(content).replaceAll('<','\\u003c')};
const devices = {
  phone: { size: '1080 × 1920 px', note: 'Composições promocionais para capturas de tela de celular.' },
  tablet: { size: '1920 × 1080 px', note: 'Composições para divulgação. Para enviar à loja, use Tablet · Google Play.' },
  'tablet-clean': { size: '1920 × 1080 px', note: 'Capturas sem texto promocional, preparadas para o campo de tablet no Google Play.' }
};
let language = 'pt-BR';
let device = 'phone';
const gallery = document.querySelector('#gallery');
const dialog = document.querySelector('#previewDialog');
function filename(item) { return language + '/' + device + '/' + item.slug + '.png'; }
function downloadName(item) { return 'scaniqo-' + language + '-' + device + '-' + item.slug + '.png'; }
function openPreview(item) {
  document.querySelector('#modalTitle').textContent = item.title;
  document.querySelector('#modalInfo').textContent = devices[device].size + ' · PNG · ' + language;
  const img = document.querySelector('#modalImage');
  img.src = filename(item);
  img.alt = item.title;
  const link = document.querySelector('#modalDownload');
  link.href = filename(item);
  link.download = downloadName(item);
  dialog.showModal();
}
function render() {
  gallery.replaceChildren();
  gallery.classList.toggle('landscape', device !== 'phone');
  document.querySelectorAll('[data-language]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.language === language)));
  document.querySelectorAll('[data-device]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.device === device)));
  document.querySelector('#count').textContent = '5 imagens · ' + devices[device].size + ' · PNG';
  document.querySelector('#note').textContent = devices[device].note;
  content[language].forEach((item, index) => {
    const card = document.createElement('article'); card.className = 'card';
    const button = document.createElement('button'); button.className = 'preview'; button.type = 'button';
    button.setAttribute('aria-label', 'Ampliar: ' + item.title);
    const img = document.createElement('img'); img.src = filename(item); img.alt = item.title; img.loading = 'lazy';
    img.width = device === 'phone' ? 1080 : 1920; img.height = device === 'phone' ? 1920 : 1080;
    button.append(img); button.addEventListener('click', () => openPreview(item));
    const body = document.createElement('div'); body.className = 'card-body';
    const title = document.createElement('h2'); title.textContent = String(index + 1).padStart(2, '0') + ' · ' + item.title;
    const link = document.createElement('a'); link.className = 'download'; link.href = filename(item); link.download = downloadName(item); link.textContent = 'Baixar PNG';
    body.append(title, link); card.append(button, body); gallery.append(card);
  });
}
document.querySelectorAll('[data-language]').forEach(button => button.addEventListener('click', () => { language = button.dataset.language; render(); }));
document.querySelectorAll('[data-device]').forEach(button => button.addEventListener('click', () => { device = button.dataset.device; render(); }));
document.querySelector('#closePreview').addEventListener('click', () => dialog.close());
dialog.addEventListener('click', event => { if (event.target === dialog) { const box = dialog.getBoundingClientRect(); if (event.clientX < box.left || event.clientX > box.right || event.clientY < box.top || event.clientY > box.bottom) dialog.close(); } });
render();
</script>
</body>
</html>
`;
writeFileSync(resolve(sourceDir, '../index.html'), html, 'utf8');
console.log('Generated promotional/index.html: 30 images, three formats, local downloads.');
