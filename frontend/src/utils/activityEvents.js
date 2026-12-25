export const ACTIVITY_EVENT = 'pramaanx:activity-updated';
export function announceActivityChange() { window.dispatchEvent(new Event(ACTIVITY_EVENT)); }
