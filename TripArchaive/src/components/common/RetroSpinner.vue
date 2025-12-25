<script setup>
defineProps({
  text: {
    type: String,
    default: "LOADING...",
  },
});
</script>

<template>
  <div class="retro-spinner-overlay">
    <div class="spinner-container">
      <div class="loading-text">{{ text }}</div>
      <div class="progress-bar-frame">
        <div class="progress-bar-fill"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.retro-spinner-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;
  backdrop-filter: blur(2px);
}

.spinner-container {
  background: white;
  padding: 30px 40px;
  border: 4px solid var(--cy-text-black);
  box-shadow: 8px 8px 0 rgba(0, 0, 0, 0.3);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
  image-rendering: pixelated;
}

.retro-spinner p {
  font-size: 18px;
  color: var(--cy-text-dark);
  animation: blink 1s infinite;
}

.loading-text {
  font-family: var(--font-retro);
  font-weight: 900;
  font-size: 24px;
  letter-spacing: 2px;
  color: var(--cy-text-black);
  text-transform: uppercase;
}

/* Retro Progress Bar Frame */
.progress-bar-frame {
  width: 200px;
  height: 24px;
  border: 4px solid var(--cy-text-black);
  padding: 2px;
  position: relative;
  background: white;
}

/* Animated Fill */
.progress-bar-fill {
  height: 100%;
  background: var(--cy-cyan);
  width: 0%;
  animation: fillProgress 8s steps(10) infinite;
}

@keyframes fillProgress {
  0% {
    width: 0%;
  }
  100% {
    width: 100%;
  }
}
</style>
