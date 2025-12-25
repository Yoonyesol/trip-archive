<script setup>
defineProps({
  title: {
    type: String,
    required: true,
  },
  iconSize: {
    type: String,
    default: "180px",
  },
});
</script>

<template>
  <div class="auth-container">
    <div class="auth-box">
      <div class="logo-area">
        <img
          src="@/assets/pixel_suitcase_icon.png"
          alt="Suitcase"
          class="suitcase-icon"
          :style="{ width: iconSize }"
        />
        <div class="logo">{{ title }}</div>
      </div>
      <slot></slot>
    </div>
  </div>
</template>

<style scoped>
.auth-container {
  width: 100vw;
  height: 100vh;
  background-size: cover;
  background-position: center bottom;
  display: flex;
  justify-content: center;
  align-items: center;
}

.auth-box {
  background: rgba(255, 255, 255, 0.95);
  padding: 40px 60px;
  border: 4px solid var(--cy-text-black);
  box-shadow: 8px 8px 0px var(--cy-text-black);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
  max-width: 500px;
  width: 90%;
  max-height: 90vh;
  overflow-y: auto;
}

.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
  margin-bottom: 20px;
}

.suitcase-icon {
  image-rendering: pixelated;
}

.logo {
  font-size: 32px;
  font-family: var(--font-retro);
  color: var(--cy-red);
  text-shadow: 2px 2px 0px var(--cy-text-black);
  font-weight: normal;
  margin-bottom: 20px;
  text-align: center;
  line-height: 1.4;
  margin: 0;
}
</style>
