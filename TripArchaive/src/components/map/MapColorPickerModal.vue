<script setup>
import { defineProps, defineEmits } from "vue";
import BaseModal from "@/components/common/BaseModal.vue";

const props = defineProps({
  isVisible: {
    type: Boolean,
    required: true,
  },
  position: {
    type: Object,
    default: () => ({ x: 0, y: 0 }),
  },
  targetCity: {
    type: String,
    default: null,
  },
  colorPalette: {
    type: Array,
    required: true,
  },
  isRegionColored: {
    type: Boolean,
    default: false,
  },
});

const emit = defineEmits([
  "close",
  "select-color",
  "request-review",
  "view-feed",
]);

const handleSelectColor = (hex) => {
  emit("select-color", hex);
};

const handleRequestReview = () => {
  emit("request-review");
};

const handleViewFeed = () => {
  emit("view-feed");
};

const handleOverlayClick = () => {
  emit("close");
};
</script>

<template>
  <BaseModal
    :show="isVisible"
    :title="targetCity ? targetCity.split(' ')[1] : '색상 선택'"
    maxWidth="200px"
    @close="$emit('close')"
  >
    <div class="color-picker-window" @click.stop>
      <div class="color-options">
        <div
          v-for="color in colorPalette"
          :key="color.name"
          class="color-option"
          @click="handleSelectColor(color.hex)"
        >
          <div
            class="color-circle"
            :style="{ backgroundColor: color.hex }"
          ></div>
          <span class="color-name">{{ color.name }}</span>
        </div>
      </div>

      <div class="popup-buttons">
        <button
          v-if="isRegionColored"
          @click="handleRequestReview"
          class="cy-btn primary small"
        >
          리뷰 작성
        </button>
        <button @click="handleViewFeed" class="cy-btn secondary small">
          구경하기
        </button>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.color-picker-window {
  background-color: var(--cy-white);
  padding: 15px;
  display: flex;
  flex-direction: column;
}

.color-picker-popup h5 {
  margin: 0 0 10px 0;
  text-align: center;
  color: var(--cy-text-black);
  font-size: 14px;
}

.color-options {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.color-option {
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
}

.color-circle {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: 1px solid var(--cy-border-light);
  margin-bottom: 5px;
  transition: transform 0.2s;
}

.color-option:hover .color-circle {
  transform: scale(1.1);
  border-color: var(--cy-text-black);
}

.color-name {
  font-size: 10px;
  color: var(--cy-text-light);
}

.popup-buttons {
  display: flex;
  gap: 5px;
  justify-content: center;
  margin-top: 10px;
}
</style>
