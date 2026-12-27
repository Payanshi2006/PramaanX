import { useCallback, useEffect, useRef, useState } from 'react';
import useWorkspaceParams from '../../hooks/useWorkspaceParams.js';
import api from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { selectedDocument } from '../../config/applicationSections.js';
import { announceActivityChange } from '../../utils/activityEvents.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../StatePanel.jsx';
import DocumentPicker from './DocumentPicker.jsx';
import ExtractedFieldEditForm from './ExtractedFieldEditForm.jsx';
import FilePreviewModal from './FilePreviewModal.jsx';

export default function ExtractionReviewPanel({ applicationId }) {
  const [params, setParams] = useWorkspaceParams();
  const load = useCallback((signal) => api.extractions(applicationId, { signal }), [applicationId]);
  const reviews = useResource(load);
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [previewOpen, setPreviewOpen] = useState(false);
  const controller = useRef(null);
  const heading = useRef(null);
  useEffect(() => () => controller.current?.abort(), []);
  const rows = reviews.data || [];
  const document = selectedDocument(rows.map((row) => row.document), params.get('doc'));
  const row = document ? rows.find((item) => String(item.document.id) === String(document.id)) : null;

  async function extract() {
    if (pending || !document) return;
    setPending(true); setMessage('');
    controller.current = new AbortController();
    const request = row?.extraction ? api.reExtract : api.extract;
    try { await request(document.id, { signal: controller.current.signal }); heading.current?.focus(); reviews.retry(); announceActivityChange(); }
    catch (error) { if (!controller.current.signal.aborted) setMessage(getResourceError(error).message); }
    finally { setPending(false); }
  }

  return <section aria-labelledby="extraction-title"><h2 ref={heading} tabIndex={-1} className="h4" id="extraction-title">Extraction review</h2>
    <p className="text-secondary">Review and edit extracted fields against the original document.</p>
    {message && <div className="alert alert-danger" role="alert">{message}</div>}
    {reviews.status === 'loading' ? <StatePanel title="Loading extraction results" message="Getting saved extraction results..." loading />
      : reviews.status === 'error' ? <StatePanel title="Extraction results unavailable" message={getResourceError(reviews.error).message} error onRetry={reviews.retry} />
        : !document ? <StatePanel title="Upload a document first" message="Extraction results will appear after a document is uploaded." />
          : <>
            <DocumentPicker documents={rows.map((item) => item.document)} value={document.id} disabled={pending} onChange={(id) => { setMessage(''); setParams((current) => { const next = new URLSearchParams(current); next.set('doc', id); return next; }, { replace: true }); }} />
            <div className="d-flex flex-wrap align-items-center gap-3 mb-3"><button type="button" className="btn btn-primary" disabled={pending} onClick={extract}>{pending ? 'Extracting...' : row.extraction ? 'Re-extract document' : 'Extract document'}</button><button type="button" className="btn btn-outline-secondary" disabled={pending} onClick={() => setPreviewOpen(true)}>Preview original</button><button type="button" className="btn btn-outline-secondary" disabled={pending} onClick={reviews.retry}>Refresh extraction</button></div>
            {pending && <p role="status">Text extraction is running. Large scans may take longer.</p>}
            {!row.extraction ? <StatePanel title="Not extracted yet" message="Run extraction to read the saved document." />
              : <div className="surface p-4">
                {!row.currentVersion && <div className="alert alert-warning" role="alert">This extraction belongs to an older or unknown document version. Re-extract the current file before relying on it.</div>}
                <p className="small text-secondary">{row.extraction.extractionMethod} / {row.extraction.extractionStatus} / Pages: {row.extraction.pageCount ?? 'Not available'}</p>
                {row.extraction.extractionStatus === 'FAILED' ? <p className="text-danger" role="alert">{row.extraction.errorMessage || 'Extraction failed. Try again with a clearer document.'}</p>
                  : (!row.extraction.readable || row.extraction.lowConfidence) && (
                    <div className="alert alert-warning unreadable-scan-banner d-flex flex-wrap justify-content-between align-items-center gap-3" role="alert">
                      <div>
                        <div className="fw-semibold mb-1">
                          {!row.extraction.readable ? 'Unreadable scan detected' : 'Low OCR confidence'}
                          {row.extraction.confidenceScore != null && (
                            <span className="badge text-bg-warning ms-2">
                              {Math.round(row.extraction.confidenceScore * 100)}% confidence
                            </span>
                          )}
                        </div>
                        <div className="small">
                          {row.extraction.unreadableReason || 'The scan may be blurry, rotated, or partially unreadable. Compare against the original file or upload a clearer scan.'}
                        </div>
                      </div>
                      <button type="button" className="btn btn-sm btn-outline-dark" disabled={pending} onClick={extract}>
                        Re-extract now
                      </button>
                    </div>
                  )}
                <h3 className="h6">Extracted text</h3><pre className="extracted-text mb-0">{row.extraction.rawText || 'No text was extracted.'}</pre>
                <ExtractedFieldEditForm documentId={document.id} extraction={row.extraction} onSaved={() => { reviews.retry(); announceActivityChange(); }} />
              </div>}
            <FilePreviewModal isOpen={previewOpen} document={document} onClose={() => setPreviewOpen(false)} />
          </>}
  </section>;
}
