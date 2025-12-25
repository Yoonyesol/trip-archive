<script setup>
import { computed } from "vue";
import { useModalStore } from "@/stores/modalStore";

const modalStore = useModalStore();

const handleConfirm = () => {
  if (modalStore.type === "confirm") {
    modalStore.closeAlert(true);
  } else {
    modalStore.closeAlert();
  }
};

const handleCancel = () => {
  modalStore.closeAlert(false);
};

const modalType = computed(() => {
  // 1. Check explicit type first
  if (modalStore.type === "error") return "error";
  if (modalStore.type === "success") return "success";
  if (modalStore.type === "warning") return "warning";
  if (modalStore.type === "confirm") return "warning"; // Reuse warning icon for confirm
  if (modalStore.type === "info") return "info";

  // 2. Fallback: infer from title
  if (modalStore.title === "ERROR!" || modalStore.title.includes("실패")) {
    return "error";
  }

  return "info";
});

const titleText = computed(() => {
  if (
    modalStore.title === "SYSTEM MESSAGE" ||
    modalStore.title === "CONFIRMATION" ||
    !modalStore.title
  ) {
    if (modalType.value === "error") return "Error";
    if (modalType.value === "success") return "Success";
    if (modalType.value === "warning") return "Question";
    return "Info alert";
  }
  return modalStore.title;
});

const styles = computed(() => {
  switch (modalStore.type) {
    case "error":
      return { bg: "#f8b7bd", btn: "var(--cy-red)", text: "var(--cy-red)" };
    case "success":
      return { bg: "#82cebd", btn: "var(--cy-green)", text: "var(--cy-green)" };
    case "warning":
    case "confirm":
      return {
        bg: "#ffcc80",
        btn: "var(--cy-orange)",
        text: "var(--cy-orange)",
      };
    case "info":
      return {
        bg: "var(--cy-bg-outer)",
        btn: "var(--cy-blue-light)",
        text: "var(--cy-blue-light)",
      };
    default:
      return {
        bg: "var(--cy-bg-outer)",
        btn: "var(--cy-blue-light)",
        text: "var(--cy-blue-light)",
      };
  }
});
</script>

<template>
  <div v-if="modalStore.isOpen" class="modal-overlay">
    <div class="ref-design-window">
      <!-- Top Right Close X -->
      <button class="top-close-btn" @click="handleCancel">×</button>

      <!-- Background Shape (Circle/Triangle) in Top-Left -->
      <div
        class="bg-shape"
        :style="{ backgroundColor: styles.bg }"
        :class="modalType"
      >
        <!-- Icon inside the shape -->
        <div class="shape-icon">
          <svg
            v-if="modalType === 'error'"
            class="w-16 h-16 text-white"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="3"
              d="M6 18L18 6M6 6l12 12"
            />
          </svg>
          <svg
            v-else-if="modalType === 'success'"
            class="w-16 h-16 text-white"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="3"
              d="M5 13l4 4L19 7"
            />
          </svg>
          <svg
            v-else-if="modalType === 'warning' || modalType === 'confirm'"
            class="w-16 h-16 text-white"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="3"
              d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
            />
          </svg>
          <svg
            v-else
            class="w-16 h-16 text-white"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="3"
              d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
            />
          </svg>
        </div>
      </div>

      <!-- Main Content Container (Pushed right) -->
      <div class="content-container" :style="{ '--theme-accent': styles.text }">
        <h2 class="modal-title" :style="{ color: styles.text }">
          {{ titleText }}
        </h2>
        <p class="modal-msg" v-html="modalStore.message"></p>

        <div class="btn-group">
          <button
            v-if="modalStore.type === 'confirm'"
            class="action-btn cancel"
            @click="handleCancel"
          >
            CANCEL
          </button>
          <button
            class="action-btn"
            @click="handleConfirm"
            :style="{ backgroundColor: styles.btn }"
          >
            {{ modalStore.type === "confirm" ? "OK" : "CLOSE" }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.4);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;
  backdrop-filter: blur(2px);
}

.ref-design-window {
  width: 380px;
  background: white;
  border-radius: 8px; /* Slightly rounded card */
  position: relative;
  overflow: hidden; /* Clips the big circle */
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.2);
  display: flex;
  flex-direction: column;
}

.top-close-btn {
  position: absolute;
  top: 10px;
  right: 15px;
  background: none;
  border: none;
  font-size: 24px;
  color: var(--cy-border-medium);
  cursor: pointer;
  z-index: 10;
}

.bg-shape {
  position: absolute;
  top: -50px;
  left: -50px;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  display: flex;
  align-items: flex-end;
  justify-content: flex-end;
  padding: 0 35px 35px 0;
  box-sizing: border-box;
}

.shape-icon {
  width: 50px;
  height: 50px;
}

.w-16 {
  width: 100%;
}
.h-16 {
  height: 100%;
}
.text-white {
  color: white;
}

.content-container {
  padding: 80px 30px 30px 30px; /* Top padding clears the circle */
  text-align: right; /* Aligned right/center like the image */
  display: flex;
  flex-direction: column;
  align-items: flex-end; /* Align items to the right */
}

.modal-title {
  font-family: var(--font-retro);
  font-size: 24px;
  margin: 0 0 10px 0;
  font-weight: bold;
}

.modal-msg {
  color: var(--cy-text-dark);
  font-size: 14px;
  margin-bottom: 25px;
  line-height: 1.5;
  width: 100%;
  text-align: right;
  word-break: keep-all;
}

.modal-msg :deep(b) {
  color: var(--theme-accent, #54a0ff);
  font-weight: 800;
}

.btn-group {
  display: flex;
  gap: 10px;
}

.action-btn {
  font-family: var(--font-retro);
  border: none;
  color: white;
  padding: 10px 40px;
  border-radius: 4px;
  font-size: 14px;
  cursor: pointer;
  font-weight: bold;
  letter-spacing: 1px;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
  transition: transform 0.1s;
}

.action-btn.cancel {
  background-color: var(--cy-grey);
  color: var(--cy-text-light);
}

.action-btn:active {
  transform: scale(0.98);
}
</style>
