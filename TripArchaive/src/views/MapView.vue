<script setup>
import { ref, computed, onMounted } from "vue";
import { useRouter, useRoute } from "vue-router";
import PageLayout from "@/layouts/PageLayout.vue";
import KoreaMap from "../components/KoreaMap.vue";
import UnifiedReviewModal from "@/components/reviews/UnifiedReviewModal.vue";
import PrimaryButton from "@/components/common/PrimaryButton.vue";
import { formatRelativeTime } from "@/utils/dateUtils";
import { useMapStore } from "../stores/mapStore";
import { useTripMapStore } from "@/stores/tripMapStore";

const mapStore = useMapStore();
const tripMapStore = useTripMapStore();
const router = useRouter();
const route = useRoute();

const handleRequestReview = (regionName) => {
  selectedRegion.value = regionName;
  openWriteModal();
};

const handleColorUpdate = async ({ region, color }) => {
  const tripId = isIntegratedMode.value
    ? null
    : tripMapStore.selectedTrip?.tripId;

  try {
    if (color === "#E8E8E8") {
      await mapStore.removeRegionColor(region, tripId);
    } else {
      await mapStore.setRegionColor(region, color, tripId);
    }

    // 팀 지도일 경우 팀 지도 데이터 재조회
    if (tripId) {
      await tripMapStore.fetchTeamMapRegions(tripId);
    }
  } catch (error) {
    console.error("색상 업데이트 실패:", error);
  }
};

const handleViewRegionFeed = (regionName) => {
  router.push({
    name: "userReviews",
    params: { userId: route.params.userId },
    query: { region: regionName },
  });
};

// Modal State
const showRegionListModal = ref(false);
const selectedColorGroup = ref(null);
const showActionModal = ref(false);
const selectedRegion = ref(null);
const showWriteModal = ref(false);

// View Mode State
const viewMode = ref("integrated"); // 'integrated' | 'trips'
const isTripListOpen = ref(false);

// Map Data Logic
const isIntegratedMode = computed(() => viewMode.value === "integrated");

const currentMapProps = computed(() => {
  if (isIntegratedMode.value) {
    return {
      useGlobalStore: true,
      customRegionColors: {},
    };
  } else {
    // 여행별 보기 모드: tripMapStore의 팀 지도 사용
    return {
      useGlobalStore: false,
      customRegionColors: tripMapStore.teamRegionColors,
    };
  }
});

// Modal Methods
const openRegionListModal = (group) => {
  selectedColorGroup.value = group;
  showRegionListModal.value = true;
};

const closeRegionListModal = () => {
  showRegionListModal.value = false;
  selectedColorGroup.value = null;
};

const handleRegionClick = (region) => {
  selectedRegion.value = region;
  showActionModal.value = true;
};

const closeActionModal = () => {
  showActionModal.value = false;
};

const openWriteModal = () => {
  showActionModal.value = false;
  showRegionListModal.value = false;
  showWriteModal.value = true;
};

const closeWriteModal = () => {
  showWriteModal.value = false;
  selectedRegion.value = null;
};

const handleReviewSaved = () => {
  closeWriteModal();
};

const goToViewReview = () => {
  if (selectedRegion.value) {
    handleViewRegionFeed(selectedRegion.value);
    closeActionModal();
    closeRegionListModal();
    selectedRegion.value = null;
  }
};

// TOP 5 리스트 (항상 5개 표시)
const displayTopRegions = computed(() => {
  const regions = mapStore.topRegions || [];
  const result = [];

  for (let i = 0; i < 5; i++) {
    if (i < regions.length) {
      result.push(regions[i]);
    } else {
      result.push({
        region: "순위 없음",
        hits: "-",
        rank: i + 1,
        isEmpty: true,
      });
    }
  }

  return result;
});

// 최근 색칠한 지역 표시 데이터
const displayRecentRegions = computed(() => {
  return mapStore.recentRegions.map((region) => ({
    region:
      region.city && region.city !== region.province
        ? `${region.province} ${region.city}`
        : region.province,
    date: formatRelativeTime(region.coloredAt),
    isEmpty: false,
  }));
});

// 여행별 보기 관련 함수
const toggleTripList = () => {
  isTripListOpen.value = !isTripListOpen.value;
};

const handleTripSelect = async (trip) => {
  await tripMapStore.selectTrip(trip.tripId);
  isTripListOpen.value = false;
};

const switchViewMode = async (mode) => {
  viewMode.value = mode;
  if (mode === "trips") {
    // 여행별 모드로 전환 시 여행 목록 로드 (아직 안 했다면)
    if (tripMapStore.tripList.length === 0) {
      await tripMapStore.fetchTripList();
    }
  }
  isTripListOpen.value = false;
};

onMounted(async () => {
  // 개인 지도 데이터 로드
  await mapStore.fetchMapRegions();
  await mapStore.fetchRecentRegions();
  await mapStore.fetchTopRegions();
});
</script>

<template>
  <PageLayout>
    <div class="map-view-wrapper">
      <!-- 여행 목록 사이드바 (여행별 보기 모드에서만 표시) -->
      <template v-if="!isIntegratedMode">
        <button
          class="trip-list-toggle"
          :class="{ open: isTripListOpen }"
          @click="toggleTripList"
        >
          {{ isTripListOpen ? "◀" : "▶" }}
        </button>

        <div
          class="trip-list-sidebar retro-window shadow-retro"
          :class="{ open: isTripListOpen }"
        >
          <div class="window-title-bar">
            <div class="title-dots">
              <span></span><span></span><span></span>
            </div>
            <span class="window-title-text retro-font">MY TRIPS</span>
          </div>
          <div class="trip-list-content">
            <div class="trip-cards">
              <div
                v-for="trip in tripMapStore.tripList"
                :key="trip.tripId"
                class="trip-card shadow-retro"
                :class="{
                  selected: tripMapStore.selectedTrip?.tripId === trip.tripId,
                }"
                @click="handleTripSelect(trip)"
              >
                <div class="trip-card-header">
                  <span class="trip-icon">🎫</span>
                  <h4 class="trip-title retro-font">{{ trip.title }}</h4>
                </div>
                <p class="trip-date">
                  {{ trip.startDate }} ~ {{ trip.endDate }}
                </p>
                <div class="trip-meta">
                  <span>👥 {{ trip.memberCount }}</span>
                  <span>📍 {{ trip.regionCount }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- 메인 맵 컨텐츠 (통합) -->
      <div class="map-content">
        <div class="map-section">
          <KoreaMap
            :showReviewBtn="true"
            v-bind="currentMapProps"
            @update-color="handleColorUpdate"
            @request-review="handleRequestReview"
            @view-region-feed="handleViewRegionFeed"
          />
        </div>

        <!-- 우측 사이드 패널 (통합) -->
        <aside class="side-section retro-window shadow-retro">
          <div class="window-title-bar">
            <div class="title-dots">
              <span></span><span></span><span></span>
            </div>
            <span class="window-title-text retro-font">STATS</span>
          </div>

          <div class="side-content">
            <!-- 뷰 모드 토글 -->
            <div class="stats-view-toggle">
              <button
                :class="{ active: isIntegratedMode }"
                @click="switchViewMode('integrated')"
                class="mini-toggle-btn"
              >
                🗺️ 전체
              </button>
              <button
                :class="{ active: !isIntegratedMode }"
                @click="switchViewMode('trips')"
                class="mini-toggle-btn"
              >
                🧳 여행별
              </button>
            </div>

            <!-- 전체 통합 데이터 표시 -->
            <template v-if="isIntegratedMode">
              <div class="stats-card">
                <h4 class="retro-font">도시 TOP 5</h4>
                <ul class="stats-list">
                  <li
                    v-for="item in displayTopRegions"
                    :key="`top-${item.rank}`"
                    :class="{ 'empty-slot': item.isEmpty }"
                  >
                    <span class="rank">{{ item.rank }}위</span>
                    <span class="region-name">{{ item.region }}</span>
                    <span class="hits" v-if="!item.isEmpty"
                      >{{ item.hits }}회</span
                    >
                  </li>
                </ul>
              </div>

              <div class="stats-card">
                <h4 class="retro-font">최근 색칠한 지역</h4>
                <div
                  v-if="mapStore.recentRegions.length === 0"
                  class="empty-message"
                >
                  최근 색칠한 지역이 없습니다.
                </div>
                <ul v-else class="stats-list">
                  <li
                    v-for="(region, index) in displayRecentRegions"
                    :key="`${region.region}-${index}`"
                  >
                    <span class="region-name">{{ region.region }}</span>
                    <span class="region-time-group">
                      <span
                        class="color-dot"
                        :style="{
                          backgroundColor: mapStore.recentRegions[index].color,
                        }"
                        :title="mapStore.recentRegions[index].colorName"
                      ></span>
                      <span class="colored-time">{{ region.date }}</span>
                    </span>
                  </li>
                </ul>
              </div>

              <div class="stats-card">
                <h4 class="retro-font">색상별 지역</h4>
                <div class="color-groups">
                  <div
                    v-for="group in mapStore.regionsByColor"
                    :key="group.colorHex"
                    class="color-group"
                  >
                    <div class="group-header">
                      <span
                        class="group-color-dot"
                        :style="{ backgroundColor: group.colorHex }"
                      ></span>
                      <span class="group-name">{{ group.colorName }}</span>
                    </div>
                    <div class="group-regions">
                      <span
                        v-for="region in group.regions.slice(0, 5)"
                        :key="region"
                        class="region-tag clickable"
                        @click="handleRegionClick(region)"
                      >
                        {{ region }}
                      </span>
                      <button
                        v-if="group.regions.length > 5"
                        class="show-more-btn"
                        @click="openRegionListModal(group)"
                      >
                        +{{ group.regions.length - 5 }} 더보기
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </template>

            <!-- 여행별 데이터 표시 -->
            <template v-else>
              <template v-if="tripMapStore.selectedTrip">
                <div class="stats-card">
                  <h4 class="retro-font">여행 제목</h4>
                  <div class="trip-title-text">
                    {{ tripMapStore.selectedTrip.title }}
                  </div>
                </div>

                <!-- 요약 카드 (Summary Cards) -->
                <div class="summary-cards">
                  <div class="summary-card shadow-retro">
                    <div class="card-icon">🗺️</div>
                    <div class="card-number-wrapper">
                      <span class="card-number retro-font">{{
                        tripMapStore.selectedTrip.regionCount
                      }}</span>
                      <span class="card-label">지역</span>
                    </div>
                  </div>
                  <div class="summary-card shadow-retro">
                    <div class="card-icon">📍</div>
                    <div class="card-number-wrapper">
                      <span class="card-number retro-font">{{
                        tripMapStore.selectedTrip.placeCount
                      }}</span>
                      <span class="card-label">장소</span>
                    </div>
                  </div>
                </div>

                <!-- 색칠한 지역 목록 -->
                <div class="stats-card">
                  <h4 class="retro-font">🎨 색칠한 지역</h4>
                  <div class="region-chips">
                    <span
                      v-for="region in tripMapStore.coloredRegions"
                      :key="region.full"
                      class="region-chip"
                      :style="{
                        backgroundColor: region.color + '20',
                        color: region.color,
                        borderColor: region.color,
                      }"
                    >
                      {{ region.full }}
                    </span>
                  </div>
                </div>
              </template>
              <div v-else class="empty-state">
                <p>여행을 선택해주세요</p>
              </div>
            </template>
          </div>
        </aside>
      </div>
    </div>

    <!-- Region List Modal -->
    <div
      v-if="showRegionListModal"
      class="modal-overlay"
      @click="closeRegionListModal"
    >
      <div
        class="modal-content list-modal retro-window shadow-retro"
        @click.stop
      >
        <div class="window-title-bar">
          <div class="title-dots"><span></span><span></span><span></span></div>
          <span class="window-title-text retro-font"
            >{{ selectedColorGroup?.colorName }} 지역 목록</span
          >
          <button class="window-close-btn" @click="closeRegionListModal">
            ×
          </button>
        </div>
        <div class="modal-body retros-body">
          <div class="full-region-list">
            <span
              v-for="region in selectedColorGroup?.regions"
              :key="region"
              class="region-tag retro-tag clickable"
              @click="handleRegionClick(region)"
            >
              {{ region }}
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- Action Modal -->
    <div
      v-if="showActionModal"
      class="modal-overlay action-overlay"
      @click="closeActionModal"
    >
      <div
        class="modal-content action-modal retro-window shadow-retro"
        @click.stop
      >
        <div class="window-title-bar">
          <div class="title-dots"><span></span><span></span><span></span></div>
          <span class="window-title-text retro-font">CHOOSE ACTION</span>
        </div>
        <div class="modal-body retry-action-body">
          <h4 class="retro-font region-title">{{ selectedRegion }}</h4>
          <div class="action-buttons">
            <button class="retro-btn primary" @click="openWriteModal">
              리뷰 작성
            </button>
            <button class="retro-btn secondary" @click="goToViewReview">
              리뷰 보기
            </button>
            <button class="retro-btn" @click="closeActionModal">취소</button>
          </div>
        </div>
      </div>
    </div>

    <!-- Write Modal Component -->
    <UnifiedReviewModal
      :show="showWriteModal"
      mode="manual"
      :initialRegion="selectedRegion"
      @close="closeWriteModal"
      @saved="handleReviewSaved"
    />
  </PageLayout>
</template>

<style scoped>
.map-container {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.map-content {
  display: flex;
  gap: 20px;
  flex: 1;
  overflow: hidden;
}

.map-section {
  flex: 4;
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 0; /* Removed padding to eliminate gap */
}

.side-section {
  width: 320px;
  min-width: 320px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  margin: 0; /* Removed margins for seamless flow */
  overflow: hidden;
  background: #bdbdbd;
  border-left: 1px solid #333; /* Vertical divider between map and stats */
}

.side-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  background: white;
  border: 5px solid #bdbdbd; /* Inset effect */
}

.stats-card {
  background-color: white;
  padding: 15px;
  border: 2px dashed #333;
  border-radius: 4px;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.05);
}

.stats-card h4 {
  margin-top: 0;
  color: var(--cy-cyan);
  font-size: 14px;
  margin-bottom: 12px;
  border-bottom: 1px solid #eee;
  padding-bottom: 5px;
}

.stats-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.stats-list li {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px dotted var(--cy-border-light);
  font-size: 12px;
}

.rank {
  color: var(--cy-orange);
  font-weight: bold;
}

/* 빈 순위 슬롯 스타일 */
.empty-slot {
  opacity: 0.5;
}

.empty-slot .region-name {
  color: var(--cy-text-light);
  font-style: italic;
}

.empty-slot .rank {
  color: var(--cy-text-light);
}

/* 최근 색칠한 지역 스타일 */
.empty-message {
  padding: 20px;
  text-align: center;
  color: var(--cy-text-light);
  font-size: 12px;
}

.region-time-group {
  display: flex;
  align-items: center;
  gap: 5px;
}

.color-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}

.colored-time {
  color: var(--cy-text-light);
  font-size: 11px;
  min-width: 45px;
  text-align: right;
  display: inline-block;
}

.color-groups {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 10px;
}

.color-group {
  border-bottom: 1px dotted var(--cy-border-light);
  padding-bottom: 5px;
}

.group-header {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 5px;
  font-size: 12px;
  font-weight: bold;
}

.group-color-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 1px solid var(--cy-border-light);
}

.group-regions {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.region-tag {
  background-color: white;
  border: 1px solid var(--cy-bg-light);
  border-radius: 3px;
  padding: 2px 6px;
  font-size: 11px;
  color: var(--cy-text-dark);
}

.region-tag.clickable {
  cursor: pointer;
  transition: all 0.2s;
}

.region-tag.clickable:hover {
  background-color: var(--cy-bg-light);
  border-color: var(--cy-border-light);
}

.show-more-btn {
  background: none;
  border: 1px solid var(--cy-border-light);
  border-radius: 3px;
  padding: 2px 6px;
  font-size: 11px;
  color: var(--cy-text-light);
  cursor: pointer;
  background-color: var(--cy-white);
}

.show-more-btn:hover {
  background-color: var(--cy-bg-light);
  color: var(--cy-text-dark);
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2000;
  backdrop-filter: blur(2px);
}

.action-overlay {
  z-index: 2100;
}

.modal-content {
  background: white;
  border-radius: 4px;
  overflow: hidden;
}

.list-modal {
  width: 380px;
  max-width: 90%;
  max-height: 80vh;
}

.action-modal {
  width: 300px;
  text-align: center;
}

.modal-body {
  padding: 20px;
}

.retros-body {
  background-color: #f9f9f9;
}

.retry-action-body {
  background-color: white;
  padding: 24px 20px;
}

.region-title {
  margin-bottom: 20px;
  color: #333;
  font-size: 18px;
}

.window-close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 20px;
  cursor: pointer;
  margin-left: auto;
  line-height: 1;
  padding: 0 5px;
}

.window-close-btn:hover {
  color: #ff8a00;
}

.full-region-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.retro-tag {
  background: white;
  border: 1px solid #333;
  border-radius: 2px;
  padding: 4px 8px;
  font-size: 12px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.retro-btn {
  padding: 10px;
  border: 2px solid #333;
  background: white;
  cursor: pointer;
  font-family: inherit;
  font-size: 13px;
  font-weight: bold;
  border-radius: 4px;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
  transition: all 0.1s;
}

.retro-btn:active {
  transform: translate(2px, 2px);
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.retro-btn.primary {
  background: #2dbcdb;
  color: white;
}

.retro-btn.secondary {
  background: #ff8a00;
  color: white;
}
.stats-view-toggle {
  display: flex;
  gap: 0px;
  background: #eee;
  padding: 2px;
  border: 2px solid #333;
  border-radius: 4px;
  margin-bottom: 5px;
}

.mini-toggle-btn {
  flex: 1;
  padding: 6px 0;
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: 12px;
  font-weight: bold;
  color: #666;
  transition: all 0.2s;
  border-radius: 2px;
}

.mini-toggle-btn.active {
  background: #2dbcdb;
  color: white;
  box-shadow: inset 1px 1px 0px rgba(255, 255, 255, 0.3);
}

/* 새로 추가: 뷰 모드 토글 스타일 */
.map-view-wrapper {
  display: flex;
  flex-direction: row;
  height: 100%;
  position: relative;
  overflow: hidden;
  background-color: #f0f2f5; /* Match TripPlanView planner-body */
  background-image: radial-gradient(#d1d1d1 1px, transparent 1px);
  background-size: 20px 20px;
}

.view-mode-toggle {
  display: flex;
  gap: 12px;
  padding: 16px 20px;
  background: white;
  border-bottom: 2px solid var(--cy-bg-light);
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(-5px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.trip-list-toggle {
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  z-index: 100;
  width: 24px;
  height: 48px;
  background: #bdbdbd;
  color: #222;
  border: 1px solid #555;
  border-radius: 0 4px 4px 0;
  cursor: pointer;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s cubic-bezier(0.18, 0.89, 0.32, 1.28);
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.2);
}

.trip-list-toggle:hover {
  background-color: #f0f0f0;
  color: var(--cy-cyan);
}

.trip-list-toggle.open {
  left: 280px; /* Width of sidebar 270px + some offset */
}

/* 여행 목록 사이드바 */
.trip-list-sidebar {
  position: absolute;
  left: -280px;
  top: 10px;
  width: 270px;
  height: calc(100% - 20px);
  background: #bdbdbd;
  transition: all 0.3s cubic-bezier(0.18, 0.89, 0.32, 1.28); /* Bouncy transition */
  z-index: 50;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.trip-list-sidebar.open {
  left: 10px;
}

.trip-list-content {
  flex: 1;
  overflow-y: auto;
  padding: 15px;
  background: white;
}

.trip-list-header {
  padding: 20px;
  background: linear-gradient(
    135deg,
    var(--cy-blue-light) 0%,
    var(--cy-blue) 100%
  );
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.trip-list-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: bold;
}

.trip-count {
  background: rgba(255, 255, 255, 0.3);
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.trip-cards {
  flex: 1;
  overflow-y: auto;
  padding: 15px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 여행 카드 */
.trip-card {
  background: white;
  border: 2px solid #333;
  border-radius: 4px;
  padding: 12px;
  cursor: pointer;
  transition: all 0.2s;
  background-image: linear-gradient(to bottom, #fcfcfc, #f2f2f2);
}

.trip-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 5px;
}

.trip-card:hover {
  transform: translate(-2px, -2px);
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
}

.trip-card.selected {
  border-color: #2dbcdb;
  background: #2dbcdb10;
  box-shadow: inset 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.trip-card:hover {
  border-color: #667eea;
  transform: translateX(4px) translateY(-2px);
  box-shadow: 0 6px 16px rgba(102, 126, 234, 0.2);
}

.trip-card.selected {
  border-color: #667eea;
  background: linear-gradient(135deg, #f5f7ff 0%, #ffffff 100%);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.25);
}

.trip-icon {
  font-size: 32px;
  margin-bottom: 8px;
  animation: bounce 1s ease infinite;
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-5px);
  }
}

.trip-title {
  margin: 8px 0 4px 0;
  font-size: 15px;
  font-weight: bold;
  color: #1f2937;
}

.trip-date {
  font-size: 12px;
  color: #6b7280;
  margin: 0 0 10px 0;
}

.trip-meta {
  display: flex;
  gap: 8px;
  font-size: 11px;
  color: #9ca3af;
}

.trip-meta span {
  background: #f3f4f6;
  padding: 4px 8px;
  border-radius: 8px;
}

@keyframes slideInRight {
  from {
    opacity: 0;
    transform: translateX(20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.trip-title-text {
  font-size: 18px;
  font-weight: bold;
  color: #1f2937;
}

/* 요약 카드 */
.summary-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.summary-card {
  background: #2dbcdb;
  color: white;
  border: 2px solid #333;
  border-radius: 4px;
  padding: 15px;
  display: flex;
  align-items: center;
  gap: 15px;
  transition: all 0.2s;
}

.summary-card:hover {
  transform: translate(-2px, -2px);
  box-shadow: 6px 6px 0px rgba(0, 0, 0, 0.1);
}

.card-number-wrapper {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.card-number {
  font-size: 24px;
  font-weight: bold;
  line-height: 1;
}

.card-label {
  font-size: 11px;
  opacity: 0.9;
  margin-top: 2px;
}

.card-icon {
  font-size: 28px;
  margin-bottom: 8px;
}

.card-number {
  font-size: 36px;
  font-weight: bold;
  margin-bottom: 4px;
}

.card-label {
  font-size: 13px;
  opacity: 0.9;
}

/* region-chips styles */

.region-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.region-chip {
  background: linear-gradient(135deg, #e0e7ff 0%, #f3e8ff 100%);
  color: #5b21b6;
  padding: 6px 12px;
  border-radius: 16px;
  font-size: 12px;
  font-weight: 600;
  border: 1px solid #c4b5fd;
  transition: all 0.2s ease;
}

.region-chip:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(91, 33, 182, 0.2);
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #9ca3af;
  font-size: 14px;
}
.retro-window {
  border: 1px solid #333 !important;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.15) !important;
}

.window-title-bar {
  background: var(--cy-cyan, #238db4);
  height: 32px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding: 0 10px;
  gap: 10px;
  border-bottom: 1px solid #333;
  box-sizing: border-box;
}

.title-dots {
  display: flex;
  gap: 4px;
}

.title-dots span {
  width: 6px;
  height: 6px;
  background: white;
  border-radius: 50%;
  opacity: 0.8;
}

.window-title-text {
  color: white;
  font-size: 11px;
  letter-spacing: 1px;
}

.shadow-retro {
  box-shadow: 8px 8px 0px rgba(0, 0, 0, 0.1);
}

.retro-font {
  font-family: "DungGeunMo", var(--font-retro) !important;
}
</style>
