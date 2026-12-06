import { existsSync, mkdirSync, readFileSync, writeFileSync, rmSync } from 'node:fs';
import { dirname, join, resolve, relative } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { spawnSync } from 'node:child_process';
import { tmpdir } from 'node:os';

// No dependencies. Run with Node and an installed Chrome or Edge browser.
const sourceDir = dirname(fileURLToPath(import.meta.url));
const outputDir = resolve(sourceDir, '..');
const content = JSON.parse(readFileSync(join(sourceDir, 'content.json'), 'utf8'));
const brandMark = readFileSync(resolve(sourceDir, '../../../scaniqo-mark.svg'), 'utf8')
  .replace('role="img"', 'class="brand-mark" aria-hidden="true"');
const args = process.argv.slice(2);
const htmlOnly = args.includes('--html-only');
const locale = args.find(value => value.startsWith('--locale='))?.split('=')[1];
const format = args.find(value => value.startsWith('--device='))?.split('=')[1];
const onlySlide = args.find(value => value.startsWith('--slide='))?.split('=')[1];
const specifications = {
  phone: { width: 1080, height: 1920, rawWidth: 1080, rawHeight: 1920 },
  tablet: { width: 1920, height: 1080, rawWidth: 1920, rawHeight: 1080 }
};
if (locale && !content[locale]) throw new Error('Unknown locale: ' + locale);
if (format && !specifications[format]) throw new Error('Unknown device: ' + format);

const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
}[char]));
const localReference = (from, to) => relative(dirname(from), to).replaceAll('\\', '/');
const pngDimensions = filename => {
  const bytes = readFileSync(filename);
  if (bytes.toString('hex', 0, 8) !== '89504e470d0a1a0a') throw new Error('Not a PNG: ' + filename);
  return { width: bytes.readUInt32BE(16), height: bytes.readUInt32BE(20), bitDepth: bytes[24], colorType: bytes[25], bytes: bytes.length };
};

const css = `
* { box-sizing: border-box; }
html, body { margin: 0; padding: 0; overflow: hidden; }
body { font-family: "Segoe UI", Arial, sans-serif; color: #06364A; }
.canvas { position: relative; overflow: hidden; background: #FAFAF4; isolation: isolate; }
.phone { width: 1080px; height: 1920px; }
.tablet { width: 1920px; height: 1080px; }
.grid { position: absolute; inset: 0; z-index: -5; opacity: .38;
  background-image: linear-gradient(#06364A0A 1px, transparent 1px), linear-gradient(90deg, #06364A0A 1px, transparent 1px);
  background-size: 96px 96px; mask-image: linear-gradient(150deg, transparent 15%, #000 75%); }
.glow { position: absolute; z-index: -4; width: 1460px; height: 1460px; border-radius: 50%;
  background: radial-gradient(ellipse at center, #A9EDDC 0, #D5F4E9 35%, #F0F8EC00 69%); }
.phone .glow { left: -650px; top: 380px; }
.tablet .glow { left: 300px; top: -100px; width: 1600px; height: 1300px; }
.orbit { position: absolute; z-index: -3; border: 2px solid #06364A12; border-radius: 50%; }
.phone .orbit { width: 1470px; height: 1470px; top: 470px; left: -195px; }
.tablet .orbit { width: 1600px; height: 1600px; top: -265px; left: 400px; }
.orbit::after { content: ""; position: absolute; inset: 32px; border: 1px solid #06364A0A; border-radius: 50%; }
.accent { position: absolute; z-index: -2; background: #71E2C3; border-radius: 50%; }
.phone .accent { width: 275px; height: 275px; top: 425px; right: -108px; }
.tablet .accent { width: 250px; height: 250px; bottom: 70px; right: -85px; }
.stroke { position: absolute; z-index: -1; width: 84px; height: 7px; border-radius: 10px; background: #FF866F; transform: rotate(-32deg); }
.phone .stroke { left: 51px; top: 701px; }
.tablet .stroke { left: 592px; bottom: 218px; }
.brand { display: flex; align-items: center; gap: 15px; position: absolute; font-weight: 650; letter-spacing: -.9px; }
.brand-icon { background: #06364A; display: flex; align-items: center; justify-content: center; border-radius: 15px; }
.brand-mark { width: 43px; height: 43px; }
.phone .brand { top: 42px; left: 84px; font-size: 32px; }
.phone .brand-icon { width: 53px; height: 53px; }
.tablet .brand { top: 67px; left: 84px; font-size: 31px; }
.tablet .brand-icon { width: 52px; height: 52px; }
.sequence { position: absolute; color: #476671; font-size: 20px; font-weight: 500; letter-spacing: 3px; }
.sequence strong { font-weight: 750; color: #06364A; }
.phone .sequence { right: 84px; top: 61px; }
.tablet .sequence { right: 84px; top: 83px; }
.copy { position: absolute; }
h1, p { padding: 0; margin: 0; }
h1 { font-weight: 750; letter-spacing: -3.8px; }
h1 span { display: block; white-space: nowrap; }
h1 span:last-child { color: #10735F; }
.copy p { font-weight: 400; color: #405D67; }
.phone .copy { left: 84px; top: 112px; width: 912px; }
.phone h1 { font-size: 78px; line-height: 1.04; }
.phone .copy p { font-size: 30px; line-height: 1.24; max-width: 875px; margin-top: 15px; letter-spacing: -.3px; }
.tablet .copy { left: 84px; top: 275px; width: 505px; }
.tablet h1 { font-size: 72px; line-height: 1.07; letter-spacing: -3.5px; }
.tablet .copy p { font-size: 30px; line-height: 1.42; width: 470px; margin-top: 29px; letter-spacing: -.25px; }
.ui-card { position: absolute; padding: 10px; background: #FFFFFF; border: 1px solid #FFFFFF;
  box-shadow: 0 36px 80px -27px #06364A40, 0 5px 18px #06364A0D; border-radius: 35px; }
.ui-card img { display: block; width: 100%; height: auto; }
.screen { overflow: hidden; border-radius: 25px; }
.phone .ui-card { width: 900px; top: 414px; left: 90px; }
/* Crop only the Android status/navigation bars, never redraw the application. */
.phone .screen { aspect-ratio: 1080 / 1707; }
.phone .screen img { transform: translateY(-7.8125%); }
.tablet .ui-card { width: 1190px; top: 212px; left: 650px; padding: 12px; border-radius: 29px; }
.tablet .screen { border-radius: 17px; }
.underlay { position: absolute; z-index: -1; background: #DFF4E8; border-radius: 46px; }
.phone .underlay { top: 474px; left: 68px; width: 874px; height: 1320px; transform: rotate(-4deg); }
.tablet .underlay { top: 192px; left: 694px; width: 1150px; height: 730px; transform: rotate(4deg); }
.slide-02 { background: #F7FAF7; }
.slide-02 .underlay { background: #DEEDEB; transform: rotate(3deg); }
.slide-02 .glow { background: radial-gradient(ellipse at center, #BDEADE 0, #EAF5F000 70%); }
.slide-02 .accent { background: #FFB29F; }
.slide-02 .stroke { background: #71E2C3; }
.slide-03 { background: #FFFBF3; }
.slide-03 .underlay { background: #F5E9D7; transform: rotate(-3deg); }
.slide-03 .glow { background: radial-gradient(ellipse at center, #F3DDC7 0, #F9F1E000 68%); }
.slide-03 h1 span:last-child { color: #A7553F; }
.slide-03 .accent { background: #71E2C3; }
.slide-04 { background: #FCF8F3; }
.slide-04 .underlay { background: #F6DED3; transform: rotate(3deg); }
.slide-04 .glow { background: radial-gradient(ellipse at center, #F8CCBC 0, #F9EEE400 69%); }
.slide-04 .accent { background: #FF9C83; }
.slide-04 h1 span:last-child { color: #A7553F; }
.slide-04 .stroke { background: #71E2C3; }
.slide-05 { background: #F4FAF6; }
.slide-05 .underlay { background: #C9ECDE; transform: rotate(-3deg); }
.slide-05 .accent { background: #FFB19A; }
.slide-05 .glow { background: radial-gradient(ellipse at center, #94DECB 0, #DDF5E800 72%); }
.phone.slide-02 .underlay, .phone.slide-04 .underlay { left: 139px; }
.phone.slide-03 .accent { top: 1150px; right: -160px; width: 350px; height: 350px; }
.phone.slide-04 .accent { top: 420px; right: -80px; width: 230px; height: 230px; }
.phone.slide-05 .accent { top: 1400px; right: -135px; }
.tablet.slide-03 .accent { top: 120px; right: -130px; }
.tablet.slide-04 .accent { width: 310px; height: 310px; top: 130px; right: -110px; }
.tablet.slide-05 .underlay { transform: rotate(3deg); }
.tablet.en-US.slide-02 .copy, .tablet.en-US.slide-03 .copy, .tablet.en-US.slide-04 .copy, .tablet.en-US.slide-05 .copy { top: 328px; }
`;

function makeHtml(language, device, item, index, htmlFile, rawFile) {
  const lines = device === 'phone' ? item.phoneTitle : item.tabletTitle;
  return `<!doctype html>
<html lang="${escapeHtml(language)}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Scaniqo · ${escapeHtml(item.title)} · ${device}</title>
<style>${css}</style>
</head>
<body>
<main class="canvas ${device} ${language} slide-${String(index + 1).padStart(2, '0')}" aria-label="${escapeHtml(item.title)}">
<div class="grid" aria-hidden="true"></div>
<div class="glow" aria-hidden="true"></div>
<div class="orbit" aria-hidden="true"></div>
<div class="accent" aria-hidden="true"></div>
<div class="stroke" aria-hidden="true"></div>
<div class="brand"><div class="brand-icon">${brandMark}</div><span>Scaniqo</span></div>
<div class="sequence"><strong>${String(index + 1).padStart(2, '0')}</strong> / 05</div>
<div class="copy"><h1>${lines.map(line => '<span>' + escapeHtml(line) + '</span>').join('')}</h1><p>${escapeHtml(item.description)}</p></div>
<div class="underlay" aria-hidden="true"></div>
<div class="ui-card"><div class="screen"><img src="${escapeHtml(localReference(htmlFile, rawFile))}" alt="${escapeHtml(item.title)}"></div></div>
</main>
</body>
</html>
`;
}

const jobs = [];
for (const language of Object.keys(content)) {
  if (locale && language !== locale) continue;
  for (const device of Object.keys(specifications)) {
    if (format && device !== format) continue;
    content[language].forEach((item, index) => {
      if (onlySlide && item.slug !== onlySlide && String(index + 1) !== onlySlide) return;
      const htmlFile = join(sourceDir, 'html', language, device, item.slug + '.html');
      const rawFile = join(sourceDir, 'screens', device, language, item.slug + '.png');
      const outputFile = join(outputDir, language, device, item.slug + '.png');
      mkdirSync(dirname(htmlFile), { recursive: true });
      writeFileSync(htmlFile, makeHtml(language, device, item, index, htmlFile, rawFile), 'utf8');
      jobs.push({ language, device, item, rawFile, htmlFile, outputFile, ...specifications[device] });
    });
  }
}
if (!jobs.length) throw new Error('No matching slides.');
console.log('Generated ' + jobs.length + ' HTML compositions.');
if (htmlOnly) process.exit(0);

const browserCandidates = [
  process.env.SCANIQO_BROWSER,
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Microsoft/Edge/Application/msedge.exe'
].filter(Boolean);
const browser = browserCandidates.find(existsSync);
if (!browser) throw new Error('Chrome/Edge not found. Set SCANIQO_BROWSER to the browser executable.');

const missing = jobs.filter(job => !existsSync(job.rawFile));
if (missing.length) throw new Error('Missing real screenshots:\n' + missing.map(job => job.rawFile).join('\n'));
for (const job of jobs) {
  const size = pngDimensions(job.rawFile);
  if (size.width !== job.rawWidth || size.height !== job.rawHeight) {
    throw new Error('Unexpected source size for ' + job.rawFile + ': ' + size.width + '×' + size.height +
      '. Expected ' + job.rawWidth + '×' + job.rawHeight + '. Preserve the actual UI; do not stretch it.');
  }
}

const profile = join(tmpdir(), 'scaniqo-promotional-chrome-' + process.pid);
try {
  for (const job of jobs) {
    mkdirSync(dirname(job.outputFile), { recursive: true });
    const result = spawnSync(browser, [
      '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--no-default-browser-check',
      '--disable-extensions', '--disable-background-networking', '--allow-file-access-from-files',
      '--force-device-scale-factor=1', '--run-all-compositor-stages-before-draw',
      '--user-data-dir=' + profile, '--window-size=' + job.width + ',' + job.height,
      '--virtual-time-budget=2000', '--screenshot=' + job.outputFile, pathToFileURL(job.htmlFile).href
    ], { encoding: 'utf8', timeout: 60000, maxBuffer: 4 * 1024 * 1024, windowsHide: true });
    if (result.error || result.status !== 0 || !existsSync(job.outputFile)) {
      throw new Error('Failed to render ' + job.item.slug + ': ' + (result.error?.message || result.stderr || result.status));
    }
    const conversion = spawnSync('powershell.exe', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File',
      join(sourceDir, 'convert-rgb.ps1'), '-ImagePath', job.outputFile],
      { encoding: 'utf8', timeout: 30000, windowsHide: true });
    if (conversion.error || conversion.status !== 0) {
      throw new Error('RGB conversion failed: ' + (conversion.error?.message || conversion.stderr));
    }
    const size = pngDimensions(job.outputFile);
    if (size.colorType !== 2 || size.bitDepth !== 8 || size.bytes > 8 * 1024 * 1024) {
      throw new Error('Output must be RGB 24-bit, no alpha, and at most 8 MB: ' + job.outputFile);
    }
    if (size.width !== job.width || size.height !== job.height) {
      throw new Error('Incorrect output size: ' + job.outputFile + ' (' + size.width + '×' + size.height + ')');
    }
    console.log(job.language + '/' + job.device + '/' + job.item.slug + '.png · ' + size.width + '×' + size.height + ' · RGB24 · ' + Math.round(size.bytes / 1024) + ' KB');
  }
} finally {
  try { rmSync(profile, { recursive: true, force: true }); } catch {}
}
console.log('Finished: ' + jobs.length + ' promotional PNGs.');
