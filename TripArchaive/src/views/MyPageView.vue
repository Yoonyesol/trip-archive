<script setup>
import { ref, computed, onMounted, watch } from "vue";
import PageLayout from "@/layouts/PageLayout.vue";
import { useUserStore } from "../stores/userStore";
import { useAuthStore } from "../stores/auth";
import { useModalStore } from "../stores/modalStore";
import { AUTH_VALIDATION } from "@/constants/auth";
import defaultProfile from "@/assets/default-profile.svg";

const userStore = useUserStore();
const authStore = useAuthStore();
const modalStore = useModalStore();

// 프로필 수정 상태
const isEditingNickname = ref(false);
const newNickname = ref("");
const isEditingIntro = ref(false);
const newIntro = ref("");
const fileInput = ref(null);
const isLoadingProfile = ref(false); // New loading state
const isLoadingInfo = ref(false); // New loading state

// Initialize data from authStore
const initData = () => {
  if (authStore.user) {
    newNickname.value = authStore.user.nickname || "";
    newIntro.value = authStore.user.intro || "";
  }
};

onMounted(initData);
watch(() => authStore.user, initData, { deep: true });

// 비밀번호 변경 상태
const showPasswordModal = ref(false);
const currentPasswordInput = ref("");
const newPasswordInput = ref("");
const confirmPasswordInput = ref("");
const passwordError = ref("");
const passwordSuccess = ref("");

// 비밀번호 가시성 상태
const showCurrentPassword = ref(false);
const showNewPassword = ref(false);
const showConfirmPassword = ref(false);

// 핸들러
const toggleEditNickname = async () => {
  if (isEditingNickname.value) {
    // 저장
    const trimmedNickname = newNickname.value.trim();

    // 1. 빈 값 및 형식 확인
    if (!trimmedNickname) {
      await modalStore.openAlert("닉네임을 입력해주세요.", "알림", "warning");
      return;
    }

    if (!AUTH_VALIDATION.NICKNAME.REGEX.test(trimmedNickname)) {
      await modalStore.openAlert(
        AUTH_VALIDATION.NICKNAME.MESSAGE,
        "알림",
        "warning"
      );
      return;
    }

    // 2. 닉네임 동일 여부 확인
    if (trimmedNickname === authStore.user?.nickname) {
      await modalStore.openAlert(
        "현재 사용 중인 닉네임과 동일합니다.",
        "알림",
        "warning"
      );
      return;
    }

    isLoadingInfo.value = true;
    try {
      const success = await userStore.updateNickname(trimmedNickname);
      if (success) {
        await authStore.fetchUserInfo(); // Sync authStore
      } else {
        await modalStore.openAlert(
          "닉네임 수정에 실패했습니다.",
          "수정 실패",
          "error"
        );
        return;
      }
    } finally {
      isLoadingInfo.value = false;
    }
  } else {
    // 수정 시작
    newNickname.value = authStore.user?.nickname || "";
  }
  isEditingNickname.value = !isEditingNickname.value;
};

const cancelEditNickname = () => {
  newNickname.value = authStore.user?.nickname || "";
  isEditingNickname.value = false;
};

const toggleEditIntro = async () => {
  if (isEditingIntro.value) {
    // 저장
    if (newIntro.value.trim()) {
      isLoadingInfo.value = true;
      try {
        const success = await userStore.updateIntro(newIntro.value);
        if (success) {
          await authStore.fetchUserInfo(); // Sync authStore
        } else {
          await modalStore.openAlert(
            "자기소개 수정에 실패했습니다.",
            "수정 실패",
            "error"
          );
          return;
        }
      } finally {
        isLoadingInfo.value = false;
      }
    } else {
      newIntro.value = authStore.user?.intro || ""; // 되돌리기
    }
  } else {
    // 수정 시작
    newIntro.value = authStore.user?.intro || "";
  }
  isEditingIntro.value = !isEditingIntro.value;
};

const cancelEditIntro = () => {
  newIntro.value = authStore.user?.intro || "";
  isEditingIntro.value = false;
};

const triggerFileUpload = () => {
  fileInput.value.click();
};

const handleFileUpload = async (event) => {
  const file = event.target.files[0];
  if (file) {
    isLoadingProfile.value = true;
    try {
      await authStore.updateProfileImage(file);
      await modalStore.openAlert(
        "프로필 사진이 변경되었습니다.",
        "Success",
        "success"
      );
    } catch (error) {
      console.error("Profile upload failed:", error);
      await modalStore.openAlert(
        "프로필 사진 변경에 실패했습니다.",
        "Error",
        "error"
      );
    } finally {
      isLoadingProfile.value = false;
    }
  }
};

const deleteProfileImage = async () => {
  if (
    await modalStore.openConfirm(
      "프로필 사진을 삭제하시겠습니까?",
      "사진 삭제",
      "confirm"
    )
  ) {
    isLoadingProfile.value = true;
    try {
      const message = await authStore.deleteProfileImage();
      await modalStore.openAlert(message, "삭제 성공", "success");
    } catch (error) {
      let failureMsg = "프로필 사진 삭제에 실패했습니다.";
      await modalStore.openAlert(failureMsg, "삭제 실패", "error");
    } finally {
      isLoadingProfile.value = false;
    }
  }
};

const openPasswordModal = () => {
  showPasswordModal.value = true;
  currentPasswordInput.value = "";
  newPasswordInput.value = "";
  confirmPasswordInput.value = "";
  passwordError.value = "";
  passwordSuccess.value = "";

  // 가시성 상태 초기화
  showCurrentPassword.value = false;
  showNewPassword.value = false;
  showConfirmPassword.value = false;
};

const closePasswordModal = () => {
  showPasswordModal.value = false;
};

const changePassword = async () => {
  passwordError.value = "";
  passwordSuccess.value = "";

  // 1. 빈 값 확인
  if (!currentPasswordInput.value) {
    passwordError.value = "현재 비밀번호를 입력해주세요.";
    return;
  }

  if (!newPasswordInput.value) {
    passwordError.value = "새 비밀번호를 입력해주세요.";
    return;
  }

  // 1.5. 비밀번호 형식 확인 (regex)
  if (!AUTH_VALIDATION.PASSWORD.REGEX.test(newPasswordInput.value)) {
    passwordError.value = AUTH_VALIDATION.PASSWORD.MESSAGE;
    return;
  }

  // 2. 새 비밀번호 일치 확인
  if (newPasswordInput.value !== confirmPasswordInput.value) {
    passwordError.value = "새 비밀번호가 일치하지 않습니다.";
    return;
  }

  // 3. 새 비밀번호가 현재 비밀번호와 다른지 확인
  if (newPasswordInput.value === currentPasswordInput.value) {
    passwordError.value = "새 비밀번호는 현재 비밀번호와 달라야 합니다.";
    return;
  }

  // 4. 백엔드 API 호출
  const result = await userStore.updatePassword(
    currentPasswordInput.value,
    newPasswordInput.value
  );

  if (result.success) {
    // 성공
    await modalStore.openAlert(
      "비밀번호가 변경되었습니다.",
      "변경 완료",
      "success"
    );
    closePasswordModal();
  } else {
    // 실패 - 401 에러 처리
    if (result.error?.response?.status === 401) {
      await modalStore.openAlert(
        "현재 비밀번호가 틀렸습니다.",
        "인증 실패",
        "error"
      );
    } else {
      await modalStore.openAlert(
        "비밀번호 변경 중 오류가 발생했습니다.",
        "오류 발생",
        "error"
      );
    }
  }
};
</script>

<template>
  <PageLayout>
    <div class="page-container">
      <!-- Main Profile Window -->
      <div class="profile-window main-window">
        <!-- Window Title Bar -->
        <div class="window-title-bar retro-font">
          <div class="title-icon">
            <svg width="14" height="14" viewBox="0 0 16 16" fill="currentColor">
              <path
                d="M8 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6zm2-3a2 2 0 1 1-4 0 2 2 0 0 1 4 0zm4 8c0 1-1 1-1 1H3s-1 0-1-1 1-4 6-4 6 3 6 4zm-1-.004c-.001-.246-.154-.986-.832-1.664C11.516 10.68 10.289 10 8 10c-2.29 0-3.516.68-4.168 1.332-.678.678-.83 1.418-.832 1.664h10z"
              />
            </svg>
          </div>
          <span class="window-title-text">USER_PROFILE.exe</span>
          <div class="window-controls">
            <span class="ctrl-btn min"></span>
            <span class="ctrl-btn max"></span>
            <span class="ctrl-btn close"></span>
          </div>
        </div>

        <div class="window-content">
          <div class="content-grid">
            <!-- Left Side: Profile Image Window -->
            <div class="profile-sidebar">
              <div class="section-pane profile-pane">
                <div class="pane-header">IMAGE_PREVIEW</div>
                <div class="profile-manage">
                  <div class="current-img-window">
                    <div
                      class="img-frame"
                      :class="{ 'loading-container': isLoadingProfile }"
                    >
                      <img
                        v-if="!isLoadingProfile"
                        :src="authStore.user?.profileImage || defaultProfile"
                        alt="Profile"
                      />
                      <!-- Retro Loading Overlay -->
                      <div
                        v-if="isLoadingProfile"
                        class="retro-loading-overlay"
                      >
                        <div class="loading-icon">📡</div>
                        <div class="loading-text">RECEIVING_BYTES...</div>
                        <div class="loading-bar-mini">
                          <div class="bar-fill"></div>
                        </div>
                      </div>
                    </div>
                  </div>
                  <div class="actions">
                    <input
                      type="file"
                      ref="fileInput"
                      accept="image/*"
                      style="display: none"
                      @change="handleFileUpload"
                    />
                    <button class="win32-btn" @click="triggerFileUpload">
                      변경
                    </button>
                    <button
                      class="win32-btn delete"
                      @click="deleteProfileImage"
                    >
                      삭제
                    </button>
                  </div>
                </div>
              </div>

              <!-- Security Pane -->
              <div class="section-pane security-pane">
                <div class="pane-header">SECURITY</div>
                <div class="security-manage">
                  <p>비밀번호를 주기적으로 변경해 보안을 유지하세요.</p>
                  <button
                    class="win32-btn warning full-width"
                    @click="openPasswordModal"
                  >
                    CHANGE PASSWORD
                  </button>
                </div>
              </div>
            </div>

            <!-- Right Side: Info Sections -->
            <div class="profile-main">
              <!-- Nickname Section -->
              <div class="section-pane">
                <div class="pane-header">NICKNAME</div>
                <div class="nickname-manage">
                  <div v-if="!isEditingNickname" class="display-mode">
                    <div
                      class="inset-field value-field"
                      :class="{ 'skeleton-active': isLoadingInfo }"
                    >
                      {{ authStore.user?.nickname || "별명 없음" }}
                    </div>
                    <button class="win32-btn small" @click="toggleEditNickname">
                      EDIT
                    </button>
                  </div>
                  <div v-else class="edit-mode">
                    <input
                      type="text"
                      v-model="newNickname"
                      class="win32-input"
                    />
                    <div class="btn-group">
                      <button
                        class="win32-btn small cancel-btn"
                        @click="cancelEditNickname"
                        :disabled="isLoadingInfo"
                      >
                        CANCEL
                      </button>
                      <button
                        class="win32-btn small primary save-btn"
                        @click="toggleEditNickname"
                        :disabled="isLoadingInfo"
                      >
                        {{ isLoadingInfo ? "..." : "SAVE" }}
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Introduction Section -->
              <div class="section-pane">
                <div class="pane-header">BIOGRAPHY</div>
                <div class="intro-manage">
                  <div v-if="!isEditingIntro" class="display-mode column-mode">
                    <div
                      class="inset-field intro-text multi-line"
                      :class="{ 'skeleton-active': isLoadingInfo }"
                    >
                      {{ authStore.user?.intro || "소개글이 없습니다." }}
                    </div>
                    <button class="win32-btn small" @click="toggleEditIntro">
                      EDIT BIO
                    </button>
                  </div>
                  <div v-else class="edit-mode column-mode">
                    <textarea
                      v-model="newIntro"
                      class="win32-input full-width intro-textarea"
                      placeholder="자기소개를 입력하세요..."
                      rows="4"
                    ></textarea>
                    <div class="button-row">
                      <button
                        class="win32-btn small cancel-btn"
                        @click="cancelEditIntro"
                        :disabled="isLoadingInfo"
                      >
                        CANCEL
                      </button>
                      <button
                        class="win32-btn small primary save-btn"
                        @click="toggleEditIntro"
                        :disabled="isLoadingInfo"
                      >
                        {{ isLoadingInfo ? "DOWNLOADING..." : "SAVE BIO" }}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
              <!-- Decorative System Info Section to fill space -->
              <div class="section-pane system-info">
                <div class="pane-header">SYSTEM_INFO</div>
                <div class="info-table">
                  <div class="info-row">
                    <span class="label">ACCOUNT_ID:</span>
                    <span
                      class="value"
                      :class="{ 'skeleton-active': isLoadingInfo }"
                      >{{ authStore.user?.userId || "N/A" }}</span
                    >
                  </div>
                  <div class="info-row">
                    <span class="label">RANK:</span>
                    <span class="value">GOLD_RECORD_LEVEL_01</span>
                  </div>
                  <div class="info-row">
                    <span class="label">STORAGE:</span>
                    <span class="value">2.4 / 10.0 GB</span>
                  </div>
                  <div class="info-row">
                    <span class="label">CACHE_DAT:</span>
                    <span class="value">128.5 MB</span>
                  </div>
                  <div class="info-row">
                    <span class="label">ENCRYPTION:</span>
                    <span class="value">AES-256-RETRO</span>
                  </div>
                  <div class="info-row">
                    <span class="label">OS_V:</span>
                    <span class="value">TRIP_ARCHIVE_V2.5</span>
                  </div>
                  <div class="info-row">
                    <span class="label">LOCALE:</span>
                    <span class="value">KO_KR.UTF-8</span>
                  </div>
                  <div class="info-row">
                    <span class="label">IP_ADDR:</span>
                    <span class="value">127.0.0.1 (LOCAL)</span>
                  </div>

                  <div class="info-row">
                    <span class="label">STATUS:</span>
                    <span class="value blink">ONLINE</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Window Footer (Status Bar) for Visual Interest -->
        <div class="window-footer">
          <div class="status-pane info-pane">
            <template v-if="isLoadingProfile || isLoadingInfo">
              <span class="status-icon blink">📡</span>
              <span class="status-text cyber-pulse"
                >DATA_TRANSFER_IN_PROGRESS...</span
              >
            </template>
            <template v-else>
              <span class="status-icon">⚙️</span>
              <span class="status-text uppercase">SYSTEM READY</span>
            </template>
          </div>
          <div class="status-pane graph-pane">
            <div class="perf-graph">
              <div class="graph-bar" style="height: 40%"></div>
              <div class="graph-bar" style="height: 70%"></div>
              <div class="graph-bar" style="height: 50%"></div>
              <div class="graph-bar" style="height: 90%"></div>
              <div class="graph-bar" style="height: 30%"></div>
            </div>
            <span class="status-text">CPU: 100% RETRO</span>
          </div>
          <div class="status-pane clock-pane">
            <span class="status-text">{{
              new Date().toLocaleTimeString([], {
                hour: "2-digit",
                minute: "2-digit",
              })
            }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Retro Password Modal -->
    <div v-if="showPasswordModal" class="modal-overlay">
      <div class="profile-window password-window">
        <div class="window-title-bar retro-font">
          <div class="title-icon">🔒</div>
          <span class="window-title-text">PASSWORD_SECURITY.exe</span>
          <div class="window-controls">
            <button class="window-close-btn" @click="closePasswordModal">
              ×
            </button>
          </div>
        </div>

        <div class="window-content modal-body">
          <div class="section-pane">
            <div class="pane-header">CURRENT_AUTH</div>
            <div class="form-group">
              <label>현재 비밀번호</label>
              <div class="password-field">
                <input
                  v-model="currentPasswordInput"
                  :type="showCurrentPassword ? 'text' : 'password'"
                  class="win32-input full"
                />
                <button
                  class="eye-btn"
                  @click="showCurrentPassword = !showCurrentPassword"
                  type="button"
                  tabindex="-1"
                >
                  <svg
                    v-if="showCurrentPassword"
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                    <circle cx="12" cy="12" r="3" />
                  </svg>
                  <svg
                    v-else
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path
                      d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"
                    />
                    <line x1="1" y1="1" x2="23" y2="23" />
                  </svg>
                </button>
              </div>
            </div>
          </div>

          <div class="section-pane mt-10">
            <div class="pane-header">NEW_CREDENTIALS</div>
            <div class="form-group">
              <label>새 비밀번호</label>
              <div class="password-field">
                <input
                  v-model="newPasswordInput"
                  :type="showNewPassword ? 'text' : 'password'"
                  class="win32-input full"
                />
                <button
                  class="eye-btn"
                  @click="showNewPassword = !showNewPassword"
                  type="button"
                  tabindex="-1"
                >
                  <svg
                    v-if="showNewPassword"
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                    <circle cx="12" cy="12" r="3" />
                  </svg>
                  <svg
                    v-else
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path
                      d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"
                    />
                    <line x1="1" y1="1" x2="23" y2="23" />
                  </svg>
                </button>
              </div>
            </div>
            <div class="form-group">
              <label>비밀번호 확인</label>
              <div class="password-field">
                <input
                  v-model="confirmPasswordInput"
                  :type="showConfirmPassword ? 'text' : 'password'"
                  class="win32-input full"
                />
                <button
                  class="eye-btn"
                  @click="showConfirmPassword = !showConfirmPassword"
                  type="button"
                  tabindex="-1"
                >
                  <svg
                    v-if="showConfirmPassword"
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                    <circle cx="12" cy="12" r="3" />
                  </svg>
                  <svg
                    v-else
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path
                      d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"
                    />
                    <line x1="1" y1="1" x2="23" y2="23" />
                  </svg>
                </button>
              </div>
            </div>
          </div>

          <!-- Decorative Security Audit Section to fill space -->
          <div class="section-pane mt-10 security-audit">
            <div class="pane-header">SECURITY_AUDIT</div>
            <div class="audit-log">
              <div class="log-entry">
                <span class="log-label">> AUTH_PROTOCOL:</span>
                <span class="log-val">RSA_2048_PKCS</span>
              </div>
              <div class="log-entry">
                <span class="log-label">> SECURITY_LVL:</span>
                <span class="log-val grade-a">GRADE_A+</span>
              </div>
              <div class="log-entry">
                <span class="log-label">> LAST_AUTH:</span>
                <span class="log-val">{{
                  new Date().toLocaleDateString()
                }}</span>
              </div>
              <div class="log-entry">
                <span class="log-label">> SESSION_ID:</span>
                <span class="log-val"
                  >RETRO_TRIP_{{
                    Math.random().toString(36).substring(7).toUpperCase()
                  }}</span
                >
              </div>
              <div class="log-entry">
                <span class="log-label">> COMPLIANCE:</span>
                <span class="log-val">PASSED_V3.2</span>
              </div>
            </div>
            <div class="security-tip">
              ** NOTICE: 비밀번호는 대소문자, 숫자, 특수문자를 포함하여 8자
              이상으로 설정하는 것이 안전합니다.
            </div>
          </div>

          <div v-if="passwordError" class="msg error">{{ passwordError }}</div>
          <div v-if="passwordSuccess" class="msg success">
            {{ passwordSuccess }}
          </div>
        </div>

        <div class="modal-footer">
          <button class="win32-btn" @click="closePasswordModal">CANCEL</button>
          <button class="win32-btn primary" @click="changePassword">
            CHANGE
          </button>
        </div>
      </div>
    </div>
  </PageLayout>
</template>

<style scoped>
.page-container {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

.main-window {
  width: 100%;
  background: #c0c0c0; /* Classic grey */
  border: 1px solid #333;
  box-shadow: 10px 10px 0px rgba(0, 0, 0, 0.1);
}

.profile-window {
  display: flex;
  flex-direction: column;
}

/* Title Bar Styling */
.window-title-bar {
  background: var(--cy-cyan);
  height: 34px;
  display: flex;
  align-items: center;
  padding: 0 10px;
  gap: 8px;
  color: white;
  border-bottom: 1px solid #333;
}

.title-icon {
  display: flex;
  align-items: center;
  justify-content: center;
}

.window-title-text {
  flex: 1;
  font-size: 13px;
  font-weight: bold;
  letter-spacing: 1px;
}

.window-controls {
  display: flex;
  gap: 4px;
}

.ctrl-btn {
  width: 16px;
  height: 16px;
  background: white;
  border: 1px solid #333;
  position: relative;
}

.ctrl-btn.close {
  background: #ff5f56;
}
.ctrl-btn.max {
  background: #ffbd2e;
}
.ctrl-btn.min {
  background: #27c93f;
}

.window-content {
  padding: 20px;
  background: #eee;
  min-height: 450px;
}

/* Window Footer (Status Bar) */
.window-footer {
  height: 28px;
  background: #c0c0c0;
  border-top: 2px solid #333;
  display: flex;
  padding: 2px;
  gap: 4px;
}

.status-pane {
  background: #eee;
  border: 1px solid #333;
  box-shadow: inset 1px 1px 1px rgba(0, 0, 0, 0.2);
  display: flex;
  align-items: center;
  padding: 0 10px;
  font-size: 10px;
  font-weight: bold;
  color: #555;
}

.info-pane {
  flex: 2;
}
.graph-pane {
  flex: 3;
  gap: 8px;
}
.clock-pane {
  flex: 1;
  justify-content: center;
}

.status-icon {
  margin-right: 5px;
  filter: grayscale(1);
}

.perf-graph {
  display: flex;
  align-items: flex-end;
  gap: 2px;
  height: 12px;
  width: 40px;
}

.graph-bar {
  width: 4px;
  background: var(--cy-cyan);
  border: 0.5px solid #333;
}

.content-grid {
  display: grid;
  grid-template-columns: 240px 1fr;
  gap: 20px;
}

/* Section Panes (Inset Panels) */
.section-pane {
  background: #fff;
  border: 1px solid #333;
  padding: 15px;
  margin-bottom: 20px;
  position: relative;
  box-shadow: inset 2px 2px 4px rgba(0, 0, 0, 0.05);
}

.pane-header {
  position: absolute;
  top: -10px;
  left: 10px;
  background: #fff;
  padding: 0 6px;
  font-size: 10px;
  font-weight: 800;
  color: var(--cy-cyan);
  border: 1px solid #333;
  letter-spacing: 1px;
}

.security-manage {
  font-size: 14px;
}

/* Profile Image Window Styling */
.current-img-window {
  background: white;
  border: 1px solid #333;
  padding: 4px;
  margin-bottom: 15px;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.05);
}

.img-frame {
  width: 100%;
  aspect-ratio: 1;
  border: 1px solid #eee;
  overflow: hidden;
}

.img-frame img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.btn-group,
.button-row {
  display: flex;
  gap: 15px; /* Increased gap for better UX */
}

/* Win32 Style Buttons */
.win32-btn {
  padding: 6px 16px;
  background: #eee;
  border: 1px solid #333;
  font-size: 11px;
  font-weight: bold;
  cursor: pointer;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.2);
  transition: all 0.1s;
}

.win32-btn:active {
  transform: translate(1px, 1px);
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.2);
}

.win32-btn.primary {
  background: var(--cy-cyan);
  color: white;
}
.win32-btn.warning {
  background: var(--cy-orange);
  color: white;
}
.win32-btn.delete {
  background: #ff4d4d;
  color: white;
}
.win32-btn.small {
  padding: 4px 12px;
} /* Slightly wider */
.win32-btn.full-width {
  width: 100%;
}

.save-btn {
  min-width: 80px;
}
.cancel-btn {
  background: #ddd;
}

/* Input Styling */
.win32-input {
  width: 100%;
  padding: 8px;
  border: 1.5px solid #333;
  background: #fdfdfd;
  font-size: 13px;
  box-shadow: inset 2px 2px 4px rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
}

.win32-input:focus {
  outline: none;
  border-color: var(--cy-cyan);
}

.intro-textarea {
  resize: none; /* REQUIRED: No manual resizing */
  min-height: 100px;
}

/* Fields */
.inset-field {
  padding: 10px;

  background: #f9f9f9;
  border: 1px solid #ddd;
  box-shadow: inset 1px 1px 2px rgba(0, 0, 0, 0.05);
  font-size: 14px;
  color: #333;
}

.value-field {
  margin-bottom: 10px;
  font-weight: bold;
  flex: 1;
}
.multi-line {
  white-space: pre-wrap;
  margin-bottom: 10px;
}

/* Modal Redesign */
/* Modal Styling */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2000; /* High z-index */
  backdrop-filter: blur(2px);
}

.password-window {
  width: 380px; /* Slightly wider */
  background: #c0c0c0;
  border: 1px solid #333;
  box-shadow: 20px 20px 0px rgba(0, 0, 0, 0.2);
}

.security-audit {
  background: #222;
  border-color: #555;
  color: #0f0; /* Matrix green */
}

.security-audit .pane-header {
  background: #222;
  color: #0f0;
  border-color: #555;
}

.audit-log {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 10px;
}

.log-entry {
  display: flex;
  justify-content: space-between;
  font-family: "Courier New", Courier, monospace;
  font-size: 9px;
}

.log-label {
  color: #888;
}
.log-val {
  font-weight: bold;
}
.grade-a {
  color: #0f0;
}

.security-tip {
  border-top: 1px dotted #444;
  padding-top: 8px;
  font-size: 9px;
  line-height: 1.4;
  color: #aaa;
  font-style: italic;
}

.modal-footer {
  padding: 15px;
  background: #c0c0c0;
  border-top: 1px solid #333;
  display: flex;
  justify-content: center; /* Centered buttons */
  gap: 20px; /* Increased gap */
}

.window-close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 20px;
  cursor: pointer;
}

.mt-10 {
  margin-top: 10px;
}

.form-group label {
  display: block;
  font-size: 11px;
  font-weight: bold;
  margin-bottom: 4px;
  color: #555;
}

.password-field {
  position: relative;
}
.eye-btn {
  position: absolute;
  right: 5px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  cursor: pointer;
  color: #888;
}

.msg {
  font-size: 12px;
  margin-top: 10px;
  text-align: center;
  font-weight: bold;
}
.msg.error {
  color: #d00;
}
.msg.success {
  color: #080;
}

/* Decorative System Info */
.system-info {
  background: #f0f0f0;
  border-style: dashed;
  opacity: 0.8;
}

.info-table {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  font-family: "Courier New", Courier, monospace;
  font-size: 11px;
}

.info-row .label {
  color: #777;
  font-weight: bold;
}
.info-row .value {
  color: var(--cy-cyan);
  font-weight: bold;
}

.blink {
  animation: blink 1.5s step-start infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

/* Retro Loading & Skeleton */
.retro-loading-overlay {
  width: 100%;
  height: 100%;
  background: #222;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #0f0;
  padding: 10px;
}

.loading-icon {
  font-size: 24px;
  margin-bottom: 10px;
  animation: pulse 1s infinite;
}
.loading-text {
  font-family: "Courier New", monospace;
  font-size: 9px;
  margin-bottom: 8px;
  font-weight: bold;
}

.loading-bar-mini {
  width: 80%;
  height: 10px;
  background: #333;
  border: 1px solid #555;
  padding: 2px;
}

.bar-fill {
  height: 100%;
  background: #0f0;
  width: 40%;
  animation: loading-fill 2s infinite linear;
}

@keyframes loading-fill {
  0% {
    transform: translateX(-100%);
  }
  100% {
    transform: translateX(250%);
  }
}

@keyframes pulse {
  0% {
    opacity: 1;
  }
  50% {
    opacity: 0.3;
  }
}

.skeleton-active {
  color: transparent !important;
  position: relative;
  overflow: hidden;
  background: #e0e0e0 !important;
}

.skeleton-active::after {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(
    90deg,
    transparent,
    rgba(255, 255, 255, 0.4),
    transparent
  );
  animation: skeleton-shimmer 1.5s infinite;
}

@keyframes skeleton-shimmer {
  0% {
    transform: translateX(-100%);
  }
  100% {
    transform: translateX(100%);
  }
}

.cyber-pulse {
  color: var(--cy-cyan);
  text-shadow: 0 0 5px var(--cy-cyan);
}

.uppercase {
  text-transform: uppercase;
}

@media (max-width: 768px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
}
</style>
```
