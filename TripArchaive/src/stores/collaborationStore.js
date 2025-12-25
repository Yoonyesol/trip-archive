import { defineStore } from "pinia";
import { ref, computed } from "vue";
import SockJS from "sockjs-client";
import Stomp from "stompjs";
import { useAuthStore } from "./auth";
import { useTripPlanStore } from "./tripPlanStore";
import { getUserColor } from "@/constants/colors";

export const useCollaborationStore = defineStore("collaboration", () => {
  const stompClient = ref(null);
  const isConnected = ref(false);
  const cursors = ref(new Map()); // userId/username -> { lat, lng, color, nickname }
  const activeUsers = ref(new Map()); // userId -> { nickname, color, lastActivity }
  const heartbeatTimer = ref(null);

  // 현재 사용자의 할당된 색상
  const myColor = computed(() => {
    const authStore = useAuthStore();
    return getUserColor(authStore.user?.id || authStore.user?.username);
  });

  // STOMP Endpoint URL
  const SOCKET_URL =
    import.meta.env.VITE_SOCKET_URL || "http://localhost:8080/ws-cursor";

  /**
   * STOMP 연결
   */
  const connect = (tripId) => {
    const authStore = useAuthStore();

    if (!authStore.user) {
      console.error("[Collab] User not authenticated");
      return;
    }

    // SockJS & Stomp 설정
    const socket = new SockJS(SOCKET_URL);
    stompClient.value = Stomp.over(socket);

    // 🆕 연결 전 기존 상태 초기화
    cursors.value.clear();
    activeUsers.value.clear();

    // 디버그 로그 비활성화 (선택 사항)
    stompClient.value.debug = () => {};

    stompClient.value.connect(
      {},
      () => {
        isConnected.value = true;

        // 해당 여행 방의 토픽 구독 (백엔드: /api/topic/trips/{tripId})
        stompClient.value.subscribe(`/api/topic/trips/${tripId}`, (message) => {
          const data = JSON.parse(message.body);
          handleIncomingMessage(data);
        });

        // 🆕 일정 동기화 토픽 구독 (백엔드: /api/topic/sync/{tripId})
        stompClient.value.subscribe(`/api/topic/sync/${tripId}`, (message) => {
          const data = JSON.parse(message.body);
          handleIncomingSyncMessage(data);
        });

        // 🆕 채팅 토픽 구독 (백엔드: /topic/trip/{tripId})
        stompClient.value.subscribe(`/topic/trip/${tripId}`, (message) => {
          console.log("[Collab] 채팅 메시지 수신 (Raw):", message);
          const data = JSON.parse(message.body);
          console.log("[Collab] 채팅 메시지 파싱 완료:", data);
          handleIncomingChatMessage(data);
        });

        // 1. 연결 직후 나의 존재 알림
        sendPresence(tripId);

        // 2. 주기적으로 존재 알림 (Heartbeat) - 10초마다
        heartbeatTimer.value = setInterval(() => {
          sendPresence(tripId);
          cleanupInactiveUsers();
        }, 10000);
      },
      (error) => {
        console.error("❌ [Collab] STOMP Connection error:", error);
        isConnected.value = false;
      }
    );
  };

  /**
   * 수신된 메시지 처리
   */
  const handleIncomingMessage = (data) => {
    const authStore = useAuthStore();
    const { username, nickname, color, lat, lng, isMapOver } = data;

    // 자기 자신의 메시지는 무시
    if (username === authStore.user.username || username === authStore.user.id)
      return;

    // 온라인 사용자로 등록/갱신
    activeUsers.value.set(username, {
      nickname,
      color,
      lastActivity: Date.now(),
    });

    if (lat !== undefined && lng !== undefined) {
      if (isMapOver === false) {
        // 지도 밖으로 나가면 커서 제거
        cursors.value.delete(username);
      } else {
        // 커서 위치 업데이트
        cursors.value.set(username, { lat, lng, nickname, color });
      }
    }
  };

  const handleIncomingSyncMessage = (data) => {
    const authStore = useAuthStore();
    const tripPlanStore = useTripPlanStore();

    // 자기 자신의 메시지 여부 확인
    const isMine =
      data.username === authStore.user?.username ||
      data.username === authStore.user?.id;

    if (isMine) {
      return;
    }

    // 액션 타입에 따라 처리
    if (
      data.action === "ADD" ||
      data.action === "DELETE" ||
      data.action === "MOVE" ||
      data.action === "CONFIRM"
    ) {
      tripPlanStore.handleRemoteItineraryUpdate(data);
    }
  };

  /**
   * 수신된 채팅 메시지 처리
   */
  const handleIncomingChatMessage = (data) => {
    console.log("[Collab] handleIncomingChatMessage 호출:", data);
    const tripPlanStore = useTripPlanStore();
    tripPlanStore.handleIncomingChatMessage(data);
    console.log("[Collab] 채팅 메시지 tripPlanStore로 전달 완료");
  };

  const cleanupInactiveUsers = () => {
    const now = Date.now();
    activeUsers.value.forEach((data, username) => {
      // 30초 동안 활동이 없으면(메시지 수신이 없으면) 제거
      if (now - data.lastActivity > 30000) {
        activeUsers.value.delete(username);
        cursors.value.delete(username);
      }
    });
  };

  /**
   * 존재 알림 전송 (온라인 목록 갱신용)
   */
  const sendPresence = (tripId) => {
    // 좌표 0,0에 isMapOver false로 보내면 커서는 안 그려지고 데이터만 전송됨
    sendCursorPosition(tripId, 0, 0, false);
  };

  /**
   * 커서 위치 전송 (위도/경도 기반)
   */
  const sendCursorPosition = (tripId, lat, lng, isMapOver = true) => {
    if (!stompClient.value || !isConnected.value) return;

    const authStore = useAuthStore();

    // 백엔드 Destination: /app/api/cursor-move/{tripId}
    // tripId가 문자열일 수 있으므로(URL 파라미터), 숫자로 확실히 변환 (백엔드 Long 타입 대응)
    const numericTripId = Number(tripId);
    const destination = `/app/api/cursor-move/${numericTripId}`;

    const payload = {
      tripId: numericTripId,
      username: authStore.user.username || authStore.user.id,
      nickname: authStore.user.nickname,
      color: myColor.value,
      lat: Number(lat),
      lng: Number(lng),
      isMapOver: Boolean(isMapOver),
    };

    stompClient.value.send(destination, {}, JSON.stringify(payload));
  };

  /**
   * 실시간 일정 변경 전송 (ADD, DELETE, MOVE)
   */
  const sendItineraryUpdate = (tripId, action, day, data) => {
    if (!stompClient.value || !isConnected.value) {
      console.warn("⚠️ [Collab] Cannot send update: STOMP not connected");
      return;
    }

    const authStore = useAuthStore();
    const numericTripId = Number(tripId);
    const destination = `/app/api/sync/${numericTripId}`;

    const payload = {
      tripId: numericTripId,
      username: authStore.user?.username || authStore.user?.id,
      nickname: authStore.user?.nickname,
      action,
      day: Number(day),
      data,
    };

    stompClient.value.send(destination, {}, JSON.stringify(payload));
  };

  /**
   * 실시간 채팅 메시지 전송
   */
  const sendChatMessage = (tripId, chatMessage) => {
    console.log("[Collab] sendChatMessage 호출:", { tripId, chatMessage });

    if (!stompClient.value || !isConnected.value) {
      console.warn("⚠️ [Collab] Cannot send chat: STOMP not connected");
      return;
    }

    const numericTripId = Number(tripId);
    const destination = `/app/chat.sendMessage/${numericTripId}`;

    console.log("[Collab] 채팅 메시지 전송:", { destination, chatMessage });
    stompClient.value.send(destination, {}, JSON.stringify(chatMessage));
    console.log("[Collab] 채팅 메시지 전송 완료");
  };

  /**
   * 실시간 일정 확정 알림 전송
   */

  /**
   * 연결 해제
   */
  const disconnect = () => {
    if (heartbeatTimer.value) {
      clearInterval(heartbeatTimer.value);
      heartbeatTimer.value = null;
    }

    if (stompClient.value && isConnected.value) {
      stompClient.value.disconnect(() => {});
      stompClient.value = null;
      isConnected.value = false;
      cursors.value.clear();
      activeUsers.value.clear();
    }
  };

  return {
    stompClient,
    isConnected,
    cursors,
    activeUsers,
    myColor,
    connect,
    sendCursorPosition,
    sendItineraryUpdate,
    sendChatMessage,
    disconnect,
  };
});
