<script setup>
import { ref, computed, watch } from "vue";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useModalStore } from "@/stores/modalStore";
import { getKSTTime } from "@/utils/dateUtils";
import UnifiedReviewModal from "@/components/reviews/UnifiedReviewModal.vue";
import ReviewListModal from "@/components/reviews/ReviewListModal.vue";
import StampIcon from "@/assets/icons/StampIcon.vue";
import CalendarIcon from "@/assets/icons/CalendarIcon.vue";
import PinIcon from "@/assets/icons/PinIcon.vue";
import CheckIcon from "@/assets/icons/CheckIcon.vue";
import TrashIcon from "@/assets/icons/TrashIcon.vue";
import StarIcon from "@/assets/icons/StarIcon.vue";
import IconEdit from "@/assets/icons/IconEdit.vue";
import { getNearbyRecommendations } from "@/services/aiReviewService";
import RetroSpinner from "@/components/common/RetroSpinner.vue";

const emit = defineEmits([
  "open-review",
  "focus-place",
  "focus-recommendation",
]);

const tripStore = useTripPlanStore();
const modalStore = useModalStore();
const currentDay = ref(1);
const showVisitModal = ref(false);
const showReviewModal = ref(false);
const selectedPlace = ref(null);
const reviewToEdit = ref(null);
const isReviewLoading = ref(false);
const fetchedReviewData = ref(null);

// 현재 날짜의 일정
const currentItinerary = computed(() => {
  return tripStore.itinerary[currentDay.value] || [];
});

// Day 탭 목록
const dayTabs = computed(() => {
  const tabs = [];
  for (let i = 1; i <= tripStore.tripDuration; i++) {
    const dayPlaces = tripStore.itinerary[i] || [];
    const visitedCount = dayPlaces.filter((p) => isVisited(p)).length;
    tabs.push({
      day: i,
      count: dayPlaces.length,
      visitedCount: visitedCount,
    });
  }
  return tabs;
});

// 방문 완료 모달 열기
const openVisitModal = async (place, day) => {
  if (!tripStore.isConfirmed) {
    if (
      await modalStore.openConfirm(
        "리뷰를 작성하려면 먼저 일정을 확정해야 합니다. 지금 확정하시겠습니까?",
        "일정 확정 필요",
        "confirm"
      )
    ) {
      try {
        await tripStore.confirmItinerary();
      } catch (error) {
        modalStore.openAlert(
          "일정 확정 중 오류가 발생했습니다.",
          "확정 실패",
          "error"
        );
        return;
      }
    } else {
      return;
    }
  }

  selectedPlace.value = { ...place, day };
  showVisitModal.value = true;
};

// 방문 완료 핸들러
const handleVisitComplete = async () => {
  try {
    // 1. 전체 일정 갱신 (별점/방문수 반영 대비)
    await tripStore.fetchItinerary(tripStore.tripInfo.id);

    // 2. 현재 선택된 장소가 있다면 리뷰 정보도 즉시 갱신
    if (selectedPlace.value) {
      await tripStore.fetchPlaceReviews(
        tripStore.tripInfo.id,
        selectedPlace.value.id
      );
    }
  } catch (error) {
    console.error("데이터 갱신 실패:", error);
  }
};

// 리뷰 모달 열기
const openReviewModal = async (place) => {
  selectedPlace.value = place;
  showReviewModal.value = true;
  isReviewLoading.value = true;
  fetchedReviewData.value = null;

  try {
    // 백엔드에서 최신 리뷰 및 통계 가져오기 (스토어에 저장하지 않고 직접 받음)
    const data = await tripStore.fetchPlaceReviews(
      tripStore.tripInfo.id,
      place.id
    );
    fetchedReviewData.value = data;
  } catch (error) {
    console.error("Failed to load reviews:", error);
    // 실패 시 빈 데이터 구조 설정
    fetchedReviewData.value = {
      reviews: [],
      avgRating: 0,
      ratingDistribution: {},
    };
  } finally {
    isReviewLoading.value = false;
  }
};

const handleCancelVisit = async (placeId) => {
  await tripStore.cancelVisit(placeId);
  showReviewModal.value = false;
};

// 방문 상태 토글
const handleToggleVisit = async (place) => {
  if (!tripStore.isConfirmed) {
    if (
      await modalStore.openConfirm(
        "방문 체크를 하려면 먼저 일정을 확정해야 합니다. 지금 확정하시겠습니까?",
        "일정 확정 필요",
        "confirm"
      )
    ) {
      try {
        await tripStore.confirmItinerary();
      } catch (error) {
        modalStore.openAlert(
          "일정 확정 중 오류가 발생했습니다.",
          "확정 실패",
          "error"
        );
        return;
      }
    } else {
      return;
    }
  }

  // 확정 후 (또는 이미 확정된 경우) 진짜 itemId를 찾아야 함
  // place 객체는 반응형이지만, 안전하게 store에서 최신 정보를 조회
  const latestPlace = Object.values(tripStore.itinerary)
    .flat()
    .find((item) => (item.placeId || item.id) === (place.placeId || place.id));

  const itemId = latestPlace?.itemId || latestPlace?.id;

  if (!itemId || isNaN(itemId)) {
    console.error("[TripItinerary] 유효하지 않은 itemId:", itemId, latestPlace);
    modalStore.openAlert(
      "장소 정보를 찾을 수 없습니다. 확정 후 다시 시도해 주세요.",
      "오류",
      "error"
    );
    return;
  }

  try {
    await tripStore.toggleVisitStatus(tripStore.tripInfo.id, itemId);
  } catch (error) {
    console.error("방문 상태 변경 실패:", error);
    modalStore.openAlert("방문 상태 변경에 실패했습니다.", "오류", "error");
  }
};

// 리뷰 수정 핸들러
const handleEditReview = (review) => {
  reviewToEdit.value = review;
  showReviewModal.value = false;
  showVisitModal.value = true;
};

// 리뷰 삭제 핸들러
const handleDeleteReview = async (review) => {
  if (
    await modalStore.openConfirm(
      "정말로 이 리뷰를 삭제하시겠습니까?",
      "리뷰 삭제",
      "confirm"
    )
  ) {
    try {
      const { useMapStore } = await import("@/stores/mapStore");
      const mapStore = useMapStore();
      await mapStore.deleteReview(review.id);
      showReviewModal.value = false;
      // 목록 갱신
      if (selectedPlace.value) {
        await tripStore.fetchPlaceReviews(
          tripStore.tripInfo.id,
          selectedPlace.value.id
        );
      }
    } catch (error) {
      console.error("리뷰 삭제 실패:", error);
    }
  }
};

// 장소 삭제
const removePlace = async (day, index) => {
  if (
    await modalStore.openConfirm(
      "이 장소를 일정에서 삭제하시겠습니까?",
      "일정 삭제",
      "confirm"
    )
  ) {
    tripStore.removeItineraryItem(day, index);
  }
};

// 방문 완료 여부 확인
const isVisited = (place) => {
  const visited = tripStore.visitedPlaces[place.id];
  return (
    (visited?.ratingCount ?? place.ratingCount ?? 0) > 0 ||
    place.isVisited ||
    !!visited
  );
};

// 평균 별점 가져오기
const getAvgRating = (place) => {
  const visited = tripStore.visitedPlaces[String(place.id)];
  // 작성된 리뷰가 있는 경우 해당 데이터를 우선적으로 사용
  if (visited && visited.reviews && visited.reviews.length > 0) {
    return Number(visited.avgRating || 0).toFixed(1);
  }
  // 그 외에는 일정 아이템에 포함된 데이터 사용
  const rating = place.avgRating || 0;
  return Number(rating).toFixed(1);
};

// 평가 인원 수
const getRatingCount = (place) => {
  const visited = tripStore.visitedPlaces[String(place.id)];
  if (visited && visited.reviews && visited.reviews.length > 0) {
    return visited.ratingCount || 0;
  }
  return place.ratingCount || 0;
};

// 추가 시간 포맷팅 (HH:mm)
const formatAddedTime = (dateStr) => {
  return getKSTTime(dateStr);
};

// --- 드래그 앤 드롭 (순서 변경) ---
const draggedIndex = ref(null);

const handleDragStart = (index) => {
  draggedIndex.value = index;
};

const handleDragOver = (event) => {
  event.preventDefault();
};

const handleDrop = (index) => {
  if (draggedIndex.value === null || draggedIndex.value === index) return;

  const newList = [...currentItinerary.value];
  const [draggedItem] = newList.splice(draggedIndex.value, 1);
  newList.splice(index, 0, draggedItem);

  // 스토어 업데이트 (MOVE 액션 및 싱크 전송)
  tripStore.moveItineraryItem(currentDay.value, newList);
  draggedIndex.value = null;
};

// --- 확정 애니메이션 제어 ---
const showConfirmedAnimation = ref(false);

// 확정 상태 감시: false -> true가 될 때 애니메이션 실행
watch(
  () => tripStore.isConfirmed,
  (newVal, oldVal) => {
    // newVal이 true이고 oldVal이 명시적으로 false인 경우(즉, 이미 로드된 후 바뀐 경우)만 실행
    if (newVal && oldVal === false) {
      showConfirmedAnimation.value = true;
      // 애니메이션 제거
      setTimeout(() => {
        showConfirmedAnimation.value = false;
      }, 1500); // Reduced from 3000ms
    }
  }
  // immediate: true 제거 (초기 로드 시 애니메이션 방지)
);

const handleConfirm = async () => {
  if (
    await modalStore.openConfirm(
      "현재 일정을 확정하시겠습니까? 모든 멤버에게 알림이 전송됩니다.",
      "일정 확정",
      "confirm"
    )
  ) {
    try {
      await tripStore.confirmItinerary();
      // 알림창 제거 (애니메이션 오버레이가 대체함)
    } catch (error) {
      modalStore.openAlert(
        "일정 확정 중 오류가 발생했습니다.",
        "확정 실패",
        "error"
      );
    }
  }
};

// --- AI 추천 기능 ---
const aiPrefs = ref({ radius: "50m", transport: "도보" });
const recommendedPlaces = ref({}); // { visitId: { 맛집: [], 명소: [], 카페: [] } }
const loadingItems = ref(new Set());
const activeAIItem = ref(null); // 현재 열려있는 AI 추천 아이템 ID

const generateAIRecommendations = async (place) => {
  const itemId = place.itemId || place.visitId || place.item_id || place.id;

  if (loadingItems.value.has(itemId)) return;

  loadingItems.value.add(itemId);
  activeAIItem.value = itemId;

  try {
    const results = await getNearbyRecommendations(place.title, place.address, {
      ...aiPrefs.value,
      lat: place.lat,
      lng: place.lng,
    });
    recommendedPlaces.value[itemId] = results;
  } catch (error) {
    modalStore.openAlert("AI 추천을 가져오는데 실패했습니다.", "오류", "error");
  } finally {
    loadingItems.value.delete(itemId);
  }
};

const openInKakaoMap = (placeTitle) => {
  const url = `https://map.kakao.com/link/search/${encodeURIComponent(
    placeTitle
  )}`;
  window.open(url, "_blank");
};

const toggleAIRecommendations = (itemId) => {
  if (activeAIItem.value === itemId) {
    activeAIItem.value = null;
  } else {
    activeAIItem.value = itemId;
  }
};

const handleExternalRoute = (sourcePlace, recommendedPlace) => {
  const fromName = encodeURIComponent(sourcePlace.title);
  const fromCoord =
    sourcePlace.lat && sourcePlace.lng
      ? `${sourcePlace.lat},${sourcePlace.lng}`
      : "";

  const toName = encodeURIComponent(recommendedPlace.title);

  // url: https://map.kakao.com/link/to/장소이름,위도,경도/from/장소이름,위도,경도
  const url = `https://map.kakao.com/link/to/${toName}/from/${fromName}${
    fromCoord ? "," + fromCoord : ""
  }`;
  window.open(url, "_blank");
};
</script>

<template>
  <div
    class="itinerary-panel"
    :class="{ 'is-confirmed': tripStore.isConfirmed }"
  >
    <!-- 확정 완료 오버레이 (잠깐 보여주다 사라짐) -->
    <transition name="pop-up">
      <div v-if="showConfirmedAnimation" class="confirmed-overlay">
        <div class="cute-alert">
          <div class="exclamation-mark">!</div>
          <p class="confirmed-text">일정이 확정되었습니다!</p>
          <span class="confirmed-subtext"
            >이제 여행을 즐길 준비가 끝났어요</span
          >
        </div>
      </div>
    </transition>

    <!-- 헤더 -->
    <div class="panel-header">
      <div class="header-status-bar">
        <div
          class="status-indicator"
          :class="tripStore.isConfirmed ? 'confirmed' : 'pending'"
        >
          <span class="status-dot"></span>
          {{ tripStore.isConfirmed ? "확정 완료" : "확정 전" }}
        </div>
        <p v-if="!tripStore.isConfirmed" class="save-warning">
          ⚠️ 확정 버튼을 눌러야 일정이 안전하게 저장됩니다!
        </p>
      </div>

      <div class="header-row">
        <div class="header-title-row">
          <CalendarIcon size="20" color="#333" />
          <h3 class="retro-font">여행 일정</h3>
        </div>
        <button
          class="confirm-btn"
          @click="handleConfirm"
          :disabled="tripStore.isConfirmed"
          :class="{ disabled: tripStore.isConfirmed }"
        >
          {{ tripStore.isConfirmed ? "확정 완료" : "일정 확정하기" }}
        </button>
      </div>
      <p class="trip-dates">
        {{ tripStore.tripInfo.startDate }} ~ {{ tripStore.tripInfo.endDate }}
      </p>
    </div>

    <!-- Day 탭 -->
    <div class="day-tabs-container">
      <div class="day-tabs">
        <button
          v-for="tab in dayTabs"
          :key="tab.day"
          class="day-tab"
          :class="{ active: currentDay === tab.day }"
          @click="currentDay = tab.day"
        >
          <span class="day-number retro-font">Day {{ tab.day }}</span>
          <span class="place-count"
            >{{ tab.visitedCount }}/{{ tab.count }}</span
          >
        </button>
      </div>
    </div>

    <!-- 장소 목록 -->
    <div class="places-container">
      <div v-if="currentItinerary.length === 0" class="empty-state">
        <div class="empty-icon"><PinIcon size="64" color="#ccc" /></div>
        <p>아직 추가된 장소가 없습니다</p>
        <span class="empty-hint">지도에서 장소를 검색하여 추가해보세요</span>
      </div>

      <div v-else class="itinerary-flow">
        <!-- AI 추천 설정 바 -->
        <div class="ai-preference-bar">
          <div class="pref-group">
            <label>반경</label>
            <select v-model="aiPrefs.radius" class="pref-select">
              <option value="10m">10m</option>
              <option value="50m">50m</option>
              <option value="100m">100m</option>
              <option value="1km">1km</option>
              <option value="2km">2km</option>
              <option value="3km">3km</option>
              <option value="5km">5km</option>
            </select>
          </div>
          <div class="pref-group">
            <label>이동수단</label>
            <div class="transport-toggle">
              <button
                :class="{ active: aiPrefs.transport === '도보' }"
                @click="aiPrefs.transport = '도보'"
              >
                도보
              </button>
              <button
                :class="{ active: aiPrefs.transport === '자동차' }"
                @click="aiPrefs.transport = '자동차'"
              >
                자동차
              </button>
            </div>
          </div>
          <span class="pref-tip"
            >설정 기반으로 주변 장소를 추천합니다
            <span class="beta-tag-inline">BETA</span></span
          >
        </div>
        <div
          v-for="(place, index) in currentItinerary"
          :key="place.visitId || place.item_id || place.id"
          class="place-card-wrapper"
        >
          <!-- 동선 커넥터 -->
          <div class="path-connector">
            <div class="dot-container">
              <div class="order-dot" :class="{ visited: isVisited(place) }">
                {{ index + 1 }}
              </div>
            </div>
            <div
              v-if="index !== currentItinerary.length - 1"
              class="path-line"
            ></div>
          </div>

          <div class="card-stack">
            <!-- 장소 카드 -->
            <div
              class="place-card shadow-retro"
              :class="{ visited: isVisited(place) }"
              draggable="true"
              @dragstart="handleDragStart(index)"
              @dragover="handleDragOver"
              @drop="handleDrop(index)"
            >
              <!-- 장식 스탬프 (클릭 불가) -->
              <transition name="stamp">
                <div v-if="isVisited(place)" class="decorative-stamp">
                  <StampIcon :size="44" color="#d32f2f" />
                </div>
              </transition>

              <div class="card-body">
                <div class="card-top">
                  <h4
                    class="place-name retro-font"
                    @click="$emit('focus-place', place)"
                  >
                    {{ place.title }}
                  </h4>

                  <div class="card-actions">
                    <button
                      class="action-btn ai"
                      @click="generateAIRecommendations(place)"
                      :class="{
                        loading: loadingItems.has(
                          place.visitId || place.item_id || place.id
                        ),
                      }"
                      title="AI 주변 추천"
                    >
                      AI
                    </button>
                    <button
                      class="action-btn visit"
                      :class="{ visited: isVisited(place) }"
                      @click="handleToggleVisit(place)"
                      title="방문 완료 토글"
                    >
                      <CheckIcon size="14" />
                    </button>
                    <button
                      v-if="isVisited(place)"
                      class="action-btn edit"
                      @click="openVisitModal(place, currentDay)"
                      title="리뷰/별점 수정"
                    >
                      <IconEdit size="14" />
                    </button>
                    <button
                      class="action-btn delete"
                      @click="removePlace(currentDay, index)"
                      title="일정에서 삭제"
                    >
                      <TrashIcon size="14" />
                    </button>
                  </div>
                </div>

                <div class="address-row" :title="place.address">
                  <PinIcon size="12" color="#888" />
                  <span class="address-text">{{
                    place.address || "주소 정보 없음"
                  }}</span>
                </div>

                <div class="card-bottom">
                  <!-- 별점 (클릭 시 리뷰 목록) -->
                  <div
                    v-if="isVisited(place)"
                    class="rating-chip"
                    @click="openReviewModal(place)"
                    title="리뷰 보기"
                  >
                    <StarIcon size="12" filled color="#FFA000" />
                    <span class="rating-val">{{ getAvgRating(place) }}</span>
                    <span class="rating-num"
                      >({{ getRatingCount(place) }})</span
                    >
                  </div>

                  <div class="spacer" v-else></div>

                  <div class="added-info-chip" v-if="place.addedBy">
                    <span class="nickname">{{ place.addedBy.nickname }}</span>
                    <span class="time">{{
                      formatAddedTime(place.addedAt)
                    }}</span>
                  </div>
                </div>
              </div>
            </div>

            <!-- AI 추천 리스트 -->
            <transition name="slide-fade">
              <div
                v-if="
                  activeAIItem === (place.visitId || place.item_id || place.id)
                "
                class="ai-recommendations"
              >
                <div class="ai-header">
                  <div class="ai-badge">AI 추천</div>
                  <span class="ai-subtitle">주변에 이런 곳은 어떠세요?</span>
                  <button class="ai-close" @click="activeAIItem = null">
                    ×
                  </button>
                </div>

                <div
                  v-if="
                    loadingItems.has(place.visitId || place.item_id || place.id)
                  "
                  class="ai-loading"
                >
                  <RetroSpinner size="small" />
                  <span>AI가 추천 장소를 찾고 있어요...</span>
                </div>

                <div v-else class="ai-content custom-scroll">
                  <div
                    v-for="(items, category) in recommendedPlaces[
                      place.visitId || place.item_id || place.id
                    ]"
                    :key="category"
                    class="ai-category-block"
                  >
                    <div class="ai-category-header">
                      <div class="category-icon-dot"></div>
                      <span class="category-name">{{ category }}</span>
                      <span class="category-count">{{ items.length }}</span>
                    </div>

                    <div class="ai-sub-list">
                      <div
                        v-for="(rec, rIdx) in items"
                        :key="rIdx"
                        class="ai-item-card"
                        @click="$emit('focus-recommendation', rec.title, place)"
                      >
                        <div class="ai-item-main">
                          <div class="ai-item-info">
                            <div class="ai-item-title" :title="rec.title">
                              {{ rec.title }}
                            </div>
                            <div class="ai-item-desc">
                              {{ rec.description }}
                            </div>
                          </div>
                          <div class="ai-item-nav">
                            <button
                              class="route-pill-btn"
                              @click.stop="handleExternalRoute(place, rec)"
                            >
                              길찾기
                            </button>
                            <div class="map-target-icon">📍</div>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>

                  <div class="ai-footer">
                    <button
                      class="ai-retry"
                      @click="generateAIRecommendations(place)"
                    >
                      다시 추천받기
                    </button>
                  </div>
                </div>
              </div>
            </transition>
          </div>
        </div>
      </div>
    </div>

    <!-- 방문 완료 모달 -->
    <UnifiedReviewModal
      :show="showVisitModal"
      mode="trip"
      :place="selectedPlace"
      :reviewToEdit="reviewToEdit"
      @close="
        showVisitModal = false;
        reviewToEdit = null;
      "
      @complete="handleVisitComplete"
    />

    <!-- 리뷰 목록 모달 -->
    <ReviewListModal
      v-if="showReviewModal && selectedPlace"
      :place="selectedPlace"
      :visitData="fetchedReviewData"
      :isLoading="isReviewLoading"
      @close="showReviewModal = false"
      @cancel-visit="handleCancelVisit"
      @edit="handleEditReview"
      @delete="handleDeleteReview"
    />
  </div>
</template>

<style scoped>
.itinerary-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #bdbdbd; /* Match the new darker sidebar */
  position: relative; /* 오버레이를 위해 추가 */
  overflow: hidden; /* Prevent scrollbars during animations */
}

.panel-header {
  padding: 12px 20px;
  border-bottom: 2px solid #333;
  background: #fcfcfc;
}

.header-status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 10px;
  font-weight: 800;
  padding: 3px 10px;
  background: #333;
  color: #fff;
  border-radius: 4px;
  box-shadow: inset 1px 1px 0px rgba(255, 255, 255, 0.2);
}

.status-indicator.pending {
  color: #ff6b6b;
}

.status-indicator.confirmed {
  color: #51cf66;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  box-shadow: 0 0 5px currentColor;
}

.save-warning {
  margin: 0;
  font-size: 10px;
  color: #ff4d4f;
  font-weight: 600;
  letter-spacing: -0.5px;
}

.header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-title-row svg {
  filter: drop-shadow(1px 1px 0px rgba(0, 0, 0, 0.15));
}

.panel-header h3 {
  margin: 0;
  font-size: 18px;
  color: var(--cy-text-black);
  font-weight: bold;
}

.confirm-btn {
  padding: 6px 14px;
  background-color: var(--cy-orange);
  color: white;
  border: none;
  border-radius: 4px;
  font-size: 13px;
  font-weight: bold;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.2);
}

.confirm-btn:hover {
  background-color: #e67e22;
  transform: translate(-1px, -1px);
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.2);
}

.confirm-btn:active {
  transform: translate(1px, 1px);
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.2);
}

.confirm-btn:disabled,
.confirm-btn.disabled {
  background-color: #bdc3c7;
  color: #ecf0f1;
  cursor: not-allowed;
  transform: none !important;
  box-shadow: none !important;
  opacity: 0.8;
}

.trip-dates {
  margin: 4px 0 0 0;
  font-size: 13px;
  color: var(--cy-text-light);
  padding-left: 2px;
}

.day-tabs-container {
  border-bottom: 1px solid #333;
  background: #bdbdbd;
  position: sticky;
  top: 0;
  z-index: 10;
  overflow-x: auto;
  overflow-y: hidden; /* Prevent vertical scroll */
  scrollbar-width: thin;
  padding-bottom: 0;
}

.day-tabs-container::-webkit-scrollbar {
  height: 4px;
}

.day-tabs-container::-webkit-scrollbar-thumb {
  background: #ccc;
  border-radius: 2px;
}

.day-tabs {
  display: flex;
  gap: 4px; /* Tighter gap */
  padding: 8px 12px 0px; /* No bottom padding */
  min-width: min-content;
}

/* Modern Pill Tabs */
.day-tab {
  padding: 8px 15px; /* Use padding-bottom: 10px for alignment if needed */
  border: 1px solid #333;
  border-bottom: 1px solid #333; /* Start with bottom border */
  background: #ffffff; /* Brighter unselected tabs */
  border-radius: 6px 6px 0 0;
  cursor: pointer;
  transition: all 0.15s ease;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  flex-shrink: 0;
  margin-right: 0px;
  position: relative;
  min-width: 65px;
  margin-bottom: -1px; /* Overlap with container border */
  z-index: 1;
}

.day-tab:hover {
  background: #e9ecef;
}

.day-tab.active {
  background: #238db4;
  color: white;
  z-index: 5;
  border-bottom: 1px solid #238db4; /* Hide border seam */
  height: 100%; /* Keep height stable */
}

.day-number {
  font-size: 12px;
  font-weight: 800;
  color: #333;
}

.day-tab.active .day-number {
  color: white;
}

.place-count {
  font-size: 10px;
  color: #999;
  font-weight: 500;
}

.day-tab.active .place-count {
  color: rgba(255, 255, 255, 0.8);
}

.places-container {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: #bdbdbd;
  border-top: 1px solid #333;
  scrollbar-gutter: stable; /* Prevent shifting when scrollbar appears */
}

/* Custom Scrollbar */
.places-container::-webkit-scrollbar {
  width: 6px;
}

.places-container::-webkit-scrollbar-track {
  background: transparent;
}

.places-container::-webkit-scrollbar-thumb {
  background: #e0e0e0;
  border-radius: 10px;
}

.places-container::-webkit-scrollbar-thumb:hover {
  background: #ccc;
}

/* Empty State */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: #bbb;
}

.empty-icon {
  margin-bottom: 20px;
  opacity: 0.5;
}

.empty-hint {
  font-size: 13px;
  margin-top: 8px;
}

/* --- Itinerary Flow (Redesigned) --- */
.itinerary-flow {
  display: flex;
  flex-direction: column;
  padding: 0;
}

.place-card-wrapper {
  display: flex;
  gap: 16px;
  position: relative;
  padding-bottom: 24px;
}

/* Path Connector */
.path-connector {
  width: 28px;
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
}

.dot-container {
  z-index: 2;
  background: transparent; /* Remove patchy white background */
  padding: 4px 0;
}

.order-dot {
  width: 22px;
  height: 22px;
  background: #f8f9fa; /* Off-white for unvisited dot */
  border: 2px solid #555; /* Stronger border */
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  color: #333; /* Darker number */
  transition: all 0.3s;
}

.order-dot.visited {
  border-color: #54a0ff;
  background: #54a0ff;
  color: white;
  box-shadow: 0 0 8px rgba(84, 160, 255, 0.4);
}

.path-line {
  position: absolute;
  top: 28px;
  bottom: -4px;
  left: 13px;
  width: 2px;
  background: #555; /* Darker line for contrast */
  z-index: 1;
}

/* Place Card */
.place-card {
  background: #ffffff; /* Fresh White for Unvisited */
  border: 1px solid #333;
  border-radius: 4px;
  padding: 16px;
  position: relative;
  transition: all 0.3s cubic-bezier(0.18, 0.89, 0.32, 1.28);
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.2); /* Darker card shadow */
  overflow: visible;
}

/* Stitched Border Decor */
.place-card::before {
  content: "";
  position: absolute;
  top: 4px;
  left: 4px;
  right: 4px;
  bottom: 4px;
  border: 1px dashed rgba(0, 0, 0, 0.1);
  pointer-events: none;
  border-radius: 4px;
}

.place-card:hover {
  transform: translate(-2px, -2px);
  box-shadow: 6px 6px 0px rgba(0, 0, 0, 0.2);
}

.place-card.visited {
  background: #eeeeee; /* Brighter than background, darker than white */
  border-color: #555;
}

/* Decorative Stamp (Non-interactive) */
.decorative-stamp {
  position: absolute;
  top: -15px;
  right: -10px;
  transform: rotate(15deg);
  opacity: 0.5;
  pointer-events: none;
  z-index: 3;
}

.stamp-enter-active {
  animation: stamp-bang 0.7s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}

@keyframes stamp-bang {
  0% {
    transform: scale(2.5) rotate(35deg);
    opacity: 0;
    filter: blur(2px);
  }
  70% {
    transform: scale(0.95) rotate(10deg);
    opacity: 0.8;
  }
  100% {
    transform: scale(1) rotate(15deg);
    opacity: 0.5;
  }
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.place-name {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #222;
  cursor: pointer;
  line-height: 1.4;
  flex: 1;
  transition: color 0.2s;
}

.place-name:hover {
  color: #54a0ff;
}

.card-actions {
  display: flex;
  gap: 6px;
}

.action-btn {
  width: 26px;
  height: 26px;
  border: 1px solid #333; /* Darker border */
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  background: white;
  color: #333;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.action-btn svg {
  filter: drop-shadow(1px 1px 0px rgba(0, 0, 0, 0.15));
}

.action-btn:hover {
  transform: scale(1.1);
}

.action-btn.visit:hover,
.action-btn.visit.visited {
  background: #4caf50;
  color: white;
}

.action-btn.edit:hover {
  background: #ffc107;
  color: white;
}

.action-btn.delete:hover {
  background: #ff5252;
  color: white;
}

.address-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #777;
}

.address-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 4px;
}

.rating-chip {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  background: #fff9e6;
  border-radius: 20px;
  font-size: 13px;
  color: #ffa000;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid #ffecb3;
}

.rating-chip:hover {
  background: #ffecb3;
  transform: translateY(-1px);
}

.rating-num {
  font-size: 11px;
  color: #bfa05a;
  font-weight: normal;
  margin-left: 1px;
}

.added-info-chip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 10px;
  color: #666;
  background: #f8f9fa;
  padding: 2px 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

.nickname {
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
  color: #999;
}

.time {
  opacity: 0.8;
}

.spacer {
  flex: 1;
}

/* --- Confirmation Overlay & Animation --- */
.confirmed-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(4px);
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cute-alert {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.exclamation-mark {
  width: 70px;
  height: 70px;
  background: #ff6b6b;
  color: white;
  font-size: 40px;
  font-weight: 900;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 20px rgba(255, 107, 107, 0.3);
  animation: heartBeat 1.5s infinite;
  border: 3px solid white;
}

.confirmed-text {
  font-size: 20px;
  font-weight: 800;
  color: #333;
  margin: 0;
}

.confirmed-subtext {
  font-size: 13px;
  color: #777;
}

@keyframes heartBeat {
  0% {
    transform: scale(1);
  }
  14% {
    transform: scale(1.15);
  }
  28% {
    transform: scale(1);
  }
  42% {
    transform: scale(1.15);
  }
  70% {
    transform: scale(1);
  }
}

.pop-up-enter-active,
.pop-up-leave-active {
  transition: all 0.5s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}
.pop-up-enter-from {
  opacity: 0;
  transform: translateY(10px) scale(0.95);
}
.pop-up-leave-to {
  opacity: 0;
  transform: translateY(-5px) scale(1.02);
}

/* AI Recommendation Styles */
.ai-preference-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding: 10px 14px;
  margin-bottom: 16px;
  background: #eeeeee; /* Darkened to blend with the grey sidebar */
  border-bottom: 1px solid #999;
  box-sizing: border-box;
}

.beta-tag-inline {
  font-size: 8px;
  background: #3b82f6;
  color: white;
  padding: 1px 3px;
  border-radius: 2px;
  margin-left: 4px;
  font-weight: 800;
  vertical-align: middle;
}

.pref-group {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.pref-group label {
  font-size: 11px;
  font-weight: 800;
  color: #64748b;
  text-transform: uppercase;
  white-space: nowrap;
}

.pref-select {
  padding: 4px 8px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 11px;
  color: #1e293b;
  background: white;
  cursor: pointer;
  outline: none;
}

.transport-toggle {
  display: flex;
  background: #e2e8f0;
  padding: 2px;
  border-radius: 6px;
  flex-shrink: 0;
}

.transport-toggle button {
  padding: 4px 10px;
  border: none;
  background: none;
  font-size: 11px;
  font-weight: 700;
  color: #64748b;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.transport-toggle button.active {
  background: white;
  color: #3b82f6;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.pref-tip {
  font-size: 11px;
  color: #94a3b8;
  margin-left: auto;
  white-space: nowrap;
}

.action-btn.ai {
  background-color: #f0f7ff;
  color: #3b82f6;
  font-size: 10px;
  font-weight: 800;
  border: 1px solid #cfe3ff;
  border-radius: 4px;
}

.action-btn.ai:hover {
  background-color: #3b82f6;
  color: white;
  border-color: #3b82f6;
}

.card-stack {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ai-recommendations {
  margin: 0;
  display: flex;
  flex-direction: column;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  animation: slideFadeIn 0.3s ease-out;
}

@keyframes slideFadeIn {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.ai-header {
  padding: 10px 14px;
  background: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  gap: 8px;
  position: relative;
}

.ai-badge {
  background: #3b82f6;
  color: white;
  font-size: 9px;
  font-weight: 800;
  padding: 2px 6px;
  border-radius: 4px;
  letter-spacing: 0.5px;
}

.ai-subtitle {
  font-size: 11px;
  color: #64748b;
  font-weight: 600;
}

.ai-close {
  position: absolute;
  right: 10px;
  background: none;
  border: none;
  color: #94a3b8;
  font-size: 18px;
  cursor: pointer;
  line-height: 1;
}

.ai-loading {
  padding: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #64748b;
  background: #fcfdfe;
}

.ai-recommendations {
  margin: 0;
  display: flex;
  flex-direction: column;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  animation: slideFadeIn 0.3s ease-out;
  width: 100%;
  box-sizing: border-box;
}

.ai-content {
  display: flex;
  flex-direction: column;
  max-height: 450px;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 12px;
  gap: 16px;
  box-sizing: border-box;
}

.ai-category-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ai-category-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 4px;
}

.category-icon-dot {
  width: 6px;
  height: 6px;
  background: #3b82f6;
  border-radius: 50%;
}

.category-name {
  font-size: 11px;
  font-weight: 800;
  color: #475569;
}

.category-count {
  font-size: 10px;
  color: #94a3b8;
  background: #f1f5f9;
  padding: 1px 6px;
  border-radius: 10px;
}

.ai-sub-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  border-left: 2px dashed #e2e8f0;
  margin-left: 6px;
  padding-left: 12px;
}

.ai-item-card {
  background: white;
  border: 1px solid #f1f5f9;
  border-radius: 8px;
  padding: 10px 12px;
  cursor: pointer;
  transition: all 0.2s;
  width: 100%;
  box-sizing: border-box;
}

.ai-item-card:hover {
  border-color: #3b82f6;
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.1);
  transform: translateX(2px);
}

.ai-item-main {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
}

.ai-item-info {
  flex: 1;
  min-width: 0; /* Important for text wrapping in flex */
}

.ai-item-title {
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ai-item-desc {
  font-size: 11px;
  color: #64748b;
  line-height: 1.4;
  word-break: break-all;
}

.ai-item-nav {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
}

.route-pill-btn {
  background: #3b82f6;
  color: white;
  border: none;
  font-size: 9px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 10px;
  cursor: pointer;
  white-space: nowrap;
}

.route-pill-btn:hover {
  background: #2563eb;
}

.map-target-icon {
  font-size: 12px;
  opacity: 0.5;
}

.ai-footer {
  padding: 12px 16px;
  text-align: center;
  background: #f8fafc;
  border-top: 1px solid #f1f5f9;
}

.ai-retry {
  background: white;
  border: 1px solid #e2e8f0;
  color: #64748b;
  font-size: 11px;
  padding: 5px 14px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  font-weight: 600;
}

.ai-retry:hover {
  color: #3b82f6;
  border-color: #3b82f6;
  box-shadow: 0 2px 4px rgba(59, 130, 246, 0.1);
}

/* Animations */
.slide-fade-enter-active {
  transition: all 0.3s ease-out;
}
.slide-fade-leave-active {
  transition: all 0.2s cubic-bezier(1, 0.5, 0.8, 1);
}
.slide-fade-enter-from,
.slide-fade-leave-to {
  transform: translateY(-10px);
  opacity: 0;
}

.retro-font {
  font-family: var(--font-retro);
}

.beta-tag {
  font-size: 8px;
  background: #ff8a00;
  color: white;
  padding: 0 4px;
  border-radius: 3px;
  margin-left: 4px;
  vertical-align: middle;
}
</style>
