export default function FormField({ name, label, error, hint, ...inputProps }) {
  return <div className="mb-3">
    <label className="form-label fw-semibold" htmlFor={name}>{label}</label>
    <input {...inputProps} id={name} name={name} className={`form-control${error ? ' is-invalid' : ''}`}
      aria-invalid={error ? 'true' : undefined} aria-describedby={error ? `${name}-error` : hint ? `${name}-hint` : undefined} />
    {error ? <div id={`${name}-error`} className="invalid-feedback">{error}</div>
      : hint ? <div id={`${name}-hint`} className="form-text">{hint}</div> : null}
  </div>;
}
