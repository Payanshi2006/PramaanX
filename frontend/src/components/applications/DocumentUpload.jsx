import { useEffect, useRef, useState } from 'react';
import activityApi from '../../api/activityApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { validateUpload } from '../../utils/uploadValidation.js';

/**
 * Reusable drag-and-drop and click-to-browse document upload widget
 * with client-side validation and upload progress tracking.
 */
export default function DocumentUpload({
  applicationId,
  documentTypes = [],
  existingDocuments = [],
  onUploaded,
  onPreviewFile,
  disabled = false,
}) {
  const inputRef = useRef(null);
  const controllerRef = useRef(null);
  const [selectedCode, setSelectedCode] = useState('');
  const [file, setFile] = useState(null);
  const [isDragging, setIsDragging] = useState(false);
  const [errors, setErrors] = useState({});
  const [progress, setProgress] = useState(null);
  const [pending, setPending] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [toastMessage, setToastMessage] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [duplicateWarning, setDuplicateWarning] = useState('');

  useEffect(() => () => controllerRef.current?.abort(), []);
  useEffect(() => {
    if (!toastMessage) return undefined;
    const timer = window.setTimeout(() => setToastMessage(''), 6000);
    return () => window.clearTimeout(timer);
  }, [toastMessage]);

  function reportUploadError(nextMessage) {
    setErrorMessage(nextMessage);
    setToastMessage(nextMessage);
  }

  function findDuplicateFilename(candidate) {
    if (!candidate?.name || !Array.isArray(existingDocuments)) return null;
    const normalized = candidate.name.trim().toLowerCase();
    return (
      existingDocuments.find(
        (doc) => doc?.originalFilename && doc.originalFilename.trim().toLowerCase() === normalized
      ) || null
    );
  }

  function pickFile(candidate) {
    setFile(candidate || null);
    setErrors((current) => ({ ...current, file: undefined }));
    setErrorMessage('');
    setToastMessage('');
    setSuccessMessage('');
    const duplicate = findDuplicateFilename(candidate);
    setDuplicateWarning(
      duplicate
        ? `A file named "${duplicate.originalFilename}" is already uploaded. Uploading again will create a new version.`
        : ''
    );
  }

  function handleDrop(event) {
    event.preventDefault();
    setIsDragging(false);
    if (disabled || pending) return;
    const dropped = event.dataTransfer?.files?.[0];
    if (dropped) pickFile(dropped);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (disabled || pending) return;

    const validationErrors = validateUpload(file, selectedCode, documentTypes);
    setErrors(validationErrors);
    setErrorMessage('');
    setToastMessage('');
    setSuccessMessage('');
    if (Object.keys(validationErrors).length > 0) return;

    setPending(true);
    setProgress(null);
    controllerRef.current = new AbortController();

    try {
      const uploaded = await activityApi.upload(applicationId, file, selectedCode, {
        signal: controllerRef.current.signal,
        onUploadProgress: (progressEvent) => {
          if (progressEvent.total > 0) {
            setProgress(
              Math.min(100, Math.max(0, Math.round((progressEvent.loaded / progressEvent.total) * 100)))
            );
          }
        },
      });
      setFile(null);
      setDuplicateWarning('');
      if (inputRef.current) inputRef.current.value = '';
      setSuccessMessage('Document uploaded successfully.');
      onUploaded?.(uploaded);
    } catch (error) {
      if (controllerRef.current.signal.aborted) return;
      const failure = getResourceError(error, ['file', 'documentTypeCode']);
      const status = error.response?.status;
      if (status === 413) {
        reportUploadError('The selected file exceeds the server upload limit.');
      } else if (status === 415) {
        reportUploadError(failure.message || 'Unsupported or unsafe file type. Only valid PDF, JPG, and PNG files are allowed.');
      } else if (status === 409) {
        reportUploadError(
          failure.message || 'A document with the same filename already exists. Rename the file or upload a new version.'
        );
      } else {
        reportUploadError(failure.message);
      }
      setErrors(failure.fields || {});
    } finally {
      setPending(false);
    }
  }

  return (
    <form
      noValidate
      onSubmit={handleSubmit}
      aria-busy={pending}
      className="surface p-4"
    >
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h3 className="h5 mb-0">Upload Document</h3>
        <span className="small text-secondary">PDF, JPG, PNG (max 10 MB)</span>
      </div>

      {successMessage && (
        <div className="alert alert-success py-2" role="status">
          {successMessage}
        </div>
      )}
      {duplicateWarning && (
        <div className="alert alert-warning py-2" role="alert">
          {duplicateWarning}
        </div>
      )}
      {errorMessage && (
        <div className="alert alert-danger py-2" role="alert">
          {errorMessage}
        </div>
      )}

      <div className="mb-3">
        <label htmlFor="doc-upload-type" className="form-label">
          Document type
        </label>
        <select
          id="doc-upload-type"
          name="documentTypeCode"
          className={`form-select${errors.documentTypeCode ? ' is-invalid' : ''}`}
          value={selectedCode}
          disabled={disabled || pending}
          onChange={(event) => {
            setSelectedCode(event.target.value);
            setErrors((current) => ({ ...current, documentTypeCode: undefined }));
          }}
        >
          <option value="">Choose a document type</option>
          {documentTypes.map((type) => (
            <option key={type.code} value={type.code}>
              {type.name}
            </option>
          ))}
        </select>
        {errors.documentTypeCode && (
          <div className="invalid-feedback">{errors.documentTypeCode}</div>
        )}
      </div>

      <div
        role="region"
        aria-label="File drop zone"
        onDragOver={(event) => {
          event.preventDefault();
          if (!disabled && !pending) setIsDragging(true);
        }}
        onDragLeave={() => setIsDragging(false)}
        onDrop={handleDrop}
        className={`border rounded p-4 text-center mb-3 ${
          isDragging ? 'border-primary bg-light' : errors.file ? 'border-danger' : 'border-secondary-subtle'
        }`}
        style={{ borderStyle: 'dashed' }}
      >
        <p className="mb-2">
          {file ? (
            <>
              Selected: <strong>{file.name}</strong>{' '}
              <span className="text-secondary small">
                ({Math.max(1, Math.round(file.size / 1024))} KB)
              </span>
            </>
          ) : (
            'Drag and drop a file here, or choose a file from your device.'
          )}
        </p>
        <input
          ref={inputRef}
          id="doc-upload-file"
          name="file"
          type="file"
          accept=".pdf,.jpg,.jpeg,.png"
          className="form-control"
          disabled={disabled || pending}
          onChange={(event) => pickFile(event.target.files?.[0] || null)}
        />
        {errors.file && (
          <div className="text-danger small mt-2" role="alert">
            {errors.file}
          </div>
        )}
        {file && onPreviewFile && (
          <button
            type="button"
            className="btn btn-sm btn-outline-secondary mt-2"
            onClick={() => onPreviewFile(file)}
          >
            Preview selected file
          </button>
        )}
      </div>

      {pending && (
        <div className="mb-3" role="status" aria-live="polite">
          <div className="d-flex justify-content-between align-items-center small text-secondary mb-1">
            <span>
              {progress === 100
                ? 'File sent. Saving on server...'
                : progress == null
                  ? 'Preparing upload...'
                  : 'Uploading document...'}
            </span>
            <span className="fw-semibold">{progress != null ? `${progress}%` : ''}</span>
          </div>
          <div className="progress" style={{ height: '0.6rem' }}>
            <div
              className={`progress-bar progress-bar-striped progress-bar-animated${
                progress === 100 ? ' bg-success' : ''
              }`}
              role="progressbar"
              aria-valuenow={progress ?? 0}
              aria-valuemin={0}
              aria-valuemax={100}
              style={{ width: `${progress ?? 15}%` }}
            />
          </div>
          <button
            type="button"
            className="btn btn-sm btn-link text-danger px-0 mt-1"
            onClick={() => {
              controllerRef.current?.abort();
              setPending(false);
              setProgress(null);
              setErrorMessage('Upload cancelled.');
            }}
          >
            Cancel upload
          </button>
        </div>
      )}

      <div className="d-flex gap-2">
        <button
          type="submit"
          className="btn btn-primary"
          disabled={disabled || pending}
        >
          {pending ? 'Uploading...' : 'Upload document'}
        </button>
        {file && !pending && (
          <button
            type="button"
            className="btn btn-outline-secondary"
            onClick={() => {
              pickFile(null);
              if (inputRef.current) inputRef.current.value = '';
            }}
          >
            Clear
          </button>
        )}
      </div>
      {toastMessage && (
        <div
          className="toast show upload-error-toast text-bg-danger border-0"
          role="alert"
          aria-live="assertive"
          aria-atomic="true"
        >
          <div className="d-flex align-items-start gap-2 p-3">
            <div className="toast-body p-0 flex-grow-1">
              <strong className="d-block mb-1">Upload failed</strong>
              <span>{toastMessage}</span>
            </div>
            <button
              type="button"
              className="btn-close btn-close-white flex-shrink-0"
              aria-label="Dismiss upload error"
              onClick={() => setToastMessage('')}
            />
          </div>
        </div>
      )}
    </form>
  );
}
