<script setup>
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useAuthStore } from "@/stores/auth";
import { ref, nextTick, watch, defineEmits, onMounted, computed } from "vue";
import CloseIcon from "@/assets/icons/CloseIcon.vue";

const tripStore = useTripPlanStore();
const messageInput = ref("");
const messagesEndRef = ref(null);

const emit = defineEmits(["close"]);

const groupedMessages = computed(() => {
  const groups = [];
  let lastDate = "";

  tripStore.chatMessages.forEach((msg, idx) => {
    const dateObj = parseSentAt(msg.sentAt);
    if (!dateObj) return;

    const dateStr = dateObj.toLocaleDateString("ko-KR", {
      year: "numeric",
      month: "long",
      day: "numeric",
      weekday: "long",
    });

    if (dateStr !== lastDate) {
      groups.push({ id: `date-${dateStr}`, type: "date", content: dateStr });
      lastDate = dateStr;
    }
    groups.push({
      id: msg.messageId || `msg-${idx}`,
      type: "message",
      ...msg,
    });
  });

  return groups;
});

const parseSentAt = (sentAt) => {
  if (!sentAt) return null;
  if (Array.isArray(sentAt)) {
    return new Date(
      sentAt[0],
      sentAt[1] - 1,
      sentAt[2],
      sentAt[3],
      sentAt[4],
      sentAt[5]
    );
  }
  const date = new Date(sentAt);
  return isNaN(date.getTime()) ? null : date;
};

const formatTime = (sentAt) => {
  const date = parseSentAt(sentAt);
  if (!date) return "";
  return date.toLocaleTimeString("ko-KR", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
};

const sendMessage = () => {
  if (!messageInput.value.trim()) return;
  tripStore.sendChatMessage(messageInput.value);
  messageInput.value = "";
};

const scrollToBottom = async () => {
  await nextTick();
  if (messagesEndRef.value) {
    messagesEndRef.value.scrollIntoView({ behavior: "smooth" });
  }
};

onMounted(() => {
  // 채팅 히스토리는 페이지 진입 시 한 번만 로드
  // TripPlan onMounted에서 이미 로드하므로 여기서는 buildHist하지 않음
  // 채팅창을 열 때마다 fetchChatHistory를 호출하면
  // WebSocket으로 수신된 메시지가 덮어씌워지므로 주석 처리
  // if (tripStore.tripInfo.id) {
  //   tripStore.fetchChatHistory(tripStore.tripInfo.id);
  // }
  scrollToBottom();
});

watch(() => tripStore.chatMessages.length, scrollToBottom);
</script>

<template>
  <div class="chat-panel glass-effect">
    <div class="chat-header">
      <div class="header-left">
        <div class="header-dots"><span></span><span></span><span></span></div>
        <span class="header-title retro-font">CHAT_LOG.exe</span>
      </div>
      <button class="header-close-btn" @click="emit('close')" title="닫기">
        <span>×</span>
      </button>
    </div>

    <div class="status-bar">
      <div class="bot-icon-wrapper">
        <img src="@/assets/chatbot_icon.png" alt="bot" />
      </div>
      <div class="header-info">
        <span class="online-status">Connected to Global_Archive...</span>
      </div>
    </div>

    <div class="chat-messages-container custom-scroll">
      <template v-for="item in groupedMessages" :key="item.id">
        <div v-if="item.type === 'date'" class="day-separator">
          <span class="separator-text retro-font">{{ item.content }}</span>
        </div>

        <div v-else class="message-wrapper" :class="{ mine: item.isMine }">
          <div class="message-group">
            <template v-if="!item.isMine">
              <div class="avatar-area">
                <img
                  v-if="item.avatar"
                  :src="item.avatar"
                  class="user-avatar"
                />
                <div v-else class="avatar-placeholder">
                  {{ (item.nickname || item.username || "?").charAt(0) }}
                </div>
              </div>
            </template>

            <div class="message-content">
              <div v-if="!item.isMine" class="sender-name retro-font">
                {{ item.nickname || item.username || "알 수 없음" }}
              </div>
              <div class="bubble-stack">
                <div class="bubble-info">
                  <div class="bubble">{{ item.content }}</div>
                  <span class="msg-time">{{ formatTime(item.sentAt) }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>
      <div ref="messagesEndRef"></div>
    </div>

    <div class="chat-input-wrapper">
      <div class="input-area">
        <input
          v-model="messageInput"
          @keyup.enter="sendMessage"
          placeholder="Type a message..."
          type="text"
        />
        <button
          class="send-btn"
          @click="sendMessage"
          :disabled="!messageInput.trim()"
        >
          SEND
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0; /* Important for flex-basis/overflow */
  background: #bdbdbd; /* Match the new darker sidebar */
}

/* Header (Window Title Bar Style) */
.chat-header {
  height: 30px;
  background: var(--cy-cyan, #238db4);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 10px;
  border-bottom: 1px solid #333;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-dots {
  display: flex;
  gap: 4px;
}

.header-dots span {
  width: 6px;
  height: 6px;
  background: white;
  border-radius: 50%;
  opacity: 0.8;
}

.header-title {
  color: white;
  font-size: 11px;
  letter-spacing: 1px;
}

.header-close-btn {
  background: white;
  border: 1px solid #333;
  width: 20px;
  height: 20px;
  border-radius: 2px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.1);
}

.header-close-btn span {
  font-size: 14px;
  color: #333;
  font-weight: bold;
}

/* Status Bar */
.status-bar {
  padding: 8px 15px;
  background: #eeeeee; /* Light grey instead of pure white */
  border-bottom: 1px solid #999;
  display: flex;
  align-items: center;
  gap: 10px;
}

.bot-icon-wrapper {
  width: 24px;
  height: 24px;
  border: 1px solid #333;
  padding: 2px;
  background: #f8f8f8;
}

.bot-icon-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.online-status {
  font-size: 10px;
  color: #666;
  font-weight: 600;
}

/* Messages Container */
.chat-messages-container {
  flex: 1;
  padding: 15px;
  overflow-y: auto;
  min-height: 0; /* Core fix for scrolling in flex */
  background: #f8f9fa;
  scrollbar-gutter: stable;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* Day Separator */
.day-separator {
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 15px 0;
  position: relative;
}

.day-separator::before {
  content: "";
  position: absolute;
  width: 100%;
  height: 1px;
  background: #eee;
  z-index: 1;
}

.separator-text {
  background: white;
  color: #999;
  font-size: 10px;
  font-weight: 700;
  padding: 0 10px;
  position: relative;
  z-index: 2;
}

/* Message Bubble Structure */
.message-wrapper {
  display: flex;
  flex-direction: column;
  max-width: 90%;
}

.message-wrapper.mine {
  align-self: flex-end;
}

.message-group {
  display: flex;
  gap: 8px;
}

.mine .message-group {
  flex-direction: row-reverse;
}

.avatar-area {
  flex-shrink: 0;
}

.user-avatar,
.avatar-placeholder {
  width: 32px;
  height: 32px;
  border-radius: 4px;
  border: 1px solid #333;
}

.avatar-placeholder {
  background: #e9ecef;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 12px;
  color: #333;
}

.message-content {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.sender-name {
  font-size: 11px;
  font-weight: 800;
  color: #333;
}

.bubble-info {
  display: flex;
  align-items: flex-end;
  gap: 6px;
}

.mine .bubble-info {
  flex-direction: row-reverse;
}

.bubble {
  background: white;
  padding: 8px 12px;
  border: 1px solid #333;
  border-radius: 4px;
  font-size: 13px;
  line-height: 1.4;
  color: #333;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
  word-break: break-all;
}

.mine .bubble {
  background: #238db4;
  color: white;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
  border-color: #333;
}

.msg-time {
  font-size: 9px;
  color: #999;
  font-weight: 600;
}

/* Input Area */
.chat-input-wrapper {
  padding: 12px;
  background: #f8f9fa;
  border-top: 1px solid #333;
}

.input-area {
  display: flex;
  gap: 8px;
}

.input-area input {
  flex: 1;
  height: 36px;
  border: 1px solid #333;
  padding: 0 12px;
  font-size: 13px;
  border-radius: 2px;
  background: white;
  outline: none;
}

.send-btn {
  padding: 0 15px;
  height: 36px;
  background: #ff8a00;
  color: white;
  border: 1px solid #333;
  border-radius: 2px;
  font-weight: 800;
  font-size: 12px;
  cursor: pointer;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.15);
  transition: all 0.1s;
}

.send-btn:disabled {
  background: #ccc;
  box-shadow: none;
  cursor: default;
}

.send-btn:not(:disabled):hover {
  transform: translate(-1px, -1px);
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.2);
}

.send-btn:not(:disabled):active {
  transform: translate(1px, 1px);
  box-shadow: none;
}

/* Custom Scrollbar */
.custom-scroll::-webkit-scrollbar {
  width: 6px;
}

.custom-scroll::-webkit-scrollbar-thumb {
  background: #bbb;
  border: 1px solid #333;
  border-radius: 3px;
}

.custom-scroll::-webkit-scrollbar-track {
  background: #eee;
}

.retro-font {
  font-family: var(--font-retro);
}
</style>
