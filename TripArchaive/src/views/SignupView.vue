<script setup>
import { ref, computed, onUnmounted } from "vue";
import { useRouter } from "vue-router";
import { useModalStore } from "@/stores/modalStore";
import { useAuthStore } from "@/stores/auth";
import { authApi } from "@/api/authApi";
import { AUTH_VALIDATION } from "@/constants/auth";
import AuthLayout from "@/components/AuthLayout.vue";
import IconVisibility from "@/assets/icons/IconVisibility.vue";
import IconVisibilityOff from "@/assets/icons/IconVisibilityOff.vue";

const router = useRouter();
const modalStore = useModalStore();
const authStore = useAuthStore();

// 폼 데이터
const username = ref(""); // ID = 이메일
const password = ref("");
const confirmPassword = ref("");
const nickname = ref("");
const verificationCode = ref("");

// 비밀번호 가시성 상태
const showPassword = ref(false);
const showConfirmPassword = ref(false);

// 인증 상태
const isEmailSent = ref(false);
const isEmailVerified = ref(false);
const timer = ref(0);
let timerInterval = null;

// 닉네임 유효성 검사 (2-20자, 영문/한글/숫자만 가능, 공백 불가)
const isNicknameValid = computed(() => {
  return AUTH_VALIDATION.NICKNAME.REGEX.test(nickname.value);
});

// 비밀번호 유효성 검사 (8-16자, 영문, 숫자, 특수문자 포함)
const isPasswordValid = computed(() => {
  return AUTH_VALIDATION.PASSWORD.REGEX.test(password.value);
});

// 포맷된 타이머 (MM:SS)
const formattedTimer = computed(() => {
  const minutes = Math.floor(timer.value / 60);
  const seconds = timer.value % 60;
  return `${minutes.toString().padStart(2, "0")}:${seconds
    .toString()
    .padStart(2, "0")}`;
});

// 인증 코드 전송
const sendVerificationCode = async () => {
  if (!username.value) {
    await modalStore.openAlert("이메일을 입력해주세요.", "Warning", "warning");
    return;
  }

  try {
    // 이메일 인증 API 호출 주석처리 (방화벽 이슈)
    // await authApi.sendVerificationCode(username.value);

    // 타이머 시작 (3분)
    isEmailSent.value = true;
    timer.value = 180;
    startTimer();

    await modalStore.openAlert(
      "인증 코드가 발송되었습니다.",
      "Success",
      "success"
    );
  } catch (error) {
    await modalStore.openAlert(
      "인증 코드 전송 실패. 다시 시도해주세요.",
      "Error",
      "error"
    );
  }
};

// 타이머 로직 시작
const startTimer = () => {
  if (timerInterval) clearInterval(timerInterval);
  timerInterval = setInterval(() => {
    if (timer.value > 0) {
      timer.value--;
    } else {
      clearInterval(timerInterval);
      isEmailSent.value = false; // 만료됨
      modalStore.openAlert(
        "인증 시간이 만료되었습니다. 다시 시도해주세요.",
        "Error",
        "error"
      );
    }
  }, 1000);
};

// 코드 인증
const verifyCode = async () => {
  if (!verificationCode.value) {
    await modalStore.openAlert(
      "인증번호를 입력해주세요.",
      "Warning",
      "warning"
    );
    return;
  }

  try {
    // 이메일 인증 API 호출 주석처리 (방화벽 이슈)
    // 아무 값이나 입력하면 인증 성공 처리
    // await authApi.verifyCode(username.value, verificationCode.value);

    isEmailVerified.value = true;
    if (timerInterval) clearInterval(timerInterval);
    await modalStore.openAlert(
      "이메일 인증이 완료되었습니다.",
      "Success",
      "success"
    );
  } catch (error) {
    console.error("인증 실패:", error);
    if (error.response?.status === 400) {
      await modalStore.openAlert(
        "인증 코드가 일치하지 않거나 만료되었습니다.",
        "Error",
        "error"
      );
    } else {
      await modalStore.openAlert(
        "인증 확인 중 오류가 발생했습니다.",
        "Error",
        "error"
      );
    }
  }
};

// 회원가입 처리
const handleSignup = async () => {
  if (
    !username.value ||
    !password.value ||
    !confirmPassword.value ||
    !nickname.value
  ) {
    await modalStore.openAlert(
      "모든 필드를 입력해주세요.",
      "Warning",
      "warning"
    );
    return;
  }

  // 닉네임 유효성 검사
  if (!isNicknameValid.value) {
    await modalStore.openAlert(
      AUTH_VALIDATION.NICKNAME.MESSAGE,
      "Warning",
      "warning"
    );
    return;
  }

  // 비밀번호 유효성 검사
  if (!isPasswordValid.value) {
    await modalStore.openAlert(
      AUTH_VALIDATION.PASSWORD.MESSAGE,
      "Warning",
      "warning"
    );
    return;
  }

  if (password.value !== confirmPassword.value) {
    await modalStore.openAlert(
      "비밀번호가 일치하지 않습니다.",
      "Warning",
      "warning"
    );
    return;
  }

  // 이메일 인증
  if (!isEmailVerified.value) {
    await modalStore.openAlert(
      "이메일 인증을 완료해주세요.",
      "Warning",
      "warning"
    );
    return;
  }

  try {
    const signupData = {
      username: username.value,
      password: password.value,
      nickname: nickname.value,
    };

    const success = await authStore.signup(signupData);

    if (success) {
      await modalStore.openAlert(
        "회원가입이 완료되었습니다! 로그인 페이지로 이동합니다.",
        "Success",
        "success"
      );
      router.push("/login");
    } else {
      throw new Error("Signup reported failure");
    }
  } catch (error) {
    console.error("Signup failed:", error);
    if (error.response?.status === 409) {
      await modalStore.openAlert(
        "이미 존재하는 이메일 또는 닉네임입니다.",
        "Error",
        "error"
      );
    } else {
      await modalStore.openAlert(
        "회원가입 중 오류가 발생했습니다.",
        "Error",
        "error"
      );
    }
  }
};

const goToLogin = () => {
  router.push("/login");
};

onUnmounted(() => {
  if (timerInterval) clearInterval(timerInterval);
});
</script>

<template>
  <AuthLayout title="Join TripArchive">
    <div class="form-group">
      <div class="input-wrapper email-wrapper">
        <label class="retro-font">이메일 (아이디)</label>
        <div class="email-row">
          <input
            v-model="username"
            type="email"
            placeholder="Email"
            class="cy-input"
            :disabled="isEmailVerified"
          />
          <button
            @click="sendVerificationCode"
            class="cy-btn small-btn"
            :disabled="isEmailVerified"
          >
            {{ isEmailSent ? "재전송" : "인증요청" }}
          </button>
        </div>
      </div>

      <div v-if="isEmailSent && !isEmailVerified" class="input-wrapper">
        <label class="retro-font">인증번호</label>
        <div class="email-row">
          <div class="code-input-box">
            <input
              v-model="verificationCode"
              type="text"
              placeholder="Code"
              class="cy-input"
            />
            <span class="timer">{{ formattedTimer }}</span>
          </div>
          <button @click="verifyCode" class="cy-btn small-btn">확인</button>
        </div>
      </div>

      <div v-if="isEmailVerified" class="verified-msg">✅ 이메일 인증 완료</div>

      <div class="input-wrapper">
        <label class="retro-font">닉네임</label>
        <input
          :value="nickname"
          @input="nickname = $event.target.value"
          type="text"
          placeholder="Nickname"
          class="cy-input"
          :class="{ 'input-error': nickname && !isNicknameValid }"
        />
        <span v-if="nickname && !isNicknameValid" class="error-msg">
          {{ AUTH_VALIDATION.NICKNAME.MESSAGE }}
        </span>
      </div>

      <div class="input-wrapper">
        <label class="retro-font">비밀번호</label>
        <div class="password-field">
          <input
            v-model="password"
            :type="showPassword ? 'text' : 'password'"
            placeholder="Password"
            class="cy-input"
            :class="{ 'input-error': password && !isPasswordValid }"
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
        <span v-if="password && !isPasswordValid" class="error-msg">
          {{ AUTH_VALIDATION.PASSWORD.MESSAGE }}
        </span>
      </div>

      <div class="input-wrapper">
        <label class="retro-font">비밀번호 확인</label>
        <div class="password-field">
          <input
            v-model="confirmPassword"
            :type="showConfirmPassword ? 'text' : 'password'"
            placeholder="Confirm Password"
            class="cy-input"
          />
          <button
            class="eye-btn"
            @click="showConfirmPassword = !showConfirmPassword"
            type="button"
            tabindex="-1"
          >
            <IconVisibility v-if="showConfirmPassword" />
            <IconVisibilityOff v-else />
          </button>
        </div>
        <span
          v-if="password && confirmPassword && password !== confirmPassword"
          class="error-msg"
        >
          비밀번호가 일치하지 않습니다.
        </span>
      </div>
    </div>

    <button @click="handleSignup" class="cy-btn signup-btn">Sign Up</button>
    <div class="links">
      <span @click="goToLogin">이미 계정이 있으신가요? 로그인</span>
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

.input-wrapper {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.input-wrapper label {
  font-size: 14px;
  color: var(--cy-text-dark);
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

.cy-input:disabled {
  background-color: var(--cy-grey);
  color: var(--cy-text-light);
  box-shadow: none;
}

.input-error {
  border-color: var(--cy-red) !important;
  box-shadow: 4px 4px 0px rgba(255, 0, 0, 0.2);
}

.email-row {
  display: flex;
  gap: 10px;
}

.small-btn {
  width: 100px;
  padding: 0;
  font-size: 14px;
  background-color: var(--cy-orange);
}

.code-input-box {
  position: relative;
  flex: 1;
}

.timer {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  font-size: 14px;
  color: var(--cy-red);
}

.verified-msg {
  color: var(--cy-green);
  font-size: 14px;
  text-align: center;
}

.signup-btn {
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
  margin-top: 10px;
}

.signup-btn:active {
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

.error-msg {
  color: var(--cy-red);
  font-size: 12px;
  margin-top: 5px;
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
