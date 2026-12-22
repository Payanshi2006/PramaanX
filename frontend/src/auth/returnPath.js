export function getReturnPath(from) {
  if (typeof from !== 'string' || !from.startsWith('/') || from.startsWith('//')
      || from.includes('\\') || /^\/(login|register)([/?#]|$)/i.test(from)) return '/';
  return from;
}
