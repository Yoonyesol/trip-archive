<script setup>
import { ref, onMounted, computed, onUnmounted, watch } from "vue";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useCollaborationStore } from "@/stores/collaborationStore";
import { useModalStore } from "@/stores/modalStore";
import { getKSTISOString } from "@/utils/dateUtils";
import SearchIcon from "@/assets/icons/SearchIcon.vue";
import HeartIcon from "@/assets/icons/HeartIcon.vue";
import HeartBrokenIcon from "@/assets/icons/HeartBrokenIcon.vue";
import CollaborativeCursors from "@/components/trip/CollaborativeCursors.vue";
import { useAuthStore } from "../../stores/auth";

const emit = defineEmits(["open-review"]);

const tripStore = useTripPlanStore();
const authStore = useAuthStore();
const collaborationStore = useCollaborationStore();
const modalStore = useModalStore();
const mapContainer = ref(null);
const map = ref(null);
const keyword = ref("");
const searchResults = ref([]);
const markers = ref([]);
const selectedCategory = ref("ALL");

const categories = [
  { label: "전체", value: "ALL" },
  { label: "관광", value: "AT4" },
  { label: "음식점", value: "FD6" },
  { label: "카페", value: "CE7" },
  { label: "숙박", value: "AD5" },
  { label: "주유소", value: "OL7" },
  { label: "지하철", value: "SW8" },
];

const filteredResults = computed(() => {
  if (selectedCategory.value === "ALL") return searchResults.value;
  return searchResults.value.filter(
    (place) => place.category_group_code === selectedCategory.value
  );
});

// Watch filteredResults to update markers
watch(filteredResults, (newResults) => {
  displayPlaces(newResults);
});

// [변경] 검은 테두리의 원인인 InfoWindow 대신 CustomOverlay 사용
const customOverlay = ref(null);
const focusMarker = ref(null);
const sourceMarker = ref(null);
const recommendationMarker = ref(null);
const recommendationPolyline = ref(null);

// 선택된 날짜 (기본 1일차)
const selectedDay = ref(1);
const isDropdownOpen = ref(false);

const toggleDropdown = () => {
  isDropdownOpen.value = !isDropdownOpen.value;
};

const selectDay = (day) => {
  selectedDay.value = day;
  isDropdownOpen.value = false;
};

const handleClickOutside = (event) => {
  const wrapper = document.querySelector(".day-select-wrapper");
  if (wrapper && !wrapper.contains(event.target)) {
    isDropdownOpen.value = false;
  }
};

// 일차 목록 생성
const dayOptions = computed(() => {
  const options = [];
  const duration = tripStore.tripDuration || 1;
  for (let i = 1; i <= duration; i++) {
    options.push({ value: i, label: `${i}일차` });
  }
  return options;
});

onMounted(() => {
  document.addEventListener("click", handleClickOutside);
  if (window.kakao && window.kakao.maps) {
    initMap();
  } else {
    const script = document.createElement("script");
    /* global kakao */
    script.onload = () => kakao.maps.load(initMap);
    script.src = `//dapi.kakao.com/v2/maps/sdk.js?autoload=false&appkey=${
      import.meta.env.VITE_KAKAO_MAP_API_KEY
    }&libraries=services`;
    document.head.appendChild(script);
  }
});

onUnmounted(() => {
  document.removeEventListener("click", handleClickOutside);
});

const initMap = () => {
  const container = mapContainer.value;
  const options = {
    center: new kakao.maps.LatLng(37.566826, 126.9786567),
    level: 3,
  };
  map.value = new kakao.maps.Map(container, options);

  // --- Real-time Cursor Tracking ---
  let throttleTimer = null;
  kakao.maps.event.addListener(map.value, "mousemove", (mouseEvent) => {
    if (throttleTimer || !collaborationStore.isConnected) return;
    throttleTimer = setTimeout(() => {
      const latlng = mouseEvent.latLng;
      collaborationStore.sendCursorPosition(
        tripStore.tripInfo.id,
        latlng.getLat(),
        latlng.getLng(),
        true
      );
      throttleTimer = null;
    }, 50);
  });

  container.addEventListener("mouseleave", () => {
    if (collaborationStore.isConnected) {
      collaborationStore.sendCursorPosition(tripStore.tripInfo.id, 0, 0, false);
    }
  });
};

const searchPlaces = () => {
  if (!keyword.value.trim()) {
    alert("키워드를 입력해주세요!");
    return;
  }
  const ps = new kakao.maps.services.Places();
  ps.keywordSearch(keyword.value, placesSearchCB);
};

const placesSearchCB = (data, status) => {
  if (status === kakao.maps.services.Status.OK) {
    searchResults.value = data;
    selectedCategory.value = "ALL"; // Reset filter on new search
    displayPlaces(data);
  } else if (status === kakao.maps.services.Status.ZERO_RESULT) {
    alert("검색 결과가 존재하지 않습니다.");
  } else if (status === kakao.maps.services.Status.ERROR) {
    alert("검색 결과 중 오류가 발생했습니다.");
  }
};

const displayPlaces = (places) => {
  removeMarker();
  const bounds = new kakao.maps.LatLngBounds();

  for (let i = 0; i < places.length; i++) {
    const place = places[i];
    const placePosition = new kakao.maps.LatLng(place.y, place.x);
    const marker = addMarker(placePosition, i);
    bounds.extend(placePosition);

    kakao.maps.event.addListener(marker, "mouseover", () => {
      displayOverlay(marker, place.place_name);
    });
    kakao.maps.event.addListener(marker, "mouseout", () => {
      if (customOverlay.value) customOverlay.value.setMap(null);
    });
  }
};

const addMarker = (position, idx) => {
  const marker = new kakao.maps.Marker({
    position: position,
    map: map.value,
  });
  markers.value.push(marker);
  return marker;
};

const removeMarker = () => {
  markers.value.forEach((m) => m.setMap(null));
  markers.value = [];
  if (customOverlay.value) customOverlay.value.setMap(null);
};

const displayOverlay = (marker, title, routeData = null) => {
  if (customOverlay.value) {
    customOverlay.value.setMap(null);
  }

  let routeBtn = "";
  if (routeData) {
    const { fromName, fromLat, fromLng, toName, toLat, toLng } = routeData;
    const fromStr = fromLat ? `${fromLat},${fromLng}` : "";
    const toStr = toLat ? `${toLat},${toLng}` : "";
    const url = `https://map.kakao.com/link/to/${encodeURIComponent(
      toName
    )},${toStr}/from/${encodeURIComponent(fromName)},${fromStr}`;

    routeBtn = `
      <div style="margin-top: 8px; border-top: 1px solid #f1f5f9; padding-top: 8px;">
        <a href="${url}" target="_blank" style="
          display: block;
          padding: 6px 12px;
          background: #3b82f6;
          color: white;
          text-decoration: none;
          font-size: 11px;
          font-weight: 700;
          border-radius: 6px;
        ">길찾기 (Kakao Map)</a>
      </div>
    `;
  }

  const content = `
    <div style="
      position: relative;
      margin-bottom: 45px;
      cursor: default;
      pointer-events: none;
    ">
      <div style="
        padding: 1px;
        background: linear-gradient(135deg, #f162ff, #3b82f6);
        border-radius: 14px;
        box-shadow: 0 6px 16px rgba(0,0,0,0.15);
        pointer-events: auto;
      ">
        <div style="
          padding: 10px 16px;
          background: white;
          border-radius: 13px;
          min-width: 140px;
          max-width: 260px;
          text-align: center;
        ">
          <div style="font-size: 14px; font-weight: 800; color: #222; word-break: break-all; white-space: pre-wrap;">${title}</div>
          ${routeBtn}
        </div>
      </div>

      <div style="
        position: absolute;
        bottom: -7px;
        left: 50%;
        transform: translateX(-50%);
        width: 0;
        height: 0;
        border-left: 8px solid transparent;
        border-right: 8px solid transparent;
        border-top: 8px solid #3b82f6;
        filter: drop-shadow(0 2px 2px rgba(0,0,0,0.1));
        pointer-events: none;
      "></div>
    </div>
  `;

  customOverlay.value = new kakao.maps.CustomOverlay({
    content: content,
    position: marker.getPosition(),
    xAnchor: 0.5,
    yAnchor: 1.0,
    zIndex: 10,
  });

  customOverlay.value.setMap(map.value);
};

const applyFocus = (lat, lng, title, existingMarker = null) => {
  if (!map.value) return;
  const placePosition = new kakao.maps.LatLng(lat, lng);

  if (focusMarker.value) {
    focusMarker.value.setMap(null);
    focusMarker.value = null;
  }

  map.value.setCenter(placePosition);
  map.value.setLevel(3);
  // 왼쪽 검색창 너비(최대 865px)를 고려하여 중심을 우측으로 기동 (Offset)
  map.value.panBy(-300, 0);

  let targetMarker = existingMarker;
  if (!targetMarker) {
    targetMarker = new kakao.maps.Marker({
      position: placePosition,
      map: map.value,
      zIndex: 10,
    });
    focusMarker.value = targetMarker;
  }

  displayOverlay(targetMarker, title);
  mapContainer.value?.scrollIntoView({ behavior: "smooth" });
};

const focusOnSearchResult = (place) => {
  const existing = markers.value.find((m) => {
    const pos = m.getPosition();
    return (
      Math.abs(pos.getLat() - Number(place.y)) < 0.000001 &&
      Math.abs(pos.getLng() - Number(place.x)) < 0.000001
    );
  });
  applyFocus(place.y, place.x, place.place_name, existing);
};

const focusOnItineraryPlace = (place) => {
  clearRecommendation();
  applyFocus(place.lat, place.lng, place.title);
};

const clearRecommendation = () => {
  if (sourceMarker.value) {
    sourceMarker.value.setMap(null);
    sourceMarker.value = null;
  }
  if (recommendationMarker.value) {
    recommendationMarker.value.setMap(null);
    recommendationMarker.value = null;
  }
  if (recommendationPolyline.value) {
    recommendationPolyline.value.setMap(null);
    recommendationPolyline.value = null;
  }
};

const focusOnRecommendedPlace = (title, sourcePlace) => {
  if (!map.value || !title) return;

  clearRecommendation();

  const ps = new kakao.maps.services.Places();
  ps.keywordSearch(title, (data, status) => {
    if (status === kakao.maps.services.Status.OK) {
      const place = data[0];
      const targetPos = new kakao.maps.LatLng(place.y, place.x);

      // 1. Focus Map
      map.value.setCenter(targetPos);
      map.value.setLevel(3);
      map.value.panBy(-300, 0);

      // 2. Add Marker with Special Color/Icon
      const marker = new kakao.maps.Marker({
        position: targetPos,
        map: map.value,
        zIndex: 15,
      });
      recommendationMarker.value = marker;

      // 3. Draw Polyline from source
      if (sourcePlace && sourcePlace.lat && sourcePlace.lng) {
        const sourcePos = new kakao.maps.LatLng(
          sourcePlace.lat,
          sourcePlace.lng
        );

        // Source Marker
        const sMarker = new kakao.maps.Marker({
          position: sourcePos,
          map: map.value,
          zIndex: 10,
          opacity: 0.8,
        });
        sourceMarker.value = sMarker;

        const polyline = new kakao.maps.Polyline({
          path: [sourcePos, targetPos],
          strokeWeight: 3,
          strokeColor: "#3b82f6",
          strokeOpacity: 0.7,
          strokeStyle: "dash",
          map: map.value,
        });
        recommendationPolyline.value = polyline;

        // Display Overlay with Route Link
        displayOverlay(marker, title, {
          fromName: sourcePlace.title,
          fromLat: sourcePlace.lat,
          fromLng: sourcePlace.lng,
          toName: title,
          toLat: place.y,
          toLng: place.x,
        });

        // Fit bounds to show both
        const bounds = new kakao.maps.LatLngBounds();
        bounds.extend(sourcePos);
        bounds.extend(targetPos);
        map.value.setBounds(bounds, 80, 80, 80, 380);
      } else {
        displayOverlay(marker, title);
      }
    } else {
      modalStore.openAlert("장소 위치를 찾을 수 없습니다.", "오류", "error");
    }
  });
};

const isAdded = (place) => {
  const dayItems = tripStore.itinerary[selectedDay.value] || [];
  return dayItems.some((item) => item.id == place.id);
};

const togglePlan = async (place) => {
  if (isAdded(place)) {
    if (
      await modalStore.openConfirm(
        "이 장소를 일정에서 삭제하시겠습니까?",
        "장소 삭제",
        "confirm"
      )
    ) {
      const dayItems = tripStore.itinerary[selectedDay.value];
      const index = dayItems.findIndex((item) => item.id == place.id);
      if (index !== -1) {
        tripStore.removeItineraryItem(selectedDay.value, index);
      }
    }
  } else {
    addToPlan(place);
  }
};

const addToPlan = (place) => {
  const itemData = {
    placeId: String(place.id),
    place_name: place.place_name,
    address: place.address_name,
    lat: Number(place.y),
    lng: Number(place.x),
    category: place.category_group_name || place.category_name || "장소",
    order: (tripStore.itinerary[selectedDay.value] || []).length,
    addedAt: getKSTISOString(),
    addedBy: {
      username: authStore.user?.username || authStore.user?.id,
      nickname: authStore.user?.nickname,
    },
  };

  tripStore.addItineraryItem(selectedDay.value, itemData);

  modalStore.openAlert(
    `<b>${place.place_name}</b>이(가) <b>${selectedDay.value}</b>일차 일정에 추가되었습니다!`,
    "장소 추가",
    "info"
  );
};

const moveCamera = (lat, lng) => {
  if (!map.value || !lat || !lng) return;
  const moveLatLon = new kakao.maps.LatLng(lat, lng);
  map.value.panTo(moveLatLon);
};

defineExpose({
  moveCamera,
  focusOnItineraryPlace,
  focusOnSearchResult,
  focusOnRecommendedPlace,
  clearRecommendation,
});
</script>

<template>
  <div class="map-wrapper">
    <!-- Map Container -->
    <div ref="mapContainer" class="kakao-map"></div>

    <!-- Collaborative Cursors Overlay -->
    <CollaborativeCursors :map="map" v-if="map" />

    <!-- Search Overlay -->
    <div class="search-box glass-effect">
      <!-- CRT Shimmer Overlay -->
      <div class="crt-shimmer"></div>

      <!-- Decorative Retro Grabber -->
      <div class="retro-grabber"></div>

      <!-- Custom Day Selector Dropdown -->
      <div class="day-select-wrapper" @click="toggleDropdown">
        <div class="dropdown-trigger retro-font">
          <span class="day-badge">{{ selectedDay }}일차</span>
          <span class="dropdown-arrow" :class="{ rotated: isDropdownOpen }"
            >▾</span
          >
        </div>

        <transition name="fade">
          <ul
            v-if="isDropdownOpen"
            class="day-options-list custom-scroll retro-font"
          >
            <li
              v-for="opt in dayOptions"
              :key="opt.value"
              @click.stop="selectDay(opt.value)"
              :class="{ active: selectedDay === opt.value }"
            >
              {{ opt.label }}
            </li>
          </ul>
        </transition>
      </div>

      <div class="search-divider"></div>

      <input
        v-model="keyword"
        @keyup.enter="searchPlaces"
        placeholder="장소를 검색해서 일정에 담아보세요"
        class="search-input"
      />
      <button @click="searchPlaces" class="search-submit-btn">
        <SearchIcon size="20" />
      </button>
    </div>

    <!-- Redesigned Search Results List -->
    <transition name="slide-up">
      <div v-if="searchResults.length > 0" class="search-results shadow-retro">
        <div class="results-header">
          <div class="header-left retro-font">
            <span class="results-count">{{ filteredResults.length }}</span>
            <span class="header-text">검색 결과</span>
          </div>
          <button class="close-results-btn" @click="searchResults = []">
            <span>×</span>
          </button>
        </div>

        <!-- Category Filter Chips -->
        <div class="filter-bar custom-scroll">
          <button
            v-for="cat in categories"
            :key="cat.value"
            class="filter-chip retro-font"
            :class="{ active: selectedCategory === cat.value }"
            @click="selectedCategory = cat.value"
          >
            {{ cat.label }}
          </button>
        </div>

        <ul class="results-list custom-scroll">
          <li
            v-for="place in filteredResults"
            :key="place.id"
            class="result-card"
            @click="focusOnSearchResult(place)"
          >
            <div class="result-info">
              <h5 class="place-title retro-font">{{ place.place_name }}</h5>
              <p class="place-addr">{{ place.address_name }}</p>
            </div>
            <div class="result-actions">
              <button
                class="plan-toggle-btn"
                :class="{ 'is-added': isAdded(place) }"
                @click.stop="togglePlan(place)"
              >
                <template v-if="isAdded(place)">
                  <HeartBrokenIcon size="14" />
                  <span>취소</span>
                </template>
                <template v-else>
                  <HeartIcon size="14" fill="currentColor" />
                  <span>담기</span>
                </template>
              </button>
            </div>
          </li>
          <!-- Empty State Msg -->
          <li
            v-if="filteredResults.length === 0"
            class="no-results-msg retro-font"
          >
            선택한 카테고리에 장소가 없습니다.
          </li>
        </ul>
      </div>
    </transition>
  </div>
</template>

<style scoped>
/* 애니메이션 정의 */
@keyframes wobble {
  0% {
    transform: rotate(0deg);
  }
  25% {
    transform: rotate(-5deg);
  }
  50% {
    transform: rotate(5deg);
  }
  75% {
    transform: rotate(-5deg);
  }
  100% {
    transform: rotate(0deg);
  }
}

@keyframes shake {
  0% {
    transform: translateX(0);
  }
  25% {
    transform: translateX(-3px);
  }
  50% {
    transform: translateX(3px);
  }
  75% {
    transform: translateX(-3px);
  }
  100% {
    transform: translateX(0);
  }
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.map-wrapper {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.kakao-map {
  width: 100%;
  height: 100%;
}

/* Glassmorphism Effect */
.glass-effect {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}

/* --- Search Box (Retro Style) --- */
.search-box {
  position: absolute;
  top: 15px;
  left: 415px;
  width: 440px;
  height: 46px;
  display: flex;
  align-items: center;
  padding: 0 5px 0 5px;
  z-index: 1001;
  background: white;
  border: 1px solid #333;
  border-radius: 4px;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
  transition: all 0.2s ease;
  overflow: visible;
}

/* CRT Shimmer Effect */
.crt-shimmer {
  position: absolute;
  top: 0;
  left: -100%;
  width: 50%;
  height: 100%;
  background: linear-gradient(
    90deg,
    transparent,
    rgba(255, 255, 255, 0.2),
    transparent
  );
  transform: skewX(-25deg);
  pointer-events: none;
  animation: shimmer 8s infinite linear;
  z-index: 10;
}

@keyframes shimmer {
  0% {
    left: -100%;
  }
  20% {
    left: 200%;
  }
  100% {
    left: 200%;
  }
}

.search-tag {
  font-size: 9px;
  color: #888;
  letter-spacing: 1px;
  margin-right: 15px;
  font-weight: 800;
  opacity: 0.7;
}

.retro-grabber {
  width: 12px;
  height: 100%;
  background-image: repeating-linear-gradient(
    -45deg,
    #ddd,
    #ddd 2px,
    transparent 2px,
    transparent 4px
  );
  border-right: 1px solid #eee;
  margin-right: 12px;
  flex-shrink: 0;
}

.search-box:focus-within {
  border-color: #238db4;
  box-shadow: 6px 6px 0px rgba(35, 141, 180, 0.15);
  animation: focus-flicker 0.2s ease-in-out;
}

@keyframes focus-flicker {
  0% {
    opacity: 0.8;
    transform: scale(0.99);
  }
  50% {
    opacity: 1;
    transform: scale(1.01);
  }
  100% {
    opacity: 1;
    transform: scale(1);
  }
}

/* Day Selector */
.day-select-wrapper {
  position: relative;
  cursor: pointer;
  padding-right: 15px;
  flex-shrink: 0;
  height: 100%;
  display: flex;
  align-items: center;
}

.dropdown-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  user-select: none;
}

.day-badge {
  background: #f8f9fa;
  color: #333;
  font-weight: 800;
  font-size: 11px;
  padding: 4px 10px;
  border: 1px solid #333;
  border-radius: 4px;
  transition: all 0.2s;
}

.day-select-wrapper:hover .day-badge {
  background: #e1ebff;
}

.dropdown-arrow {
  color: #bbb;
  font-size: 11px;
  transition: transform 0.3s;
}

.dropdown-arrow.rotated {
  transform: rotate(180deg);
}

.day-options-list {
  position: absolute;
  top: 35px;
  left: -30px;
  width: 110px;
  background: white;
  border-radius: 4px;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.15);
  padding: 4px;
  list-style: none;
  z-index: 2000;
  max-height: 250px;
  overflow-y: auto;
  border: 1px solid #333;
  animation: slideInDown 0.2s ease-out;
}

@keyframes slideInDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.day-options-list li {
  padding: 8px 12px;
  font-size: 13px;
  text-align: left;
  border-radius: 2px;
  transition: all 0.1s;
  font-weight: 700;
  color: #333;
  margin-bottom: 2px;
  cursor: pointer;
}

.day-options-list li:hover {
  background: #f0f0f0;
}

.day-options-list li.active {
  background: #238db4;
  color: white;
}

.search-divider {
  width: 1px;
  height: 24px;
  background: #e0e0e0;
  margin-right: 15px;
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  border: none;
  background: transparent;
  outline: none;
  font-size: 15px;
  color: #333;
  font-weight: 500;
}

.search-input::placeholder {
  color: #bbb;
}

.search-submit-btn {
  width: 36px;
  height: 36px;
  border-radius: 4px;
  border: 1px solid #333;
  background: #ff8a00; /* Vibrant Orange Point */
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.15s;
  margin-left: 10px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.15);
}

.search-submit-btn:hover {
  background: #e67e00;
  transform: translate(-1px, -1px);
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.2);
  animation: button-pulse 0.4s ease-out;
}

@keyframes button-pulse {
  0% {
    transform: scale(1) translate(-1px, -1px);
  }
  50% {
    transform: scale(1.1) translate(-1px, -1px);
  }
  100% {
    transform: scale(1) translate(-1px, -1px);
  }
}

/* --- Search Results --- */
.search-results {
  position: absolute;
  top: 75px;
  left: 415px;
  width: 440px;
  max-height: 550px;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 6px;
  z-index: 1000;
  box-shadow: 6px 6px 0px rgba(0, 0, 0, 0.15);
  border: 1px solid #333;
  overflow: hidden;
  /* 가독성 확보를 위한 최소 높이 설정 */
  min-height: 100px;
}

.results-header {
  padding: 12px 18px;
  background: #f8f9fa;
  border-bottom: 1px solid #333;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.results-count {
  background: #238db4;
  color: white;
  font-size: 11px;
  font-weight: 800;
  padding: 1px 10px;
  border: 1px solid #1e7a9c;
  border-radius: 4px;
}

.header-text {
  font-weight: 700;
  font-size: 15px;
  color: #222;
}

.close-results-btn {
  background: white;
  border: 1px solid #333;
  width: 24px;
  height: 24px;
  border-radius: 4px;
  color: #333;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.1);
}

.close-results-btn:hover {
  background: #f0f0f0;
  transform: translate(-1px, -1px);
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.15);
}

.results-list {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
  margin: 0;
  list-style: none;
}

.result-card {
  display: flex;
  padding: 12px 15px;
  border-radius: 4px;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
  margin-bottom: 2px;
}

.result-card:hover {
  background: #f1f7f9;
  border-color: #238db444;
}

/* --- Filter Bar --- */
.filter-bar {
  display: flex;
  gap: 8px;
  padding: 10px 15px;
  background: #fdfdfd;
  border-bottom: 1px solid #eee;
  overflow-x: auto;
  white-space: nowrap;
  -ms-overflow-style: none; /* IE and Edge */
  scrollbar-width: none; /* Firefox */
  flex-shrink: 0;
}
.filter-bar::-webkit-scrollbar {
  display: none; /* Chrome, Safari, Opera */
}

.filter-chip {
  padding: 5px 12px;
  background: #f1f3f5;
  border: 1px solid #dee2e6;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
  color: #495057;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
}

.filter-chip:hover {
  background: #e9ecef;
  border-color: #ced4da;
}

.filter-chip.active {
  background: #238db4;
  color: white;
  border-color: #1e7a9c;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
  /* 텍스트 굵기 변경으로 인한 크기 뒤틀림 방지 */
  outline: 1px solid #1e7a9c;
}

.result-info {
  flex: 1;
  padding-right: 20px;
}

.place-title {
  margin: 0 0 6px 0;
  font-size: 15px;
  font-weight: 700;
  color: #222;
  line-height: 1.4;
}

.place-addr {
  margin: 0;
  font-size: 12px;
  color: #888;
  line-height: 1.4;
}

/* Plan Toggle Button */
.plan-toggle-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 6px 14px;
  border-radius: 4px;
  border: 1px solid #333;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.15s;
  background: white;
  color: #333;
  min-width: 75px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.plan-toggle-btn:hover {
  transform: translate(-1px, -1px);
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.15);
  background: #238db4;
  color: white;
  border-color: #333;
}

.plan-toggle-btn.is-added {
  background: #fff8f8;
  color: #ff5252;
}

.plan-toggle-btn.is-added:hover {
  background: #ff5252;
  color: white;
}

/* Animations */
.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.4s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}

.slide-up-enter-from,
.slide-up-leave-to {
  transform: translateY(30px);
  opacity: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* Scrollbar */
.custom-scroll::-webkit-scrollbar {
  width: 6px;
}

.custom-scroll::-webkit-scrollbar-thumb {
  background: #e0e0e0;
  border-radius: 10px;
}

.custom-scroll::-webkit-scrollbar-thumb:hover {
  background: #ccc;
}

.custom-scroll::-webkit-scrollbar-track {
  background: transparent;
}

.no-results-msg {
  padding: 40px 20px;
  text-align: center;
  color: #888;
  font-size: 13px;
}
</style>
```
