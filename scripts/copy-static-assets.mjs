import { cpSync, existsSync, mkdirSync, readdirSync } from 'node:fs';
import { join, relative } from 'node:path';

const source = 'www';
const destination = 'dist';
mkdirSync(destination, { recursive: true });

function copyDirectory(from, to) {
  for (const entry of readdirSync(from, { withFileTypes: true })) {
    if (entry.name === 'index.html' || entry.name === 'src') continue;
    const src = join(from, entry.name);
    const dst = join(to, entry.name);
    if (entry.isDirectory()) {
      mkdirSync(dst, { recursive: true });
      copyDirectory(src, dst);
    } else if (entry.isFile()) {
      cpSync(src, dst);
    }
  }
}
if (!existsSync(source)) throw new Error('Missing www application assets directory');
copyDirectory(source, destination);
console.log('Copied legacy runtime, Quran data, fonts, manifests and offline assets into dist.');
