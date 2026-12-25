import { useEffect, useState } from 'react';
import reviewApi from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';

/**
 * Accessible modal for previewing uploaded PDF or image documents.
 * Accepts either a saved document record (`document`) or a local `File` (`file`).
 */
export default function FilePreviewModal({ isOpen, document, file, onClose }) {
  const [objectUrl, setObjectUrl] = useState('');
  const [mimeType, setMimeType] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const title = file?.name || document?.originalFilename || 'Document preview';

  useEffect(() => {
    if (!isOpen) return undefined;

    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        onClose?.();
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  useEffect(() => {
    if (!isOpen) {
      setObjectUrl('');
      setMimeType('');
      setError('');
      setLoading(false);
      return undefined;
    }

    let active = true;
    let createdUrl = '';
    const controller = new AbortController();

    if (file) {
      createdUrl = URL.createObjectURL(file);
      setObjectUrl(createdUrl);
      setMimeType(file.type || '');
      setLoading(false);
      setError('');
    } else if (document?.id) {
      setLoading(true);
      setError('');
      reviewApi
        .download(document.id, { signal: controller.signal })
        .then((blob) => {
          if (!active) return;
          createdUrl = URL.createObjectURL(blob);
          setObjectUrl(createdUrl);
          setMimeType(blob.type || document.mimeType || '');
        })
        .catch((err) => {
          if (!active || controller.signal.aborted) return;
          setError(getResourceError(err).message || 'Could not load document preview.');
        })
        .finally(() => {
          if (active) setLoading(false);
        });
    }

    return () => {
      active = false;
      controller.abort();
      if (createdUrl) {
        URL.revokeObjectURL(createdUrl);
      }
    };
  }, [isOpen, document, file]);

  if (!isOpen) return null;

  const lowerTitle = title.toLowerCase();
  const isPdf = mimeType === 'application/pdf' || lowerTitle.endsWith('.pdf');
  const isImage =
    mimeType.startsWith('image/') ||
    lowerTitle.endsWith('.png') ||
    lowerTitle.endsWith('.jpg') ||
    lowerTitle.endsWith('.jpeg');

  return (
    <div
      className="modal d-block"
      tabIndex={-1}
      role="dialog"
      aria-modal="true"
      aria-labelledby="file-preview-modal-title"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.55)' }}
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose?.();
        }
      }}
    >
      <div className="modal-dialog modal-xl modal-dialog-centered modal-dialog-scrollable">
        <div className="modal-content">
          <div className="modal-header">
            <h2 id="file-preview-modal-title" className="modal-title h5 text-truncate">
              {title}
            </h2>
            <button
              type="button"
              className="btn-close"
              aria-label="Close preview"
              onClick={onClose}
            />
          </div>

          <div className="modal-body" style={{ minHeight: '60vh' }}>
            {loading && (
              <div className="text-center py-5" role="status">
                Loading preview...
              </div>
            )}

            {!loading && error && (
              <div className="alert alert-danger" role="alert">
                {error}
              </div>
            )}

            {!loading && !error && objectUrl && isPdf && (
              <iframe
                title={`Preview of ${title}`}
                src={objectUrl}
                className="w-100 border rounded"
                style={{ height: '65vh' }}
              />
            )}

            {!loading && !error && objectUrl && isImage && (
              <div className="text-center">
                <img
                  src={objectUrl}
                  alt={title}
                  className="img-fluid rounded border"
                  style={{ maxHeight: '65vh', objectFit: 'contain' }}
                />
              </div>
            )}

            {!loading && !error && objectUrl && !isPdf && !isImage && (
              <div className="text-center py-5">
                <p className="text-secondary mb-3">
                  Inline preview is not supported for this file type.
                </p>
                <a className="btn btn-primary" href={objectUrl} download={title}>
                  Download file
                </a>
              </div>
            )}
          </div>

          <div className="modal-footer">
            {objectUrl && (
              <a
                className="btn btn-outline-primary"
                href={objectUrl}
                download={title}
              >
                Download
              </a>
            )}
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Close
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
