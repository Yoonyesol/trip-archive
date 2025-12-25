<script setup>
import { onMounted } from "vue";
import { RouterView } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import RetroAlert from "@/components/common/RetroAlert.vue";

const authStore = useAuthStore();

onMounted(async () => {
  await authStore.refreshToken();
});
</script>

<template>
  <RouterView />
  <RetroAlert />
</template>

<style>
@import url("https://fonts.googleapis.com/css2?family=Noto+Sans+KR:wght@300;400;500;700&display=swap");
</style>
