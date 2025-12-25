<script setup>
import { defineProps, defineEmits } from "vue";
import BaseModal from "@/components/common/BaseModal.vue";

const props = defineProps({
  isVisible: {
    type: Boolean,
    required: true,
  },
  targetCityName: {
    type: String,
    default: "",
  },
});

const emit = defineEmits(["confirm", "cancel", "close"]);

const handleConfirm = () => {
  emit("confirm");
};

const handleCancel = () => {
  emit("cancel");
};

const handleOverlayClick = () => {
  emit("close");
};
</script>

<template>
  <BaseModal
    :show="isVisible"
    title="리뷰 남기기"
    maxWidth="350px"
    @close="$emit('close')"
  >
    <div class="modal-body-container">
      <p class="confirm-text">
        <span class="confirm-area">{{ targetCityName }}</span>
        지역을 색칠했습니다!<br />바로 리뷰를 작성하시겠습니까?
      </p>
      <div class="modal-footer center">
        <button @click="handleConfirm" class="cy-btn primary">리뷰쓰기</button>
        <button @click="handleCancel" class="cy-btn">취소</button>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.modal-body-container {
  padding: 25px;
  display: flex;
  flex-direction: column;
  text-align: center;
}

.confirm-text {
  margin: 20px 0;
  line-height: 1.5;
}

.confirm-area {
  color: var(--cy-orange);
  font-weight: bold;
}

.modal-footer.center {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-top: 20px;
}

/* Common cy-btn styles are usually global, but if needed we can rely on global CSS or add scoped if specific tweaks needed. 
   Assuming .cy-btn is global based on KoreaMap.vue usage.
*/
.cy-btn {
  /* Inherit global styles */
}
</style>
