<script setup>
defineProps({
  show: {
    type: Boolean,
    required: true,
  },
  title: {
    type: String,
    default: "WINDOW.exe",
  },
  maxWidth: {
    type: String,
    default: "600px",
  },
});

const emit = defineEmits(["close"]);

const close = () => {
  emit("close");
};
</script>

<template>
  <Transition name="modal-fade">
    <div v-if="show" class="modal-overlay" @click.self="close">
      <div class="retro-window" :style="{ maxWidth: maxWidth }">
        <!-- Window Title Bar -->
        <div class="window-title-bar retro-font">
          <span class="window-title">{{
            title.includes(".exe") ? title : title + ".exe"
          }}</span>
          <button class="window-close-btn" @click="close">✕</button>
        </div>

        <!-- Window Content -->
        <div class="modal-content">
          <slot></slot>
        </div>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
  padding: 20px;
}

.retro-window {
  background: white;
  border: 2px solid #555;
  width: 100%;
  position: relative;
  box-shadow: 8px 8px 0px rgba(0, 0, 0, 0.25);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* Window Title Bar */
.window-title-bar {
  background: var(--cy-cyan);
  padding: 6px 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: white;
  font-size: 11px;
  border-bottom: 2px solid #555;
}

.window-close-btn {
  background: #f0f0f0;
  border: 1px solid #555;
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #333;
  font-size: 10px;
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.2);
  transition: all 0.1s;
}

.window-close-btn:hover {
  background: #ff6b6b;
  color: white;
}

.modal-content {
  overflow-y: auto;
  max-height: 85vh;
}

/* Transitions */
.modal-fade-enter-active,
.modal-fade-leave-active {
  transition: opacity 0.2s ease;
}

.modal-fade-enter-from,
.modal-fade-leave-to {
  opacity: 0;
}

.modal-fade-enter-active .retro-window {
  animation: modal-pop 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes modal-pop {
  from {
    transform: scale(0.95) translateY(10px);
    opacity: 0;
  }
  to {
    transform: scale(1) translateY(0);
    opacity: 1;
  }
}
</style>
