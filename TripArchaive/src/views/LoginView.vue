<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { useModalStore } from "@/stores/modalStore";
import AuthLayout from "@/components/AuthLayout.vue";
import IconVisibility from "@/assets/icons/IconVisibility.vue";
import IconVisibilityOff from "@/assets/icons/IconVisibilityOff.vue";

const router = useRouter();
const modalStore = useModalStore();
const username = ref("");
const password = ref("");
const showPassword = ref(false);

const handleLogin = async () => {
  if (username.value && password.value) {
    try {
      const authStore = useAuthStore();
      const success = await authStore.login(username.value, password.value);
      if (success) {
        // 사용자의 미니 홈페이지로 리다이렉트
        const userId = authStore.user?.id || username.value;
        router.push(`/home/${userId}`);
      }
    } catch (error) {
      console.error(error);
      const errorMessage = error.message || "로그인 중 오류가 발생했습니다.";
      const errorTitle = error.status ? `Error ${error.status}` : "Error";

      await modalStore.openAlert(errorMessage, errorTitle, "error");
    }
  } else {
    await modalStore.openAlert(
      "아이디와 비밀번호를 입력해주세요.",
      "Warning",
      "warning"
    );
  }
};
</script>

<template>
  <AuthLayout title="TripArchive">
    <div class="form-group">
      <input v-model="username" type="text" placeholder="ID" class="cy-input" />
      <div class="password-field">
        <input
          v-model="password"
          :type="showPassword ? 'text' : 'password'"
          placeholder="Password"
          class="cy-input"
        />
        <button
          class="eye-btn"
          @click="showPassword = !showPassword"
          type="button"
          tabindex="-1"
        >
          <IconVisibility v-if="showPassword" />
          <IconVisibilityOff v-else />
        </button>
      </div>
    </div>
    <button @click="handleLogin" class="cy-btn login-btn">Login</button>
    <div class="links retro-font">
      <span>ID/PW 찾기</span> |
      <span @click="router.push('/signup')">회원가입</span>
    </div>
  </AuthLayout>
</template>

<style scoped>
.form-group {
  display: flex;
  flex-direction: column;
  gap: 15px;
  width: 100%;
}

.cy-input {
  width: 100%;
  padding: 15px;
  font-size: 16px;
  border: 2px solid var(--cy-text-black);
  outline: none;
  box-shadow: 4px 4px 0px var(--cy-border-light);
  transition: all 0.2s;
  box-sizing: border-box;
}

.cy-input:focus {
  box-shadow: 4px 4px 0px var(--cy-text-black);
  transform: translate(-2px, -2px);
}

.login-btn {
  width: 100%;
  padding: 15px;
  font-size: 18px;
  background-color: var(--cy-cyan);
  color: white;
  border: 2px solid var(--cy-text-black);
  box-shadow: 4px 4px 0px var(--cy-text-black);
  cursor: pointer;
  transition: all 0.1s;
  box-sizing: border-box;
}

.login-btn:active {
  transform: translate(4px, 4px);
  box-shadow: none;
}

.cy-btn {
  border: 2px solid var(--cy-text-black);
  box-shadow: 3px 3px 0px var(--cy-text-black);
  cursor: pointer;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cy-btn:active {
  transform: translate(2px, 2px);
  box-shadow: 1px 1px 0px var(--cy-text-black);
}

.links {
  font-size: 14px;
  color: var(--cy-text-light);
  margin-top: 10px;
}

.links span {
  cursor: pointer;
}

.links span:hover {
  text-decoration: underline;
}

.password-field {
  position: relative;
  display: flex;
  align-items: center;
}

.password-field .cy-input {
  padding-right: 40px;
}

.eye-btn {
  position: absolute;
  right: 10px;
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--cy-text-light);
  transition: color 0.2s;
}

.eye-btn:hover {
  color: var(--cy-text-black);
}
</style>
