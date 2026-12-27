import test from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync, readFileSync, existsSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));
const forbidden = /AIza[A-Za-z0-9_-]{35}|(?:GEMINI|GOOGLE)_API_KEY|generativelanguage\.googleapis\.com|x-goog-api-key/i;

function inspect(path) {
  // Never include matching content in test output.
  assert.equal(forbidden.test(readFileSync(join(root, path), 'utf8')), false,
    'Backend credential or direct provider reference in ' + path);
}

test('Gemini credentials and provider calls stay outside browser files', () => {
  for (const path of readdirSync(root)) {
    if (/^(\.env(?:\..*)?|index\.html|vite\.config\..+)$/.test(path)) inspect(path);
  }
  for (const directory of ['src', 'public', 'dist']) {
    const base = join(root, directory);
    if (!existsSync(base)) continue;
    for (const entry of readdirSync(base, { recursive: true, withFileTypes: true })) {
      if (entry.isFile()) inspect(join(entry.parentPath, entry.name).slice(root.length));
    }
  }
});
