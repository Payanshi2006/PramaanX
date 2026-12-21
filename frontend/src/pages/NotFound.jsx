import { Link } from 'react-router-dom';

export default function NotFound() {
  return <section aria-labelledby="page-title"><p className="eyebrow">404</p><h1 id="page-title">Page not found</h1><p className="text-secondary">This page does not exist in the workspace.</p><Link to="/" className="btn btn-primary">Back to overview</Link></section>;
}
