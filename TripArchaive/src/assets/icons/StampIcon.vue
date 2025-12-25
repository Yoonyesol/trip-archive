<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 64 64"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
  >
    <!-- 스탬프 외곽 원 -->
    <circle
      cx="32"
      cy="32"
      r="28"
      :stroke="color"
      stroke-width="3"
      fill="none"
      stroke-dasharray="4 4"
    />

    <!-- 내부 원 -->
    <circle
      cx="32"
      cy="32"
      r="22"
      :stroke="color"
      stroke-width="2"
      fill="none"
    />

    <!-- 체크 마크 -->
    <path
      d="M20 32 L28 40 L44 24"
      :stroke="color"
      stroke-width="4"
      stroke-linecap="round"
      stroke-linejoin="round"
      fill="none"
    />

    <!-- "VISITED" 텍스트 -->
    <text
      x="32"
      y="52"
      text-anchor="middle"
      :fill="color"
      font-size="8"
      font-weight="bold"
      font-family="Arial, sans-serif"
    >
      VISITED
    </text>
  </svg>
</template>

<script setup>
import { computed } from "vue";

const props = defineProps({
  size: {
    type: [Number, String],
    default: 64,
  },
  color: {
    type: String,
    default: "#4CAF50",
  },
});
</script>
