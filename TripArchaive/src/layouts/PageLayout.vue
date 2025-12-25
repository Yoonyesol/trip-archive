<script setup></script>

<template>
  <div class="page-layout">
    <div class="page-content">
      <slot></slot>
    </div>
  </div>
</template>

<style scoped>
.page-layout {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.page-content {
  flex: 1;
  /* Removed overflow-y: auto to prevent clipping child hover effects; 
     scrolling is handled by CyLayout's .cy-content-box */
}
</style>
