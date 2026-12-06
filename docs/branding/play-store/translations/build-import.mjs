import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { createHash } from 'node:crypto';

const root = dirname(fileURLToPath(import.meta.url));
const decoder = new TextDecoder('utf-8', { fatal: true });
const readJson = name => JSON.parse(decoder.decode(readFileSync(join(root, name))).replace(/^\uFEFF/, ''));
const source = readJson('source.json');
const groups = ['group-main.json', 'group-europe.json', 'group-asia.json', 'group-others.json'];
const items = groups.flatMap(readJson);
const required = source.locales;
if (required.length !== 87 || new Set(required).size !== 87) throw new Error('Expected exactly 87 source locales.');
if (items.length !== 87) throw new Error('Expected 87 translated entries; found ' + items.length);
const records = new Map();
const report = [];
const scripts = {
  am: 'Ethiopic', hy: 'Armenian', be: 'Cyrillic', bg: 'Cyrillic', kk: 'Cyrillic',
  ky: 'Cyrillic', mk: 'Cyrillic', mn: 'Cyrillic', ru: 'Cyrillic', sr: 'Cyrillic', uk: 'Cyrillic',
  ka: 'Georgian', iw: 'Hebrew', fa: 'Arabic', ur: 'Arabic', ar: 'Arabic',
  bn: 'Bengali', my: 'Myanmar', kn: 'Kannada', si: 'Sinhala', ko: 'Hangul',
  gu: 'Gujarati', hi: 'Devanagari', ml: 'Malayalam', mr: 'Devanagari',
  ne: 'Devanagari', pa: 'Gurmukhi', ta: 'Tamil', te: 'Telugu', th: 'Thai',
  km: 'Khmer', lo: 'Lao', el: 'Greek', zh: 'Han', ja: 'Hiragana'
};
const limits = { appName: 30, shortDescription: 80, fullDescription: 4000 };
for (const item of items) {
  const code = item.languageCode;
  if (!required.includes(code)) throw new Error('Unexpected locale: ' + code);
  if (records.has(code)) throw new Error('Duplicate locale: ' + code);
  if (item.appName !== 'Scaniqo') throw new Error('Changed brand in ' + code);
  const row = { languageCode: code, languageName: item.languageName };
  for (const field of ['languageName', 'appName', 'shortDescription', 'fullDescription']) {
    if (typeof item[field] !== 'string' || !item[field].trim()) throw new Error('Empty field: ' + code + '/' + field);
    item[field] = item[field].normalize('NFC');
    if (item[field] !== item[field].trim()) throw new Error('Outer whitespace: ' + code + '/' + field);
    if (/[\uFFFD\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F\u202A-\u202E\u2066-\u2069]/u.test(item[field])) {
      throw new Error('Invalid/control character: ' + code + '/' + field);
    }
    if (limits[field]) {
      const utf16 = item[field].length;
      const codePoints = [...item[field]].length;
      if (utf16 > limits[field] || codePoints > limits[field]) throw new Error('Over limit: ' + code + '/' + field);
      row[field] = { utf16, codePoints, limit: limits[field] };
    }
  }
  if (item.shortDescription.includes('\n')) throw new Error('Multiline short description: ' + code);
  if (item.fullDescription.split('\n\n').length !== 6) throw new Error('Missing content section: ' + code);
  if (!item.fullDescription.includes('Scaniqo') || !item.fullDescription.includes('PDF')) throw new Error('Missing product context: ' + code);
  const language = code.split('-')[0];
  if (scripts[language]) {
    const regex = new RegExp('\\p{Script=' + scripts[language] + '}', 'u');
    if (!regex.test(item.shortDescription) || !regex.test(item.fullDescription)) throw new Error('Missing native script: ' + code);
  }
  if (language !== 'en' && item.fullDescription === source.source.fullDescription) throw new Error('English fallback: ' + code);
  records.set(code, item);
  report.push(row);
}
for (const code of required) if (!records.has(code)) throw new Error('Missing locale: ' + code);

const ordered = required.map(code => records.get(code));
const textBlock = item => [
  'Locale: ' + item.languageCode,
  'Language: ' + item.languageName,
  'App name: ' + item.appName,
  '',
  'Short description:',
  item.shortDescription,
  '',
  'Full description:',
  item.fullDescription
].join('\n');
const importText = ordered.map(textBlock).join('\n\n' + '='.repeat(72) + '\n\n') + '\n';
const txtName = 'scaniqo-store-listing-87-idiomas.txt';
const jsonName = 'scaniqo-store-listing-87-locales.json';
writeFileSync(join(root, txtName), importText, 'utf8');
writeFileSync(join(root, jsonName), JSON.stringify({ defaultLanguage: 'pt-BR', translations: ordered }, null, 2) + '\n', 'utf8');

// Read the actual deliverables back: verify exact locale order and text preservation.
const roundTrip = readJson(jsonName).translations;
if (JSON.stringify(roundTrip) !== JSON.stringify(ordered)) throw new Error('JSON round-trip mismatch.');
const textBack = decoder.decode(readFileSync(join(root, txtName)));
const matches = [...textBack.matchAll(/^Locale: (.+)$/gm)].map(match => match[1]);
if (JSON.stringify(matches) !== JSON.stringify(required)) throw new Error('TXT locale coverage/order mismatch.');
for (const item of ordered) if (!textBack.includes(textBlock(item))) throw new Error('Missing TXT block: ' + item.languageCode);
const duplicates = [];
const seenDescriptions = new Map();
for (const item of ordered) {
  const existing = seenDescriptions.get(item.fullDescription);
  if (existing && existing.split('-')[0] !== item.languageCode.split('-')[0]) throw new Error('Repeated text across unrelated languages.');
  if (existing) duplicates.push({ locale: item.languageCode, sameFullTextAs: existing });
  else seenDescriptions.set(item.fullDescription, item.languageCode);
}
const summary = {
  localeCount: ordered.length,
  defaultLanguage: 'pt-BR',
  allLocalesPresent: true,
  allFieldsWithinLimits: true,
  strictUtf8RoundTripPassed: true,
  nativeScriptChecksPassed: true,
  maxShortUtf16: Math.max(...report.map(item => item.shortDescription.utf16)),
  maxFullUtf16: Math.max(...report.map(item => item.fullDescription.utf16)),
  txtBytes: readFileSync(join(root, txtName)).length,
  txtSha256: createHash('sha256').update(readFileSync(join(root, txtName))).digest('hex'),
  relatedLocalesWithSharedCopy: duplicates,
  reviewStatus: 'AI-generated translations with AI linguistic review; no native-speaker review or Play Console import performed.',
  files: [txtName, jsonName],
  fields: required.map(code => report.find(item => item.languageCode === code))
};
writeFileSync(join(root, 'validation.json'), JSON.stringify(summary, null, 2) + '\n', 'utf8');
console.log(JSON.stringify({
  locales: summary.localeCount,
  maxShort: summary.maxShortUtf16,
  maxFull: summary.maxFullUtf16,
  txtBytes: summary.txtBytes,
  utf8: 'valid',
  files: summary.files
}, null, 2));
