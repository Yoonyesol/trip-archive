/**
 * 주소 문자열에서 시/도 및 시/군/구 정보를 추출합니다.
 * @param {string} address - 주소 문자열 (예: "강원도 고성군 ...")
 * @returns {string|null} - "시/도 시/군/구" 형식의 문자열 또는 null
 */
export const extractRegionFromAddress = (address) => {
  if (!address) return null;

  const patterns = [
    /^(서울)[^\s]*\s+(\S+구)/, // 서울특별시 → 서울
    /^(부산|대구|인천|광주|대전|울산)[^\s]*\s+(\S+구)/, // 광역시
    /^(세종)[^\s]*/, // 세종특별자치시
    /^(경기도|경기|강원특별자치도|강원도|강원|충청북도|충북|충청남도|충남|전북특별자치도|전라북도|전북|전라남도|전남|경상북도|경북|경상남도|경남)\s+(\S+[시군])/, // 도
    /^(제주특별자치도|제주도|제주)[^\s]*\s+(\S+시)/, // 제주특별자치도
  ];

  for (const pattern of patterns) {
    const match = address.match(pattern);
    if (match) {
      if (match[2]) {
        return `${match[1]} ${match[2]}`; // "경기 성남시"
      } else {
        return match[1]; // "세종"
      }
    }
  }

  // 패턴 매칭 실패 시 시/도 + 시/군/구 두 단어를 추출 시도 (예: "경기 성남시 ...")
  const parts = address.split(" ");
  if (parts.length >= 2) {
    return `${parts[0]} ${parts[1]}`;
  }
  return parts[0] || null;
};

/**
 * "시/도 시/군/구" 형식의 문자열을 분리합니다.
 * @param {string} fullRegion - 전체 지역 문자열
 * @returns {{province: string, city: string}}
 */
export const splitRegion = (fullRegion) => {
  if (!fullRegion) return { province: "", city: "" };

  const parts = fullRegion.split(" ");
  const province = parts[0];
  const city = parts.length > 1 ? parts[1] : province;

  return { province, city };
};
