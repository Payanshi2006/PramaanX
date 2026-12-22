import useAuth from '../../hooks/useAuth.js';

export default function SessionNotice() {
  const { status, retrySession, signOut } = useAuth();
  return <main className="session-notice" aria-labelledby="session-title">
    <div className="surface p-4">
      {status === 'loading' ? <><h1 id="session-title" className="h4">Restoring your session</h1><p role="status" className="text-secondary mb-0">Checking your account with PramaanX...</p></>
        : <><h1 id="session-title" className="h4">We could not confirm your session</h1><p className="text-secondary">Try again, or sign in with another account. Your workspace stays locked until the server confirms your session.</p><div className="d-flex flex-wrap gap-2"><button className="btn btn-primary" onClick={retrySession}>Try again</button><button className="btn btn-outline-secondary" onClick={signOut}>Use another account</button></div></>}
    </div>
  </main>;
}
