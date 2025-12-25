/**
 * 사용자 구분 및 지도 표시를 위한 컬러 상수 통합 관리
 */

/**
 * 실시간 협업용 캐릭터/커서 컬러 팔레트 (10가지)
 */
export const USER_COLORS = [
  "#FF6B6B", // Red
  "#4D96FF", // Blue
  "#6BCB77", // Green
  "#FFD93D", // Yellow
  "#9A6BFF", // Purple
  "#FF9F45", // Orange
  "#46C2CB", // Cyan
  "#F162FF", // Pink
  "#829460", // Olive
  "#4E6C50", // Dark Green
];

/**
 * 사용자 ID 기반으로 고정된 색상 할당 (Deterministic Color Assignment)
 * @param {string|number} userId 사용자 식별자
 * @returns {string} Hex 컬러 코드
 */
export const getUserColor = (userId) => {
  if (!userId) return USER_COLORS[0];
  const idStr = String(userId);
  let hash = 0;
  for (let i = 0; i < idStr.length; i++) {
    hash = idStr.charCodeAt(i) + ((hash << 5) - hash);
  }
  const index = Math.abs(hash) % USER_COLORS.length;
  return USER_COLORS[index];
};

/**
 * 지도 방문 표시용 컬러 매핑
 */
export const COLOR_MAPPING = {
  "#FF6B6B": "Coral",
  "#54A0FF": "Blue",
  "#FECA57": "Yellow",
  "#1DD1A1": "Green",
  "#A29BFE": "Purple",
  "#E8E8E8": "Reset",
};

/**
 * 지도 컬러 선택용 팔레트 데이터
 */
export const COLOR_PALETTE = [
  { name: "Coral", hex: "#FF6B6B" },
  { name: "Blue", hex: "#54A0FF" },
  { name: "Yellow", hex: "#FECA57" },
  { name: "Green", hex: "#1DD1A1" },
  { name: "Purple", hex: "#A29BFE" },
  { name: "Reset", hex: "#E8E8E8" },
];
