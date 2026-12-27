import assert from 'node:assert/strict';
import test from 'node:test';
import { MAX_UPLOAD_BYTES, validateUpload } from '../src/utils/uploadValidation.js';

const docTypes = [
  {
    code: 'FIRE_NOC',
    name: 'Fire NOC',
    allowedMimeTypes: 'application/pdf,image/jpeg,image/png',
    maxSizeBytes: MAX_UPLOAD_BYTES,
  },
];

test('rejects files strictly larger than 10MB and accepts exact limit', () => {
  const exact = { name: 'valid.pdf', type: 'application/pdf', size: MAX_UPLOAD_BYTES };
  assert.deepEqual(validateUpload(exact, 'FIRE_NOC', docTypes), {});

  const oversized = { name: 'huge.pdf', type: 'application/pdf', size: MAX_UPLOAD_BYTES + 1 };
  const errors = validateUpload(oversized, 'FIRE_NOC', docTypes);
  assert.match(errors.file, /10 MB/);
});

test('rejects .exe, .sh, empty files, and MIME-extension mismatches', () => {
  const exe = { name: 'payload.exe', type: 'application/octet-stream', size: 1024 };
  assert.ok(validateUpload(exe, 'FIRE_NOC', docTypes).file);

  const shell = { name: 'run.sh', type: 'text/x-shellscript', size: 1024 };
  assert.ok(validateUpload(shell, 'FIRE_NOC', docTypes).file);

  const spoofed = { name: 'fake.pdf', type: 'image/png', size: 1024 };
  assert.ok(validateUpload(spoofed, 'FIRE_NOC', docTypes).file);

  const empty = { name: 'empty.pdf', type: 'application/pdf', size: 0 };
  assert.equal(validateUpload(empty, 'FIRE_NOC', docTypes).file, 'The file is empty.');
});
