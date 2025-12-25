<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    class="star-icon"
    :class="{ filled: filled }"
  >
    <path
      d="M12 2L15.09 8.26L22 9.27L17 14.14L18.18 21.02L12 17.77L5.82 21.02L7 14.14L2 9.27L8.91 8.26L12 2Z"
      :fill="filled ? fillColor : 'none'"
      :stroke="strokeColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
    />
  </svg>
</template>

<script setup>
const props = defineProps({
  size: {
    type: [Number, String],
    default: 24,
  },
  filled: {
    type: Boolean,
    default: false,
  },
  fillColor: {
    type: String,
    default: "#FFC107",
  },
  strokeColor: {
    type: String,
    default: "#FFA000",
  },
});
</script>

<style scoped>
.star-icon {
  cursor: pointer;
  transition: transform 0.2s ease;
}

.star-icon:hover {
  transform: scale(1.1);
}

.star-icon.filled {
  animation: starPop 0.3s ease-out;
}

@keyframes starPop {
  0% {
    transform: scale(0.8);
  }
  50% {
    transform: scale(1.2);
  }
  100% {
    transform: scale(1);
  }
}
</style>
