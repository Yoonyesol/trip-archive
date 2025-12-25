<script setup>
import { computed, ref } from "vue";
import BaseModal from "@/components/common/BaseModal.vue";
import CloseIcon from "@/assets/icons/CloseIcon.vue";
import StarIcon from "@/assets/icons/StarIcon.vue";
import BubbleIcon from "@/assets/icons/BubbleIcon.vue";
import ReviewDetailModal from "@/components/reviews/ReviewDetailModal.vue";
import RetroSkeleton from "@/components/common/RetroSkeleton.vue";
import IconLock from "@/assets/icons/IconLock.vue";
import { useAuthStore } from "@/stores/auth";

const props = defineProps({
  place: {
    type: Object,
    required: true,
  },
  visitData: {
    type: Object,
    required: false, // 로딩 중에는 null일 수 있음
    default: null,
  },
  isLoading: {
    type: Boolean,
    default: false,
  },
});

const emit = defineEmits(["close", "cancel-visit", "edit", "delete"]);

// 상세보기 모달 상태
const showDetailModal = ref(false);
const selectedReview = ref(null);
const authStore = useAuthStore();

// 개별 리뷰 목록
const reviews = computed(() => {
  const list = props.visitData?.reviews || [];
  return list.filter((r) => {
    // 1. If not PRIVATE, show it
    if (!r.visibility || r.visibility !== "PRIVATE") return true;

    // 2. If PRIVATE, show only if Is Mine
    return (
      authStore.user &&
      (r.userId === authStore.user.id || r.username === authStore.user.username)
    );
  });
});

// 평균 별점
const avgRating = computed(() => {
  // 1. 백엔드 데이터가 있으면 사용
  if (props.visitData?.avgRating) return props.visitData.avgRating;

  // 2. 없으면 클라이언트 계산 (reviews 기반)
  if (reviews.value.length > 0) {
    const sum = reviews.value.reduce(
      (acc, r) => acc + (Number(r.rating) || 0),
      0
    );
    return sum / reviews.value.length;
  }
  return 0;
});

// 별점별 개수 (백엔드 데이터 우선, 없으면 계산)
const ratingCounts = computed(() => {
  // 백엔드 데이터 분포 확인 (총합이 0보다 큰지 확인)
  let backendCounts = null;
  if (props.visitData?.ratingDistribution) {
    backendCounts = {
      5: props.visitData.ratingDistribution["5"] || 0,
      4: props.visitData.ratingDistribution["4"] || 0,
      3: props.visitData.ratingDistribution["3"] || 0,
      2: props.visitData.ratingDistribution["2"] || 0,
      1: props.visitData.ratingDistribution["1"] || 0,
    };
    const totalBackend = Object.values(backendCounts).reduce(
      (a, b) => a + b,
      0
    );
    // 백엔드 데이터가 유효하면 반환
    if (totalBackend > 0) return backendCounts;
  }

  // Fallback: 리뷰 리스트로 직접 계산
  const counts = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
  reviews.value.forEach((review) => {
    const r = Math.round(Number(review.rating) || 0);
    if (counts[r] !== undefined) counts[r]++;
  });
  return counts;
});

// 날짜 포맷팅
const formatDate = (dateString) => {
  const date = new Date(dateString);
  return date.toLocaleDateString("ko-KR", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
};

// 방문 취소
const handleCancelVisit = () => {
  if (
    confirm(
      `${props.place.title}의 방문 기록을 삭제하시겠습니까?\n모든 리뷰가 삭제됩니다.`
    )
  ) {
    emit("cancel-visit", props.place.id);
    emit("close");
  }
};

// 상세보기 모달
const openDetailModal = (review) => {
  // ReviewDetailModal이 기대하는 형식으로 변환 (API DTO -> Store/UI DTO)
  selectedReview.value = {
    id: review.reviewId,
    region: props.place.title, // 장소명을 지역으로 사용
    placeName: props.place.title,
    content: review.content,
    author: review.author || review.userNickname,
    profileImage: review.userProfile,
    rating: review.rating,
    createdAt: review.createdAt,
    date: review.createdAt,
    images: review.images || [],
    comments: [], // 추후 필요 시 상세 조회 API 연동
    likes: [],
    isPublic: true,
  };
  showDetailModal.value = true;
};

const closeDetailModal = () => {
  showDetailModal.value = false;
  selectedReview.value = null;
};

const handleEditReview = (review) => {
  closeDetailModal();
  emit("edit", review);
};

const handleDeleteReview = (review) => {
  closeDetailModal();
  emit("delete", review);
};
</script>

<template>
  <Teleport to="body">
    <BaseModal
      :show="true"
      :title="place.title"
      maxWidth="600px"
      @close="emit('close')"
    >
      <div class="modal-body-container">
        <!-- 헤더 섹션 (BaseModal 타이틀바 아래에 배치되는 추가 정보) -->
        <div class="list-header-info">
          <p class="subtitle">여행 후기</p>
        </div>

        <div v-if="isLoading" class="skeleton-container">
          <!-- 스켈레톤 평점 요약 -->
          <div class="skeleton-rating-summary">
            <RetroSkeleton width="100px" height="80px" borderRadius="12px" />
            <div class="skeleton-rating-bars">
              <RetroSkeleton
                v-for="i in 5"
                :key="i"
                height="10px"
                borderRadius="5px"
              />
            </div>
          </div>

          <!-- 스켈레톤 리뷰 목록 -->
          <div class="skeleton-list">
            <div v-for="i in 3" :key="i" class="skeleton-item">
              <RetroSkeleton width="40px" height="40px" borderRadius="50%" />
              <div class="skeleton-content">
                <RetroSkeleton width="40%" height="12px" borderRadius="4px" />
                <RetroSkeleton width="100%" height="12px" borderRadius="4px" />
                <RetroSkeleton width="80%" height="12px" borderRadius="4px" />
              </div>
            </div>
          </div>
        </div>

        <template v-else>
          <!-- 별점 요약 -->
          <div class="rating-summary">
            <div class="avg-rating">
              <div class="rating-number">{{ avgRating.toFixed(1) }}</div>
              <div class="stars">
                <StarIcon
                  v-for="n in 5"
                  :key="n"
                  :size="20"
                  :filled="n <= Math.round(avgRating)"
                />
              </div>
              <div class="review-count">{{ reviews.length }}개의 평가</div>
            </div>

            <div class="rating-bars">
              <div
                v-for="star in [5, 4, 3, 2, 1]"
                :key="star"
                class="rating-bar-item"
              >
                <span class="star-label">{{ star }}점</span>
                <div class="bar-container">
                  <div
                    class="bar-fill"
                    :style="{
                      width:
                        reviews.length > 0
                          ? `${(ratingCounts[star] / reviews.length) * 100}%`
                          : '0%',
                    }"
                  ></div>
                </div>
                <span class="count-label">{{ ratingCounts[star] }}</span>
              </div>
            </div>
          </div>

          <!-- 리뷰 목록 -->
          <div class="reviews-container">
            <div v-if="reviews.length === 0" class="empty-reviews">
              <div class="empty-icon">
                <BubbleIcon size="48" color="#ccc" />
              </div>
              <p>아직 작성된 리뷰가 없습니다</p>
            </div>

            <div v-else class="reviews-list">
              <div
                v-for="review in reviews"
                :key="review.reviewId"
                class="review-item"
              >
                <div class="review-header">
                  <div class="user-info">
                    <div class="user-avatar" v-if="!review.userProfile">
                      {{ review.author?.charAt(0) || "?" }}
                    </div>
                    <img
                      v-else
                      :src="review.userProfile"
                      class="user-avatar-img"
                    />
                    <div>
                      <div class="user-name">
                        {{ review.author }}
                        <IconLock
                          v-if="review.visibility === 'PRIVATE'"
                          width="14"
                          height="14"
                          style="
                            margin-left: 4px;
                            color: #666;
                            vertical-align: text-bottom;
                          "
                        />
                      </div>
                      <div class="review-date">
                        {{ formatDate(review.createdAt) }}
                      </div>
                    </div>
                  </div>
                  <div class="review-rating">
                    <StarIcon
                      v-for="n in 5"
                      :key="n"
                      :size="16"
                      :filled="n <= review.rating"
                    />
                  </div>
                </div>

                <div v-if="review.content" class="review-content">
                  {{ review.content }}
                </div>

                <div class="detail-link" @click.stop="openDetailModal(review)">
                  자세히 보기 ›
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </BaseModal>

    <!-- 상세보기 모달 -->
    <ReviewDetailModal
      v-if="showDetailModal"
      :show="showDetailModal"
      :review="selectedReview"
      @close="closeDetailModal"
      @edit="handleEditReview"
      @delete="handleDeleteReview"
    />
  </Teleport>
</template>

<style scoped>
.modal-body-container {
  display: flex;
  flex-direction: column;
}

.list-header-info {
  padding: 15px 24px;
  border-bottom: 1px solid var(--cy-border-light);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-content h3 {
  margin: 0 0 4px 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--cy-text-black);
}

.subtitle {
  margin: 0;
  font-size: 13px;
  color: var(--cy-text-light);
  font-weight: 400;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cancel-visit-btn {
  padding: 8px 16px;
  background: white;
  border: 1.5px solid var(--cy-red);
  border-radius: 8px;
  color: var(--cy-red);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.cancel-visit-btn:hover {
  background: #ffebee;
  border-color: var(--cy-border-red-deep);
  color: var(--cy-border-red-deep);
}

.close-btn {
  background: var(--cy-bg-light);
  border: none;
  border-radius: 50%;
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.close-btn:hover {
  background: var(--cy-border-light);
}

/* 별점 요약 */
.rating-summary {
  padding: 24px;
  border-bottom: 1px solid var(--cy-border-light);
  display: flex;
  gap: 32px;
}

.avg-rating {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  min-width: 120px;
}

.rating-number {
  font-size: 48px;
  font-weight: 700;
  color: var(--cy-orange);
  line-height: 1;
}

.avg-rating .stars {
  display: flex;
  gap: 2px;
}

.review-count {
  font-size: 13px;
  color: var(--cy-text-light);
}

.rating-bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rating-bar-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.star-label {
  width: 32px;
  color: var(--cy-text-light);
  font-weight: 600;
}

.bar-container {
  flex: 1;
  height: 8px;
  background: var(--cy-bg-light);
  border-radius: 4px;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--cy-orange), #ffa000);
  transition: width 0.3s ease;
}

.count-label {
  width: 24px;
  text-align: right;
  color: var(--cy-text-light);
}

/* 리뷰 목록 */
.reviews-container {
  flex: 1;
  overflow-y: auto;
  padding: 16px 24px 24px;
}

.empty-reviews {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: var(--cy-text-light);
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-reviews p {
  font-size: 15px;
  margin: 0;
}

.reviews-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.review-item {
  padding: 16px;
  background: var(--cy-bg-light);
  border-radius: 12px;
  transition: background 0.2s;
}

.review-item:hover {
  background: var(--cy-bg-light);
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--cy-blue-light), var(--cy-blue));
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 16px;
}

.user-avatar-img {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
}

.user-name {
  font-weight: 600;
  font-size: 14px;
  color: var(--cy-text-black);
}

.review-date {
  font-size: 12px;
  color: var(--cy-text-light);
  margin-top: 2px;
}

.review-rating {
  display: flex;
  gap: 2px;
}

.review-content {
  font-size: 14px;
  line-height: 1.6;
  color: var(--cy-text-dark);
  white-space: pre-wrap;
  margin-bottom: 8px;
  /* 말줄임표 적용 (3줄) */
  display: -webkit-box;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.detail-link {
  color: var(--cy-blue-light);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  text-align: right;
  padding: 4px 0;
  transition: all 0.2s;
  user-select: none;
}

.detail-link:hover {
  color: var(--cy-blue);
  text-decoration: underline;
}

/* 스크롤바 스타일 */
.reviews-container::-webkit-scrollbar {
  width: 6px;
}

.reviews-container::-webkit-scrollbar-thumb {
  background: var(--cy-border-light);
  border-radius: 3px;
}

.reviews-container::-webkit-scrollbar-thumb:hover {
  background: var(--cy-text-light);
}

@media (max-width: 768px) {
  .rating-summary {
    flex-direction: column;
    gap: 20px;
  }

  .avg-rating {
    min-width: auto;
  }
}

/* --- Skeleton UI --- */
.skeleton-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 20px;
}

.skeleton-rating-summary {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  background: #fbfbfb;
  border-radius: 12px;
  gap: 24px;
}

.skeleton-rating-bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.skeleton-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skeleton-item {
  display: flex;
  gap: 12px;
  padding: 16px;
  background: #fcfcfc;
  border-radius: 12px;
}

.skeleton-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>
