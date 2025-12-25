<script setup>
import { ref, onMounted, watch } from "vue";
import { tourismApi } from "@/api/tourismApi";
import { useModalStore } from "@/stores/modalStore";
import PageLayout from "@/layouts/PageLayout.vue";
import noImage from "@/assets/no-image-pixel.svg";

// 상태 (State)
const modalStore = useModalStore();
const areas = ref([]);
const sigungus = ref([]);
const searchResults = ref([]);
const totalCount = ref(0);
const currentPage = ref(1);
const isLoading = ref(false);
const map = ref(null);
const markers = ref([]);
const infowindows = ref([]);

// 검색 파라미터 (Search Params)
const selectedArea = ref("");
const selectedSigungu = ref("");
const selectedContentType = ref("");
const selectedSort = ref("C"); // 기본값: 등록일순 (Registration Date)

const contentTypes = [
  { value: "12", label: "관광지" },
  { value: "14", label: "문화시설" },
  { value: "15", label: "축제공연행사" },
  { value: "25", label: "여행코스" },
  { value: "28", label: "레포츠" },
  { value: "32", label: "숙박" },
  { value: "38", label: "쇼핑" },
  { value: "39", label: "음식점" },
];

// 지도 초기화 (Map Initialization)
const initMap = () => {
  const container = document.getElementById("map");
  const options = {
    center: new kakao.maps.LatLng(37.566826, 126.9786567),
    level: 8,
  };
  map.value = new kakao.maps.Map(container, options);
};

onMounted(() => {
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
  loadAreas();
});

// 지도 마커 업데이트 (Update Map Markers)
const updateMap = (spots) => {
  // 기존 마커 제거
  markers.value.forEach((marker) => marker.setMap(null));
  markers.value = [];
  infowindows.value.forEach((iw) => iw.close());
  infowindows.value = [];

  const bounds = new kakao.maps.LatLngBounds();
  let hasValidCoords = false;

  spots.forEach((spot) => {
    // 좌표 유효성 검사 (한국 범위 대략적 체크: 위도 33~43, 경도 124~132)
    // 0,0 좌표가 들어오는 경우 상하이 부근이나 바다로 튀는 문제 방지
    const lat = parseFloat(spot.mapy);
    const lng = parseFloat(spot.mapx);

    if (lat >= 33 && lat <= 43 && lng >= 124 && lng <= 132) {
      const coords = new kakao.maps.LatLng(lat, lng);
      bounds.extend(coords);
      hasValidCoords = true;

      const marker = new kakao.maps.Marker({
        map: map.value,
        position: coords,
      });
      markers.value.push(marker);

      // 인포윈도우 (InfoWindow)
      const iwContent = `<div style="padding:5px; color:black;">${spot.title}</div>`;
      const infowindow = new kakao.maps.InfoWindow({
        content: iwContent,
      });
      infowindows.value.push(infowindow);

      kakao.maps.event.addListener(marker, "mouseover", () =>
        infowindow.open(map.value, marker)
      );
      kakao.maps.event.addListener(marker, "mouseout", () =>
        infowindow.close()
      );
    }
  });

  if (hasValidCoords) {
    map.value.setBounds(bounds);
  }
};

// 지역 목록 로드 (Fetch Areas)
const loadAreas = async () => {
  try {
    areas.value = await tourismApi.getAreaCodes();
  } catch (error) {
    console.error("지역 목록 로드 실패:", error);
  }
};

// 시군구 목록 로드 (Fetch Sigungus)
const loadSigungus = async () => {
  if (!selectedArea.value) {
    sigungus.value = [];
    selectedSigungu.value = "";
    return;
  }
  try {
    sigungus.value = await tourismApi.getAreaCodes(selectedArea.value);
  } catch (error) {
    console.error("시군구 목록 로드 실패:", error);
  }
};

// 검색 (Search)
const searchAttractions = async (page = 1) => {
  if (!selectedArea.value) {
    await modalStore.openAlert("지역을 선택해주세요.", "지역 선택", "warning");
    return;
  }

  isLoading.value = true;
  currentPage.value = page;

  const params = {
    areaCode: selectedArea.value,
    sigunguCode: selectedSigungu.value,
    contentTypeId: selectedContentType.value,
    arrange: "C", // 항상 등록일순으로 먼저 가져옴
    numOfRows: 9,
  };

  try {
    const { items, totalCount: count } = await tourismApi.getAreaBasedList(
      params,
      page
    );
    let spots = items;

    // 클라이언트 측 정렬 (Client-side sorting)
    if (spots.length > 0) {
      if (selectedSort.value === "A") {
        spots.sort((a, b) => a.title.localeCompare(b.title));
      } else if (selectedSort.value === "B") {
        spots.sort((a, b) => (b.modifiedtime || 0) - (a.modifiedtime || 0));
      }
    }

    searchResults.value = spots;
    totalCount.value = count;
    updateMap(spots);
  } catch (error) {
    console.error("검색 실패:", error);
    await modalStore.openAlert(
      "검색 중 오류가 발생했습니다.",
      "검색 오류",
      "error"
    );
  } finally {
    isLoading.value = false;
  }
};

const panToSpot = (spot) => {
  if (spot.mapx && spot.mapy && map.value) {
    const moveLatLon = new kakao.maps.LatLng(spot.mapy, spot.mapx);
    map.value.panTo(moveLatLon);
  }
};

// 페이지네이션 (Pagination)
const totalPages = ref(0);
watch(totalCount, (newCount) => {
  totalPages.value = Math.ceil(newCount / 10);
});

const changePage = (page) => {
  if (page >= 1 && page <= totalPages.value) {
    searchAttractions(page);
  }
};
</script>

<template>
  <PageLayout>
    <div class="attraction-container">
      <!-- Search Form -->
      <div class="search-form">
        <div class="form-group">
          <label class="retro-font">지역 선택</label>
          <select
            v-model="selectedArea"
            @change="loadSigungus"
            class="form-select"
          >
            <option value="">지역 선택</option>
            <option v-for="area in areas" :key="area.code" :value="area.code">
              {{ area.name }}
            </option>
          </select>
        </div>

        <div class="form-group">
          <label class="retro-font">시군구 선택</label>
          <select
            v-model="selectedSigungu"
            :disabled="!selectedArea"
            class="form-select"
          >
            <option value="">시군구 선택</option>
            <option
              v-for="sigungu in sigungus"
              :key="sigungu.code"
              :value="sigungu.code"
            >
              {{ sigungu.name }}
            </option>
          </select>
        </div>

        <div class="form-group">
          <label class="retro-font">컨텐츠 타입</label>
          <select v-model="selectedContentType" class="form-select">
            <option value="">전체</option>
            <option
              v-for="type in contentTypes"
              :key="type.value"
              :value="type.value"
            >
              {{ type.label }}
            </option>
          </select>
        </div>

        <div class="form-group">
          <button @click="searchAttractions(1)" class="search-btn">
            <i class="fas fa-search"></i> 검색
          </button>
        </div>
      </div>

      <!-- Map -->
      <div class="map-wrapper">
        <div id="map" class="kakao-map"></div>
      </div>

      <!-- Results -->
      <div class="results-section">
        <div v-if="isLoading" class="loading">
          <div class="spinner"></div>
          <p>검색 중...</p>
        </div>

        <div v-else-if="searchResults.length > 0" class="results-grid">
          <div
            v-for="spot in searchResults"
            :key="spot.contentid"
            class="result-card"
            @click="panToSpot(spot)"
          >
            <img
              :src="spot.firstimage || noImage"
              :alt="spot.title"
              class="spot-image"
              @error="$event.target.src = noImage"
            />
            <div class="spot-info">
              <h3 class="retro-font">{{ spot.title }}</h3>
              <p class="address">
                <i class="fas fa-map-marker-alt"></i>
                {{ spot.addr1 || "주소 정보 없음" }}
              </p>
            </div>
          </div>
        </div>

        <div v-else class="no-results">
          <p>검색 결과가 없습니다.</p>
        </div>

        <!-- Pagination -->
        <div v-if="totalPages > 1" class="pagination">
          <button
            :disabled="currentPage === 1"
            @click="changePage(currentPage - 1)"
            class="page-btn"
          >
            이전
          </button>
          <span class="page-info">{{ currentPage }} / {{ totalPages }}</span>
          <button
            :disabled="currentPage === totalPages"
            @click="changePage(currentPage + 1)"
            class="page-btn"
          >
            다음
          </button>
        </div>
      </div>
    </div>
  </PageLayout>
</template>

<style scoped>
.attraction-container {
  max-width: 100%;
  margin: 0 auto;
  box-sizing: border-box;
}

.page-title {
  text-align: center;
  color: var(--cy-text-black);
  margin-bottom: 30px;
}

.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  background-color: var(--cy-grey);
  padding: 20px;
  border-radius: 10px;
  margin-bottom: 20px;
  align-items: flex-end;
  justify-content: center;
  box-sizing: border-box;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.form-group label {
  font-size: 14px;
  font-weight: bold;
  color: var(--cy-text-dark);
}

.form-select {
  padding: 8px 12px;
  border: 1px solid var(--cy-border-light);
  border-radius: 5px;
  min-width: 150px;
  font-family: "Noto Sans KR", sans-serif;
}

.search-btn {
  padding: 8px 20px;
  background-color: var(--cy-blue);
  color: white;
  border: none;
  border-radius: 5px;
  cursor: pointer;
  font-weight: bold;
  height: 38px;
}

.search-btn:hover {
  background-color: var(--cy-blue-light);
}

.map-wrapper {
  width: 100%;
  height: 400px;
  margin-bottom: 30px;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--cy-border-light);
  box-sizing: border-box;
}

.kakao-map {
  width: 100%;
  height: 100%;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 20px;
  box-sizing: border-box;
}

.result-card {
  background: white;
  border: 1px solid var(--cy-grey);
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.result-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1);
}

.spot-image {
  width: 100%;
  height: 180px;
  object-fit: cover;
}

.spot-info {
  padding: 15px;
}

.spot-info h3 {
  margin: 0 0 10px 0;
  font-size: 16px;
  color: var(--cy-text-black);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.address {
  font-size: 13px;
  color: var(--cy-text-light);
  margin: 0;
  display: flex;
  align-items: center;
  gap: 5px;
}

.loading,
.no-results {
  text-align: center;
  padding: 50px;
  color: var(--cy-text-light);
}

.spinner {
  border: 4px solid var(--cy-grey);
  border-top: 4px solid var(--cy-blue);
  border-radius: 50%;
  width: 40px;
  height: 40px;
  animation: spin 1s linear infinite;
  margin: 0 auto 15px;
}

@keyframes spin {
  0% {
    transform: rotate(0deg);
  }
  100% {
    transform: rotate(360deg);
  }
}

.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 15px;
  margin-top: 30px;
}

.page-btn {
  padding: 5px 15px;
  border: 1px solid var(--cy-border-light);
  background-color: white;
  border-radius: 4px;
  cursor: pointer;
}

.page-btn:disabled {
  background-color: var(--cy-grey);
  cursor: not-allowed;
  color: var(--cy-border-medium);
}

.page-info {
  font-weight: bold;
  color: var(--cy-text-dark);
}
</style>
