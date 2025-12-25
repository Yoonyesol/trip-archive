/**
 * Auth Utility Functions
 */

/**
 * Checks if the user is the leader of the trip
 * @param {Object} trip Trip object
 * @param {string|Object} user User object or ID
 * @returns {boolean}
 */
export const isTripLeader = (trip, user) => {
  if (!trip || !user) return false;

  // TODO: Replace with actual leader check logic when backend is ready
  // e.g., return trip.leaderId === (user.id || user);

  // Current Mock Logic: Always allow edit/delete for dev/demo purposes
  // or check if user is in members list
  return true;
};

/**
 * Checks if user has specific permission (placeholder)
 * @param {Object} user
 * @param {string} role
 */
export const hasRole = (user, role) => {
  if (!user || !user.role) return false;
  return user.role === role;
};
