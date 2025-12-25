<script setup>
import { ref, onMounted } from "vue";

const props = defineProps({
  isLoading: {
    type: Boolean,
    required: true,
  },
  minDuration: {
    type: Number,
    default: 1200, // Minimum display time in ms
  },
});

const emit = defineEmits(["finished"]);

const progress = ref(0);
const visible = ref(true);

onMounted(() => {
  // Simulate progress
  const interval = setInterval(() => {
    if (progress.value < 100) {
      progress.value += Math.random() * 8 + 2; // Incremented faster
      if (progress.value > 100) progress.value = 100;
    }
  }, 40);

  // Handle minimum duration
  setTimeout(() => {
    clearInterval(interval);
    progress.value = 100;

    // Wait a bit after 100% then hide
    if (!props.isLoading) {
      triggerExit();
    } else {
      // If still loading externally, wait for prop change
    }
  }, props.minDuration);
});

// Watch for prop change to ensure we respect actual data loading too
import { watch } from "vue";
watch(
  () => props.isLoading,
  (loading) => {
    if (!loading && progress.value >= 100) {
      triggerExit();
    }
  }
);

const triggerExit = () => {
  setTimeout(() => {
    visible.value = false;
    // Emit finished after animation duration (approx 0.6s slide up)
    setTimeout(() => emit("finished"), 650);
  }, 300);
};
</script>

<template>
  <transition name="intro-slide">
    <div v-if="visible" class="loading-overlay">
      <div class="overlay-border"></div>
      <div class="content">
        <div class="pixel-icon-bounce">
          <!-- Simple Pixel Car or Plane Icon using CSS/SVG -->
          <svg
            class="pixel-vehicle"
            width="60"
            height="40"
            viewBox="0 0 60 40"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
          >
            <!-- Retro Pixel Car SVG Representation -->
            <path d="M5 20 H55 V35 H5 Z" fill="#333" />
            <path d="M10 10 H50 V20 H10 Z" fill="#54a0ff" />
            <rect x="10" y="32" width="10" height="10" fill="black" />
            <rect x="40" y="32" width="10" height="10" fill="black" />
            <!-- Windows -->
            <rect x="15" y="14" width="10" height="4" fill="white" />
            <rect x="35" y="14" width="10" height="4" fill="white" />
          </svg>
        </div>
        <h2 class="loading-text">
          여행을 계획하러 가는 중<span class="dots">...</span>
        </h2>

        <div class="progress-container shadow-retro">
          <div class="progress-bar" :style="{ width: progress + '%' }"></div>
        </div>
        <p class="loading-percent">{{ Math.floor(progress) }}%</p>
        <p class="expand-notice">💡 화면이 100%로 확대될 예정입니다.</p>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.loading-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: #b2ebf4; /* Cyworld outer bg color */
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
}

.content {
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
}

.pixel-vehicle {
  /* Basic pixelated look */
  shape-rendering: crispEdges;
}

.pixel-icon-bounce {
  animation: bounce 0.6s infinite alternate;
}

@keyframes bounce {
  from {
    transform: translateY(0);
  }
  to {
    transform: translateY(-10px);
  }
}

.loading-text {
  font-family: var(--font-retro, "DungGeunMo", sans-serif);
  font-size: 24px;
  color: #333;
  margin-bottom: 10px;
}

.dots {
  animation: blink 1.5s infinite;
}

@keyframes blink {
  0%,
  100% {
    opacity: 0;
  }
  50% {
    opacity: 1;
  }
}

.progress-container {
  width: 300px;
  height: 24px;
  background: white;
  border: 2px solid #333;
  padding: 2px;
  position: relative;
}

.progress-bar {
  height: 100%;
  background-color: #ff8a00; /* Cyworld Orange */
  width: 0%;
  transition: width 0.1s linear;
  /* Pixel pattern overlay if possible */
  background-image: linear-gradient(
    45deg,
    rgba(255, 255, 255, 0.15) 25%,
    transparent 25%,
    transparent 50%,
    rgba(255, 255, 255, 0.15) 50%,
    rgba(255, 255, 255, 0.15) 75%,
    transparent 75%,
    transparent
  );
  background-size: 20px 20px;
}

.loading-percent {
  font-family: var(--font-retro);
  color: #555;
  margin-top: 5px;
}

/* Transition: Intro Slide Up */
.intro-slide-leave-active {
  transition: transform 0.65s cubic-bezier(0.68, -0.55, 0.265, 1.55),
    opacity 0.6s;
}

.intro-slide-leave-to {
  transform: translateY(-100%);
  opacity: 1;
}

.overlay-border {
  position: absolute;
  inset: 15px;
  border: 4px solid rgba(0, 0, 0, 0.05);
  pointer-events: none;
  z-index: 1;
}

.expand-notice {
  font-family: var(--font-retro);
  font-size: 13px;
  color: #555;
  margin-top: 15px;
  background: white;
  padding: 6px 15px;
  border: 1px dashed #999;
  border-radius: 4px;
}
</style>
