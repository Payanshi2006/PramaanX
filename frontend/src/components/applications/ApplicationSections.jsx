import { applicationSections } from '../../config/applicationSections.js';

export default function ApplicationSections({ value, onChange }) {
  return <div className="application-tabs mb-4" role="tablist" aria-label="Application sections">
    {applicationSections.map((section, index, sections) => <button key={section.id} type="button" role="tab"
      id={`tab-${section.id}`} aria-controls={`panel-${section.id}`} aria-selected={value === section.id}
      tabIndex={value === section.id ? 0 : -1} className={`btn ${value === section.id ? 'btn-primary' : 'btn-outline-secondary'}`}
      onClick={() => onChange(section.id)} onKeyDown={(event) => {
        let target;
        if (event.key === 'ArrowRight') target = sections[(index + 1) % sections.length];
        if (event.key === 'ArrowLeft') target = sections[(index + sections.length - 1) % sections.length];
        if (event.key === 'Home') target = sections[0];
        if (event.key === 'End') target = sections.at(-1);
        if (target) { event.preventDefault(); onChange(target.id); const button = document.getElementById(`tab-${target.id}`); button?.focus({ preventScroll: true }); button?.scrollIntoView({ block: 'nearest', inline: 'nearest' }); }
      }}>{section.label}</button>)}
  </div>;
}
