<script setup>
import { computed } from "vue";

const props = defineProps({
  text: {
    type: String,
    required: true,
  },
  color: {
    type: String,
    default: "blue", // blue, red, green, yellow, purple
  },
  size: {
    type: String,
    default: "medium", // small, medium, large
  },
  hasShadow: {
    type: Boolean,
    default: true,
  },
});

const colorClass = computed(() => `badge-color-${props.color}`);
const sizeClass = computed(() => `badge-size-${props.size}`);
</script>

<template>
  <div
    class="gradient-badge"
    :class="[colorClass, sizeClass, { 'has-shadow': hasShadow }]"
  >
    <slot name="prepend"></slot>
    {{ text }}
  </div>
</template>

<style scoped>
.gradient-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: white;
  border-radius: 20px;
  font-weight: 600;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
  letter-spacing: 0.5px;
  border: 1px solid rgba(255, 255, 255, 0.3);
  white-space: nowrap;
  user-select: none;
}

.has-shadow {
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.3);
}

/* Sizes */
.badge-size-small {
  padding: 2px 8px;
  font-size: 10px;
}

.badge-size-medium {
  padding: 4px 10px;
  font-size: 11px;
}

.badge-size-large {
  padding: 6px 14px;
  font-size: 13px;
}

/* Colors - Gradients */
.badge-color-blue {
  background: linear-gradient(
    135deg,
    var(--cy-blue-light, #54a0ff) 0%,
    var(--cy-blue, #2e86de) 100%
  );
}

.badge-color-red {
  background: linear-gradient(135deg, #ff6b6b 0%, #ee5253 100%);
}

.badge-color-green {
  background: linear-gradient(135deg, #1dd1a1 0%, #10ac84 100%);
}

.badge-color-yellow {
  color: var(--cy-darkgrey);
  background: linear-gradient(135deg, #feca57 0%, #ff9f43 100%);
}

.badge-color-purple {
  background: linear-gradient(135deg, #5f27cd 0%, #341f97 100%);
}
</style>
