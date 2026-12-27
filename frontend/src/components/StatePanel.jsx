export default function StatePanel({ title, message, loading = false, error = false, onRetry, children }) {
  return <div className="surface p-4" aria-busy={loading || undefined} role={error ? 'alert' : loading ? 'status' : undefined}>
    <h2 className="h5">{title}</h2>
    <p className="text-secondary mb-0">{message}</p>
    {onRetry && <button type="button" className="btn btn-outline-secondary mt-3" onClick={onRetry} aria-label={`Try again: ${title}`}>Try again</button>}
    {children}
  </div>;
}
