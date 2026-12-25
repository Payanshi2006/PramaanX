import { useEffect, useRef, useState } from 'react';
import api from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';

export default function DocumentDownload({ document }) {
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const controller = useRef(null);
  useEffect(() => () => controller.current?.abort(), []);
  async function download() {
    if (pending) return;
    setPending(true); setMessage(''); controller.current = new AbortController();
    try {
      const blob = await api.download(document.id, { signal: controller.current.signal });
      const url = URL.createObjectURL(blob);
      const anchor = window.document.createElement('a');
      anchor.href = url; anchor.download = document.originalFilename; anchor.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (error) { if (!controller.current.signal.aborted) setMessage(getResourceError(error).message); }
    finally { setPending(false); }
  }
  return <div><button type="button" className="btn btn-sm btn-outline-secondary" disabled={pending} aria-label={`Download ${document.originalFilename}`} onClick={download}>{pending ? 'Downloading...' : 'Download original'}</button>{message && <p className="small text-danger mb-0 mt-1" role="alert">{message}</p>}</div>;
}
