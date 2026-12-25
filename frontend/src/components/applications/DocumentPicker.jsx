export default function DocumentPicker({ documents, value, onChange, disabled = false }) {
  return <div className="mb-4"><label htmlFor="review-document" className="form-label fw-semibold">Choose document</label>
    <select id="review-document" className="form-select" value={value || ''} disabled={disabled} onChange={(event) => onChange(event.target.value)}>
      {documents.map((document) => <option key={document.id} value={document.id}>{document.originalFilename} / Version {document.currentVersion}</option>)}
    </select>
  </div>;
}
