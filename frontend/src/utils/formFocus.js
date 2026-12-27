export function focusFirstError(form, errors) {
  const name = Object.keys(errors)[0];
  if (name) form?.elements.namedItem(name)?.focus();
}
