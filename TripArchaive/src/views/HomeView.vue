<script setup>
import { ref, computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useUserStore } from "@/stores/userStore";
import { useMapStore } from "@/stores/mapStore";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { sortByDateDesc } from "@/utils";
import { storeToRefs } from "pinia";

import PageLayout from "@/layouts/PageLayout.vue";
import BgmPlayer from "@/components/home/BgmPlayer.vue";
import MiniRoom from "@/components/home/MiniRoom.vue";
import RetroSkeleton from "@/components/common/RetroSkeleton.vue";

import defaultProfile from "@/assets/default-profile.svg";

import { tripApi } from "@/api/tripApi";

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const mapStore = useMapStore();

const myTripList = ref([]);
const isDataLoading = ref(true);
const {
  globalReviews,
  myTourismList,
  recentRegions,
  topRegionsData,
  regionColors,
  likedReviews,
} = storeToRefs(mapStore);

// --- Data Fetching & Computed Stats ---

// 1. My Reviews & Images
const myReviews = computed(() => {
  const userId = String(route.params.userId);
  // Filter globalReviews by the home owner's ID
  const reviews = globalReviews.value.filter(
    (r) => String(r.userId) === userId || String(r.username) === userId
  );
  return sortByDateDesc(reviews);
});

const myReviewImages = computed(() => {
  const images = [];
  myReviews.value.forEach((r) => {
    if (r.images && r.images.length > 0) {
      r.images.forEach((img) => images.push(img));
    } else if (r.image) {
      images.push(r.image);
    }
  });
  return images;
});

// Photo Story: Top 3 recent images
const photoStoryImages = computed(() => {
  return myReviewImages.value.slice(0, 3);
});

// 2. 최근 소식 (Updated News) 로직 - 좋아요, 최근 리뷰, 지도 활동 등 조합
const updatedNews = computed(() => {
  const news = [];

  // 1. 최근 좋아요 표시한 게시글 (최우선, 최대 2개)
  if (likedReviews.value && likedReviews.value.length > 0) {
    likedReviews.value.slice(0, 2).forEach((latestLike) => {
      news.push({
        category: "좋아요",
        text: `${latestLike.nickname || "누군가"}님의 리뷰를 찜했습니다.`,
        type: "like",
      });
    });
  }

  // 2. 내가 최근 작성한 리뷰
  if (myReviews.value.length > 0) {
    const latestMine = myReviews.value[0];
    news.push({
      category: "리뷰",
      text: `[내글] ${latestMine.region} 여행 후기를 남겼습니다.`,
      type: "review",
    });
  }

  // 3. 최근 색칠 활동 (지도)
  if (recentRegions.value && recentRegions.value.length > 0) {
    const latest = recentRegions.value[0];
    const regionName =
      latest.city && latest.city !== latest.province
        ? `${latest.province} ${latest.city}`
        : latest.province;
    news.push({
      category: "지도",
      text: `${regionName} 색칠 완료!`,
      type: "coloring",
    });
  }

  // 4. 새로운 여행 계획
  if (myTripList.value && myTripList.value.length > 0) {
    const latestTrip = myTripList.value[myTripList.value.length - 1];
    news.push({
      category: "일정",
      text: `${latestTrip.title} 계획 시작!`,
      type: "plan",
    });
  }

  // 부족하면 인기 트렌드로 보충 (최대 4개까지 채움)
  if (news.length < 5 && topRegionsData.value.length > 0) {
    const top = topRegionsData.value[0];
    news.push({
      category: "관광지",
      text: `[추천] 지금 ${top.province} ${top.city || ""}가 인기예요!`,
      type: "trend",
    });
  }

  // 그래도 5개가 안 되면 공지 하나만 추가
  if (news.length < 5) {
    news.push({
      category: "공지",
      text: "새로운 일정을 등록하고 리뷰를 남겨보세요!",
      type: "notice",
    });
  }

  return news.slice(0, 5);
});

// 3. 인기 지역 TOP 5 (TRENDING)
const trendingRegions = computed(() => {
  return topRegionsData.value.slice(0, 5).map((r, idx) => ({
    rank: idx + 1,
    name:
      r.city && r.city !== r.province ? `${r.province} ${r.city}` : r.province,
    count: r.visitCount || 0,
  }));
});

// 3. Stats & "N" Badge Logic
const isWithin24Hours = (dateString) => {
  if (!dateString) return false;
  const now = new Date();
  const date = new Date(dateString);
  const diffInHours = (now - date) / (1000 * 60 * 60);
  return diffInHours <= 24;
};

const stats = computed(() => {
  const latestTrip = myTripList.value[myTripList.value.length - 1];
  const latestReview = myReviews.value[0];
  const latestColor = recentRegions.value[0];

  return {
    diary: myTripList.value.length,
    isDiaryNew: latestTrip
      ? isWithin24Hours(latestTrip.updatedAt || latestTrip.createdAt)
      : false,
    photo: myReviews.value.length,
    isPhotoNew: latestReview
      ? isWithin24Hours(latestReview.createdAt || latestReview.date)
      : false,
    gallery: Object.keys(regionColors.value).length,
    isGalleryNew: latestColor ? isWithin24Hours(latestColor.coloredAt) : false,
  };
});

// 4. Random Attraction Recommendation
const attractionRegions = [
  "강남구",
  "도봉구",
  "해운대구",
  "수성구",
  "유성구",
  "제주시",
  "종로구",
  "송파구",
];
const randomAttractionRegion = ref(
  attractionRegions[Math.floor(Math.random() * attractionRegions.length)]
);

// --- Navigation ---
const handleNewsClick = (type) => {
  switch (type) {
    case "coloring":
    case "map":
    case "notice":
    case "trend":
    case "attraction":
      goToMap();
      break;
    case "plan":
      goToPlans();
      break;
    case "review":
    case "photo":
    case "like":
      goToReviews();
      break;
  }
};

const goToReviews = () =>
  router.push({ path: `/home/${route.params.userId}/reviews` });
const goToPlans = () =>
  router.push({ path: `/home/${route.params.userId}/plans` });
const goToMap = () => router.push({ path: `/home/${route.params.userId}/map` });
const goToAttractions = () =>
  router.push({ path: `/home/${route.params.userId}/attractions` });

// Profile Image Logic
const profileImage = computed(() => {
  return userStore.profileImage || defaultProfile;
});

onMounted(async () => {
  isDataLoading.value = true;
  // Ensure data is fresh
  await Promise.all([
    mapStore.fetchMapRegions(),
    mapStore.fetchRecentRegions(),
    mapStore.fetchTopRegions(),
    mapStore.fetchReviews(), // 좋아요 및 리뷰 내역을 위해 호출
  ]);

  // Fetch Trip plans locally
  try {
    const params = { page: 1, size: 5, status: "all" }; // Fetch small number for Home
    const response = await tripApi.getMyTrips(params);
    if (response.data && response.data.trips) {
      myTripList.value = response.data.trips;
    }
  } catch (error) {
    console.error("Failed to fetch trips for Home:", error);
  } finally {
    isDataLoading.value = false;
  }
});
</script>

<template>
  <PageLayout>
    <div class="home-content">
      <!-- Top Row: 3-Column Layout -->
      <div class="content-row top-sections">
        <!-- 1. 최신 소식 (Updated News) -->
        <section class="cy-section news-section">
          <h3 class="section-title retro-font">
            Updated news
            <span class="cy-subtitle">TODAY STORY</span>
          </h3>
          <div v-if="isDataLoading" class="skeleton-container">
            <RetroSkeleton
              v-for="i in 5"
              :key="i"
              height="25px"
              style="margin-bottom: 8px"
            />
          </div>
          <ul v-else class="news-list">
            <li
              v-for="(item, index) in updatedNews"
              :key="index"
              class="news-item"
              :class="{ 'no-click': item.type === 'notice' }"
              @click="item.type !== 'notice' && handleNewsClick(item.type)"
            >
              <span class="news-category" :class="item.type"
                >[{{ item.category }}]</span
              >
              <span class="news-text">{{ item.text }}</span>
            </li>
          </ul>
        </section>

        <!-- 2. 실시간 인기 여행지 (Hot Regions/Trending) -->
        <section class="cy-section trending-section">
          <h3 class="section-title retro-font">
            Trending hot
            <span class="cy-subtitle">REALTIME</span>
          </h3>
          <div v-if="isDataLoading" class="skeleton-container">
            <RetroSkeleton
              v-for="i in 5"
              :key="i"
              height="28px"
              style="margin-bottom: 6px"
            />
          </div>
          <ul v-else class="trending-list">
            <li
              v-for="region in trendingRegions"
              :key="region.rank"
              class="trending-item"
              @click="goToMap"
            >
              <span class="rank-badge retro-font">{{ region.rank }}</span>
              <span class="region-name">{{ region.name }}</span>
              <span class="visit-count">{{ region.count }}회</span>
            </li>
          </ul>
        </section>

        <!-- 3. BGM + Stats Section -->
        <section class="cy-section stats-section">
          <!-- BGM Player UI -->
          <BgmPlayer />

          <table class="stats-table">
            <tr>
              <td class="stat-label">여행계획</td>
              <td class="stat-count clickable" @click="goToPlans">
                {{ stats.diary }}
                <span class="new-icon" v-if="stats.isDiaryNew">N</span>
              </td>
            </tr>
            <tr>
              <td class="stat-label">여행기록</td>
              <td class="stat-count clickable" @click="goToReviews">
                {{ stats.photo }}
                <span class="new-icon" v-if="stats.isPhotoNew">N</span>
              </td>
            </tr>
            <tr>
              <td class="stat-label">지도</td>
              <td class="stat-count clickable" @click="goToMap">
                {{ stats.gallery }}
                <span class="new-icon" v-if="stats.isGalleryNew">N</span>
              </td>
            </tr>
            <tr>
              <td class="stat-label border-bottom">관광지</td>
              <td
                class="stat-count border-bottom clickable recommend-text"
                @click="goToAttractions"
              >
                {{ randomAttractionRegion }} 추천
              </td>
            </tr>
          </table>
        </section>
      </div>

      <!-- 3. Photo Story Section (From Reference) -->
      <section
        class="cy-section photo-story-section"
        v-if="photoStoryImages.length > 0"
      >
        <h3 class="section-title retro-font">Photo story</h3>
        <div class="photo-grid">
          <div
            v-for="(img, idx) in photoStoryImages"
            :key="idx"
            class="photo-item"
            @click="goToReviews"
          >
            <img :src="img" alt="My Photo" />
          </div>
        </div>
      </section>

      <!-- 4. Miniroom Section -->
      <MiniRoom :profile-image="profileImage" :my-images="myReviewImages" />
    </div>
  </PageLayout>
</template>

<style scoped>
.home-content {
  display: flex;
  flex-direction: column;
  gap: 15px;
  padding: 10px;
}

/* --- 섹션 공통 --- */
.cy-section {
  padding: 0;
  margin-bottom: 5px;
}

.section-title {
  font-size: 15px; /* Increased for premium retro look */
  color: var(--cy-blue-light);
  font-weight: bold;
  margin: 0 0 10px 0;
  display: flex;
  align-items: center;
}

.cy-subtitle {
  font-size: 10px;
  color: var(--cy-text-light);
  font-weight: normal;
  margin-left: 6px;
  text-transform: uppercase;
}

/* --- Top Row (News + Stats) --- */
.content-row {
  display: flex;
  gap: 20px;
}

.news-section {
  flex: 1.2;
}

.trending-section {
  flex: 1.2;
  border-left: 1px dashed var(--cy-border-light);
  border-right: 1px dashed var(--cy-border-light);
  padding: 0 15px;
}

.stats-section {
  flex: 1;
  padding-left: 5px;
}

/* --- News List --- */
.news-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.news-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0;
  font-size: 12px;
  border-bottom: 1px dotted var(--cy-grey);
}

.news-category {
  display: inline-block;
  padding: 1px 4px;
  color: white;
  border-radius: 2px;
  font-size: 11px;
  min-width: 50px;
  text-align: center;
}

.news-category.like {
  background-color: var(--cy-red);
}
.news-category.coloring {
  background-color: var(--cy-green);
}
.news-category.plan {
  background-color: var(--cy-blue-light);
}
.news-category.trend {
  background-color: var(--cy-orange);
}
.news-category.review {
  background-color: #6c5ce7;
}
.news-category.notice {
  background-color: #a3a3a3;
}

.news-text {
  color: var(--cy-text-dark);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.news-item:hover .news-text {
  text-decoration: underline;
  cursor: pointer;
  color: var(--cy-blue-light);
}

.news-item.no-click {
  cursor: default !important;
}
.news-item.no-click:hover .news-text {
  text-decoration: none !important;
  color: var(--cy-text-dark) !important;
  cursor: default !important;
}

/* --- Trending List --- */
.trending-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.trending-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 0;
  font-size: 12px;
  border-bottom: 1px dotted var(--cy-grey);
  cursor: pointer;
}

.trending-item:hover {
  background-color: #f9f9f9;
}

.rank-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  background-color: var(--cy-blue-light);
  color: white;
  border-radius: 4px;
  font-size: 11px;
}

.region-name {
  flex: 1;
  color: var(--cy-text-dark);
}

.visit-count {
  font-size: 10px;
  color: var(--cy-text-light);
}

.recommend-text {
  font-size: 10px !important;
  color: var(--cy-blue-light) !important;
}

/* --- BGM Player styles moved to BgmPlayer.vue --- */

/* --- Stats Table --- */
.stats-header {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 8px;
  font-size: 11px;
}

.header-title {
  color: var(--cy-blue-light);
  font-weight: bold;
}
.header-title::before {
  content: "💿";
  margin-right: 3px;
}
.header-song {
  color: var(--cy-text-light);
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.header-status {
  color: var(--cy-red);
  font-size: 10px;
  animation: blink 2s infinite;
}

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

.stats-table {
  width: 100%;
  border-collapse: collapse;
  border: 1px solid var(--cy-border-light);
  background: white;
}

.stats-table td {
  padding: 6px 8px;
  font-size: 11px;
  color: var(--cy-text-dark);
}

.stat-label {
  background-color: var(--cy-grey);
  color: var(--cy-blue-light);
  font-weight: bold;
  width: 30%;
}

.stat-count {
  text-align: right;
  font-weight: bold;
  color: var(--cy-text-black);
}

.clickable {
  cursor: pointer;
}
.clickable:hover {
  text-decoration: underline;
  color: var(--cy-blue-light);
}

.border-left {
  border-left: 1px dashed var(--cy-border-light);
}
.border-bottom {
  border-bottom: 1px dashed var(--cy-border-light);
}

.new-icon {
  display: inline-block;
  background-color: var(--cy-red);
  color: white;
  font-size: 9px;
  padding: 0 3px;
  border-radius: 2px;
  margin-left: 4px;
}

.news-item-link {
  display: flex;
  align-items: center;
  gap: 8px;
  text-decoration: none;
  width: 100%;
}

.news-item:hover {
  background-color: #f9f9f9;
}

/* --- Photo Story --- */
.photo-story-section {
  margin-top: 10px;
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.photo-item {
  aspect-ratio: 1 / 1;
  border: 1px solid var(--cy-border-light);
  padding: 4px;
  background: white;
  cursor: pointer;
  transition: transform 0.2s;
}

.photo-item:hover {
  transform: translateY(-2px);
  border-color: #4a90e2;
}

.photo-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* --- Miniroom styles moved to MiniRoom.vue --- */

/* Responsiveness */
@media (max-width: 600px) {
  .content-row {
    flex-direction: column;
  }
}
</style>
