<script setup>
import { ref, onMounted, computed, onUnmounted, watch } from "vue";
import { useRoute, useRouter, onBeforeRouteLeave } from "vue-router";
import { useTripPlanStore } from "@/stores/tripPlanStore";
import { useAuthStore } from "@/stores/auth";
import { useModalStore } from "@/stores/modalStore";
import { useCollaborationStore } from "@/stores/collaborationStore";
import { tripApi } from "@/api/tripApi";
import TripItinerary from "@/components/trip/TripItinerary.vue";
import TripChat from "@/components/trip/TripChat.vue";
import TripMap from "@/components/trip/TripMap.vue";
import TripReviewBoard from "@/components/trip/TripReviewBoard.vue";
import TripMapCheck from "@/components/trip/TripMapCheck.vue";
import TripCreateModal from "@/components/trip/TripCreateModal.vue";
import LoadingOverlay from "@/components/trip/LoadingOverlay.vue";
import GradientBadge from "@/components/common/GradientBadge.vue";

import IconArrowLeft from "@/assets/icons/IconArrowLeft.vue";
import IconSettings from "@/assets/icons/IconSettings.vue";
import IconGroup from "@/assets/icons/IconGroup.vue";
import IconEdit from "@/assets/icons/IconEdit.vue";
import IconDelete from "@/assets/icons/IconDelete.vue";
import IconInfo from "@/assets/icons/IconInfo.vue";

const route = useRoute();
const router = useRouter();
const tripStore = useTripPlanStore();
const modalStore = useModalStore();
const authStore = useAuthStore();
const collaborationStore = useCollaborationStore();

const tripId = route.params.tripId;
const isLeftSidebarOpen = ref(true);
const activeView = ref("map"); // 'map',  'region', 'review'
const reviewTarget = ref(null);
const showDescription = ref(false);
const isChatOpen = ref(false);
const unreadCount = ref(0);
// Edit Logic
const isEditModalOpen = ref(false);
const isEditMode = ref(false);
const editData = ref(null);
const isSettingsOpen = ref(false); // Settings Dropdown toggle
const isMembersOpen = ref(false); // Members Dropdown toggle

const openEditModal = () => {
  isEditMode.value = true;
  editData.value = tripStore.tripInfo;
  isEditModalOpen.value = true;
  isSettingsOpen.value = false;
};

const closeEditModal = () => {
  isEditModalOpen.value = false;
  isEditMode.value = false;
  editData.value = null;
};

// Check Leader
const isLeader = computed(() => {
  if (!tripStore.tripInfo.members || !authStore.user) return false;

  const currentMember = tripStore.tripInfo.members.find(
    (m) => m.userId === authStore.user.id
  );

  return currentMember && currentMember.role === "creator";
});

// Online Members for Header Avatars
const membersWithColors = computed(() => {
  return tripStore.tripInfo.members.map((m) => {
    // 실시간 스토어에서 할당된 색상이 있으면 그것을 우선 사용
    const activeUser = collaborationStore.activeUsers.get(m.userId);
    // 나 자신의 색상은 collaborationStore.myColor 사용
    const myColor =
      authStore.user?.id === m.userId ? collaborationStore.myColor : null;

    return {
      ...m,
      color: activeUser?.color || myColor || m.color || "#FF6B6B",
    };
  });
});

// Online Members for Header Avatars
const onlineMembers = computed(() => {
  const onlineIds = new Set(collaborationStore.activeUsers.keys());

  // 서버 미연결 시에도 나(현재 사용자)는 온라인으로 표시되도록 추가
  if (authStore.user && !onlineIds.has(authStore.user.id)) {
    onlineIds.add(authStore.user.id);
  }

  return membersWithColors.value.filter((m) => onlineIds.has(m.userId));
});

const toggleSettings = () => {
  isSettingsOpen.value = !isSettingsOpen.value;
  isMembersOpen.value = false;
};

const toggleMembers = () => {
  isMembersOpen.value = !isMembersOpen.value;
  isSettingsOpen.value = false;
};

const handleInvite = async () => {
  const inviteLink = tripStore.tripInfo.inviteCode;
  await navigator.clipboard.writeText(inviteLink);
  await modalStore.openAlert(
    `초대 링크가 복사되었습니다.<br><b>${inviteLink}</b><br>친구에게 공유하세요!`,
    "초대하기",
    "info"
  );
};

const handleDeleteTrip = async () => {
  isSettingsOpen.value = false;
  if (
    await modalStore.openConfirm(
      `현재 여행을 삭제하시겠습니까?`,
      "여행 삭제",
      "confirm"
    )
  ) {
    try {
      await tripStore.deleteTrip(tripStore.tripInfo.id);
      await modalStore.openAlert(
        "여행이 삭제되었습니다.",
        "삭제 완료",
        "success"
      );
      router.push(`/home/${authStore.user.id}/plans`);
    } catch (error) {
      modalStore.openAlert("여행 삭제에 실패했습니다.", "오류", "error");
    }
  }
};

const handleOpenReview = (target) => {
  reviewTarget.value = target; // { id, name, type }
  activeView.value = "review";
};

const handleCloseReview = () => {
  reviewTarget.value = null;
  activeView.value = "map";
};

const toggleChat = () => {
  isChatOpen.value = !isChatOpen.value;
  if (isChatOpen.value) {
    unreadCount.value = 0;
  }
};

// 실시간 채팅 미확인 메시지 감지
watch(
  () => tripStore.chatMessages.length,
  (newLength, oldLength) => {
    // 초기 로딩 중이 아니고, 채팅창이 닫혀있으며, 이전보다 메시지가 늘어났을 때만 반영
    if (!isInitialLoading.value && !isChatOpen.value && newLength > oldLength) {
      unreadCount.value += newLength - oldLength;
    }
  }
);

// 채팅창을 열었을 때도 카운트 초기화
watch(isChatOpen, (isOpen) => {
  if (isOpen) {
    unreadCount.value = 0;
  }
});

// 지도 이동 핸들러
const tripMapRef = ref(null); // TripMap 컴포넌트 ref

const handleFocusPlace = (place) => {
  if (tripMapRef.value && place.lat && place.lng) {
    // 맵 뷰로 전환 (필요시)
    if (activeView.value !== "map") {
      activeView.value = "map";
    }
    // 지도 이동 및 줌 + 핀포인트 마커
    setTimeout(() => {
      if (tripMapRef.value) {
        tripMapRef.value.focusOnItineraryPlace(place);
      }
    }, 100);
  } else {
    console.warn("Invalid place or coordinates:", place);
  }
};

const handleFocusRecommendation = (title, sourcePlace) => {
  if (tripMapRef.value) {
    if (activeView.value !== "map") {
      activeView.value = "map";
    }
    setTimeout(() => {
      if (tripMapRef.value) {
        tripMapRef.value.focusOnRecommendedPlace(title, sourcePlace);
      }
    }, 100);
  }
};

const toggleLeftSidebar = () => {
  isLeftSidebarOpen.value = !isLeftSidebarOpen.value;
};

// --- 브라우저 종료/새로고침 방지 (beforeunload) ---
const handleBeforeUnload = (e) => {
  if (!tripStore.isConfirmed) {
    e.preventDefault();
    e.returnValue = ""; // 브라우저 표준 경고창 표시
  }
};

const isInitialLoading = ref(true);

onMounted(async () => {
  window.addEventListener("beforeunload", handleBeforeUnload);
  if (tripId) {
    try {
      // 🆕 진입 시 가장 먼저 기존 스토어 초기화
      tripStore.resetStore();

      const response = await tripApi.getTripDetails(tripId);
      tripStore.setTripInfo(response.data);
      await tripStore.fetchItinerary(tripId);

      // 채팅 히스토리 초기 로드 (한 번만)
      await tripStore.fetchChatHistory(tripId);
      isInitialLoading.value = false;

      // Connect to Real-time Collaboration
      collaborationStore.connect(tripId);
    } catch (error) {
      console.error("Failed to fetch trip details:", error);
      isInitialLoading.value = false;
      // Handle error (alert/redirect)
    }
  }
});

onUnmounted(() => {
  window.removeEventListener("beforeunload", handleBeforeUnload);
  collaborationStore.disconnect();
  tripStore.disconnect();
});

// --- Vue Router 페이지 이탈 방지 (뒤로가기 등) ---
onBeforeRouteLeave(async (to, from, next) => {
  // 확정 전이고, 명시적인 삭제/로그아웃 등이 아닌 경우에만 확인
  if (!tripStore.isConfirmed) {
    const confirmed = await modalStore.openConfirm(
      "일정이 아직 확정되지 않았습니다.<br>지금 나가시면 변경사항이 저장되지 않을 수 있습니다.<br>그래도 나가시겠습니까?",
      "변경사항 저장 안 됨",
      "warning"
    );
    if (!confirmed) {
      return next(false); // 이탈 중단
    }
  }
  next(); // 이탈 허용
});

// Watch for view changes to manage sidebar
watch(activeView, (newView) => {
  if (newView === "region") {
    // 지역완성 모드 진입 시 사이드바 접기 (지도 확보를 위해)
    isLeftSidebarOpen.value = false;
  } else if (newView === "map") {
    // 지도로 돌아올 때 다시 열기 (사용성 고려)
    isLeftSidebarOpen.value = true;
  }
});

const handleIntroFinished = () => {
  // Intro finished
};
</script>

<template>
  <div class="trip-planner-layout">
    <!-- Intro Loading Animation -->
    <LoadingOverlay
      :is-loading="isInitialLoading"
      @finished="handleIntroFinished"
    />

    <!-- Header -->
    <header class="planner-header">
      <!-- Left: Back, Title, Dates -->
      <div class="header-left">
        <button class="back-btn" @click="router.back()">
          <IconArrowLeft />
        </button>

        <div class="title-info">
          <div>
            <div class="title-row">
              <h2 class="retro-font">{{ tripStore.tripInfo.title }}</h2>
              <div class="info-tooltip-container">
                <button class="info-btn">
                  <IconInfo />
                </button>
                <div class="description-popover">
                  {{ tripStore.tripInfo.description }}
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Center: View Toggles -->
      <div class="header-center">
        <div class="view-toggles">
          <button
            :class="{ active: activeView === 'map' }"
            @click="activeView = 'map'"
          >
            지도
          </button>
          <button
            :class="{ active: activeView === 'region' }"
            @click="activeView = 'region'"
          >
            지역완성
          </button>
        </div>
      </div>

      <!-- Right: Invite, Members, Settings -->
      <div class="header-right">
        <div class="avatars">
          <!-- Connection Status Indicator -->
          <div
            class="connection-dot"
            :class="{ connected: collaborationStore.isConnected }"
            :title="
              collaborationStore.isConnected
                ? '실시간 연결됨'
                : '실시간 연결 끊김'
            "
          ></div>

          <!-- Online Avatars Only -->
          <div
            v-for="member in onlineMembers"
            :key="member.userId"
            class="avatar"
            :style="{ backgroundColor: member.color }"
            :title="member.nickname + ' (접속중)'"
          >
            {{ member.nickname[0] }}
          </div>
        </div>

        <!-- Member List Toggle -->
        <div class="header-controls member-controls">
          <button
            class="header-icon-btn group-icon"
            @click="toggleMembers"
            title="친구 목록"
          >
            <IconGroup />
          </button>
          <div v-if="isMembersOpen" class="settings-dropdown member-dropdown">
            <div class="dropdown-header">
              전체 멤버 ({{ membersWithColors.length }})
            </div>
            <div
              v-for="member in membersWithColors"
              :key="member.userId"
              class="dropdown-item member-item"
            >
              <div
                class="member-avatar-small"
                :style="{ backgroundColor: member.color }"
              >
                {{ member.nickname[0] }}
              </div>
              <span class="member-name">{{ member.nickname }}</span>
              <GradientBadge
                v-if="member.role === 'creator'"
                text="방장"
                color="yellow"
                size="small"
                :has-shadow="false"
                class="leader-badge"
              />
            </div>
          </div>
        </div>

        <button class="invite-btn retro-font" @click="handleInvite">
          초대 +
        </button>

        <!-- Settings Dropdown (Leader Only) -->
        <div v-if="isLeader" class="header-controls">
          <button
            class="header-icon-btn settings-icon"
            @click="toggleSettings"
            title="관리 메뉴"
          >
            <IconSettings />
          </button>
          <div v-if="isSettingsOpen" class="settings-dropdown">
            <button @click="openEditModal" class="dropdown-item">
              <IconEdit /> 수정하기
            </button>
            <button @click="handleDeleteTrip" class="dropdown-item delete">
              <IconDelete /> 삭제하기
            </button>
          </div>
        </div>
      </div>
    </header>

    <!-- Content -->
    <div class="planner-body">
      <!-- 1. Background Map (Fullscreen) -->
      <main
        class="center-panel"
        :class="{
          'region-active': activeView === 'region',
          'review-active': activeView === 'review',
        }"
      >
        <TripMap
          v-if="activeView === 'map'"
          ref="tripMapRef"
          @open-review="handleOpenReview"
        />
        <TripMapCheck
          v-if="activeView === 'region'"
          @open-review="handleOpenReview"
        />
        <TripReviewBoard
          v-if="activeView === 'review'"
          :target="reviewTarget"
          @close="handleCloseReview"
        />
      </main>

      <!-- Collaborative Cursors Overlay is now inside TripMap -->

      <!-- 2. Left Overlay: Itinerary (Top) & Chat (Bottom) -->
      <aside
        class="left-panel floating-panel retro-window"
        :class="{ collapsed: !isLeftSidebarOpen }"
      >
        <!-- Window Title Bar Decor -->
        <div class="window-title-bar">
          <div class="title-dots"><span></span><span></span><span></span></div>
          <span class="window-title-text retro-font">TRIP PLANNER</span>
        </div>
        <div class="split-container">
          <!-- Top: Itinerary (Full Height) -->
          <div class="split-top full-height">
            <TripItinerary
              @open-review="handleOpenReview"
              @focus-place="handleFocusPlace"
              @focus-recommendation="handleFocusRecommendation"
            />
          </div>
        </div>

        <button class="toggle-btn toggle-left" @click="toggleLeftSidebar">
          {{ isLeftSidebarOpen ? "◀" : "▶" }}
        </button>
      </aside>

      <!-- 3. Floating Chatbot Toggle & Window -->
      <div class="floating-chat-container">
        <!-- Chat Window -->
        <Transition name="chat-slide">
          <div v-if="isChatOpen" class="chat-window shadow-retro">
            <TripChat @close="isChatOpen = false" />
          </div>
        </Transition>

        <!-- Toggle Button (Pixel Art Bird) -->
        <div class="chat-toggle-wrapper">
          <button
            class="chat-toggle-btn"
            @click="isChatOpen = !isChatOpen"
            :class="{ active: isChatOpen }"
            title="실시간 채팅"
          >
            <img
              src="@/assets/retro_chat_icon.png"
              alt="Chat"
              class="chat-icon-pixel"
            />
          </button>
          <div v-if="!isChatOpen && unreadCount > 0" class="chat-badge">
            {{ unreadCount > 99 ? "99+" : unreadCount }}
          </div>
        </div>
      </div>
    </div>

    <!-- Trip Edit Modal -->
    <TripCreateModal
      v-if="isEditModalOpen"
      :is-edit-mode="isEditMode"
      :initial-data="editData"
      @close="closeEditModal"
    />
  </div>
</template>

<style scoped>
.trip-planner-layout {
  display: flex;
  width: 100vw;
  flex-direction: column;
  height: 100vh;
  background-color: var(--cy-bg-light);
  background-image: radial-gradient(#d1d1d1 1px, transparent 1px);
  background-size: 20px 20px;
  overflow: hidden;
}

.planner-header {
  height: 60px;
  background-color: white;
  border-bottom: 1px solid #ddd;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  position: relative;
  z-index: 10;
}

.planner-header::before {
  content: "✦";
  position: absolute;
  top: 5px;
  left: 5px;
  color: rgba(0, 0, 0, 0.1);
  font-size: 10px;
}

.planner-header::after {
  content: "✦";
  position: absolute;
  bottom: 5px;
  right: 5px;
  color: rgba(0, 0, 0, 0.1);
  font-size: 10px;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  flex: 1; /* Equal width for left/right to help center element stay centered */
}

.header-right {
  justify-content: flex-end;
  gap: 12px;
}

.header-center {
  display: flex;
  justify-content: center;
  flex: 1;
}

.header-left {
  gap: 15px;
}

.header-left h2 {
  font-size: 18px;
  margin: 0;
  font-weight: bold;
}

.header-controls {
  display: flex;
  align-items: center;
  position: relative; /* For dropdown positioning */
}

.header-icon-btn {
  background: white;
  border: 1px solid var(--cy-border-light);
  cursor: pointer;
  padding: 6px;
  border-radius: 50%;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  color: var(--cy-text-light);
  border: 1px solid #333;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.1);
}

.header-icon-btn:hover {
  background-color: var(--cy-bg-outer);
  transform: scale(1.1);
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.1);
}

.header-icon-btn svg {
  width: 16px;
  height: 16px;
  filter: drop-shadow(1px 1px 0px rgba(0, 0, 0, 0.15));
}

.header-icon-btn.delete-icon {
  color: var(--cy-red);
}

.header-icon-btn.edit-icon {
  color: var(--cy-blue-light);
}

.header-icon-btn.settings-icon {
  color: var(--cy-text-light);
}

.header-icon-btn.delete-icon:hover {
  background-color: var(--cy-bg-outer);
}

.settings-dropdown {
  position: absolute;
  top: 100%;
  right: 0;
  margin-top: 5px;
  background: white;
  border: 1px solid var(--cy-border-light);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  min-width: 120px;
  z-index: 100;
  overflow: hidden;
}

.dropdown-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  font-size: 13px;
  background: white;
  border: none;
  cursor: pointer;
  width: 100%;
  text-align: left;
  transition: background 0.2s;
  color: var(--cy-text-black);
}

.dropdown-item:hover {
  background-color: var(--cy-bg-outer);
}

.dropdown-item svg {
  width: 14px;
  height: 14px;
}

.dropdown-item.delete {
  color: var(--cy-red);
}

.dropdown-item.delete:hover {
  background-color: #fff5f5;
}

.title-info {
  display: flex;
  align-items: center;
  gap: 15px;
}

.title-info div {
  display: flex;
  flex-direction: column;
}

.title-info h2 {
  font-size: 18px;
  margin: 0;
  font-weight: bold;
}

/* Increased specificity to override .title-info div */
.title-info .title-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.info-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: var(--cy-text-light);
  display: flex;
  align-items: center;
  padding: 4px;
  border-radius: 50%;
}

.info-btn:hover {
  background-color: var(--cy-bg-light);
}

.info-btn svg {
  width: 16px;
  height: 16px;
}

.info-tooltip-container {
  position: relative;
  display: flex;
  align-items: center;
}

.info-tooltip-container:hover .description-popover {
  display: block;
  opacity: 1;
  transform: translateY(0);
}

.info-tooltip-container .description-popover {
  display: none; /* Hidden by default */
  font-size: 13px;
  color: white; /* White text */
  padding: 8px 12px;
  background: rgba(30, 30, 30, 0.85); /* Dark grey with transparency */
  border-radius: 6px;
  position: absolute;
  top: 100%;
  left: -10px;
  transform: translateX(-50%) translateY(5px);
  white-space: normal;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
  min-width: 200px;
  max-width: 300px;
  z-index: 200;
  line-height: 1.4;
  backdrop-filter: blur(2px);
  margin-top: 8px;
  pointer-events: none; /* Prevent blocking */
  border: 1px solid rgba(255, 255, 255, 0.1);
}

/* Arrow for tooltip */
.description-popover::after {
  content: "";
  position: absolute;
  bottom: 100%;
  left: 20px; /* Center relative to popover */
  transform: translateX(-50%); /* Adjust for arrow width */
  border-width: 6px;
  border-style: solid;
  border-color: transparent transparent rgba(30, 30, 30, 0.85) transparent;
}

.edit-btn-header {
  background: none;
  border: none;
  cursor: pointer;
  font-size: 16px;
  padding: 5px;
  border-radius: 50%;
  transition: background-color 0.2s;
}

.edit-btn-header:hover {
  background-color: var(--cy-bg-light);
}

.dates {
  font-size: 12px;
  color: var(--cy-text-light);
}

.back-btn {
  display: flex;
  align-items: center;
  background: none;
  border: none;
  font-size: 20px;
  cursor: pointer;
}

.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: 2px solid white;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 12px;
  font-weight: bold;
  margin-left: -10px;
}

.member-controls {
  margin: 0;
}

.avatars {
  display: flex;
  align-items: center;
  gap: 5px;
}

.connection-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background-color: #ff5757;
  flex-shrink: 0;
  margin-right: 5px; /* Give it some space */
}

.connection-dot.connected {
  background-color: #42b983;
}

.avatar:first-of-type {
  margin-left: 0; /* Don't overlap with the dot */
}

.view-toggles {
  display: flex;
  background: #eee;
  border: 1px solid #333;
  border-radius: 4px;
  padding: 2px;
}

.view-toggles button {
  background: none;
  border: none;
  padding: 5px 12px;
  font-size: 13px;
  cursor: pointer;
  border-radius: 3px;
  color: var(--cy-text-light);
  transition: all 0.2s;
}

.view-toggles button.active {
  background: #ff8a00; /* Cyworld Orange */
  color: white;
  font-weight: bold;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.invite-btn {
  font-size: 11px;
  padding: 4px 15px;
  border-radius: 4px;
  border: 1px solid #333;
  color: #333;
  background: white;
  cursor: pointer;
  font-weight: 600;
  transition: all 0.2s;
  box-shadow: 3px 3px 0px rgba(0, 0, 0, 0.1);
}

.invite-btn:hover {
  background: #f0f0f0;
  transform: translate(-1px, -1px);
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.15);
}

.planner-body {
  flex: 1;
  position: relative; /* Changed from flex to relative container */
  overflow: hidden;
  background-color: #f0f2f5;
}

.center-panel {
  position: absolute;
  inset: 0; /* Full screen background */
  width: 100%;
  height: 100%;
  z-index: 0;
  transition: all 0.3s ease;
}

.center-panel.region-active {
  background-color: white;
  z-index: 5; /* Lower than sidebar but higher than default */
}

.center-panel.review-active {
  z-index: 30; /* Higher than header (20) */
}

.floating-panel {
  position: absolute;
  top: 5px;
  bottom: 5px;
  width: 400px;
  background: #bdbdbd; /* Darker Retro Grey */
  border: 1px solid #555; /* Even stronger border */
  border-radius: 4px;
  box-shadow: 8px 8px 0px rgba(0, 0, 0, 0.3); /* Profound deeper shadow */
  box-sizing: border-box;
  transition: all 0.3s cubic-bezier(0.18, 0.89, 0.32, 1.28); /* Bouncy transition */
  z-index: 10;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.left-panel {
  left: 5px;
}

/* Collapsed States */
.left-panel.collapsed {
  transform: translateX(calc(-100% - 20px)); /* Slide out */
  pointer-events: none;
}

.split-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  width: 100%;
}

.split-top {
  flex: 6; /* 60% fallback */
  overflow-y: auto;
  min-height: 0; /* Fix flex overflow */
}

.split-top.full-height {
  flex: 1;
}

.sidebar-divider {
  height: 1px;
  background-color: #999; /* Darker divider */
  width: 100%;
}

.split-bottom {
  flex: 4; /* 40% */
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.toggle-btn {
  position: absolute;
  top: 50%;
  width: 24px;
  height: 48px;
  background: #bdbdbd;
  border: 1px solid #555;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 12px;
  z-index: 20;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.2); /* Stronger toggle shadow */
  color: #222;
}

.toggle-left {
  right: -25px; /* Adjust for shadow/border */
  border-radius: 0 4px 4px 0;
  border-left: 1px solid white; /* Hide seam */
}

.toggle-btn:hover {
  background-color: #f0f0f0;
  color: var(--cy-cyan);
}

.member-controls {
  margin-left: 0;
  margin-right: 15px;
}

.member-dropdown {
  right: 0;
  left: auto;
  min-width: 180px;
}

.dropdown-header {
  padding: 8px 12px;
  font-size: 11px;
  color: var(--cy-text-light);
  border-bottom: 1px solid var(--cy-border-light);
  background: #f8f9fa;
}

.member-item {
  cursor: default;
}

.member-item:hover {
  background: white;
}

.member-avatar-small {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: bold;
}

.member-name {
  font-size: 13px;
  color: var(--cy-text-black);
}

/* Floating Chat Styles */
.floating-chat-container {
  position: absolute;
  right: 20px;
  bottom: 20px;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
  z-index: 1000;
}

.chat-toggle-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-toggle-btn {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: white;
  border: 1px solid #333;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  overflow: hidden;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
  transition: all 0.3s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}

.chat-toggle-btn:hover {
  transform: scale(1.1) rotate(5deg);
}

.chat-toggle-btn.active {
  transform: scale(0.9);
  background: #f0f0f0;
}

.chat-icon-pixel {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.chat-badge {
  position: absolute;
  top: -5px;
  right: -5px;
  background: var(--cy-red);
  color: white;
  font-size: 10px;
  font-weight: bold;
  padding: 2px 6px;
  border-radius: 10px;
  border: 2px solid white;
}

.chat-window {
  width: 350px;
  max-height: 70vh;
  background: white;
  border: 1px solid #333;
  border-radius: 6px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.shadow-retro {
  box-shadow: 8px 8px 0px rgba(0, 0, 0, 0.1);
}

/* Chat Transitions */
.chat-slide-enter-active,
.chat-slide-leave-active {
  transition: all 0.4s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}

.chat-slide-enter-from,
.chat-slide-leave-to {
  opacity: 0;
  transform: translateY(20px) scale(0.8);
  transform-origin: bottom right;
}

.retro-font {
  font-family: var(--font-retro);
}

/* Enhanced Window Decor */
.retro-window {
  border: 1px solid #333 !important;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.15) !important;
}

.window-title-bar {
  background: var(--cy-cyan, #238db4);
  height: 32px; /* Fixed height to prevent shifting */
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding: 0 10px;
  gap: 10px;
  border-bottom: 1px solid #333;
  box-sizing: border-box;
}

.title-dots {
  display: flex;
  gap: 4px;
}

.title-dots span {
  width: 6px;
  height: 6px;
  background: white;
  border-radius: 50%;
  opacity: 0.8;
}

.window-title-text {
  color: white;
  font-size: 11px;
  letter-spacing: 1px;
}
</style>
