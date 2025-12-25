<script setup>
defineProps({
  text: {
    type: String,
    required: true,
  },
});

const emit = defineEmits(["click"]);

const handleClick = () => {
  emit("click");
};
</script>

<template>
  <button class="primary-btn" @click="handleClick">
    {{ text }}
  </button>
</template>

<style scoped>
.primary-btn {
  /* Match cy-btn base styles first, then override colors */
  background-color: var(--cy-blue);
  color: white;
  border: 1px solid var(--cy-dark-grey);
  padding: 4px 12px; /* Close to cy-btn's 2px 8px but usable */
  font-size: 12px;
  cursor: pointer;
  border-radius: 0; /* Retro styling usually sharp */
}

.primary-btn:hover {
  background-color: var(--cy-blue-light);
  opacity: 1;
}

.primary-btn:active {
  background-color: var(--cy-blue);
}
</style>
