<script setup>
import { ref, defineEmits } from "vue";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useModalStore } from "@/stores/modalStore";
import BaseModal from "@/components/common/BaseModal.vue";

const emit = defineEmits(["close", "join-success"]);

const tripStore = useTripPlanStore();
const modalStore = useModalStore();

const inviteCode = ref("");

const handleJoinTrip = async () => {
  if (!inviteCode.value) {
    await modalStore.openAlert(
      "초대 코드를 입력해주세요.",
      "입력 오류",
      "warning"
    );
    return;
  }

  try {
    await tripStore.joinTrip(inviteCode.value);
    await modalStore.openAlert(
      "여행에 성공적으로 참가했습니다!",
      "참가 성공",
      "success"
    );
    emit("join-success");
    emit("close");
    inviteCode.value = ""; // Reset after success
  } catch (error) {
    let msg = "여행 참가에 실패했습니다.";
    if (error.response && error.response.status === 400) {
      msg =
        error.response.data.message || "이미 참가 중이거나 잘못된 요청입니다.";
    } else if (error.response && error.response.status === 401) {
      msg = "로그인이 필요합니다.";
    }
    await modalStore.openAlert(msg, "참가 실패", "error");
  }
};
</script>

<template>
  <BaseModal
    :show="true"
    title="여행 참여"
    maxWidth="320px"
    @close="$emit('close')"
  >
    <div class="modal-body-container">
      <div class="modal-body cy-body">
        <div class="cy-icon-decoration">💌</div>
        <p class="modal-desc">
          초대받은 코드를 입력하여<br />일촌들의 여행에 합류하세요!
        </p>
        <div class="form-group">
          <label class="cy-label">초대 코드</label>
          <input
            v-model="inviteCode"
            type="text"
            class="cy-input full cy-input-styled"
            placeholder="예: ABC-123"
          />
        </div>
      </div>
      <div class="modal-footer cy-footer">
        <button class="cy-btn" @click="$emit('close')">취소</button>
        <button class="cy-btn primary" @click="handleJoinTrip">참여하기</button>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.modal-body-container {
  display: flex;
  flex-direction: column;
}

.cy-body {
  background-color: var(--cy-bg-light);
  text-align: center;
  padding: 20px;
}

.cy-icon-decoration {
  font-size: 40px;
  margin-bottom: 10px;
  animation: bounce 2s infinite;
}

.modal-desc {
  font-size: 14px;
  color: var(--cy-text-dark);
  margin-bottom: 20px;
  line-height: 1.5;
  font-weight: bold;
}

.form-group {
  margin-bottom: 15px;
}

.cy-label {
  display: block;
  text-align: left;
  color: var(--cy-blue);
  font-weight: bold;
  margin-bottom: 5px;
  font-size: 12px;
}

.cy-input {
  box-sizing: border-box;
}

.cy-input.full {
  width: 100%;
}

.cy-input-styled {
  border: 2px dashed var(--cy-blue-light);
  background: white;
  text-align: center;
  font-weight: bold;
  letter-spacing: 1px;
  font-size: 16px;
  padding: 10px;
}

.cy-input-styled:focus {
  border-color: var(--cy-blue);
  outline: none;
  box-shadow: 0 0 5px var(--cy-blue-light);
}

.cy-footer {
  background-color: var(--cy-bg-light);
  border-top: 1px dashed var(--cy-border-light);
  padding: 15px;
  justify-content: center;
  display: flex;
  gap: 10px;
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-5px);
  }
}
</style>
