<script setup>
import { ref, onMounted } from "vue";
import { useRouter } from "vue-router";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import BaseModal from "@/components/common/BaseModal.vue";

const props = defineProps({
  isEditMode: {
    type: Boolean,
    default: false,
  },
  initialData: {
    type: Object,
    default: () => ({}),
  },
});

const emit = defineEmits(["close", "update"]);
const router = useRouter();
const tripStore = useTripPlanStore();

const formData = ref({
  title: "",
  startDate: "",
  endDate: "",
  description: "",
});

onMounted(() => {
  if (props.isEditMode && props.initialData) {
    formData.value = { ...props.initialData };
  }
});

const handleSubmit = async () => {
  if (
    !formData.value.title ||
    !formData.value.startDate ||
    !formData.value.endDate
  ) {
    alert("제목과 날짜를 모두 입력해주세요.");
    return;
  }

  try {
    if (props.isEditMode) {
      // Update existing trip
      tripStore.updateTrip(props.initialData.id, formData.value);
      alert("여행 정보가 수정되었습니다.");
      emit("close");
      // Optional: emit update event if parent needs to know
      emit("update");
    } else {
      // Create new trip
      const newTripId = await tripStore.createTrip(formData.value);
      emit("close");
      // Navigate to the plan page
      router.push({ name: "tripPlan", params: { tripId: newTripId } });
    }
  } catch (error) {
    console.error("Failed to save trip:", error);
    alert("오류가 발생했습니다.");
  }
};
</script>

<template>
  <BaseModal
    :show="true"
    :title="isEditMode ? '여행 정보 수정' : '새 여행 계획하기'"
    maxWidth="500px"
    @close="$emit('close')"
  >
    <div class="modal-body-container">
      <div class="modal-body">
        <div class="form-group">
          <label class="modal-label">여행 제목</label>
          <input
            v-model="formData.title"
            placeholder="새 여행의 제목을 입력하세요"
            class="modal-input"
            autofocus
          />
        </div>

        <div class="form-row">
          <div class="form-group half">
            <label class="modal-label">시작 날짜</label>
            <input
              type="date"
              v-model="formData.startDate"
              class="modal-input"
            />
          </div>
          <div class="form-group half">
            <label class="modal-label">종료 날짜</label>
            <input type="date" v-model="formData.endDate" class="modal-input" />
          </div>
        </div>

        <div class="form-group">
          <label class="modal-label"
            >상세 설명 <span class="optional">(선택사항)</span></label
          >
          <textarea
            v-model="formData.description"
            placeholder="여행에 대한 간단한 메모를 입력하세요"
            class="modal-input textarea"
          ></textarea>
        </div>
      </div>

      <div class="modal-footer">
        <button class="btn-cancel" @click="$emit('close')">취소</button>
        <button class="btn-primary" @click="handleSubmit">
          {{ isEditMode ? "수정 완료" : "여행 계획 생성" }}
        </button>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.modal-body-container {
  display: flex;
  flex-direction: column;
  background-color: white;
}

.modal-body {
  padding: 25px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px; /* Standard gap for clarity from Review Modal */
}

/* Review Modal Style Labels */
.modal-label {
  font-size: 13px !important;
  font-weight: bold;
  color: #333;
  display: flex;
  align-items: center;
  gap: 4px;
}

.optional {
  font-size: 11px;
  font-weight: normal;
  color: #888;
  margin-left: 2px;
}

/* Review Modal Style Inputs */
.modal-input {
  padding: 8px 10px;
  border: 1px solid #ccc;
  font-size: 13px;
  background: white;
  box-shadow: inset 1px 1px 2px rgba(0, 0, 0, 0.05);
  transition: all 0.2s;
  color: #333;
  border-radius: 0;
}

.modal-input:focus {
  outline: none;
  border-color: var(--cy-blue-light);
  box-shadow: inset 1px 1px 2px rgba(0, 0, 0, 0.05),
    0 0 0 1px var(--cy-blue-light);
}

.textarea {
  resize: none; /* Requested by user */
  height: 120px;
  line-height: 1.5;
}

.form-row {
  display: flex;
  gap: 15px;
}

.half {
  flex: 1;
}

/* Review Modal Style Footer */
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 15px 25px;
  background: #f8f9fa;
  border-top: 1px solid #ddd;
}

/* Buttons (Review Modal Style Alignment) */
.btn-cancel,
.btn-primary {
  padding: 8px 20px;
  font-size: 13px;
  font-weight: bold;
  cursor: pointer;
  border: 1px solid #ccc;
  transition: all 0.1s;
}

.btn-cancel {
  background: white;
  color: #666;
}

.btn-cancel:hover {
  background: #eee;
}

.btn-primary {
  background: var(--cy-blue-light) !important;
  color: white !important;
  border-color: var(--cy-blue) !important;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.1);
}

.btn-primary:hover:not(:disabled) {
  transform: translate(1px, 1px);
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.btn-primary:active:not(:disabled) {
  transform: translate(2px, 2px);
  box-shadow: none;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}
</style>
