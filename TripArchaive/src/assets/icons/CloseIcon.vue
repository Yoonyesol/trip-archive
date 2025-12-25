<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    class="close-icon"
  >
    <path
      d="M18 6L6 18M6 6L18 18"
      :stroke="color"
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
  color: {
    type: String,
    default: "#999",
  },
});
</script>

<style scoped>
.close-icon {
  cursor: pointer;
  transition: transform 0.2s ease;
}

.close-icon:hover {
  transform: rotate(90deg);
}
</style>
