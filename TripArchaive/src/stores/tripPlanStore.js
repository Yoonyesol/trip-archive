import { defineStore } from "pinia";
import { ref, computed } from "vue";
import { useRouter } from "vue-router";

import { useAuthStore } from "@/stores/auth";
import { useMapStore } from "@/stores/mapStore";
import { useCollaborationStore } from "@/stores/collaborationStore";
import { calculateDuration, getKSTISOString } from "@/utils/dateUtils";
import { extractRegionFromAddress } from "@/utils/addressUtils";
import { COLOR_PALETTE } from "@/constants/colors";

export const useTripPlanStore = defineStore("tripPlan", () => {
  const router = useRouter();

  // Helper to get auth store inside action to avoid circular dependency issues if any,
  // though standard usage is fine. TO be safe, I'll instantiate it inside the action or just here.
  // Using a getter function for safe access
  const useTripPlanStore_authStore = () => useAuthStore();

  // State
  const tripInfo = ref({
    id: null,
    title: "",
    startDate: "",
    endDate: "",
    inviteCode: "",
    description: "",
    members: [],
  });

  const itinerary = ref({}); // { 1: [places], 2: [places] } (Day-based)
  const chatMessages = ref([]);
  const reviews = ref([]); // [{ id, writer, content, photo, date }]
  const usersPresence = ref([]); // [{ userId, nickname, color, cursor: {x, y} }]
  const visitedPlaces = ref({}); // { placeId: { avgRating, ratingCount, ratings: [] } }
  const isConfirmed = ref(true);

  const isConnected = ref(false);

  // Computed
  const tripDuration = computed(() => {
    return calculateDuration(tripInfo.value.startDate, tripInfo.value.endDate);
  });

  // Actions
  const resetStore = () => {
    tripInfo.value = {
      id: null,
      title: "",
      startDate: "",
      endDate: "",
      inviteCode: "",
      description: "",
      members: [],
    };
    itinerary.value = {};
    chatMessages.value = [];
    reviews.value = [];
    usersPresence.value = [];
    visitedPlaces.value = {};
    isConfirmed.value = true;
    isConnected.value = false;
  };

  const setTripInfo = (data) => {
    // 🆕 무조건 기존 상태 리셋 (ID가 같더라도 프레시한 로드를 보장)
    if (
      tripInfo.value.id &&
      String(tripInfo.value.id) !== String(data.tripId)
    ) {
      resetStore();
    }

    tripInfo.value = {
      id: data.tripId,
      title: data.title,
      startDate: data.startDate,
      endDate: data.endDate,
      inviteCode: data.inviteCode,
      description: data.description || "",
      members: data.members
        ? data.members.map((m) => ({
            userId: m.username,
            nickname: m.nickname,
            color: m.color || "#FF6B6B",
            role: m.role,
          }))
        : [],
    };

    isConnected.value = true;
  };

  const disconnect = () => {
    isConnected.value = false;
  };

  const addItineraryItem = (day, place, isRemote = false) => {
    if (!itinerary.value[day]) {
      itinerary.value[day] = [];
    }

    // 데이터 규격 통일 (id, title 필드 보장)
    const normalizedPlace = {
      ...place,
      id: place.placeId || place.id,
      title: place.place_name || place.title,
    };

    itinerary.value[day].push(normalizedPlace);
    isConfirmed.value = false; // 수정 발생 시 확정 상태 해제

    // 로컬 작업인 경우 서버에 알림
    if (!isRemote) {
      const collabStore = useCollaborationStore();
      collabStore.sendItineraryUpdate(
        tripInfo.value.id,
        "ADD",
        day,
        place // 원본 데이터 전송
      );
    }
  };

  const removeItineraryItem = (day, index, isRemote = false) => {
    if (itinerary.value[day]) {
      const removedItem = itinerary.value[day][index];
      itinerary.value[day].splice(index, 1);
      isConfirmed.value = false; // 수정 발생 시 확정 상태 해제

      // 로컬 작업인 경우 서버에 알림
      if (!isRemote) {
        const collabStore = useCollaborationStore();
        collabStore.sendItineraryUpdate(tripInfo.value.id, "DELETE", day, {
          placeId: removedItem.placeId || removedItem.id,
          order: index,
        });
      }
    }
  };

  const moveItineraryItem = (day, newList, isRemote = false) => {
    itinerary.value[day] = newList;
    isConfirmed.value = false; // 수정 발생 시 확정 상태 해제

    // 로컬 작업인 경우 서버에 알림
    if (!isRemote) {
      const collabStore = useCollaborationStore();
      collabStore.sendItineraryUpdate(tripInfo.value.id, "MOVE", day, newList);
    }
  };

  /**
   * 원격 실시간 동기화 메시지 처리 핸들러
   */
  const handleRemoteItineraryUpdate = (payload) => {
    const { action, day, data } = payload;

    switch (action) {
      case "ADD":
        addItineraryItem(day, data, true);
        break;
      case "DELETE":
        if (itinerary.value[day]) {
          const index = itinerary.value[day].findIndex(
            (item) => (item.placeId || item.id) === data.placeId
          );
          if (index !== -1) {
            removeItineraryItem(day, index, true);
          }
        }
        break;
      case "MOVE":
        // data는 전체 리스트 스냅샷
        moveItineraryItem(day, data, true);
        break;
      case "CONFIRM":
        // 확정 알림 처리
        isConfirmed.value = true;
        break;
      default:
        console.warn("[Store] Unknown sync action:", action);
    }
  };

  const confirmItinerary = async () => {
    try {
      const { tripApi } = await import("@/api/tripApi");

      // 1. 백엔드 DTO(ItineraryConfirmRequestDto) 규격에 맞춰 데이터 정제
      const cleanedItinerary = {};

      Object.keys(itinerary.value).forEach((day) => {
        cleanedItinerary[day] = itinerary.value[day].map((item, index) => ({
          placeId: String(item.placeId || item.id),
          place_name: item.place_name || item.title,
          address: item.address,
          lat: Number(item.lat),
          lng: Number(item.lng),
          category: item.category,
          order: index, // 현재 리스트 순서대로 order 재설정
          // LocalDateTime 파싱 에러 방지를 위해 Z 제거 (또는 백엔드 포맷에 맞춤)
          addedAt: item.addedAt
            ? item.addedAt.replace("Z", "")
            : getKSTISOString(),
          addedBy: {
            username: item.addedBy?.username || "unknown",
            nickname: item.addedBy?.nickname || "알 수 없음",
          },
        }));
      });

      const payload = {
        lastModifiedAt: new Date().toISOString(),
        itinerary: cleanedItinerary,
      };

      await tripApi.confirmItinerary(tripInfo.value.id, payload);

      // 1.5. 추가: 서버에서 할당된 진짜 itemId(PK)를 가져오기 위해 일정 재조회
      await fetchItinerary(tripInfo.value.id);

      // 2. 실시간 동기화 알림 발송
      const collabStore = useCollaborationStore();
      collabStore.sendItineraryUpdate(tripInfo.value.id, "CONFIRM", 0, null);

      // 3. 로컬 상태 즉시 반영 (자신이 보낸 동기화 메시지는 무시될 수 있으므로)
      isConfirmed.value = true;
      return true;
    } catch (error) {
      console.error("Failed to confirm itinerary:", error);
      throw error;
    }
  };

  const sendChatMessage = (content) => {
    const authStore = useAuthStore();
    const collabStore = useCollaborationStore();

    if (!tripInfo.value.id) return;

    const chatMessage = {
      tripId: tripInfo.value.id,
      username: authStore.user?.username || authStore.user?.id,
      content,
      type: "TEXT",
    };

    // 실시간 전송
    collabStore.sendChatMessage(tripInfo.value.id, chatMessage);
  };

  /**
   * 실시간 수신 채팅 메시지 처리
   */
  const handleIncomingChatMessage = (message) => {
    console.log("[TripPlanStore] handleIncomingChatMessage 호출:", message);

    const authStore = useAuthStore();
    const currentUsername = authStore.user?.username || authStore.user?.id;
    console.log("[TripPlanStore] 현재 사용자:", currentUsername);

    // DTO 기반으로 변환하여 저장
    const normalizedMsg = {
      messageId: message.messageId,
      username: message.username,
      nickname: message.senderName,
      avatar: message.senderAvatar,
      senderId: message.senderId,
      content: message.content,
      sentAt: message.timestamp,
      isMine: message.username === currentUsername,
    };

    console.log("[TripPlanStore] 정규화된 메시지:", normalizedMsg);
    chatMessages.value.push(normalizedMsg);
    console.log(
      "[TripPlanStore] 메시지 추가 완료. 총 메시지 수:",
      chatMessages.value.length
    );
  };

  const completeVisit = async (
    place,
    rating,
    reviewText,
    isPublic,
    images = []
  ) => {
    if (!place || !place.id) return;

    // 🆕 지도 자동 색칠 로직
    try {
      const mapStore = useMapStore();
      const regionName = extractRegionFromAddress(
        place.address_name || place.address
      );

      if (regionName) {
        // 랜덤 색상 선택 (Reset 제외)
        const validColors = COLOR_PALETTE.filter((c) => c.hex !== "#E8E8E8");
        const randomColor =
          validColors[Math.floor(Math.random() * validColors.length)].hex;

        await mapStore.setRegionColor(
          regionName,
          randomColor,
          tripInfo.value.id
        );
      }
    } catch (error) {
      console.warn("⚠️ [Store] 지도 색칠 실패 (비치명적):", error);
    }

    // 실제로는 여기서 API 호출 후 fetchItinerary() 혹은 fetchPlaceReviews()를 호출해야 함
    // (현재는 fetchPlaceReviews가 complete 호출 시점 부모 컴포넌트에서 비동기로 이뤄짐)
    return Promise.resolve();
  };

  const cancelVisit = async (placeId) => {
    const stringId = String(placeId);

    // 로컬 상태 삭제 (UI 무결성 유지)
    if (visitedPlaces.value[stringId]) {
      delete visitedPlaces.value[stringId];
    }

    // 2. itinerary 내부 아이템 초기화 (서버 갱신 전 시각적 피드백)
    Object.keys(itinerary.value).forEach((day) => {
      itinerary.value[day] = itinerary.value[day].map((item) => {
        if (String(item.id) === stringId) {
          return {
            ...item,
            avgRating: 0,
            ratingCount: 0,
          };
        }
        return item;
      });
    });

    return Promise.resolve();
  };

  const addReview = (review) => {
    reviews.value.unshift({
      id: Date.now(),
      ...review,
      date: new Date().toISOString().split("T")[0],
    });
  };

  const createTrip = async (newTripData) => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      const response = await tripApi.createTrip(newTripData);

      const { data } = response;
      const newId = data.tripId;

      // 2. Set Trip Info from response + request
      tripInfo.value = {
        id: newId,
        title: newTripData.title,
        startDate: newTripData.startDate,
        endDate: newTripData.endDate,
        description: newTripData.description,
        inviteCode: data.inviteCode,
        members: [],
      };

      // 3. Add current user as member (Leader)
      const authStore = useTripPlanStore_authStore();
      let leaderName = "나(방장)";

      if (authStore && authStore.userInfo) {
        tripInfo.value.members.push({
          userId: authStore.userInfo.userId,
          nickname: authStore.userInfo.nickname,
          color: "#FF6B6B",
        });
        leaderName = authStore.userInfo.nickname;
      }

      // 4. Initialize others
      itinerary.value = {};
      chatMessages.value = [];
      reviews.value = [];
      visitedPlaces.value = {};
      isConnected.value = true;

      return newId;
    } catch (error) {
      console.error("Failed to create trip:", error);
      throw error;
    }
  };

  const updateTrip = async (tripId, updateData) => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      await tripApi.updateTrip(tripId, updateData);

      // 2. Update active tripInfo if it matches
      if (tripInfo.value.id && String(tripInfo.value.id) === String(tripId)) {
        tripInfo.value = {
          ...tripInfo.value,
          ...updateData,
        };
      }
    } catch (error) {
      console.error("Failed to update trip:", error);
      throw error;
    }
  };

  const deleteTrip = async (tripId) => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      await tripApi.deleteTrip(tripId);

      // 2. If it's the current trip, disconnect/reset
      if (tripInfo.value.id && String(tripInfo.value.id) === String(tripId)) {
        disconnect();
        // Reset tripInfo to avoid stale data if re-entering
        tripInfo.value = {
          id: null,
          title: "",
          startDate: "",
          endDate: "",
          inviteCode: "",
          description: "",
          members: [],
        };
      }
    } catch (error) {
      console.error("Failed to delete trip:", error);
      throw error;
    }
  };

  const fetchItinerary = async (tripId) => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      const response = await tripApi.getTripItinerary(tripId);
      const data = response.data;
      if (data && data.itinerary) {
        const mappedItinerary = {};
        Object.keys(data.itinerary).forEach((day) => {
          mappedItinerary[day] = data.itinerary[day].map((item) => {
            // MyBatis Map 결과물(대문자) 호환성 확보
            const itmId =
              item.id ||
              item.itemId ||
              item.item_id ||
              item.ITEM_ID ||
              item.visitId ||
              item.visit_id ||
              item.VISIT_ID;
            const pId =
              item.placeId || item.place_id || item.PLACEID || item.PLACE_ID;
            const pName =
              item.place_name ||
              item.PLACE_NAME ||
              item.placeName ||
              item.PLACENAME;
            const ratingCnt =
              item.ratingCount || item.rating_count || item.RATINGCOUNT || 0;
            const avgRat =
              item.avgRating || item.avg_rating || item.AVGRATING || 0;

            return {
              ...item,
              id: pId,
              placeId: pId,
              itemId: itmId,
              visitId: itmId,
              title: pName,
              place_name: pName,
              ratingCount: Number(ratingCnt),
              avgRating: Number(avgRat),
            };
          });
        });

        itinerary.value = mappedItinerary;
        isConfirmed.value = true; // 서버에서 로드한 초기 상태는 '확정 완료'
      }
    } catch (error) {
      console.error("Failed to fetch itinerary:", error);
      // Optional: handle specific error
    }
  };

  const fetchChatHistory = async (tripId) => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      const authStore = useAuthStore();
      const currentUsername = authStore.user?.username || authStore.user?.id;

      const response = await tripApi.getChatHistory(tripId);
      // 백엔드 형식이 { message: "...", data: { messages: [], ... } }
      const messages = response.data?.messages || [];

      if (Array.isArray(messages)) {
        chatMessages.value = messages.map((msg) => ({
          messageId: msg.messageId,
          username: msg.username,
          nickname: msg.senderName, // Spec: senderName
          avatar: msg.senderAvatar, // Spec: senderAvatar
          senderId: msg.senderId, // Spec: senderId
          content: msg.content,
          sentAt: msg.timestamp, // Spec: timestamp
          isMine: msg.username === currentUsername,
        }));
      }
    } catch (error) {
      console.error("Failed to fetch chat history:", error);
    }
  };

  const joinTrip = async (inviteCode) => {
    try {
      const { tripApi } = await import("@/api/tripApi");
      await tripApi.joinTrip(inviteCode);
      return true;
    } catch (error) {
      console.error("Failed to join trip:", error);
      throw error;
    }
  };

  const fetchPlaceReviews = async (tripId, placeId) => {
    const stringPlaceId = String(placeId);
    try {
      const { tripApi } = await import("@/api/tripApi");
      const response = await tripApi.getPlaceReviews(tripId, stringPlaceId);

      if (response && response.data) {
        return response.data;
      }
      return { reviews: [], avgRating: 0, ratingDistribution: {} };
    } catch (error) {
      if (error.response && error.response.status === 404) {
        console.warn(
          `[Store] No reviews found (404) for place ${stringPlaceId}`
        );
        return { reviews: [], avgRating: 0, ratingDistribution: {} };
      }
      console.error("Failed to fetch place reviews:", error);
      throw error;
    }
  };

  const toggleVisitStatus = async (tripId, itemId) => {
    console.log(
      `[Store] toggleVisitStatus - tripId: ${tripId}, itemId: ${itemId}`
    );
    try {
      const { tripApi } = await import("@/api/tripApi");
      await tripApi.toggleVisitStatus(tripId, itemId);

      // 상태 반영을 위해 일정 재조회
      await fetchItinerary(tripId);

      // 🆕 추가: 방문 완료 시 지도 자동 색칠 (파란색 기본)
      // fetchItinerary 이후 itinerary state에서 해당 아이템을 찾아 isVisited 확인
      let updatedItem = null;
      for (const day of Object.values(itinerary.value)) {
        updatedItem = day.find(
          (it) => it.itemId === itemId || it.id === itemId
        );
        if (updatedItem) break;
      }

      if (updatedItem && updatedItem.isVisited) {
        try {
          const mapStore = useMapStore();
          const regionName = extractRegionFromAddress(
            updatedItem.address_name || updatedItem.address
          );
          if (regionName) {
            await mapStore.setRegionColor(
              regionName,
              "#54A0FF", // Blue (기본값)
              tripId
            );
            // 색칠 후 팀 지도 데이터 재조회 (통계 갱신 등)
            await mapStore.fetchTeamMapRegions(tripId);
          }
        } catch (colorError) {
          console.warn("지도 자동 색칠 실패 (비치명적):", colorError);
        }
      }

      return true;
    } catch (error) {
      console.error("Failed to toggle visit status:", error);
      throw error;
    }
  };

  return {
    tripInfo,
    itinerary,
    chatMessages,
    reviews,
    usersPresence,
    visitedPlaces,
    isConnected,

    tripDuration,
    setTripInfo,
    disconnect,
    addItineraryItem,
    removeItineraryItem,
    moveItineraryItem,
    handleRemoteItineraryUpdate,
    sendChatMessage,
    completeVisit,
    cancelVisit,
    toggleVisitStatus,
    addReview,
    createTrip,
    updateTrip,
    deleteTrip,
    fetchItinerary,
    fetchChatHistory,
    joinTrip,
    fetchPlaceReviews,
    confirmItinerary,
    isConfirmed,
    handleIncomingChatMessage,
    resetStore,
  };
});
