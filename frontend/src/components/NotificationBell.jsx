import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import useActivityRefresh from '../hooks/useActivityRefresh.js';
import api from '../api/activityApi.js';
import { getResourceError } from '../api/resourceData.js';
import useResource from '../hooks/useResource.js';
import { announceActivityChange } from '../utils/activityEvents.js';

export default function NotificationBell() {
  const [open, setOpen] = useState(false);
  const [page, setPage] = useState(0);
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const root = useRef(null);
  const button = useRef(null);
  const load = useCallback((signal) => api.inbox(page, { signal }), [page]);
  const inbox = useResource(load);
  const count = inbox.data?.unreadCount;

  useActivityRefresh(inbox.retry);

  useEffect(() => {
    if (!open) return;
    function outside(event) { if (!root.current?.contains(event.target)) setOpen(false); }
    function escape(event) { if (event.key === 'Escape') { setOpen(false); button.current?.focus(); } }
    document.addEventListener('pointerdown', outside);
    document.addEventListener('keydown', escape);
    return () => { document.removeEventListener('pointerdown', outside); document.removeEventListener('keydown', escape); };
  }, [open]);

  async function markRead(ids) {
    if (pending) return;
    setPending(true); setMessage('');
    try { await api.read(ids); announceActivityChange(); }
    catch (error) { setMessage(getResourceError(error).message); }
    finally { setPending(false); }
  }

  return <div className="notification-control" ref={root}>
    <button ref={button} type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={open} aria-controls="notification-panel" onClick={() => { setOpen((value) => !value); if (!open) { setPage(0); inbox.retry(); } }}><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true" className="me-2"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4" /></svg>Notifications{inbox.status === 'error' && <span className="ms-2 text-danger" aria-label="Notifications unavailable">!</span>}{count > 0 && <span className="badge text-bg-success ms-2" aria-label={`${count} unread`}>{count}</span>}</button>
    {open && <section id="notification-panel" aria-label="Notifications" className="notification-panel surface p-3">
      <h2 className="h5">Notifications</h2>
      {message && <p className="text-danger small" role="alert">{message}</p>}
      {inbox.status === 'loading' ? <p role="status">Loading notifications...</p>
        : inbox.status === 'error' ? <><p role="alert">{getResourceError(inbox.error).message}</p><button className="btn btn-sm btn-outline-secondary" onClick={inbox.retry}>Retry notifications</button></>
          : <><p className="small text-secondary" role="status">{count} unread</p>
            {inbox.data.notifications.content.some((item) => !item.readAt) && <button type="button" className="btn btn-sm btn-outline-success mb-2" disabled={pending} onClick={() => markRead(inbox.data.notifications.content.filter((item) => !item.readAt).map((item) => item.id))}>Mark this page read</button>}
            {inbox.data.notifications.content.length === 0 ? <p className="text-secondary">No notifications yet.</p>
              : <ul className="list-unstyled mb-0">{inbox.data.notifications.content.map((item) => <li key={item.id} className="notification-item"><strong>{item.title}</strong><p className="small mb-2">{item.message}</p><div className="d-flex flex-wrap gap-3 align-items-center"><Link className="small" to={`/applications/${item.applicationId}?tab=${item.title === 'Document uploaded' ? 'documents' : 'audit'}`} onClick={() => setOpen(false)}>Open application</Link>{item.readAt ? <span className="small text-secondary">Read</span> : <button type="button" className="btn btn-sm btn-outline-success" disabled={pending} aria-label={`Mark notification as read: ${item.title}`} onClick={() => markRead([item.id])}>Mark as read</button>}</div></li>)}</ul>}
            {(page > 0 || inbox.data.notifications.hasNext) && <div className="d-flex justify-content-between gap-3 mt-3"><button className="btn btn-sm btn-outline-secondary" disabled={page === 0 || pending} onClick={() => setPage((value) => value - 1)}>Newer</button><button className="btn btn-sm btn-outline-secondary" disabled={!inbox.data.notifications.hasNext || pending} onClick={() => setPage((value) => value + 1)}>Older</button></div>}
          </>}
    </section>}
  </div>;
}
