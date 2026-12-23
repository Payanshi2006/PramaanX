export const dashboardRoles = {
  INSTITUTION: {
    eyebrow: 'INSTITUTION WORKSPACE', title: 'Institution dashboard',
    description: 'Prepare your documents and follow the progress of your applications.',
    actions: [{ to: '/applications', label: 'View applications' }, { to: '/institution', label: 'Institution profile' }],
  },
  OFFICER: {
    eyebrow: 'REVIEW WORKSPACE', title: 'Officer dashboard',
    description: 'Review verification findings and compliance outcomes before making a decision.',
    actions: [{ to: '/verification', label: 'Review verification' }, { to: '/compliance', label: 'Review compliance' }],
  },
  ADMIN: {
    eyebrow: 'ADMINISTRATION WORKSPACE', title: 'Admin dashboard',
    description: 'Oversee review activity and track the institutional verification workflow.',
    actions: [{ to: '/reports', label: 'View reports' }, { to: '/verification', label: 'View verification' }],
  },
};
