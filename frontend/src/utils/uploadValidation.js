export const MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
const allowed = { pdf: 'application/pdf', jpg: 'image/jpeg', jpeg: 'image/jpeg', png: 'image/png' };

export function validateUpload(file, code, types) {
  const errors = {};
  const type = types.find((item) => item.code === code);
  if (!type) errors.documentTypeCode = 'Choose an available document type.';
  if (!file) errors.file = 'Choose a PDF, JPG or PNG file.';
  else {
    const extension = file.name.split('.').at(-1)?.toLowerCase();
    const expected = allowed[extension];
    if (!expected || (file.type && file.type !== expected)) errors.file = 'Only PDF, JPG and PNG files are supported.';
    else if (type && !type.allowedMimeTypes.split(',').map((item) => item.trim()).includes(expected)) errors.file = 'This file format is not allowed for the selected document type.';
    const limit = Math.min(MAX_UPLOAD_BYTES, Number(type?.maxSizeBytes) > 0 ? Number(type.maxSizeBytes) : MAX_UPLOAD_BYTES);
    if (file.size <= 0) errors.file = 'The file is empty.';
    else if (file.size > limit) errors.file = `Choose a file no larger than ${Math.round(limit / 1024 / 1024 * 10) / 10} MB.`;
  }
  return errors;
}
