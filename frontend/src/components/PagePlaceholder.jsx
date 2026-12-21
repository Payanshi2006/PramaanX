export default function PagePlaceholder({ eyebrow, title, description, owner, children }) {
  return <section aria-labelledby="page-title">
    <p className="eyebrow">{eyebrow}</p>
    <h1 id="page-title">{title}</h1>
    <p className="text-secondary mb-4">{description}</p>
    <div className="surface p-4">
      <span className="badge text-bg-light border mb-3">Integration pending</span>
      <h2 className="h5">Ready for the next development phase</h2>
      <p className="text-secondary mb-0">{owner}</p>
      {children}
    </div>
  </section>;
}
