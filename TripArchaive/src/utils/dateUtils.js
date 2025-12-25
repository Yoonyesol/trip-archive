/**
 * Date Utility Functions
 */

/**
 * Formats a date object or string into YYYY-MM-DD format
 * @param {Date|string} date
 * @returns {string} YYYY-MM-DD string
 */
export const formatDate = (date) => {
  if (!date) return "";
  const d = new Date(date);
  return d.toISOString().split("T")[0];
};

/**
 * Normalizes a date value (string, Date object, or array [y, m, d]) into a 'YYYY-MM-DD' string.
 * Useful for handling backend responses that might be ISO strings or arrays.
 * @param {string|Date|Array} val
 * @returns {string} YYYY-MM-DD string
 */
export const toDateString = (val) => {
  if (!val) return new Date().toISOString().split("T")[0];
  if (Array.isArray(val)) {
    // [2024, 5, 20] 형태 처리
    return `${val[0]}-${String(val[1]).padStart(2, "0")}-${String(
      val[2]
    ).padStart(2, "0")}`;
  }
  // 문자열인 경우 앞 10자리만
  return String(val).substring(0, 10);
};

/**
 * Calculates the duration between two dates in days (inclusive)
 * @param {string|Date} startDate
 * @param {string|Date} endDate
 * @returns {number} Duration in days. Returns 1 if invalid or same dates.
 */
export const calculateDuration = (startDate, endDate) => {
  if (!startDate || !endDate) return 1;
  const start = new Date(startDate);
  const end = new Date(endDate);
  const diffTime = Math.abs(end - start);
  const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));
  return diffDays + 1;
};

/**
 * Sorts an array of objects by a date property in descending order (newest first)
 * @param {Array} array Array to sort
 * @param {string} dateKey Key of the date property (default: 'date')
 * @returns {Array} Sorted array
 */
export const sortByDateDesc = (array, dateKey = "date") => {
  if (!array) return [];
  return [...array].sort((a, b) => new Date(b[dateKey]) - new Date(a[dateKey]));
};

/**
 * Formats a date string to relative time (e.g., "5분 전", "2시간 전", "3일 전")
 * or generic date format if older than 7 days.
 * @param {string|Date} dateString
 * @returns {string} Relative time string
 */
export const formatRelativeTime = (dateString) => {
  if (!dateString) return "";
  const date = new Date(dateString);
  const now = new Date();
  const diffMs = now - date;
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60));
  const diffDays = Math.floor(diffHours / 24);

  if (diffHours < 1) {
    const diffMins = Math.floor(diffMs / (1000 * 60));
    return diffMins > 0 ? `${diffMins}분 전` : "방금 전";
  } else if (diffHours < 24) {
    return `${diffHours}시간 전`;
  } else if (diffDays < 7) {
    return `${diffDays}일 전`;
  } else {
    return date.toLocaleDateString("ko-KR", { month: "short", day: "numeric" });
  }
};

/**
 * Formats a date range string (e.g., "2023.5.20 ~ 2023.5.22" or "2023.5.20")
 * @param {string|Date} start
 * @param {string|Date} end
 * @returns {string} Formatted range string
 */
export const formatDateRange = (start, end) => {
  if (!start) return "";
  const s = new Date(start);
  const e = end ? new Date(end) : s;

  const sStr = `${s.getFullYear()}.${s.getMonth() + 1}.${s.getDate()}`;
  const eStr = `${e.getFullYear()}.${e.getMonth() + 1}.${e.getDate()}`;

  if (sStr === eStr) return sStr;
  return `${sStr} ~ ${eStr}`;
};

/**
 * Formats a date string to YYYY.M.D format
 * @param {string|Date} dateStr
 * @returns {string} YYYY.M.D string
 */
export const formatDateDot = (dateStr) => {
  if (!dateStr) return "";
  const d = new Date(dateStr);
  return `${d.getFullYear()}.${d.getMonth() + 1}.${d.getDate()}`;
};

/**
 * Formats a date-time string to relative time (like "5분 전") or MM/DD
 * @param {string|Date} dateStr
 * @returns {string} Relative time or MM/DD
 */
export const formatDateTime = (dateStr) => {
  const date = new Date(dateStr);
  const now = new Date();
  const diffMs = now - date;
  const diffMins = Math.floor(diffMs / 60000);
  const diffHours = Math.floor(diffMs / 3600000);
  const diffDays = Math.floor(diffMs / 86400000);

  if (diffMins < 60) return `${diffMins}분 전`;
  if (diffHours < 24) return `${diffHours}시간 전`;
  if (diffDays < 7) return `${diffDays}일 전`;
  return `${date.getFullYear()}-${date.getMonth() + 1}-${date.getDate()}`;
};
/**
 * Returns current date/time in KST ISO string format (YYYY-MM-DDTHH:mm:ss.sss)
 * without the 'Z' suffix to avoid UTC conversion issues on backend.
 * @param {Date|string} [date] Optional date to convert
 * @returns {string} ISO-like string in Local KST
 */
export const getKSTISOString = (date) => {
  const targetDate = date ? new Date(date) : new Date();
  // KST is UTC+9
  const kstOffset = 9 * 60 * 60 * 1000;
  const kstDate = new Date(targetDate.getTime() + kstOffset);
  return kstDate.toISOString().replace("Z", "");
};

/**
 * Returns KST time string (HH:mm) from a date string or object.
 * @param {string|Date} dateStr
 * @returns {string} HH:mm
 */
export const getKSTTime = (dateStr) => {
  if (!dateStr) return "";
  const d = new Date(dateStr);
  return d.toLocaleTimeString("ko-KR", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
};
