<script setup>
import { ref, computed, watch } from "vue";
import BaseModal from "@/components/common/BaseModal.vue";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useMapStore } from "@/stores/mapStore";
import { useModalStore } from "@/stores/modalStore";
import { generateReviewDraft } from "@/services/aiReviewService";
import StarIcon from "@/assets/icons/StarIcon.vue";
import CloseIcon from "@/assets/icons/CloseIcon.vue";
import RetroSpinner from "@/components/common/RetroSpinner.vue";
import { VISIBILITY } from "@/constants/visibility";
import { extractRegionFromAddress } from "@/utils/addressUtils";

const props = defineProps({
  show: {
    type: Boolean,
    required: true,
  },
  mode: {
    type: String,
    default: "manual", // 'trip' or 'manual'
  },
  // trip 모드용
  place: {
    type: Object,
    default: null,
  },
  // manual 모드용
  initialRegion: {
    type: String,
    default: "",
  },
  reviewToEdit: {
    type: Object,
    default: null,
  },
});

const emit = defineEmits(["close", "saved", "complete"]);

const tripStore = useTripPlanStore();
const mapStore = useMapStore();
const modalStore = useModalStore();
const fileInput = ref(null);
const activeImageIndex = ref(0);

// 공통 필드
const rating = ref(5);
const hoverRating = ref(0);
const reviewText = ref("");
const images = ref([null, null, null]);
const imageFiles = ref([null, null, null]);
const privacy = ref(VISIBILITY.TEAM); // private, team, public

// manual 모드 전용 필드
const region = ref("");
const startDate = ref(new Date().toISOString().split("T")[0]);
const endDate = ref(new Date().toISOString().split("T")[0]);
const addPlaceDetail = ref(false);
const placeName = ref("");
const placeCategory = ref("");

// trip 모드 전용
const isDrafting = ref(false);
const isSubmitting = ref(false);
const draggedIndex = ref(null);

const stars = [1, 2, 3, 4, 5];
const displayRating = computed(() => hoverRating.value || rating.value);

const isTripMode = computed(() => props.mode === "trip");
const isManualMode = computed(() => props.mode === "manual");

// 공개 범위 옵션 (모드에 따라 다름)
const privacyOptions = computed(() => {
  if (isTripMode.value) {
    return [
      {
        value: VISIBILITY.PRIVATE,
        label: "🔐 나만 보기",
        hint: "나만 볼 수 있어요",
      },
      {
        value: VISIBILITY.TEAM,
        label: "👥 팀 멤버만",
        hint: "이 여행 팀원만 볼 수 있어요",
      },
      {
        value: VISIBILITY.PUBLIC,
        label: "🌍 전체 공개",
        hint: "모든 사람이 볼 수 있어요",
      },
    ];
  } else {
    return [
      {
        value: VISIBILITY.PRIVATE,
        label: "🔐 나만 보기",
        hint: "나만 볼 수 있어요",
      },
      {
        value: VISIBILITY.PUBLIC,
        label: "🌍 전체 공개",
        hint: "모든 사람이 볼 수 있어요",
      },
    ];
  }
});

const privacyHint = computed(() => {
  const option = privacyOptions.value.find((o) => o.value === privacy.value);
  return option ? option.hint : "";
});

// [FIX] 수동 모드 지역 선택 목록: 선택된 값이 목록에 없더라도 표시될 수 있도록 보정
const regionOptions = computed(() => {
  const options = [...mapStore.visitedRegions];
  if (region.value) {
    const exists = options.some((o) => o.full === region.value);
    if (!exists) {
      // 현재 저장된 값이 목록에 없으면(예: '강원도' 등 광역 단위만 있을 때) 목록 맨 앞에 임시 추가
      options.unshift({
        full: region.value,
        province: region.value.split(" ")[0],
        city: region.value.split(" ")[1] || region.value.split(" ")[0],
      });
    }
  }
  return options;
});

// Watch for modal open
watch(
  () => props.show,
  (newVal) => {
    if (newVal) {
      // 초기화
      rating.value = 5;
      hoverRating.value = 0;
      reviewText.value = "";
      reviewText.value = "";
      images.value = [null, null, null];
      imageFiles.value = [null, null, null];
      activeImageIndex.value = 0;
      isDrafting.value = false;
      isSubmitting.value = false;

      if (isTripMode.value) {
        // trip 모드: 기본값 팀 멤버만
        privacy.value = VISIBILITY.TEAM;
        placeName.value = props.place?.title || "";
      } else {
        // manual 모드
        privacy.value = VISIBILITY.PUBLIC;
        region.value = props.initialRegion || "";
        startDate.value = new Date().toISOString().split("T")[0];
        endDate.value = new Date().toISOString().split("T")[0];
        addPlaceDetail.value = false;
        placeName.value = "";
        placeCategory.value = "";

        // 지역 목록이 필요하므로 fetch
        if (mapStore.visitedRegions.length === 0) {
          mapStore.fetchMapRegions();
        } else {
          mapStore.fetchMapRegions();
        }
      }

      // 수정 모드인 경우 (공통 처리)
      if (props.reviewToEdit) {
        reviewText.value =
          props.reviewToEdit.content || props.reviewToEdit.text;
        rating.value = props.reviewToEdit.rating || 5;

        if (isManualMode.value) {
          region.value = props.reviewToEdit.region;
          startDate.value =
            props.reviewToEdit.startDate || props.reviewToEdit.date;
          endDate.value = props.reviewToEdit.endDate || props.reviewToEdit.date;

          if (props.reviewToEdit.placeName) {
            addPlaceDetail.value = true;
            placeName.value = props.reviewToEdit.placeName;
          }
        }

        // 공개 범위 설정
        if (props.reviewToEdit.visibility) {
          privacy.value = props.reviewToEdit.visibility.toUpperCase();
        } else if (props.reviewToEdit.scope) {
          privacy.value = props.reviewToEdit.scope.toUpperCase();
        } else if (props.reviewToEdit.isPublic !== undefined) {
          privacy.value = props.reviewToEdit.isPublic
            ? VISIBILITY.PUBLIC
            : VISIBILITY.PRIVATE;
        }

        // 이미지 로드
        if (
          props.reviewToEdit.images &&
          Array.isArray(props.reviewToEdit.images)
        ) {
          props.reviewToEdit.images.slice(0, 3).forEach((img, idx) => {
            images.value[idx] = img;
          });
        } else if (props.reviewToEdit.image) {
          images.value[0] = props.reviewToEdit.image;
        }
      }
    }
  }
);

// 별점 핸들러
const handleStarClick = (star) => {
  rating.value = star;
};

const handleStarHover = (star) => {
  hoverRating.value = star;
};

const handleStarLeave = () => {
  hoverRating.value = 0;
};

// 이미지 핸들러
const handleSlotClick = (index) => {
  activeImageIndex.value = index;
  fileInput.value.click();
};

const handleFileUpload = (event) => {
  const file = event.target.files[0];
  if (file) {
    imageFiles.value[activeImageIndex.value] = file;
    const reader = new FileReader();
    reader.onload = (e) => {
      images.value[activeImageIndex.value] = e.target.result;
    };
    reader.readAsDataURL(file);
  }
  event.target.value = "";
};

const removeImage = (index) => {
  images.value[index] = null;
  imageFiles.value[index] = null;
  if (activeImageIndex.value === index) {
    const nextIndex = images.value.findIndex((img) => img !== null);
    activeImageIndex.value = nextIndex !== -1 ? nextIndex : 0;
  }
};

const handleDragStart = (idx) => {
  draggedIndex.value = idx;
};

const handleDragOver = (e) => {
  e.preventDefault();
  e.dataTransfer.dropEffect = "move";
};

const handleDrop = (idx) => {
  if (draggedIndex.value === null || draggedIndex.value === idx) return;

  const newImages = [...images.value];
  const newFiles = [...imageFiles.value];

  // Swap locations
  const tempImg = newImages[draggedIndex.value];
  const tempFile = newFiles[draggedIndex.value];

  newImages[draggedIndex.value] = newImages[idx];
  newFiles[draggedIndex.value] = newFiles[idx];

  newImages[idx] = tempImg;
  newFiles[idx] = tempFile;

  images.value = newImages;
  imageFiles.value = newFiles;

  // If we swapped the currently active image, update the active index
  if (activeImageIndex.value === draggedIndex.value) {
    activeImageIndex.value = idx;
  } else if (activeImageIndex.value === idx) {
    activeImageIndex.value = draggedIndex.value;
  }

  draggedIndex.value = null;
};

const nextImage = () => {
  activeImageIndex.value = (activeImageIndex.value + 1) % 3;
};

const prevImage = () => {
  activeImageIndex.value = (activeImageIndex.value - 1 + 3) % 3;
};

// AI 초안 작성 (양쪽 모두 사용 가능)
const handleDraftReview = async () => {
  if (isDrafting.value || isSubmitting.value) return;

  try {
    isDrafting.value = true;

    let area = "";
    let place = "";

    if (isTripMode.value) {
      // Trip 모드: place 객체에서 추출
      const address = props.place.address_name || props.place.address || "";
      area = address || "여행지";
      place = props.place.title;
    } else {
      // Manual 모드: 사용자 입력에서 추출
      area = region.value || "여행지";
      place = addPlaceDetail.value && placeName.value ? placeName.value : area;
    }

    const draft = await generateReviewDraft(
      area,
      place,
      rating.value,
      "",
      reviewText.value
    );
    reviewText.value = draft;
  } catch (error) {
    modalStore.openAlert(
      "AI 초안 작성에 실패했습니다.",
      "AI 초안 작성 실패",
      "warning"
    );
  } finally {
    isDrafting.value = false;
  }
};

// 저장/완료
const handleSave = async () => {
  if (isSubmitting.value) return;

  // 유효성 검사
  if (isManualMode.value) {
    if (!region.value) {
      await modalStore.openAlert(
        "지역을 선택해주세요.",
        "지역 입력",
        "warning"
      );
      return;
    }
  }

  try {
    isSubmitting.value = true;

    const validImageFiles = imageFiles.value.filter((img) => img !== null);

    if (isTripMode.value) {
      // 여행 계획방 모드 -> 실제 리뷰 API 호출
      // 1. 데이터 추출 (공통 유틸리티 사용)
      const address = props.place.address_name || props.place.address || "";
      const targetRegion = extractRegionFromAddress(address) || "전국";

      const tripId = tripStore.tripInfo.id;

      if (props.reviewToEdit) {
        // 수정 모드 (UPDATE)
        const existingUrls = images.value.filter(
          (img, idx) => img !== null && imageFiles.value[idx] === null
        );

        await mapStore.updateReview(
          props.reviewToEdit.id,
          {
            region: targetRegion,
            placeName: props.place.title,
            rating: rating.value,
            content: reviewText.value,
            visibility: privacy.value,
            startDate: tripStore.tripInfo.startDate,
            endDate: tripStore.tripInfo.endDate,
            tripId: tripId,
            existingUrls: existingUrls,
          },
          validImageFiles
        );
      } else {
        // 추가 모드 (CREATE)
        await mapStore.addReview(
          targetRegion,
          props.place.title,
          rating.value,
          reviewText.value,
          privacy.value,
          tripStore.tripInfo.startDate,
          tripStore.tripInfo.endDate,
          validImageFiles,
          tripId
        );
      }

      // 3. 로컬 상태 업데이트 (방문 완료 처리 및 목록 갱신)
      const validImages = images.value.filter((img) => img !== null);
      await tripStore.completeVisit(
        props.place,
        rating.value,
        reviewText.value,
        privacy.value,
        validImages
      );

      // 4. 팀 지도 업데이트 (리뷰 작성 시 자동 색칠)
      try {
        const { useTripMapStore } = await import("@/stores/tripMapStore");
        const tripMapStore = useTripMapStore();
        // 아직 하단의 지도 색칠 API는 미구현 상태
        await tripMapStore.updateTeamMapOnReview(tripId, targetRegion);
      } catch (error) {
        console.error("팀 지도 업데이트 실패 (비치명적):", error);
      }

      // 최신 리뷰 목록 재조회
      await tripStore.fetchPlaceReviews(tripId, props.place.id);

      emit("complete");
    } else {
      // 지도 탭 모드 (Manual)
      if (props.reviewToEdit) {
        // 기존 이미지 URL 추출
        const existingUrls = images.value.filter(
          (img, idx) => img !== null && imageFiles.value[idx] === null
        );

        await mapStore.updateReview(
          props.reviewToEdit.id,
          {
            region: region.value,
            placeName: addPlaceDetail.value ? placeName.value : "",
            rating: rating.value,
            content: reviewText.value,
            visibility: privacy.value,
            startDate: startDate.value,
            endDate: endDate.value,
            tripId: props.reviewToEdit.tripId,
            existingUrls: existingUrls,
          },
          validImageFiles
        );
      } else {
        await mapStore.addReview(
          region.value,
          addPlaceDetail.value ? placeName.value : "",
          rating.value,
          reviewText.value,
          privacy.value,
          startDate.value,
          endDate.value,
          validImageFiles,
          null
        );
      }
      emit("saved");
    }

    closeModal();
  } catch (error) {
    console.error("리뷰 저장/수정 중 처리되지 않은 에러:", error);
  } finally {
    isSubmitting.value = false;
  }
};

const closeModal = () => {
  emit("close");
};
</script>

<template>
  <BaseModal
    :show="show"
    :title="reviewToEdit ? 'EDIT_MEMORY' : 'RECORD_NEW_MEMORIES'"
    maxWidth="900px"
    @close="closeModal"
  >
    <div class="modal-inner-content-grid">
      <div class="modal-inner-content">
        <!-- 헤더 -->
        <div class="modal-header">
          <div class="header-titles">
            <div class="header-top-row">
              <h3 class="retro-font">
                {{
                  isTripMode
                    ? place?.title || "방문 완료"
                    : reviewToEdit?.placeName ||
                      (reviewToEdit ? "기록 수정하기" : "새로운 추억 기록하기")
                }}
              </h3>
              <span
                v-if="isTripMode && place?.category"
                class="header-category"
              >
                {{ place.category }}
              </span>
            </div>
            <p v-if="isTripMode" class="header-address">
              {{
                place?.address_name || place?.address || "주소 정보가 없습니다."
              }}
            </p>
          </div>
        </div>

        <div class="modal-body">
          <!-- 좌측: 이미지 -->
          <div class="left-col">
            <!-- 메인 이미지 프리뷰 -->
            <div class="main-preview">
              <div class="carousel-container">
                <img
                  v-if="images[activeImageIndex]"
                  :src="images[activeImageIndex]"
                  class="preview-img"
                />
                <div v-else class="empty-preview">
                  <span>📷</span>
                  <p>사진 없음</p>
                </div>

                <button
                  v-if="images.some((img) => img)"
                  class="nav-btn prev"
                  @click.stop="prevImage"
                >
                  ‹
                </button>
                <button
                  v-if="images.some((img) => img)"
                  class="nav-btn next"
                  @click.stop="nextImage"
                >
                  ›
                </button>

                <div class="dots-container">
                  <span
                    v-for="(img, idx) in 3"
                    :key="idx"
                    class="dot"
                    :class="{ active: activeImageIndex === idx }"
                    @click.stop="activeImageIndex = idx"
                  ></span>
                </div>
              </div>
            </div>

            <!-- 썸네일 슬롯 -->
            <div class="thumbnail-slots">
              <div
                v-for="(img, idx) in 3"
                :key="idx"
                class="slot"
                :class="{
                  active: activeImageIndex === idx,
                  dragging: draggedIndex === idx,
                }"
                :draggable="images[idx] !== null"
                @click="handleSlotClick(idx)"
                @dragstart="handleDragStart(idx)"
                @dragover="handleDragOver"
                @drop="handleDrop(idx)"
              >
                <img v-if="images[idx]" :src="images[idx]" />
                <div v-else class="slot-placeholder">+</div>
                <button
                  v-if="images[idx]"
                  class="remove-btn"
                  @click.stop="removeImage(idx)"
                >
                  ×
                </button>
              </div>
            </div>
            <p class="reorder-hint">
              💡 이미지를 드래그하여 순서를 변경할 수 있습니다.
            </p>

            <input
              type="file"
              ref="fileInput"
              @change="handleFileUpload"
              accept="image/*"
              hidden
            />
          </div>

          <!-- 우측: 입력 필드 -->
          <div class="right-col">
            <!-- manual 모드: 지역 -->
            <div v-if="isManualMode" class="form-row">
              <label>지역</label>
              <select v-model="region" class="input-field">
                <option value="" disabled>지역을 선택하세요</option>
                <option
                  v-for="r in regionOptions"
                  :key="r.full"
                  :value="r.full"
                >
                  {{ r.full }}
                </option>
              </select>
            </div>

            <!-- 장소명 -->
            <div class="form-row">
              <label>📍 장소명</label>
              <input
                type="text"
                v-model="placeName"
                :placeholder="isTripMode ? place?.title : '예: 멀티캠퍼스 역삼'"
                class="input-field"
              />
            </div>

            <!-- manual 모드: 여행 기간 -->
            <div v-if="isManualMode" class="form-row">
              <label>📅 여행 기간</label>
              <div class="period-box">
                <input type="date" v-model="startDate" class="date-input" />
                <span class="arrow-sep">→</span>
                <input type="date" v-model="endDate" class="date-input" />
              </div>
            </div>

            <!-- 별점 -->
            <div class="form-row">
              <label>별점</label>
              <div class="stars-container">
                <div class="stars">
                  <button
                    v-for="star in stars"
                    :key="star"
                    class="star-btn"
                    @click="handleStarClick(star)"
                    @mouseenter="handleStarHover(star)"
                    @mouseleave="handleStarLeave"
                    :disabled="isSubmitting"
                  >
                    <StarIcon :size="32" :filled="star <= displayRating" />
                  </button>
                </div>
                <div class="rating-text">{{ rating }}점 / 5점</div>
              </div>
            </div>

            <!-- 리뷰 내용 -->
            <div class="form-row grow">
              <div class="label-with-ai">
                <label>리뷰 <span class="optional">(선택사항)</span></label>
                <button
                  class="ai-btn"
                  @click="handleDraftReview"
                  :disabled="isDrafting || isSubmitting"
                >
                  ✨ AI 초안
                </button>
              </div>
              <textarea
                v-model="reviewText"
                placeholder="어떤 추억이 있었나요?"
                class="textarea-field"
                :disabled="isSubmitting"
                :class="{ shimmer: isDrafting }"
                maxlength="500"
              ></textarea>
              <div class="char-count">{{ reviewText.length }} / 500</div>
            </div>

            <!-- 공개 범위 -->
            <div class="form-row privacy-section">
              <label>공개 범위</label>
              <div class="privacy-options">
                <label
                  v-for="option in privacyOptions"
                  :key="option.value"
                  class="privacy-option"
                >
                  <input
                    type="radio"
                    v-model="privacy"
                    :value="option.value"
                    :disabled="isSubmitting"
                  />
                  <span>{{ option.label }}</span>
                </label>
              </div>
              <p class="privacy-hint">{{ privacyHint }}</p>
            </div>
            <!-- 스크롤 시 하단 여백 확보를 위한 스페이서 -->
            <div class="modal-bottom-spacer"></div>
          </div>
        </div>

        <!-- 푸터 -->
        <div class="modal-footer">
          <button
            @click="closeModal"
            class="btn-cancel"
            :disabled="isSubmitting"
          >
            취소
          </button>
          <button
            @click="handleSave"
            class="btn-primary"
            :disabled="isSubmitting"
          >
            <span v-if="!isSubmitting">
              {{ isTripMode ? "완료" : reviewToEdit ? "수정완료" : "기록하기" }}
            </span>
            <span v-else class="loading">
              <span class="spinner"></span>
              처리 중...
            </span>
          </button>
        </div>

        <!-- AI Drafting Spinner -->
        <RetroSpinner v-if="isDrafting" text="AI WRITING..." />
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.modal-inner-content-grid {
  display: flex;
  flex-direction: column;
}

.modal-header {
  padding: 24px;
}

.modal-inner-content {
  display: flex;
  flex-direction: column;
  flex: 1;
  overflow: hidden;
  background-image: linear-gradient(
      rgba(240, 240, 240, 0.5) 1px,
      transparent 1px
    ),
    linear-gradient(90deg, rgba(240, 240, 240, 0.5) 1px, transparent 1px);
  background-size: 20px 20px;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 25px;
  background: #f8f9fa;
  border-bottom: 1px solid #ddd;
}

.modal-header h3 {
  margin: 0;
  font-size: 18px;
  color: #333;
}

.header-top-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-category {
  font-size: 11px;
  color: var(--cy-blue-light);
  background: var(--cy-bg-light);
  padding: 2px 8px;
  border: 1px solid var(--cy-border-light);
  font-weight: 500;
  border-radius: 2px;
}

.header-address {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.modal-body {
  display: flex;
  gap: 25px;
  padding: 20px 25px 40px; /* 하단 패딩 충분히 추가 */
  overflow-y: auto;
  flex: 1;
  max-height: 70vh; /* 브라우저 높이에 따라 유동적으로 조절되도록 */
}

/* 좌측 컬럼 - 이미지 */
.left-col {
  width: 40%;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.main-preview {
  width: 100%;
  aspect-ratio: 1;
  background: #222;
  border: 1px solid #555;
  position: relative;
  overflow: hidden;
}

.carousel-container {
  width: 100%;
  height: 100%;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

.preview-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.empty-preview {
  color: #999;
  text-align: center;
}

.empty-preview span {
  font-size: 40px;
}

.nav-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  background: rgba(0, 0, 0, 0.5);
  color: white;
  border: 1px solid rgba(255, 255, 255, 0.2);
  width: 32px;
  height: 32px;
  cursor: pointer;
  font-size: 20px;
  z-index: 10;
}

.nav-btn.prev {
  left: 8px;
}
.nav-btn.next {
  right: 8px;
}

.dots-container {
  position: absolute;
  bottom: 12px;
  left: 0;
  right: 0;
  display: flex;
  justify-content: center;
  gap: 6px;
}

.dot {
  width: 8px;
  height: 8px;
  border: 1px solid #555;
  background: #eee;
  cursor: pointer;
}

.dot.active {
  background: var(--cy-cyan);
  width: 16px;
}

.thumbnail-slots {
  display: flex;
  gap: 8px;
  height: 70px;
}

.slot {
  flex: 1;
  background: white;
  border: 1px solid #ccc;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.slot:hover {
  border-color: var(--cy-blue-light);
}

.slot.active {
  border: 2px solid var(--cy-blue-light);
}

.slot img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.slot-placeholder {
  font-size: 20px;
  color: #ccc;
}

.remove-btn {
  position: absolute;
  top: 2px;
  right: 2px;
  background: #ff6b6b;
  color: white;
  border: 1px solid #555;
  width: 18px;
  height: 18px;
  font-size: 11px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.reorder-hint {
  font-size: 10px;
  color: #999;
  text-align: center;
}

/* 우측 컬럼 - 입력 필드 */
.right-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.modal-bottom-spacer {
  height: 40px;
  flex-shrink: 0;
}

.form-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-row label,
.label-with-ai label {
  font-size: 13px !important;
  font-weight: bold;
  color: #333;
  display: flex;
  align-items: center;
  gap: 4px;
}

.optional {
  font-size: 11px;
  font-weight: normal;
  color: #888;
  margin-left: 2px;
}

.input-field,
.textarea-field {
  padding: 8px 10px;
  border: 1px solid #ccc;
  font-size: 13px;
  background: white;
  box-shadow: inset 1px 1px 2px rgba(0, 0, 0, 0.05);
}

.input-field:focus,
.textarea-field:focus {
  outline: none;
  border-color: var(--cy-blue-light);
}

.textarea-field {
  resize: none;
  height: 100px;
  font-size: 12px;
}

.char-count {
  text-align: right;
  font-size: 10px;
  color: #999;
  margin-top: -2px;
}

/* 장소 세부 정보 */
.place-detail-wrapper {
  background: white;
  border: 1px solid #ccc;
  padding: 0;
  overflow: hidden;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.place-detail-header {
  padding: 10px 12px;
  background: #f8f9fa;
  display: flex;
  align-items: center;
  gap: 8px;
  border-bottom: 1px dashed #ddd;
}

.place-detail-header:hover {
  background: #f0f7ff;
}

.checkbox-custom {
  width: 16px;
  height: 16px;
  border: 1px solid #555;
  background: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: bold;
}

.checkbox-custom.checked {
  background: var(--cy-blue-light);
  color: white;
  border-color: var(--cy-blue);
}

.place-detail-header .label-text {
  font-size: 12px;
  font-weight: bold;
  color: #333;
}

.helper-text {
  color: var(--cy-blue-light);
  font-size: 9px !important;
  margin-left: auto;
}

.place-inputs-box {
  padding: 12px;
  background: #fffcf5;
}

.place-input-row {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.small-label {
  font-size: 10px;
  color: #888;
  font-weight: bold;
}

/* 여행 기간 박스 */
.period-box {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #f0f7ff;
  border: 1px solid var(--cy-blue-light);
  padding: 6px 10px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.date-input {
  flex: 1;
  border: 1px solid #ccc;
  background: white;
  font-size: 12px;
  padding: 4px 8px;
  outline: none;
  color: #333;
  font-family: inherit;
}

.arrow-sep {
  color: var(--cy-blue-light);
  font-size: 14px;
  font-weight: bold;
}

/* 별점 */
.stars-container {
  display: flex;
  align-items: center;
  gap: 10px;
}

.star-btn {
  background: none;
  border: none;
  padding: 2px;
  cursor: pointer;
}

.rating-text {
  font-size: 12px;
  font-weight: bold;
  color: #555;
}

/* AI 버튼 */
.label-with-ai {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.ai-btn {
  background: white;
  color: var(--cy-blue-light);
  border: 1px solid var(--cy-blue-light);
  padding: 3px 10px;
  font-size: 11px;
  cursor: pointer;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.05);
}

.ai-btn:hover:not(:disabled) {
  background: var(--cy-bg-light);
  transform: translate(1px, 1px);
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.05);
}

/* 공개 범위 */
.privacy-section {
  background: #f8f9fa;
  border: 1px solid #ddd;
  padding: 12px;
}

.privacy-options {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 5px;
}

.privacy-option {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  background: white;
  border: 1px solid #ddd;
  cursor: pointer;
}

.privacy-option:hover {
  border-color: var(--cy-blue-light);
}

.privacy-option span {
  font-size: 13px;
}

.privacy-hint {
  font-size: 11px;
  color: #999;
  margin-top: 5px;
}

/* 푸터 */
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 15px 25px;
  background: #f8f9fa;
  border-top: 1px solid #ddd;
}

.btn-cancel,
.btn-primary {
  padding: 8px 20px;
  font-size: 13px;
  font-weight: bold;
  cursor: pointer;
  border: 1px solid #ccc;
  transition: all 0.1s;
}

.btn-cancel {
  background: white;
  color: #666;
}

.btn-cancel:hover {
  background: #eee;
}

.btn-primary {
  background: var(--cy-blue-light) !important;
  color: white !important;
  border-color: var(--cy-blue) !important;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.1);
}

.btn-primary:hover:not(:disabled) {
  transform: translate(1px, 1px);
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.btn-primary:active:not(:disabled) {
  transform: translate(3px, 3px);
  box-shadow: none;
}

.loading {
  display: flex;
  align-items: center;
  gap: 6px;
}

.spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 768px) {
  .modal-body {
    flex-direction: column;
  }
  .left-col {
    width: 100%;
  }
}
</style>
