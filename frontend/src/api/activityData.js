export function activityPage(value) {
  if (!value || !Array.isArray(value.content) || !Number.isSafeInteger(value.page) || value.page < 0
      || !Number.isSafeInteger(value.size) || value.size < 1 || !Number.isSafeInteger(value.totalElements)
      || value.totalElements < value.content.length || typeof value.hasNext !== 'boolean') {
    throw new Error('The server returned an invalid activity page. Please retry.');
  }
  return value;
}
export function notificationInbox(value) {
  if (!value || !Number.isSafeInteger(value.unreadCount) || value.unreadCount < 0) throw new Error('Invalid unread notification count.');
  return { notifications: activityPage(value.notifications), unreadCount: value.unreadCount };
}
