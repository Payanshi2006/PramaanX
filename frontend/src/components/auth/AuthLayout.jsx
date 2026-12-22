import { Link, Outlet } from 'react-router-dom';

export default function AuthLayout() {
  return <main className="auth-page">
    <section className="auth-story" aria-labelledby="auth-brand-title">
      <Link className="auth-brand" to="/login">PramaanX</Link>
      <p className="eyebrow">AICTE SMARTVERIFY</p>
      <h1 id="auth-brand-title">A clearer path from documents to decisions.</h1>
      <p>One workspace for institutional records, verification and compliance review.</p>
      <ol><li>Prepare institutional applications</li><li>Review documents and findings</li><li>Keep decisions accountable</li></ol>
      <span className="auth-stage">M5 / Authentication foundation</span>
    </section>
    <section className="auth-form-panel"><div className="auth-form-container"><Outlet /></div></section>
  </main>;
}
