<script setup>
defineProps({
  width: {
    type: String,
    default: "100%",
  },
  height: {
    type: String,
    default: "20px",
  },
  borderRadius: {
    type: String,
    default: "0px",
  },
});
</script>

<template>
  <div
    class="retro-skeleton"
    :style="{ width, height, borderRadius }"
    role="status"
    aria-label="Loading..."
  />
</template>

<style scoped>
.retro-skeleton {
  background-color: #f2f4f6;
  background-image: linear-gradient(
    90deg,
    #f2f4f6 0px,
    #e5e8eb 40px,
    #f2f4f6 80px
  );
  background-size: 200% 100%;
  position: relative;
  overflow: hidden;
  border-radius: 4px;
  animation: shimmer 1.5s infinite ease-in-out;
}

@keyframes shimmer {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}
</style>
