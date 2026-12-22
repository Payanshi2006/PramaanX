export default function RoleSelector({ value, onChange, error, disabled }) {
  return <div className="mb-3">
    <label className="form-label fw-semibold" htmlFor="role">Account role</label>
    <select id="role" name="role" className={`form-select${error ? ' is-invalid' : ''}`} value={value} onChange={onChange}
      aria-invalid={error ? 'true' : undefined} aria-describedby={error ? 'role-error role-hint' : 'role-hint'} disabled={disabled}>
      <option value="INSTITUTION">Institution</option>
    </select>
    {error && <div id="role-error" className="invalid-feedback">{error}</div>}
    <div id="role-hint" className="form-text">Only Institution accounts can self-register. For Officer or Admin access, contact your administrator.</div>
  </div>;
}
