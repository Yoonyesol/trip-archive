<template>
  <BaseModal
    :show="show"
    title="REVIEW_DETAIL"
    maxWidth="960px"
    @close="closeModal"
  >
    <div class="modal-content">
      <!-- 이미지 섹션 (캐러셀) -->
      <div class="image-section">
        <div class="carousel-container" v-if="hasImages">
          <img
            :src="currentImage"
            :alt="reviewData.regionName"
            class="detail-img"
          />

          <!-- 화살표 -->
          <button
            v-if="reviewData.images.length > 1"
            class="nav-btn prev"
            @click.stop="prevImage"
          >
            ‹
          </button>
          <button
            v-if="reviewData.images.length > 1"
            class="nav-btn next"
            @click.stop="nextImage"
          >
            ›
          </button>

          <!-- Dots -->
          <div class="dots-container" v-if="reviewData.images.length > 1">
            <span
              v-for="(img, idx) in reviewData.images"
              :key="idx"
              class="dot"
              :class="{ active: activeImageIndex === idx }"
              @click.stop="activeImageIndex = idx"
            ></span>
          </div>
        </div>
        <img v-else :src="defaultImage" class="detail-img" />
      </div>

      <!-- 정보 섹션 -->
      <div class="info-section">
        <!-- 헤더: 고정 영역 -->
        <div class="review-header">
          <div class="author-info">
            <div v-if="reviewData.profileImage" class="avatar-img-container">
              <img
                :src="reviewData.profileImage"
                alt="Profile"
                class="avatar-img"
              />
            </div>
            <div v-else class="avatar">
              {{ (reviewData.nickname || "익명").charAt(0) }}
            </div>
            <div class="author-meta">
              <div class="nickname">
                {{ reviewData.nickname }}
                <span v-if="reviewData.teamId" class="team-badge"
                  >Team #{{ reviewData.teamId }}</span
                >
              </div>
              <div class="write-date">
                작성일: {{ formatDateTime(reviewData.createdAt) }}
              </div>
            </div>
          </div>

          <!-- 수정/삭제 버튼 -->
          <div class="action-buttons" v-if="isMyReview">
            <button class="action-btn edit" @click="handleEdit" title="수정">
              <IconEdit />
            </button>
            <button
              class="action-btn delete"
              @click="handleDelete"
              title="삭제"
            >
              <IconDelete />
            </button>
          </div>
        </div>

        <!-- 메인 스크롤 영역: 본문 + 좋아요 + 댓글 -->
        <div class="detail-main-scroll">
          <!-- 메타 배지 영역 (위치, 여행일자) -->
          <div class="metadata-badges">
            <div class="meta-pill location" v-if="reviewData.placeName">
              <span class="icon">📍</span>
              <span class="label">{{ reviewData.placeName }}</span>
            </div>
            <div class="meta-pill travel-date">
              <span class="icon">📅</span>
              <span class="label">{{
                formatDateRange(reviewData.startDate, reviewData.endDate)
              }}</span>
            </div>
            <!-- Star Rating Badge -->
            <div class="meta-pill rating" v-if="reviewData.rating > 0">
              <span class="icon">⭐</span>
              <div class="stars">
                <StarIcon
                  v-for="n in 5"
                  :key="n"
                  class="star-icon"
                  :class="{ filled: n <= Math.round(reviewData.rating) }"
                />
              </div>
              <span class="rating-text">{{ reviewData.rating }}</span>
            </div>
          </div>

          <div class="review-body">
            <p class="content">{{ reviewData.content }}</p>
          </div>

          <!-- 좋아요 섹션 -->
          <div class="likes-section">
            <button
              class="heart-btn"
              @click="toggleLike"
              :class="{ liked: isLiked }"
            >
              <svg
                v-if="isLiked"
                class="heart-icon filled"
                viewBox="0 0 24 24"
                fill="currentColor"
              >
                <path
                  d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"
                />
              </svg>
              <svg
                v-else
                class="heart-icon outline"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
              >
                <path
                  d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"
                />
              </svg>
            </button>
            <div class="likes-text" v-if="allLikes.length > 0">
              <strong>{{ allLikes[0].nickname }}</strong
              >님<span v-if="allLikes.length > 1"
                >외 {{ allLikes.length - 1 }}명</span
              >이 좋아합니다
            </div>
            <div class="likes-text empty" v-else>
              가장 먼저 좋아요를 눌러보세요
            </div>
          </div>

          <!-- 댓글 목록 -->
          <div class="comments-section">
            <div class="comments-header">댓글 {{ allComments.length }}개</div>
            <div class="comments-list">
              <div
                v-for="comment in allComments"
                :key="comment.commentId"
                class="comment-item"
              >
                <div class="comment-avatar">
                  {{ comment.nickname.charAt(0) }}
                </div>
                <div class="comment-body">
                  <div class="comment-info">
                    <strong class="comment-nickname">{{
                      comment.nickname
                    }}</strong>
                    <span class="comment-date">{{
                      formatDateTime(comment.createdAt || comment.createAt)
                    }}</span>

                    <div
                      v-if="
                        isMyComment(comment) &&
                        editingCommentId !== comment.commentId
                      "
                      class="comment-actions"
                    >
                      <button
                        class="action-btn small"
                        @click="startEditComment(comment)"
                      >
                        <IconEdit />
                      </button>
                      <button
                        class="action-btn small"
                        @click="deleteComment(comment)"
                      >
                        <IconDelete />
                      </button>
                    </div>
                  </div>

                  <div
                    v-if="editingCommentId === comment.commentId"
                    class="edit-mode"
                  >
                    <span class="edit-label">댓글 수정</span>
                    <input
                      type="text"
                      v-model="editCommentText"
                      class="edit-input"
                      @keyup.enter="saveEditComment(comment)"
                    />
                    <div class="edit-buttons">
                      <button class="cancel-btn" @click="cancelEditComment">
                        취소
                      </button>
                      <button
                        class="save-btn"
                        @click="saveEditComment(comment)"
                      >
                        저장
                      </button>
                    </div>
                  </div>
                  <p v-else class="comment-text">{{ comment.content }}</p>
                </div>
              </div>
              <div v-if="allComments.length === 0" class="empty-comments">
                첫 댓글을 남겨보세요!
              </div>
            </div>
          </div>
        </div>

        <!-- 댓글 작성: 고정 하단 영역 -->
        <div class="comment-input-section">
          <input
            type="text"
            v-model="newComment"
            placeholder="따뜻한 댓글을 남겨보세요..."
            @keyup.enter="addComment"
            class="comment-input"
          />
          <button @click="addComment" class="comment-submit-btn">게시</button>
        </div>
      </div>
    </div>
  </BaseModal>
</template>

<script setup>
import { ref, computed, watch } from "vue";
import BaseModal from "@/components/common/BaseModal.vue";
import { useMapStore } from "../../stores/mapStore";
import { useModalStore } from "@/stores/modalStore";
import { useAuthStore } from "../../stores/auth";
import IconEdit from "@/assets/icons/IconEdit.vue";
import IconDelete from "@/assets/icons/IconDelete.vue";
import StarIcon from "@/assets/icons/StarIcon.vue";
import noImage from "@/assets/no-image-pixel.svg";

import { formatDate, formatDateTime, formatDateRange } from "@/utils/dateUtils";

const props = defineProps({
  show: Boolean,
  review: Object,
});

const emit = defineEmits(["close", "edit", "delete"]);

const mapStore = useMapStore();
const modalStore = useModalStore();
const authStore = useAuthStore();
const newComment = ref("");
const editingCommentId = ref(null);
const editCommentText = ref("");

const isMyComment = (comment) => {
  if (!comment || !authStore.user) return false;
  const myId = String(authStore.user.id);
  const commentUser = String(comment.username || comment.userId || "");
  return commentUser === myId;
};

const startEditComment = (comment) => {
  editingCommentId.value = comment.commentId;
  editCommentText.value = comment.content;
};

const cancelEditComment = () => {
  editingCommentId.value = null;
  editCommentText.value = "";
};

const saveEditComment = async (comment) => {
  if (!editCommentText.value.trim()) return;

  await mapStore.updateComment(
    reviewData.value.reviewId,
    comment.commentId,
    editCommentText.value
  );
  cancelEditComment();
};

const deleteComment = async (comment) => {
  if (
    await modalStore.openConfirm(
      "댓글을 삭제하시겠습니까?",
      "댓글 삭제",
      "confirm"
    )
  ) {
    await mapStore.deleteComment(reviewData.value.reviewId, comment.commentId);
  }
};
const defaultImage = noImage;

const activeImageIndex = ref(0);

// 모달 열릴 때 인덱스 초기화
watch(
  () => props.show,
  (newVal) => {
    if (newVal) activeImageIndex.value = 0;
  }
);

// 실제 리뷰 데이터 또는 더미
const reviewData = computed(() => {
  if (!props.review) {
    return {
      reviewId: 0,
      regionName: "정보 없음",
      content: "",
      nickname: "익명",
      images: [],
      startDate: new Date().toISOString().split("T")[0],
      endDate: new Date().toISOString().split("T")[0],
      comments: [],
      likes: [],
    };
  }

  // 이미지 배열 구성
  let images = [];
  if (props.review.images && Array.isArray(props.review.images)) {
    images = props.review.images;
  } else if (props.review.image) {
    images = [props.review.image];
  }

  return {
    reviewId: props.review.id || props.review.reviewId,
    regionName: props.review.region,
    placeName: props.review.placeName,
    teamId: props.review.teamId,
    content: props.review.content || "내용이 없습니다.",
    rating: props.review.rating || 0,
    nickname: props.review.author || props.review.nickname,
    profileImage: props.review.profileImage,
    createdAt:
      props.review.createdAt || props.review.createAt || props.review.date,
    images: images,
    startDate: props.review.startDate || props.review.date,
    endDate: props.review.endDate || props.review.date,
    comments: props.review.comments || [],
    likes: props.review.likes || [],
  };
});

// 이미지 프리로딩
watch(
  () => reviewData.value.images,
  (images) => {
    if (images && images.length > 0) {
      images.forEach((src) => {
        const img = new Image();
        img.src = src;
      });
    }
  },
  { immediate: true }
);

const hasImages = computed(() => reviewData.value.images.length > 0);

const currentImage = computed(() => {
  if (hasImages.value) {
    return reviewData.value.images[activeImageIndex.value] || defaultImage;
  }
  return defaultImage;
});

const nextImage = () => {
  if (hasImages.value) {
    activeImageIndex.value =
      (activeImageIndex.value + 1) % reviewData.value.images.length;
  }
};

const prevImage = () => {
  if (hasImages.value) {
    activeImageIndex.value =
      (activeImageIndex.value - 1 + reviewData.value.images.length) %
      reviewData.value.images.length;
  }
};

// 모든 댓글 (기존 댓글만)
const allComments = computed(() => {
  // mapStore의 globalReviews에서 직접 최신 데이터를 가져옴 (반응성 유지)
  const currentReview = mapStore.globalReviews.find(
    (r) =>
      r.id === (reviewData.value.reviewId || reviewData.value.id) ||
      r.reviewId === reviewData.value.reviewId
  );
  return currentReview?.comments || reviewData.value.comments || [];
});

// 현재 리뷰의 좋아요 상태 (mapStore 사용)
const isLiked = computed(() => {
  return mapStore.isLiked(reviewData.value.reviewId);
});

// 모든 좋아요 (내 좋아요 + 기존 좋아요)
const allLikes = computed(() => {
  const likes = [...reviewData.value.likes]; // Copy to avoid mutation issues

  // 만약 isLiked가 true인데 likes 목록에 내가 없으면 추가
  if (isLiked.value) {
    const meExists = likes.some(
      (l) =>
        l.userId === "me" ||
        l.nickname === "나" ||
        (authStore.user && l.userId === authStore.user.id)
    );
    if (!meExists) {
      // "나" 대신 실제 닉네임 사용
      const myNick = authStore.user?.nickname || "회원";
      return [{ userId: "me", nickname: myNick }, ...likes];
    }
  } else {
    // 만약 isLiked가 false인데 likes 목록에 내가 있으면 제거 (Optimistic UI 보정)
    // "나" 또는 내 실제 닉네임 제거
    const myNick = authStore.user?.nickname || "회원";
    return likes.filter(
      (l) => l.userId !== "me" && l.nickname !== "나" && l.nickname !== myNick
    );
  }

  return likes;
});

const toggleLike = () => {
  mapStore.toggleLike(reviewData.value.reviewId);
};

// 날짜 포맷 함수들은 utils/dateUtils.js로 이동됨

const closeModal = () => {
  emit("close");
};

const isMyReview = computed(() => {
  // 1. Check if 'isMyReview' property exists (from backend or list)
  if (props.review?.isMyReview !== undefined) return props.review.isMyReview;

  // 2. Check by nickname comparison (fallback)
  // Use normalized nickname from reviewData
  if (authStore.user && reviewData.value.nickname) {
    return authStore.user.nickname === reviewData.value.nickname;
  }
  return false;
});

const handleEdit = () => {
  emit("edit", props.review);
};

const handleDelete = () => {
  emit("delete", props.review);
};

const addComment = async () => {
  if (newComment.value.trim()) {
    await mapStore.addComment(reviewData.value.reviewId, newComment.value);
    newComment.value = "";
  }
};
</script>

<style scoped>
.modal-content {
  display: flex;
  height: calc(80vh - 28px);
  max-height: 722px;
}

/* --- Image Section --- */
.image-section {
  flex: 1.2;
  background: #222;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  border-right: 1px solid #ccc;
}

.carousel-container {
  width: 100%;
  height: 100%;
}

.detail-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.nav-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  background: rgba(0, 0, 0, 0.5);
  color: white;
  border: 1px solid rgba(255, 255, 255, 0.3);
  width: 40px;
  height: 40px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  z-index: 10;
  transition: all 0.2s;
}

.nav-btn:hover {
  background: rgba(0, 0, 0, 0.8);
}

.nav-btn.prev {
  left: 10px;
}
.nav-btn.next {
  right: 10px;
}

.dots-container {
  position: absolute;
  bottom: 20px;
  left: 0;
  right: 0;
  display: flex;
  justify-content: center;
  gap: 8px;
}

.dot {
  width: 10px;
  height: 10px;
  border: 1px solid #555;
  background: #eee;
  cursor: pointer;
}

.dot.active {
  background: var(--cy-cyan);
  width: 20px;
}

/* --- Info Section --- */
.info-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
  position: relative;
}

/* --- Header --- */
.review-header {
  padding: 15px 20px;
  background-color: #f8f9fa;
  border-bottom: 1px solid #ddd;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar-img-container,
.avatar {
  width: 40px;
  height: 40px;
  border: 1px solid #555;
  overflow: hidden;
  flex-shrink: 0;
}

.avatar {
  background: #d1d8e0;
  color: #555;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  font-size: 16px;
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.nickname {
  font-weight: bold;
  font-size: 14px;
  color: #333;
  display: flex;
  align-items: center;
  gap: 6px;
}

.team-badge {
  background: var(--cy-bg-light);
  color: var(--cy-blue-light);
  font-size: 9px;
  padding: 1px 6px;
  border: 1px solid var(--cy-border-light);
  font-weight: 700;
}

.write-date {
  font-size: 11px;
  color: #999;
  margin-top: 2px;
}

.action-buttons {
  display: flex;
  gap: 6px;
}

.action-btn {
  background: #fff;
  border: 1px solid #ccc;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.1s;
  color: #666;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.action-btn:hover {
  transform: translate(1px, 1px);
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.05);
}

.action-btn:active {
  transform: translate(2px, 2px);
  box-shadow: none;
}

.action-btn.edit:hover {
  color: var(--cy-blue-light);
  border-color: var(--cy-blue-light);
}
.action-btn.delete:hover {
  color: #ff6b6b;
  border-color: #ff6b6b;
}

/* --- Main Scrollable Area --- */
.detail-main-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  background-image: linear-gradient(
      rgba(240, 240, 240, 0.5) 1px,
      transparent 1px
    ),
    linear-gradient(90deg, rgba(240, 240, 240, 0.5) 1px, transparent 1px);
  background-size: 20px 20px;
}

.detail-main-scroll::-webkit-scrollbar {
  width: 12px;
}
.detail-main-scroll::-webkit-scrollbar-track {
  background: #f0f0f0;
  border-left: 1px solid #ddd;
}
.detail-main-scroll::-webkit-scrollbar-thumb {
  background: #ccc;
  border: 2px solid #f0f0f0;
}

/* --- Metadata Badges --- */
.metadata-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.meta-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  border: 1px solid #555;
  font-size: 12px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
  background: white;
}

.meta-pill.location {
  color: #2e86de;
  border-color: #2e86de;
}
.meta-pill.travel-date {
  color: #666;
}

.meta-pill .icon {
  font-size: 14px;
}

/* Rating Badge */
.meta-pill.rating {
  color: #f1c40f;
  border-color: #f1c40f;
  background: #fffcf0;
  display: flex;
  align-items: center;
}

.meta-pill.rating .stars {
  display: flex;
  gap: 1px;
  margin: 0 4px;
}

.star-icon {
  width: 12px;
  height: 12px;
  color: #ddd; /* Empty color */
}

.star-icon.filled {
  color: #f1c40f; /* Filled color */
  fill: currentColor;
}

.rating-text {
  font-weight: bold;
  margin-left: 2px;
  color: #333;
}

/* --- Review Content --- */
.review-body {
  padding: 10px;
  background: white;
  border: 1px solid #eee;
  box-shadow: inset 2px 2px 4px rgba(0, 0, 0, 0.02);
}

.content {
  font-size: 14px;
  line-height: 1.7;
  color: #333;
  white-space: pre-wrap;
  word-break: break-all;
  margin: 0;
}

/* --- Likes --- */
.likes-section {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 15px;
  background: #fffcf0;
  border: 1px solid #ffeaa7;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.heart-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.1s;
}

.heart-icon {
  width: 22px;
  height: 22px;
  display: block;
}
.heart-icon.outline {
  color: #555;
}
.heart-icon.filled {
  color: #ff6b6b;
  fill: #ff6b6b;
}

.heart-btn:hover {
  transform: scale(1.1);
}

.likes-text {
  font-size: 12px;
  color: #666;
}
.likes-text strong {
  color: #333;
}
.likes-text.empty {
  color: #999;
  font-style: italic;
}

/* --- Comments --- */
.comments-header {
  font-size: 14px;
  font-weight: bold;
  margin-bottom: 15px;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

.comments-header::before {
  content: \"\25B6\";
  font-size: 10px;
  color: var(--cy-orange);
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.comment-item {
  display: flex;
  gap: 12px;
  padding-bottom: 15px;
  border-bottom: 1px dotted #ddd;
}

.comment-avatar {
  width: 32px;
  height: 32px;
  background: #f0f0f0;
  border: 1px solid #ccc;
  color: #777;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  flex-shrink: 0;
}

.comment-body {
  flex: 1;
}

.comment-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.comment-nickname {
  font-size: 13px;
  font-weight: bold;
  color: #333;
}
.comment-date {
  font-size: 10px;
  color: #aaa;
}

.comment-text {
  font-size: 13px;
  line-height: 1.5;
  color: #555;
}

.comment-actions {
  margin-left: auto;
  display: flex;
  gap: 4px;
}

.action-btn.small {
  width: 22px;
  height: 22px;
  background: transparent;
  border: none;
  color: #ccc;
  padding: 4px;
}

.action-btn.small:hover {
  color: var(--cy-blue-light);
}

/* --- Comment Edit Mode --- */
.edit-mode {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  background: #f9f9f9;
  padding: 10px;
  border: 1px solid #eee;
}

.edit-label {
  font-size: 10px;
  color: #999;
}

.edit-input {
  width: 100%;
  border: 1px solid #ddd;
  padding: 8px;
  font-size: 13px;
  outline: none;
}

.edit-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 6px;
}

.edit-buttons button {
  padding: 4px 12px;
  font-size: 11px;
  font-weight: bold;
  cursor: pointer;
  border: 1px solid #ccc;
  background: white;
}

.save-btn {
  background: var(--cy-blue-light) !important;
  color: white !important;
  border-color: var(--cy-blue-light) !important;
}

.empty-comments {
  text-align: center;
  padding: 20px 0;
  color: #aaa;
  font-size: 12px;
  border: 1px dashed #eee;
}

/* --- Comment Input --- */
.comment-input-section {
  padding: 15px 20px;
  background: #f8f9fa;
  border-top: 1px solid #ddd;
  display: flex;
  gap: 10px;
}

.comment-input {
  flex: 1;
  border: 1px solid #ccc;
  background: white;
  padding: 8px 12px;
  font-size: 13px;
  outline: none;
}

.comment-submit-btn {
  background: var(--cy-blue-light);
  color: white;
  border: 1px solid var(--cy-blue);
  padding: 0 15px;
  font-size: 13px;
  font-weight: bold;
  cursor: pointer;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.comment-submit-btn:hover {
  transform: translate(1px, 1px);
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.1);
}

/* --- Responsive --- */
@media (max-width: 768px) {
  .modal-content {
    flex-direction: column;
    overflow-y: auto;
    height: auto;
    max-height: none;
  }
  .image-section {
    height: 300px;
    flex: none;
    border-right: none;
    border-bottom: 1px solid #ccc;
  }
  .info-section {
    flex: none;
  }
  .detail-main-scroll {
    overflow-y: visible;
  }
}
</style>
