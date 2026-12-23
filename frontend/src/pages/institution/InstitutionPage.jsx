import InstitutionForm from './InstitutionForm.jsx';

export default function InstitutionPage() {
  return <section aria-labelledby="page-title">
    <p className="eyebrow">INSTITUTION</p><h1 id="page-title">Institution profile</h1>
    <p className="text-secondary mb-4">Keep institutional details ready for your applications.</p>
    <InstitutionForm />
  </section>;
}
