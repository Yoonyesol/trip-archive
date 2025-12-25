<script setup>
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { ref, defineProps, computed } from "vue";
import PinIcon from "@/assets/icons/PinIcon.vue";
import NotebookIcon from "@/assets/icons/NotebookIcon.vue";
import PencilIcon from "@/assets/icons/PencilIcon.vue";
import HeartIcon from "@/assets/icons/HeartIcon.vue";
import GradientBadge from "@/components/common/GradientBadge.vue";
import { useAuthStore } from "@/stores/auth";

const props = defineProps({
  target: {
    type: Object, // { id, name, type } or null
    default: null,
  },
});

const emit = defineEmits(["close"]);

const handleBack = () => {
  emit("close");
};

const tripStore = useTripPlanStore();
const authStore = useAuthStore();
const showWriteForm = ref(false);
const newReviewContent = ref("");

const filteredReviews = computed(() => {
  const allReviews = props.target
    ? tripStore.reviews.filter((r) => r.targetId === props.target.id)
    : tripStore.reviews;

  return allReviews.filter((r) => {
    // 1. PUBLIC/TEAM or no visibility set -> Always Show
    if (!r.visibility || r.visibility !== "PRIVATE") return true;

    // 2. PRIVATE -> Show only if I am the author
    return authStore.user && r.userId === authStore.user.id;
  });
});

const submitReview = () => {
  if (!newReviewContent.value.trim()) return;

  tripStore.addReview({
    writer: "나", // Should use authStore.user.nickname
    content: newReviewContent.value,
    photo: null,
    targetId: props.target ? props.target.id : null,
    targetName: props.target ? props.target.name : "전체",
  });

  newReviewContent.value = "";
  showWriteForm.value = false;
};
</script>

<template>
  <div class="review-board">
    <div class="board-header">
      <div class="header-left">
        <button
          v-if="target"
          class="back-btn"
          @click="handleBack"
          title="뒤로가기"
        >
          &lt;
        </button>
        <h3 v-if="target" class="retro-font">
          <PinIcon size="20" color="#333" />
          {{ target.name }} 후기
        </h3>
        <h3 v-else class="retro-font">
          <NotebookIcon size="20" color="#333" />
          전체 방명록
        </h3>
      </div>
      <button class="write-btn retro-font" @click="showWriteForm = true">
        글 남기기 <PencilIcon size="14" color="white" />
      </button>
    </div>

    <!-- Simple Write Form Overlay -->
    <div v-if="showWriteForm" class="write-form-overlay">
      <div v-if="target" class="target-badge">To. {{ target.name }}</div>
      <textarea
        v-model="newReviewContent"
        placeholder="솔직한 후기를 남겨주세요!"
        rows="4"
      ></textarea>
      <div class="form-actions">
        <button @click="showWriteForm = false">취소</button>
        <button class="submit" @click="submitReview">등록</button>
      </div>
    </div>

    <!-- 목록 -->
    <div class="masonry-grid">
      <div
        v-for="review in filteredReviews"
        :key="review.id"
        class="review-card"
      >
        <div class="card-header">
          <div class="writer-info">
            <span class="writer">{{ review.writer }}</span>
            <span v-if="review.targetName && !target" class="target-tag"
              >@{{ review.targetName }}</span
            >
            <GradientBadge
              v-if="review.visibility === 'PRIVATE'"
              text="나만보기"
              color="purple"
              size="small"
              :has-shadow="false"
            />
          </div>
          <span class="date">{{ review.date }}</span>
        </div>
        <div class="card-content">
          {{ review.content }}
        </div>
        <div class="card-footer">
          <button class="like-btn">
            <HeartIcon size="14" filled color="#ff6b6b" />
          </button>
        </div>
      </div>
    </div>

    <div v-if="filteredReviews.length === 0" class="empty-board">
      <span v-if="target"
        >'{{ target.name }}'에 대한 첫 후기를 남겨보세요!</span
      >
      <span v-else>작성된 방명록이 없습니다.<br />첫 글을 남겨보세요!</span>
    </div>
  </div>
</template>

<style scoped>
.review-board {
  height: 100%;
  background-color: var(--cy-bg-light);
  display: flex;
  flex-direction: column;
  position: relative;
}

.board-header {
  background: white;
  padding: 15px 20px;
  border-bottom: 1px solid var(--cy-border-light);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.back-btn {
  background: none;
  border: none;
  font-size: 24px;
  color: var(--cy-text-light);
  cursor: pointer;
  padding: 5px 10px;
  margin-left: -5px;
  transition: color 0.2s;
}

.back-btn:hover {
  color: var(--cy-blue);
}

.board-header h3 {
  margin: 0;
  color: var(--cy-text-black);
  font-size: 16px;
}

.write-btn {
  background: var(--cy-blue);
  color: white;
  border: none;
  padding: 6px 14px;
  border-radius: 20px;
  cursor: pointer;
  font-weight: bold;
  font-size: 13px;
}

.write-form-overlay {
  background: white;
  padding: 15px;
  border-bottom: 1px solid var(--cy-border-light);
  animation: slideDown 0.3s ease;
}

.target-badge {
  font-size: 12px;
  color: var(--cy-blue);
  font-weight: bold;
  margin-bottom: 5px;
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.write-form-overlay textarea {
  width: 100%;
  padding: 10px;
  border: 1px solid var(--cy-border-light);
  border-radius: 4px;
  resize: none;
  margin-bottom: 10px;
  font-family: inherit;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.form-actions button {
  padding: 5px 15px;
  border: 1px solid var(--cy-border-light);
  background: white;
  border-radius: 4px;
  cursor: pointer;
}

.form-actions button.submit {
  background: var(--cy-blue);
  color: white;
  border: none;
}

.masonry-grid {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
  align-content: start;
}

.review-card {
  background: white;
  border: 1px solid var(--cy-border-light);
  border-radius: 8px;
  padding: 15px;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--cy-text-light);
  align-items: center;
}

.writer-info {
  display: flex;
  gap: 6px;
  align-items: center;
}

.target-tag {
  background: var(--cy-bg-light);
  color: var(--cy-text-light);
  padding: 2px 5px;
  border-radius: 3px;
  font-size: 10px;
}

.like-btn {
  background: none;
  border: none;
  cursor: pointer;
  font-size: 14px;
}

.empty-board {
  padding: 50px;
  text-align: center;
  color: var(--cy-text-light);
  font-size: 14px;
  line-height: 1.6;
}
</style>
