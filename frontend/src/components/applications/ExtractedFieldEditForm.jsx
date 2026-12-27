import { useEffect, useState } from 'react';
import reviewApi from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';

const FIELD_LABELS = [
  { key: 'institutionName', label: 'Institution name' },
  { key: 'certificateNumber', label: 'Certificate number' },
  { key: 'issueDate', label: 'Issue date' },
  { key: 'expiryDate', label: 'Expiry date' },
  { key: 'address', label: 'Address' },
];

function formatDisplayValue(value) {
  return value && String(value).trim() ? String(value).trim() : '(empty)';
}

function toFormValues(extraction) {
  return {
    institutionName: extraction?.institutionName || '',
    certificateNumber: extraction?.certificateNumber || '',
    issueDate: extraction?.issueDate || '',
    expiryDate: extraction?.expiryDate || '',
    address: extraction?.address || '',
  };
}

function confidenceBadgeClass(score, lowConfidence) {
  if (score == null) return 'text-bg-secondary';
  if (lowConfidence || score < 0.6) return 'text-bg-warning';
  if (score >= 0.85) return 'text-bg-success';
  return 'text-bg-primary';
}

/**
 * Form for reviewing and correcting structured fields extracted from a document.
 * Calls PUT /api/documents/{id}/extracted-data on submit.
 */
export default function ExtractedFieldEditForm({ documentId, extraction, onSaved }) {
  const [form, setForm] = useState(() => toFormValues(extraction));
  const [errors, setErrors] = useState({});
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    setForm(toFormValues(extraction));
    setErrors({});
    setMessage('');
    setSuccess('');
  }, [documentId, extraction]);

  function updateField(name, value) {
    setForm((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
    setMessage('');
    setSuccess('');
  }

  function validate() {
    const next = {};
    if (form.institutionName.length > 180) {
      next.institutionName = 'Institution name must not exceed 180 characters.';
    }
    if (form.certificateNumber.length > 64) {
      next.certificateNumber = 'Certificate number must not exceed 64 characters.';
    }
    if (form.address.length > 300) {
      next.address = 'Address must not exceed 300 characters.';
    }
    if (form.issueDate && form.expiryDate && form.expiryDate < form.issueDate) {
      next.expiryDate = 'Expiry date cannot be earlier than issue date.';
    }
    return next;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (pending || !documentId) return;

    const validationErrors = validate();
    setErrors(validationErrors);
    setMessage('');
    setSuccess('');
    if (Object.keys(validationErrors).length > 0) return;

    setPending(true);
    try {
      const updated = await reviewApi.updateExtractedData(documentId, {
        institutionName: form.institutionName.trim() || null,
        certificateNumber: form.certificateNumber.trim() || null,
        issueDate: form.issueDate || null,
        expiryDate: form.expiryDate || null,
        address: form.address.trim() || null,
      });
      setSuccess('Extracted fields updated and confidence score recalculated.');
      onSaved?.(updated);
    } catch (error) {
      const failure = getResourceError(error, [
        'institutionName',
        'certificateNumber',
        'issueDate',
        'expiryDate',
        'address',
      ]);
      setMessage(failure.message);
      setErrors(failure.fields || {});
    } finally {
      setPending(false);
    }
  }

  const scorePercent =
    extraction?.confidenceScore != null
      ? Math.round(extraction.confidenceScore * 100)
      : null;
  const baseline = toFormValues(extraction);
  const pendingDiffs = FIELD_LABELS.filter(
    ({ key }) => (form[key] || '').trim() !== (baseline[key] || '').trim()
  );
  const rawTextChanged =
    Boolean(extraction?.originalRawText) &&
    extraction.originalRawText !== extraction.rawText;

  return (
    <form noValidate onSubmit={handleSubmit} aria-busy={pending} className="mt-4 pt-3 border-top">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h3 className="h6 mb-0">Extracted fields</h3>
        <div className="d-flex align-items-center gap-2">
          {extraction?.manuallyEdited && (
            <span className="badge text-bg-info">Manually edited</span>
          )}
          <span
            className={`badge ${confidenceBadgeClass(
              extraction?.confidenceScore,
              extraction?.lowConfidence
            )}`}
          >
            {scorePercent != null ? `Confidence: ${scorePercent}%` : 'Confidence: N/A'}
          </span>
        </div>
      </div>

      {extraction?.unreadableReason && (
        <div className="alert alert-warning py-2" role="alert">
          <strong>Readability warning:</strong> {extraction.unreadableReason}
        </div>
      )}

      {extraction?.manuallyEdited && (extraction?.editedBy || extraction?.editedAt) && (
        <p className="small text-secondary mb-3">
          Last edited by <strong>{extraction.editedBy || 'reviewer'}</strong>
          {extraction.editedAt
            ? ` on ${new Date(extraction.editedAt).toLocaleString()}`
            : ''}.
        </p>
      )}

      {pendingDiffs.length > 0 && (
        <div className="alert alert-info py-2 extracted-diff-summary" role="status">
          <div className="fw-semibold small mb-1">Original vs edited values (unsaved)</div>
          <ul className="list-unstyled small mb-0">
            {pendingDiffs.map(({ key, label }) => (
              <li key={key}>
                <strong>{label}:</strong>{' '}
                <span className="text-decoration-line-through text-secondary">
                  {formatDisplayValue(baseline[key])}
                </span>{' '}
                <span aria-hidden="true">-&gt;</span>{' '}
                <span className="fw-semibold text-primary-emphasis">
                  {formatDisplayValue(form[key])}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {rawTextChanged && (
        <details className="mb-3 small">
          <summary className="text-secondary fw-semibold">
            Compare original OCR text vs edited text
          </summary>
          <div className="row g-2 mt-1">
            <div className="col-md-6">
              <div className="text-secondary mb-1">Original OCR text</div>
              <pre className="extracted-text mb-0">{extraction.originalRawText}</pre>
            </div>
            <div className="col-md-6">
              <div className="text-secondary mb-1">Current edited text</div>
              <pre className="extracted-text mb-0">{extraction.rawText || '(empty)'}</pre>
            </div>
          </div>
        </details>
      )}

      {success && (
        <div className="alert alert-success py-2" role="status">
          {success}
        </div>
      )}
      {message && (
        <div className="alert alert-danger py-2" role="alert">
          {message}
        </div>
      )}

      <div className="row g-3">
        <div className="col-md-6">
          <label htmlFor="field-institutionName" className="form-label">
            Institution name
          </label>
          <input
            id="field-institutionName"
            name="institutionName"
            type="text"
            className={`form-control${errors.institutionName ? ' is-invalid' : ''}`}
            value={form.institutionName}
            disabled={pending}
            onChange={(event) => updateField('institutionName', event.target.value)}
            placeholder="e.g. Example Institute of Technology"
          />
          {errors.institutionName && (
            <div className="invalid-feedback">{errors.institutionName}</div>
          )}
        </div>

        <div className="col-md-6">
          <label htmlFor="field-certificateNumber" className="form-label">
            Certificate number
          </label>
          <input
            id="field-certificateNumber"
            name="certificateNumber"
            type="text"
            className={`form-control${errors.certificateNumber ? ' is-invalid' : ''}`}
            value={form.certificateNumber}
            disabled={pending}
            onChange={(event) => updateField('certificateNumber', event.target.value)}
            placeholder="e.g. AICTE/EOA/2025/12345"
          />
          {errors.certificateNumber && (
            <div className="invalid-feedback">{errors.certificateNumber}</div>
          )}
        </div>

        <div className="col-md-6">
          <label htmlFor="field-issueDate" className="form-label">
            Issue date
          </label>
          <input
            id="field-issueDate"
            name="issueDate"
            type="date"
            className={`form-control${errors.issueDate ? ' is-invalid' : ''}`}
            value={form.issueDate}
            disabled={pending}
            onChange={(event) => updateField('issueDate', event.target.value)}
          />
          {errors.issueDate && (
            <div className="invalid-feedback">{errors.issueDate}</div>
          )}
        </div>

        <div className="col-md-6">
          <label htmlFor="field-expiryDate" className="form-label">
            Expiry date
          </label>
          <input
            id="field-expiryDate"
            name="expiryDate"
            type="date"
            className={`form-control${errors.expiryDate ? ' is-invalid' : ''}`}
            value={form.expiryDate}
            disabled={pending}
            onChange={(event) => updateField('expiryDate', event.target.value)}
          />
          {errors.expiryDate && (
            <div className="invalid-feedback">{errors.expiryDate}</div>
          )}
        </div>

        <div className="col-12">
          <label htmlFor="field-address" className="form-label">
            Address
          </label>
          <textarea
            id="field-address"
            name="address"
            rows={2}
            className={`form-control${errors.address ? ' is-invalid' : ''}`}
            value={form.address}
            disabled={pending}
            onChange={(event) => updateField('address', event.target.value)}
            placeholder="Registered campus address"
          />
          {errors.address && (
            <div className="invalid-feedback">{errors.address}</div>
          )}
        </div>
      </div>

      <div className="d-flex gap-2 mt-3">
        <button type="submit" className="btn btn-primary" disabled={pending}>
          {pending ? 'Saving...' : 'Save extracted fields'}
        </button>
        <button
          type="button"
          className="btn btn-outline-secondary"
          disabled={pending}
          onClick={() => {
            setForm(toFormValues(extraction));
            setErrors({});
            setMessage('');
            setSuccess('');
          }}
        >
          Reset
        </button>
      </div>
    </form>
  );
}
