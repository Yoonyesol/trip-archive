/**
 * Formatting Utility Functions
 */

/**
 * Formats a number with comma separators
 * @param {number|string} num
 * @returns {string} Formatted number string (e.g. "1,234")
 */
export const formatNumber = (num) => {
  if (num === null || num === undefined) return "0";
  return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ",");
};

/**
 * Truncates text to a specified length and adds ellipsis
 * @param {string} text
 * @param {number} maxLength
 * @returns {string}
 */
export const truncateText = (text, maxLength) => {
  if (!text) return "";
  if (text.length <= maxLength) return text;
  return text.substring(0, maxLength) + "...";
};
