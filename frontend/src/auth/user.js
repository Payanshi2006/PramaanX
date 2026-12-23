export const USER_ROLES = ['INSTITUTION', 'OFFICER', 'ADMIN'];

export function requireUser(user) {
  if (!user || user.id == null || typeof user.fullName !== 'string' || !user.fullName.trim()
      || typeof user.email !== 'string' || !user.email.trim() || !USER_ROLES.includes(user.role)) {
    throw new Error('The server returned an invalid user profile.');
  }
  return { id: user.id, fullName: user.fullName, email: user.email, role: user.role };
}
