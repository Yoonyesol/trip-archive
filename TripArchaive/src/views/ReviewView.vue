<script setup>
import { ref, computed, onMounted, watch } from "vue";
import { useRoute } from "vue-router";
import PageLayout from "@/layouts/PageLayout.vue";
import ReviewDetailModal from "@/components/reviews/ReviewDetailModal.vue";
import UnifiedReviewModal from "@/components/reviews/UnifiedReviewModal.vue";
import IconEdit from "@/assets/icons/IconEdit.vue";
import IconDelete from "@/assets/icons/IconDelete.vue";
import StarIcon from "@/assets/icons/StarIcon.vue";
import IconHeart from "@/assets/icons/IconHeart.vue";
import IconHeartOutline from "@/assets/icons/IconHeartOutline.vue";
import IconComment from "@/assets/icons/IconComment.vue";
import IconLock from "@/assets/icons/IconLock.vue";
import PrimaryButton from "@/components/common/PrimaryButton.vue";
import RetroSkeleton from "@/components/common/RetroSkeleton.vue";
import { useMapStore } from "../stores/mapStore";
import { useModalStore } from "../stores/modalStore";
import { storeToRefs } from "pinia";
import { REVIEW_SCOPE, REVIEW_SORT } from "@/constants/review";
import { toDateString } from "@/utils/dateUtils";
import noImage from "@/assets/no-image-pixel.svg";
import { PROVINCE_NAMES, PROVINCES_LIST } from "../constants/mapConstants";
import GradientBadge from "@/components/common/GradientBadge.vue";

const mapStore = useMapStore();
const modalStore = useModalStore();
const {
  currentScope,
  currentSort,
  currentProvince,
  currentCity,
  currentPage,
  totalPages,
  globalReviews,
} = storeToRefs(mapStore);

const route = useRoute();

// 시/도 목록
const provinces = PROVINCES_LIST;

// 선택된 시/도에 따른 시/군/구 목록
const cities = computed(() => {
  if (currentProvince.value === "전체") return ["전체"];

  const relevantRegions = [
    ...mapStore.visitedRegions.map((r) => r.full),
    ...globalReviews.value.map((r) => r.region),
  ];

  const citySet = new Set(["전체"]);
  relevantRegions.forEach((fullRegion) => {
    const parts = fullRegion.split(" ");
    const prov = parts[0];
    const city = parts.length > 1 ? parts[1] : null;

    if (prov) {
      // 정규화 비교 (강원도 == 강원특별자치도)
      const currentNorm =
        PROVINCE_NAMES[currentProvince.value] || currentProvince.value;
      const targetNorm = PROVINCE_NAMES[prov] || prov;

      if (currentNorm === targetNorm) {
        if (city) citySet.add(city);
      }
    }
  });

  const sortedCities = Array.from(citySet)
    .filter((c) => c !== "전체")
    .sort();
  return ["전체", ...sortedCities];
});

// --- 작성 모달 상태 ---
const showWriteModal = ref(false);
const isEditing = ref(false);
const editingId = ref(null);

// --- 상세 모달 상태 ---
const showDetailModal = ref(false);
const selectedReview = ref(null);
const writeForm = ref({
  region: "",
  content: "",
  date: new Date().toISOString().split("T")[0],
  isPublic: true,
  image: null,
});

// --- 초기화 ---
onMounted(() => {
  // 리뷰 데이터 로드 (초기 필터 적용)
  mapStore.fetchReviews();

  // 쿼리 파라미터 처리
  const { region, action } = route.query;

  if (region) {
    const parts = region.split(" ");
    const prov = parts[0];
    const city = parts.length > 1 ? parts[1] : null;

    if (provinces.includes(prov)) {
      mapStore.setFilter(
        currentScope.value,
        prov,
        city || "전체",
        currentSort.value
      );
    } else {
      const found = mapStore.visitedRegions.find((r) => r.full === region);
      if (found) {
        mapStore.setFilter(
          currentScope.value,
          found.province,
          found.city,
          currentSort.value
        );
      }
    }
  }

  if (action === "write") {
    openWriteModal(region);
  }
});

// 필터 변경 감지 및 스토어 업데이트
watch([currentScope, currentProvince, currentCity, currentSort], () => {
  mapStore.setFilter(
    currentScope.value,
    currentProvince.value,
    currentCity.value,
    currentSort.value
  );
});

// --- 렌더링용 데이터 ---
const paginatedReviews = computed(() => {
  return globalReviews.value.map((r) => ({
    ...r,
    image: r.images && r.images.length > 0 ? r.images[0] : r.image,
    // 가시성 아이콘 표시 여부 (PRIVATE or TEAM)
    showLock: r.visibility === "PRIVATE" || r.visibility === "TEAM",
  }));
});

const openWriteModal = (preselectedRegion = null) => {
  isEditing.value = false;
  editingId.value = null;

  // 지역이 전달되면 설정, 아니면 현재 필터가 구체적일 경우 사용
  let initialRegion = "";
  if (preselectedRegion) {
    // 방문한 지역 중 하나와 일치하는지 확인
    const match = mapStore.visitedRegions.find(
      (r) => r.full === preselectedRegion || r.city === preselectedRegion
    );
    if (match) initialRegion = match.full;
  } else if (currentProvince.value !== "전체" && currentCity.value !== "전체") {
    // 전체 지역 이름 구성 시도
    const candidate = `${currentProvince.value} ${currentCity.value}`;
    const match = mapStore.visitedRegions.find((r) => r.full === candidate);
    if (match) initialRegion = match.full;
  }

  writeForm.value = {
    region: initialRegion,
    content: "",
    date: new Date().toISOString().split("T")[0],
    isPublic: true,
    image: null,
  };

  showWriteModal.value = true;
};

const editReview = (review) => {
  isEditing.value = true;
  // ID 폴백 강화: reviewId가 없으면 id 사용
  editingId.value = review.reviewId || review.id;

  writeForm.value = {
    region: review.region,
    placeName: review.placeName,
    content: review.content,
    startDate: toDateString(review.startDate || review.date),
    endDate: toDateString(review.endDate || review.date),
    // 우선순위: review.visibility > review.scope > isPublic 변환
    visibility:
      review.visibility ||
      review.scope ||
      (review.isPublic ? "PUBLIC" : "PRIVATE"),
    tripId: review.tripId,
    images: review.images || (review.image ? [review.image] : []),
  };
  showWriteModal.value = true;
};

const closeWriteModal = () => {
  showWriteModal.value = false;
};

const handleReviewSaved = () => {
  closeWriteModal();
  currentPage.value = 1;
};

const handleDetailEdit = (review) => {
  closeReviewDetail();
  editReview(review);
};

const handleDetailDelete = async (review) => {
  if (
    await modalStore.openConfirm(
      "정말로 삭제하시겠습니까? (이 작업은 되돌릴 수 없습니다)",
      "리뷰 삭제",
      "confirm"
    )
  ) {
    await mapStore.deleteReview(review.region, review.reviewId || review.id);
    closeReviewDetail();
  }
};

const openReviewDetail = async (review) => {
  // 1. 빠른 응답을 위해 기존 데이터로 먼저 열기
  selectedReview.value = review;
  showDetailModal.value = true;

  // 2. 상세 데이터 가져오기 (댓글, 좋아요 등)
  const targetId = review.reviewId || review.id;
  const detail = await mapStore.fetchReviewDetail(targetId);
  if (detail) {
    // ID 정규화 (백엔드는 reviewId, 프론트는 id 사용)
    if (!detail.id && detail.reviewId) {
      detail.id = detail.reviewId;
    }

    // 상세 데이터로 업데이트
    selectedReview.value = detail;

    // 좋아요 상태 동기화 (스토어)
    if (detail.isLiked) {
      mapStore.likedReviewIds.add(detail.id); // Use normalized id
    }
  }
};

const closeReviewDetail = () => {
  showDetailModal.value = false;
};

const deleteReview = async (review) => {
  if (
    await modalStore.openConfirm(
      "정말로 삭제하시겠습니까?",
      "리뷰 삭제",
      "confirm"
    )
  ) {
    await mapStore.deleteReview(review.region, review.reviewId || review.id);
  }
};

const toggleLike = async (review) => {
  await mapStore.toggleLike(review.reviewId || review.id);
};

const formatContent = (content) => {
  if (!content) return "";
  return content.length > 30 ? content.substring(0, 30) + "..." : content;
};

const formatDateRange = (start, end) => {
  if (!start) return "";
  if (!end || start === end) return start;
  return `${start} ~ ${end}`;
};
</script>

<template>
  <PageLayout>
    <div class="review-page">
      <div class="controls-bar">
        <div class="filter-group">
          <div class="view-toggle">
            <button
              class="toggle-btn"
              :class="{ active: currentScope === REVIEW_SCOPE.ALL }"
              @click="currentScope = REVIEW_SCOPE.ALL"
            >
              전체 보기
            </button>
            <button
              class="toggle-btn"
              :class="{ active: currentScope === REVIEW_SCOPE.MY }"
              @click="currentScope = REVIEW_SCOPE.MY"
            >
              내 기록만
            </button>
            <button
              class="toggle-btn"
              :class="{ active: currentScope === REVIEW_SCOPE.TEAM }"
              @click="currentScope = REVIEW_SCOPE.TEAM"
            >
              내 팀
            </button>
            <button
              class="toggle-btn"
              :class="{ active: currentScope === REVIEW_SCOPE.LIKED }"
              @click="currentScope = REVIEW_SCOPE.LIKED"
            >
              좋아요
            </button>
          </div>
          <select v-model="currentProvince" class="cy-select">
            <option v-for="prov in provinces" :key="prov" :value="prov">
              {{ prov }}
            </option>
          </select>
          <select v-model="currentCity" class="cy-select">
            <option v-for="city in cities" :key="city" :value="city">
              {{ city }}
            </option>
          </select>
          <!-- 정렬 필터 추가 -->
          <select v-model="currentSort" class="cy-select">
            <option :value="REVIEW_SORT.LATEST">최신순</option>
            <option :value="REVIEW_SORT.OLDEST">오래된순</option>
            <option :value="REVIEW_SORT.LIKES">인기순</option>
          </select>
        </div>
        <PrimaryButton text="새 기록 남기기" @click="openWriteModal()" />
      </div>

      <!-- 폴라로이드 그리드 -->
      <div class="photo-grid" v-if="mapStore.isLoading">
        <div v-for="n in 8" :key="n" class="polaroid-item skeleton-item">
          <div class="photo-frame">
            <RetroSkeleton width="100%" height="240px" borderRadius="4px" />
            <div class="caption skeleton-caption">
              <RetroSkeleton width="60%" height="20px" borderRadius="12px" />
              <div style="height: 10px"></div>
              <RetroSkeleton width="80%" height="24px" />
              <div style="height: 10px"></div>
              <RetroSkeleton width="100%" height="60px" />
            </div>
          </div>
        </div>
      </div>

      <div class="photo-grid" v-else>
        <div
          v-for="review in paginatedReviews"
          :key="review.reviewId || review.id"
          class="polaroid-item"
          @click="openReviewDetail(review)"
        >
          <!-- Mini Window Title Bar -->
          <div class="window-title-bar retro-font">
            <div class="title-icon">
              <!-- Inline Pixel Folder Icon -->
              <svg
                width="14"
                height="14"
                viewBox="0 0 16 16"
                fill="currentColor"
              >
                <path d="M1 2h5l2 2h7v10H1V2zm1 1v10h12V5H7.58L5.58 3H2z" />
              </svg>
            </div>
            <span class="window-title-text"
              >{{ (review.region || "REGION").toUpperCase() }}.exe</span
            >

            <!-- Pixel Luggage Tag Hanging from Title Bar -->
            <div
              class="luggage-tag-hanging"
              :class="'tag-color-' + (review.region.length % 3)"
            >
              <div class="tag-cord"></div>
              <div class="tag-body">
                <div class="tag-hole"></div>
                <span class="tag-text">{{ review.region }}</span>
              </div>
            </div>

            <div class="window-controls">
              <span class="ctrl-btn min"></span>
              <span class="ctrl-btn max"></span>
              <span class="ctrl-btn close"></span>
            </div>
          </div>

          <div class="photo-frame">
            <div class="photo-wrapper">
              <img
                :src="
                  (review.images && review.images.length > 0
                    ? review.images[0]
                    : review.image) || noImage
                "
                loading="lazy"
                class="photo"
              />

              <!-- 자물쇠 아이콘 (비공개/팀공개) -->
              <div class="lock-badge" v-if="review.showLock">
                <IconLock />
              </div>

              <!-- 내 리뷰 배지 (이미지 우하단 고정) -->
              <GradientBadge
                v-if="review.isMyReview"
                text="내 리뷰"
                color="blue"
                class="my-badge-pos"
              />

              <div class="photo-overlay">
                <button
                  v-if="review.isMyReview"
                  @click.stop="editReview(review)"
                  class="overlay-btn edit"
                  title="수정"
                >
                  <IconEdit />
                </button>
                <button
                  v-if="review.isMyReview"
                  @click.stop="deleteReview(review)"
                  class="overlay-btn delete"
                  title="삭제"
                >
                  <IconDelete />
                </button>
              </div>
            </div>

            <div class="caption">
              <div class="caption-header">
                <span class="trip-date">{{
                  formatDateRange(review.startDate, review.endDate)
                }}</span>
              </div>

              <!-- Star Rating in List -->
              <div class="list-rating" v-if="review.rating > 0">
                <StarIcon
                  v-for="n in 5"
                  :key="n"
                  class="star-mini"
                  :class="{ filled: n <= Math.round(review.rating) }"
                />
              </div>

              <h3 class="review-title retro-font" v-if="review.title">
                {{ review.title }}
              </h3>

              <p class="text">
                {{ formatContent(review.content) }}
              </p>

              <div class="card-footer">
                <div class="stats">
                  <span
                    class="stat-item like-button"
                    @click.stop="toggleLike(review)"
                  >
                    <IconHeart
                      v-if="mapStore.isLiked(review.reviewId || review.id)"
                      class="stat-icon heart-filled"
                    />
                    <IconHeartOutline v-else class="stat-icon heart-outline" />
                    {{
                      review.likesCount !== undefined
                        ? review.likesCount
                        : review.likes?.length || 0
                    }}
                  </span>
                  <span class="stat-item">
                    <IconComment class="stat-icon comment" />
                    {{
                      review.comments
                        ? review.comments.length
                        : review.commentsCount || 0
                    }}
                  </span>
                </div>
                <div class="meta">
                  <span class="author-info">
                    <span class="author">{{ review.author }}</span>
                  </span>
                  <span class="date">{{
                    (review.createdAt || review.date || "").split("T")[0]
                  }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 페이지네이션 -->
      <div class="pagination" v-if="totalPages > 1">
        <button
          @click="mapStore.setPage(currentPage - 1)"
          :disabled="currentPage === 1"
          class="page-btn"
        >
          &lt;
        </button>
        <div class="page-numbers">
          <button
            v-for="p in totalPages"
            :key="p"
            @click="mapStore.setPage(p)"
            :class="['page-num', { active: currentPage === p }]"
          >
            {{ p }}
          </button>
        </div>
        <button
          @click="mapStore.setPage(currentPage + 1)"
          :disabled="currentPage === totalPages"
          class="page-btn"
        >
          &gt;
        </button>
      </div>

      <!-- 작성 모달 -->
      <UnifiedReviewModal
        :show="showWriteModal"
        mode="manual"
        :initialRegion="writeForm.region"
        :reviewToEdit="
          isEditing
            ? { ...writeForm, id: editingId, text: writeForm.content }
            : null
        "
        @close="closeWriteModal"
        @saved="handleReviewSaved"
      />

      <!-- 리뷰 상세 모달 -->
      <ReviewDetailModal
        :show="showDetailModal"
        :review="selectedReview"
        @close="closeReviewDetail"
        @edit="handleDetailEdit"
        @delete="handleDetailDelete"
      />
    </div>
  </PageLayout>
</template>

<style scoped>
.review-page {
  max-width: 1000px;
  margin: 0 auto;
  padding: 20px;
  min-height: 100%;
  background-color: #f6f6f6;
  position: relative;
}

.controls-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-group {
  display: flex;
  gap: 10px;
  align-items: center;
}

.view-toggle {
  display: flex;
  background: white; /* Change from #eee to white for better contrast */
  border-radius: 4px;
  padding: 2px;
  border: 2px solid #333;
  height: 38px;
  box-sizing: border-box;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
}

.toggle-btn {
  border: none;
  background: none;
  padding: 0 12px;
  font-size: 13px;
  cursor: pointer;
  border-radius: 2px;
  color: #666;
  font-family: inherit;
  display: flex;
  align-items: center;
  height: 100%;
  transition: all 0.2s;
}

.toggle-btn.active {
  background: #ff8a00; /* Use orange for retro contrast */
  color: white;
  font-weight: bold;
  box-shadow: inset 1px 1px 0px rgba(255, 255, 255, 0.3);
}

.cy-select {
  height: 36px;
  padding: 0 12px;
  border: 2px solid #333; /* Unified 2px solid */
  border-radius: 4px;
  font-family: inherit;
  font-size: 13px;
  min-width: 120px;
  background-color: white;
  box-sizing: border-box;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.05);
}

/* Align PrimaryButton height */
:deep(.primary-btn) {
  height: 34px !important;
  display: flex;
  align-items: center;
  box-sizing: border-box;
}

/* 그리드 & 폴라로이드 */
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 25px; /* Restored to standard gap */
  padding: 10px 10px 50px 10px;
  overflow-y: auto; /* Restored to standard overflow */
}

.polaroid-item {
  background: white;
  padding: 0;
  border: 1px solid #333;
  /* 3D Bevel Effect (Win32 Style) */
  box-shadow: inset 1px 1px 0px #fff, inset -1px -1px 0px #888,
    8px 8px 0px rgba(0, 0, 0, 0.1);
  transition: all 0.2s ease-in-out;
  display: flex;
  flex-direction: column;
  height: 100%;
  position: relative;
  overflow: hidden;
}

.polaroid-item:hover {
  cursor: pointer;
  transform: translate(-4px, -4px);
  box-shadow: inset 1px 1px 0px #fff, inset -1px -1px 0px #888,
    12px 12px 0px rgba(0, 0, 0, 0.15);
  z-index: 10;
}

/* Card Window Title Bar */
.window-title-bar {
  background: var(--cy-cyan);
  height: 30px;
  display: flex;
  align-items: center;
  padding: 0 8px;
  gap: 6px;
  border-bottom: 2px solid #333;
  color: white;
  flex-shrink: 0;
  box-shadow: inset 1px 1px 0px rgba(255, 255, 255, 0.3);
}

.title-icon {
  display: flex;
  align-items: center;
  opacity: 0.9;
}

.window-title-text {
  font-size: 11px;
  letter-spacing: 0.5px;
  flex: 1;
}

.window-controls {
  display: flex;
  gap: 2px;
}

.ctrl-btn {
  width: 14px;
  height: 14px;
  background: white;
  border: 1px solid #333;
  position: relative;
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.2);
}

.ctrl-btn::before {
  content: "";
  position: absolute;
  background: #333;
}

.ctrl-btn.min::before {
  width: 6px;
  height: 1px;
  bottom: 3px;
  left: 3px;
}
.ctrl-btn.max::before {
  width: 6px;
  height: 6px;
  border: 1px solid #333;
  background: none;
  top: 2px;
  left: 2px;
}
.ctrl-btn.close::after {
  content: "x";
  position: absolute;
  font-size: 10px;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -55%);
  color: #333;
  line-height: 1;
}

/* Scanlines for Image */
/* Removed .scanlines CSS */

.title-dots {
  display: flex;
  gap: 3px;
}

.title-dots span {
  width: 3px;
  height: 3px;
  background: white;
  border-radius: 50%;
  opacity: 0.8;
}

.list-rating {
  display: flex;
  gap: 1px;
  margin: 4px 0;
}

.star-mini {
  width: 10px;
  height: 10px;
  color: #ddd;
}

.star-mini.filled {
  color: #ffaa00; /* Slightly darker orange/gold for list visibility */
  fill: currentColor;
}

/* 내부 프레임 */
.photo-frame {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 12px;
}

/* Pixel Luggage Tag Styling */
.luggage-tag-hanging {
  position: absolute;
  top: 25px;
  left: 60px; /* Moved further right to avoid overlapping with lock icon */
  z-index: 100;
  pointer-events: none;
  transform-origin: top center;
  animation: tag-swing 4s ease-in-out infinite;
}

.tag-cord {
  width: 2px;
  height: 15px;
  background: #555; /* Dark grey cord */
  margin: 0 auto;
  position: relative;
}

.tag-body {
  background: var(--tag-bg, #f4d03f);
  border: 1.5px solid #333;
  padding: 4px 10px;
  min-width: 60px;
  text-align: center;
  position: relative;
  /* Luggage Tag Notch */
  clip-path: polygon(15% 0, 85% 0, 100% 25%, 100% 100%, 0 100%, 0 25%);
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.2);
}

.tag-hole {
  width: 4px;
  height: 4px;
  background: #333;
  border-radius: 50%;
  margin: 0 auto 3px auto;
}

.tag-text {
  font-family: var(--font-noto, "Noto Sans KR", sans-serif);
  font-size: 11px;
  font-weight: 700;
  color: var(--tag-text, #333);
  text-transform: uppercase;
  letter-spacing: -0.2px;
  display: block;
}

/* Bright Retro Travel Color Palette */
.tag-color-0 {
  --tag-bg: #ffcf00;
  --tag-text: #333;
} /* Bright Yellow */
.tag-color-1 {
  --tag-bg: #39ff14;
  --tag-text: #000;
} /* Neon Lime */
.tag-color-2 {
  --tag-bg: #ff7f50;
  --tag-text: #fff;
} /* Coral Pink */

@keyframes tag-swing {
  0%,
  100% {
    transform: rotate(-2deg);
  }
  50% {
    transform: rotate(2deg);
  }
}

.photo-wrapper {
  position: relative;
  width: 100%;
  aspect-ratio: 1/1;
  margin-bottom: 15px;
  overflow: hidden;
  border: 1px solid #333; /* Stronger border */
  border-radius: 2px; /* Sharper corners */
}

.photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 자물쇠 배지 */
.lock-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  z-index: 2;
}

/* 내 리뷰 배지 (이미지 위로 이동 - 우하단) */
/* 내 리뷰 배지 위치 (GradientBadge 컴포넌트 사용) */
.my-badge-pos {
  position: absolute;
  bottom: 10px;
  right: 10px;
  z-index: 2;
}

.photo-overlay {
  position: absolute;
  top: 8px; /* Restored to Top-Right for standard UX */
  right: 8px;
  display: flex;
  gap: 6px;
  opacity: 0;
  transition: all 0.2s;
  z-index: 50;
}

.polaroid-item:hover .photo-overlay {
  opacity: 1;
}

.overlay-btn {
  background: rgba(255, 255, 255, 0.9); /* More opaque for contrast */
  border: 1px solid #333;
  border-radius: 2px;
  width: 28px;
  height: 28px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.1s;
  padding: 5px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.2);
}

.overlay-btn svg {
  width: 100%;
  height: 100%;
}

.overlay-btn.edit {
  color: var(--cy-blue-light);
}

.overlay-btn.edit:hover {
  background: var(--cy-blue-light);
  color: white;
  transform: scale(1.1);
}

.overlay-btn.delete {
  color: var(--cy-red);
}

.overlay-btn.delete:hover {
  background: var(--cy-red);
  color: white;
  transform: scale(1.1);
}

/* 캡션 영역 (Flex Column으로 변경하여 하단 고정) */
.caption {
  text-align: center;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.caption-header {
  display: flex;
  justify-content: center;
  align-items: center;
  margin-top: 5px;
}

/* Removed Window Status Bar */

.trip-date {
  font-size: 11px;
  color: var(--cy-text-light);
}

.review-title {
  font-size: 16px;
  font-weight: bold;
  color: #333;
  margin: 5px 0 8px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  letter-spacing: -0.5px;
}

.text {
  font-size: 14px;
  color: var(--cy-text-dark);
  margin-bottom: 15px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex-grow: 1;
}

/* 하단 정보 (통계 + 메타) 묶음 */
.card-footer {
  margin-top: auto; /* 상단 내용과 분리되어 바닥에 붙음 */
  width: 100%;
}

.stats {
  display: flex;
  gap: 20px;
  justify-content: center;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--cy-text-light);
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.like-button {
  cursor: pointer;
  transition: transform 0.2s;
}

.like-button:hover {
  transform: scale(1.1);
}

.stat-icon {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.stat-icon.heart-filled {
  color: var(--cy-red);
}

.skeleton-caption {
  padding-top: 15px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-icon.heart-outline {
  color: var(--cy-red);
}

.stat-icon.comment {
  color: #3498db;
}

.meta {
  font-size: 11px;
  color: var(--cy-text-light);
  border-top: 1px dotted #ddd;
  padding-top: 8px;
  display: flex;
  justify-content: space-between;
  padding-left: 4px;
  padding-right: 4px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 5px;
}

/* 모달 및 기타 기존 스타일 유지 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2000;
}

.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 20px;
}

.page-btn {
  background: white;
  border: 1px solid #333;
  padding: 8px 15px;
  border-radius: 2px;
  cursor: pointer;
  font-weight: bold;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.1);
  transition: all 0.1s;
}

.page-btn:hover:not(:disabled) {
  background: #f0f0f0;
  transform: translate(-1px, -1px);
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.15);
}

.page-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
  box-shadow: none;
}

.page-numbers {
  display: flex;
  gap: 5px;
}

.page-num {
  border: 1px solid #333;
  background: white;
  width: 32px;
  height: 32px;
  border-radius: 2px;
  cursor: pointer;
  font-family: var(--font-retro);
  font-size: 12px;
  color: #666;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.05);
  transition: all 0.1s;
}

.page-num.active {
  background: #2dbcdb;
  color: white;
  font-weight: bold;
  border-color: #333;
}

.page-num:hover:not(.active) {
  background: #f8f8f8;
}
</style>
