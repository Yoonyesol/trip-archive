import { ref } from "vue";
import { defineStore } from "pinia";

export const useModalStore = defineStore("modal", () => {
  const isOpen = ref(false);
  const title = ref("");
  const message = ref("");
  const type = ref("alert"); // 'alert' or 'confirm'
  const resolvePromise = ref(null);

  const openAlert = (msg, ttl = "SYSTEM MESSAGE", msgType = "info") => {
    title.value = ttl;
    message.value = msg;
    type.value = msgType;
    isOpen.value = true;

    return new Promise((resolve) => {
      resolvePromise.value = resolve;
    });
  };

  const openConfirm = (msg, ttl = "CONFIRMATION", msgType = "warning") => {
    title.value = ttl;
    message.value = msg;
    type.value = "confirm"; // Special type for UI
    isOpen.value = true;

    return new Promise((resolve) => {
      resolvePromise.value = resolve;
    });
  };

  const closeAlert = (result = false) => {
    isOpen.value = false;
    if (resolvePromise.value) {
      resolvePromise.value(result);
      resolvePromise.value = null;
    }
  };

  return {
    isOpen,
    title,
    message,
    type,
    openAlert,
    openConfirm,
    closeAlert,
  };
});
