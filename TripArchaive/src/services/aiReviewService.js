/*
 * AI Review Draft Service
 * Uses Gemini 2.5 Flash via SSAFY Proxy
 *
 */

const API_KEY = import.meta.env.VITE_GMS_API_KEY;
// Note: $GMS_KEY in the user request implies we replace it with the key.
// URL provided: POST https://gms.ssafy.io/gmsapi/generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$GMS_KEY
// Proxy configured in vite.config.js: /gmsapi -> https://gms.ssafy.io/gmsapi

const API_URL = `/gmsapi/generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${API_KEY}`;

export const generateReviewDraft = async (
  areaName,
  placeName,
  rating,
  keywords = "",
  userDraft
) => {
  if (!API_KEY) {
    console.error("Gemini API Key is missing!");
    throw new Error("API Key가 설정되지 않았습니다.");
  }

  // Prompt Engineering
  const prompt = `
    당신은 사용자의 감성을 살리는 글 에디터입니다. 아래 정보를 기반으로, 독자의 흥미를 끄는 최종 리뷰를 작성해주세요.

    [최우선 조건]
    1. 어조/스타일 유지 (절대 최우선): 사용자가 작성한 [사용자 초안](${userDraft})의 핵심 어조(격식/비격식, 감정 톤)를 100% 유지하여 문장을 확장하고 완성해야 합니다. '전문 리뷰어'의 격식체로 임의로 변경하거나 문장을 과하게 미화하지 마세요.
    2. 완성도 및 출력 강행 (필수): 절대 문장을 미완성 상태로 끊거나 출력을 중단해서는 안 됩니다. 지정된 글자 수(500자) 이내에서라도, 출력 길이의 한계에 도달하더라도 문장을 완전하게 마무리하고 논리적 결론에 도달한 후 출력을 종료하세요. 답변이 미완성된 상태로 끝나면 안 됩니다.
    3. 리뷰 길이: 공백 포함 500자 이내로 작성해야 합니다. (500자를 약간 넘더라도 문장을 완성하는 것을 우선하세요.)
    4. 평가 일치: 최종 별점(${rating}점)과 완성된 리뷰 본문의 긍정/부정적 어조 및 내용이 100% 일치하도록 작성해야 합니다.
      - 별점별 평가 기준:
        * 1점: 매우 실망스러움. 명확한 불만 사항과 개선 필요성을 중심으로 작성.
        * 2점: 기대에 미치지 못함. 장점보다는 아쉬웠던 점을 부각하되, 일부 긍정적 요소도 언급 가능.
        * 3점: 무난함/기대치 보통. 장점과 단점을 균형 있게 다루며, 선택에 신중할 것을 권유하는 톤으로 작성.
        * 4점: 강력히 추천. 만족스러웠던 경험과 장점을 중심으로 작성하되, 사소한 아쉬움 한두 가지를 언급하여 솔직함을 더함.
        * 5점: 완벽함/최고 경험. 모든 면에서 극도의 만족감을 표현하며, 망설임 없이 재방문 및 강력 추천을 강조.
    5. 초안 기반 완성: [사용자 초안(${userDraft})]의 핵심 내용과 감정적 의도를 유지하면서, 이를 더 매끄럽고 깊이 있는 리뷰로 확장하고 문장을 다듬어 완성하세요.

    [입력 정보]
    * 장소 이름: ${placeName}
    * 방문 지역: ${areaName} (이 지역의 특성을 리뷰에 자연스럽게 녹여내 주세요.)
    * 별점: ${rating}점 (5점 만점)
    * 핵심 키워드/상황: ${keywords || "전반적으로 좋았음"}
    * 사용자 초안: ${userDraft || "(초안 없음)"}

    [작성 가이드]
    * 언어: 자연스러운 한국어 문장으로 작성합니다.
    * 흐름: 문장과 문단이 논리적으로 자연스럽게 연결되고, 사용자 초안의 내용이 매끄럽게 포함되도록 합니다.
    * 문법: 마크다운 문법(굵은 글씨, 목록 등)을 직접적으로 사용하지 마세요. (순수 텍스트 본문 형태 유지)
    * 가독성 및 문단 구성: 
      - 전체 리뷰를 하나의 덩어리로 쓰지 말고, 내용의 흐름(예: 첫인상, 구체적 장단점, 마무리 추천)에 따라 2~3개 문단으로 구분하세요.
      - 각 문단 사이에는 반드시 빈 줄(한 줄 공백)을 넣어 시각적으로 분리하세요.
      - 문장 사이가 너무 빽빽하지 않도록 논리적 호흡에 맞춰 줄바꿈을 적절히 사용하세요.
  `;

  try {
    const response = await fetch(API_URL, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        contents: [
          {
            parts: [{ text: prompt }],
          },
        ],
        generationConfig: {
          maxOutputTokens: 3000, // 토큰 제한 증가
          temperature: 0.8, // 약간 높여서 자연스러운 문장 생성
          topP: 0.95, // 더 다양한 표현 허용
          topK: 40,
        },
      }),
    });

    if (!response.ok) {
      const errorData = await response.json();
      throw new Error(
        `API Error: ${errorData.error?.message || response.statusText}`
      );
    }

    const data = await response.json();
    return data.candidates[0].content.parts[0].text.trim();
  } catch (error) {
    console.error("AI Review Generation Failed:", error);
    throw error;
  }
};

/**
 * Get AI-powered nearby recommendations (Food/Attractions)
 */
export const getNearbyRecommendations = async (
  placeName,
  address,
  { radius = "50m", transport = "도보", lat, lng }
) => {
  if (!API_KEY) throw new Error("API Key가 설정되지 않았습니다.");

  const prompt = `
    당신은 전문 여행 가이드입니다. 아래 장소를 기준으로 [반경 ${radius}], [이동수단: ${transport}] 환경에서 방문하기 좋은 주변 명소들을 추천해주세요.
    
    [대상 장소]
    * 장소명: ${placeName}
    * 주소: ${address}

    [작성 규칙 - 필독]
    1. 반드시 현재 한국 시각 기준으로 실제 존재하는 명소를 추천해야 합니다. 가짜 명소나 존재하지 않는 장소는 절대 추천하지 마세요.
    2. 인사말이나 서론("안녕하세요", "주변은 ~입니다")은 절대 하지 마세요. 바로 결과만 출력합니다.
    3. 반드시 아래 3가지 카테고리를 하나도 빠짐없이 추천해야 합니다 (카테고리당 3곳씩).
       - 맛집
       - 명소
       - 카페
    4. 반드시 아래의 [응답 형식]을 엄격히 지켜주세요. 카테고리 태그([맛집], [명소], [카페])를 정확히 앞에 붙여야 파싱이 됩니다.
    5. 완성도 및 출력 강행 (필수): 절대 문장을 미완성 상태로 끊거나 출력을 중단해서는 안 됩니다.
    
    [응답 형식]
    [CATEGORY] ### 장소명 | 한 줄 설명(이유 포함)
    
    예시:
    [맛집] ### 진미식당 | 간장게장이 정말 맛있는 곳으로 도보 10분 거리입니다.
    [명소] ### 덕수궁 | 고즈넉한 돌담길 산책과 야경이 아름다운 고궁입니다.
    [카페] ### 커피리브레 | 스페셜티 커피가 유명한 작은 로스터리 카페입니다.
  `;

  try {
    const response = await fetch(API_URL, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [{ parts: [{ text: prompt }] }],
        generationConfig: {
          maxOutputTokens: 4000,
          temperature: 0.7,
        },
      }),
    });

    if (!response.ok) throw new Error("API 추천 생성 실패");
    const data = await response.json();
    const rawText = data.candidates[0].content.parts[0].text.trim();

    // 텍스트 파싱
    const lines = rawText.split("\n").filter((l) => l.includes("###"));
    const categorized = {
      맛집: [],
      명소: [],
      카페: [],
    };

    lines.forEach((line) => {
      // 좀 더 유연한 정규식: ### 나 | 가 없어도 어느 정도 파싱되도록 시도
      const match = line.match(/\[(.*?)\]\s*#*#*#*\s*(.*?)\s*[|｜]\s*(.*)/);
      if (match) {
        const [_, category, title, description] = match;
        const targetCategory = category.trim();
        if (categorized[targetCategory]) {
          categorized[targetCategory].push({
            title: title.trim(),
            description: description.trim(),
          });
        }
      } else {
        // ### 나 | 가 없는 경우도 있을 수 있으니 보조 파싱
        const altMatch = line.match(/\[(.*?)\]\s*(.*?):?\s+(.*)/);
        if (altMatch) {
          const [_, category, title, description] = altMatch;
          const targetCategory = category.trim();
          if (
            categorized[targetCategory] &&
            categorized[targetCategory].length < 3
          ) {
            categorized[targetCategory].push({
              title: title.trim().replace(/^###\s*/, ""),
              description: description.trim(),
            });
          }
        }
      }
    });

    return categorized;
  } catch (error) {
    console.error("AI Recommendation Failed:", error);
    throw error;
  }
};
