<script setup>
import { RouterLink, useRoute, useRouter } from "vue-router";
import { useUserStore } from "../stores/userStore";
import { useAuthStore } from "../stores/auth";
import { ref, watch, onMounted, computed } from "vue";
import defaultProfile from "@/assets/default-profile.svg";
import { formatNumber } from "@/utils";
import { useMapStore } from "../stores/mapStore";

// Travel levels based on activity
// Travel levels based on activity
const travelLevels = [
  {
    min: 0,
    max: 20,
    name: "여행 새싹",
    icon: "🌱",
    color: "#ecfdf5",
    textColor: "#065f46",
  }, // Very light mint
  {
    min: 21,
    max: 50,
    name: "여행 탐험가",
    icon: "🗺️",
    color: "#fdf2f8",
    textColor: "#9d174d",
  }, // Very light pink
  {
    min: 51,
    max: 100,
    name: "여행 마스터",
    icon: "✈️",
    color: "#fff7ed",
    textColor: "#9a3412",
  }, // Very light orange
  {
    min: 101,
    max: Infinity,
    name: "여행 전문가",
    icon: "🌍",
    color: "#f5f3ff",
    textColor: "#5b21b6",
  }, // Very light purple
];

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const authStore = useAuthStore();
const mapStore = useMapStore();

// Compute user's travel activity level
const userTravelScore = computed(() => {
  // Calculate score based on trips + reviews + colored regions
  const userId =
    route.params.userId || (authStore.user ? authStore.user.id : null);
  if (!userId) return 0;

  const myReviews = mapStore.globalReviews.filter(
    (r) =>
      String(r.userId) === String(userId) ||
      String(r.username) === String(userId)
  );

  const coloredRegions = Object.keys(mapStore.regionColors).length;

  // Simple scoring: each review = 1 point, each colored region = 0.5 points
  return myReviews.length + Math.floor(coloredRegions * 0.5);
});

const currentTravelLevel = computed(() => {
  const score = userTravelScore.value;
  const level =
    travelLevels.find((l) => score >= l.min && score <= l.max) ||
    travelLevels[0];
  return {
    ...level,
    score,
    // Calculate which level index (1-based)
    levelNumber: travelLevels.findIndex((l) => l === level) + 1,
  };
});

// 대상 사용자 상태 (표시할 프로필)
const targetUser = ref({
  nickname: "싸이월드", // 레트로 디자인 기본값
  intro: "자기 소개를 등록해 주세요.",
  profileImage: "", // 실제 프로필 이미지 경로
});

// 특정 사용자의 홈을 보고 있는지 확인
const isUserHome = computed(() => !!route.params.userId);

const fetchUserInfo = async (userId) => {
  if (authStore.user && userId === authStore.user.id) {
    targetUser.value = {
      nickname: authStore.user.nickname,
      intro: authStore.user.intro || "자기 소개를 등록해 주세요.",
      profileImage: authStore.user.profileImage,
    };
  } else {
    // 다른 사용자 정보 가져오기 모의
    targetUser.value = {
      nickname: `${userId}`,
      intro: "방문을 환영합니다!",
      profileImage: defaultProfile,
    };
  }
};

const updateProfile = () => {
  const userId = route.params.userId;
  if (userId) {
    fetchUserInfo(userId);
  } else {
    // 기본값은 로그인한 사용자 (내 프로필)
    if (authStore.user) {
      targetUser.value = {
        nickname: authStore.user.nickname || "TripLover",
        intro: authStore.user.intro || "안녕하세요!",
        profileImage: authStore.user.profileImage,
      };
    }
  }
};

const handleLogout = async () => {
  await authStore.logout();
};

onMounted(updateProfile);
watch(() => route.params.userId, updateProfile);
watch(() => authStore.user, updateProfile, { deep: true });
</script>

<template>
  <div class="cy-background">
    <div class="cy-outer-frame">
      <div class="cy-inner-frame">
        <div class="cy-left-col">
          <!-- Travel Badge -->
          <div
            class="travel-badge"
            :style="{
              backgroundColor: currentTravelLevel.color,
              color: currentTravelLevel.textColor,
            }"
          >
            <span class="badge-icon">{{ currentTravelLevel.icon }}</span>
            <div class="badge-info">
              <span class="badge-name retro-font">{{
                currentTravelLevel.name
              }}</span>
              <span class="badge-score"
                >LEVEL {{ currentTravelLevel.levelNumber }} ·
                {{ currentTravelLevel.score }}점</span
              >
            </div>
          </div>

          <div class="cy-profile-box">
            <div class="minimi-img-area">
              <img
                :src="targetUser.profileImage || defaultProfile"
                alt="Minimi Profile"
              />
            </div>

            <div class="today-is-box">
              <span class="label" style="color: #5390a5; font-weight: bold"
                >TODAY IS..</span
              >
              <span class="emotion">🎵 즐거움</span>
            </div>

            <div class="profile-message-box">
              <p class="user-nickname retro-font">
                {{ targetUser.nickname }}
              </p>

              <p class="intro-msg">
                {{ targetUser.intro }}
              </p>

              <!-- <div class="history-area">
                <span class="history-title">▶ HISTORY</span>
                <span class="history-arrows"></span>
                <div class="history-item">싸이월드 🎂 1999.8.30(+)</div>
              </div>

              <div class="owner-actions">
                <button class="action-btn owner-btn">홈주인</button>
                <button class="action-btn me-btn">나</button>
              </div>

              <div class="dropdown-area">
                <select class="relation-dropdown">
                  <option>★나의 1촌----------</option>
                  <option>일촌 목록 1</option>
                  <option>일촌 목록 2</option>
                </select>
              </div> -->
            </div>
          </div>

          <div class="cy-auth-footer">
            <template v-if="authStore.isAuthenticated">
              <button @click="handleLogout" class="auth-btn logout-btn">
                로그아웃
              </button>
            </template>
            <template v-else>
              <button @click="router.push('/login')" class="auth-btn login-btn">
                로그인
              </button>
            </template>
          </div>
        </div>
        <div class="cy-right-col">
          <div class="cy-header">
            <div
              class="title retro-font"
              @click="router.push({ path: `/home/${route.params.userId}` })"
            >
              {{ authStore.user?.name || "USER" }}'s Mini Room ✈️
            </div>
            <div class="header-right">
              <div class="url">http://www.triparchive.com/travel</div>
            </div>
          </div>
          <div class="cy-content-box">
            <RouterView />
          </div>
        </div>
      </div>

      <div class="cy-tabs">
        <RouterLink
          :to="`/home/${route.params.userId}`"
          class="tab"
          active-class="active"
          exact-active-class="active"
          >홈</RouterLink
        >
        <RouterLink
          :to="`/home/${route.params.userId}/plans`"
          class="tab"
          active-class="active"
          >여행계획</RouterLink
        >
        <RouterLink
          :to="`/home/${route.params.userId}/attractions`"
          class="tab"
          active-class="active"
          >관광지</RouterLink
        >
        <RouterLink
          :to="`/home/${route.params.userId}/map`"
          class="tab"
          active-class="active"
          >지도</RouterLink
        >
        <RouterLink
          :to="`/home/${route.params.userId}/reviews`"
          class="tab"
          active-class="active"
          >여행기록</RouterLink
        >
        <RouterLink
          :to="`/home/${route.params.userId}/profile`"
          class="tab"
          active-class="active"
          >내정보</RouterLink
        >
      </div>
    </div>
  </div>
</template>

<style scoped>
.cy-background * {
  box-sizing: border-box;
}

.cy-background {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
  background-color: #a0a0a0;
  background-color: #a0a0a0;
  /* 봉제선(Stitch) 느낌의 점선 격자 패턴 (SVG Data URI) */
  background-image: url('data:image/svg+xml;utf8,<svg width="20" height="20" xmlns="http://www.w3.org/2000/svg"><path d="M 20 0 L 0 0 0 20" fill="none" stroke="rgba(60,60,60,0.3)" stroke-width="1" stroke-dasharray="3 3"/></svg>');
  background-size: 20px 20px;
}

.cy-outer-frame {
  width: 70vw;
  /* max-width: 1200px; */
  aspect-ratio: 3 / 2;
  max-height: 95vh;
  background-color: var(--cy-bg-outer);
  border-radius: 10px;
  padding: 20px;
  display: flex;
  position: relative;
  box-shadow: 10px 10px 20px rgba(0, 0, 0, 0.1);
}

.cy-inner-frame {
  flex: 1;
  background-color: white;
  border-radius: 10px;
  border: 1px dashed white;
  background-image: url('data:image/svg+xml;utf8,<svg width="4" height="4" viewBox="0 0 4 4" xmlns="http://www.w3.org/2000/svg"><circle cx="2" cy="2" r="1" fill="%23cccccc" /></svg>'); /* Dot pattern background for inner frame gap */
  background-color: var(--cy-grey);
  display: flex;
  padding: 10px;
  gap: 5px;
}

/* 왼쪽 프로필 영역 --- */
.cy-left-col {
  width: 250px;
  flex-shrink: 0;
  background-color: white;
  border-radius: 10px;
  border: 1px solid var(--cy-dark-grey);
  padding: 30px 20px;
  display: flex;
  flex-direction: column;
}

/* Travel Badge */
.travel-badge {
  border: 2px dashed var(--cy-border-medium);
  border-radius: 4px;
  padding: 10px 12px;
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 15px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.badge-icon {
  font-size: 24px;
  line-height: 1;
}

.badge-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.badge-name {
  font-size: 14px;
  font-weight: bold;
}

.badge-score {
  font-size: 11px;
  opacity: 0.8;
  font-weight: 600;
}

.cy-profile-box {
  flex: 1;
  display: flex;
  flex-direction: column;
}

/* 미니미 이미지 영역 */
.minimi-img-area {
  width: 100%;
  aspect-ratio: 1 / 1;
  overflow: hidden;
}

.minimi-img-area img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  image-rendering: pixelated;
}

/* TODAY IS.. 영역 */
.today-is-box {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 5px;
  padding: 5px 0;

  width: 100%;
  margin: 8px auto;
  border-radius: 4px;
  border: 1px solid #c0c0c0;
}
.today-is-box .label {
  font-weight: bold;
  font-size: 11px;
  color: var(--cy-text-dark);
}
.today-is-box .emotion {
  font-size: 11px;
  color: var(--cy-pink);
  font-weight: bold;
}

/* 메시지/히스토리 영역 */
.profile-message-box {
  flex: 1;
  font-size: 12px;
  color: var(--cy-text-black);
  line-height: 1.5;
}

.user-nickname {
  font-weight: bold;
  margin: 0;
  font-size: 13px;
}

.intro-msg {
  /* color: #990099; */
  text-align: left;
  margin: 5px 0 10px 0;
  font-size: 12px;
  line-height: 1.3;
}

.history-area {
  padding: 5px 0;
  border-top: 1px dotted var(--cy-border-light);
  border-bottom: 1px dotted var(--cy-border-light);
  margin-bottom: 8px;
  position: relative;
  display: flex;
  flex-direction: column;
}
.history-title {
  color: #ff9800;
  font-weight: bold;
  font-size: 12px;
  margin-bottom: 3px;
}
.history-arrows {
  position: absolute;
  right: 0;
  top: 5px;
  color: #999;
  font-size: 8px;
  font-weight: normal;
}
.history-arrows::before {
  content: "▼▲";
}
.history-item {
  color: var(--cy-text-dark);
  font-weight: normal;
  font-size: 11px;
}

.owner-actions {
  display: flex;
  gap: 3px;
  margin-bottom: 8px;
  padding-top: 5px;
}
.action-btn {
  padding: 3px 8px;
  font-size: 11px;
  border: 1px solid var(--cy-border-medium);
  background: #f0f0f0;
  cursor: pointer;
  border-radius: 2px;
  box-shadow: 1px 1px 0 #fff inset, -1px -1px 0 #aaa inset;
  font-weight: 500;
}

/* 일촌 드롭다운 */
.dropdown-area {
  margin-top: auto;
}
.relation-dropdown {
  width: 100%;
  padding: 3px;
  border: 1px solid var(--cy-border-medium);
  background-color: white;
  font-size: 11px;
  color: #4a90e2;
}

/* 로그인/로그아웃 푸터 (맨 하단) */
.cy-auth-footer {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dotted var(--cy-border-light);
  text-align: center;
}

.auth-btn {
  width: 100%;
  padding: 5px;
  font-size: 12px;
  font-weight: bold;
  cursor: pointer;
  border-radius: 3px;
}
.logout-btn {
  background-color: var(--cy-red);
  color: white;
  border: 1px solid var(--cy-border-red-deep);
}
.login-btn {
  background-color: var(--cy-blue-light);
  color: white;
  border: 1px solid var(--cy-blue);
}

/* --- Right Column (Content) - 기존 스타일 유지 및 폰트 변경 --- */
.cy-right-col {
  flex: 1;
  background-color: white;
  border-radius: 10px;
  border: 1px solid var(--cy-dark-grey);
  padding: 10px;
  display: flex;
  flex-direction: column;
}

/* Header Styles */
.cy-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  padding: 5px 10px 10px 10px;
  border-bottom: 1px solid var(--cy-border-light);
}
.cy-header .title {
  font-size: 18px;
  font-weight: bold;
  color: var(--cy-cyan);
  cursor: pointer;
}
.header-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
}
.cy-header .url {
  font-size: 11px;
  color: var(--cy-text-light);
}

.cy-content-box {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden; /* Prevent horizontal scrollbar, but padding will protect edges */
  padding: 25px; /* Increase padding for tilted scrapbook elements */
}

/* Side Tabs */
.cy-tabs {
  position: absolute;
  right: -33px;
  top: 80px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.tab {
  width: 60px;
  height: 35px;
  background-color: var(--cy-cyan);
  color: white;
  text-decoration: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 0 5px 5px 0;
  font-size: 12px;
  border: 1px solid var(--cy-blue);
}

.tab.active {
  background-color: white;
  color: black;
  border-left: none;
  width: 65px; /* Pop out effect */
}

/* 반응형 스타일 */
@media (max-width: 900px) {
  .cy-outer-frame {
    width: 100%;
    max-width: 100%;
    height: auto;
    max-height: none;
    aspect-ratio: auto; /* 고정 비율 해제 */
    padding: 10px;
  }

  .cy-inner-frame {
    flex-direction: column;
    height: auto;
  }

  .cy-left-col {
    width: 100%;
    margin-bottom: 10px;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 15px;
    padding: 15px;
    align-items: center;
  }

  /* 모바일에서 왼쪽 프로필 내부 요소 재배치 */
  .cy-profile-box {
    flex-direction: row;
    align-items: center;
    gap: 15px;
    width: 100%;
  }

  .minimi-img-area {
    width: 80px;
    height: 80px;
    margin-right: 15px;
  }

  .profile-message-box {
    text-align: left;
  }

  .cy-right-col {
    width: 100%;
    height: 600px; /* 모바일에서 적절한 높이 */
  }

  .cy-tabs {
    flex-direction: row;
    top: -35px;
    right: 0;
    left: 0;
    justify-content: center;
    width: 100%;
  }

  .tab {
    width: auto;
    padding: 0 10px;
    height: 30px;
    border-radius: 5px 5px 0 0;
    border-bottom: none;
  }

  .tab.active {
    width: auto;
    border-bottom: 2px solid white;
    padding-bottom: 2px;
  }
}

@media (max-width: 600px) {
  .cy-profile-box {
    flex-direction: column;
    text-align: center;
  }
  .minimi-img-area {
    margin: 0 auto 10px auto;
  }
  .profile-message-box {
    text-align: center;
  }
  .cy-left-col {
    flex-direction: column;
  }
  .cy-tabs {
    flex-wrap: wrap;
    top: auto;
    bottom: -35px;
    border-radius: 0 0 5px 5px;
  }
  .tab {
    font-size: 11px;
    padding: 0 5px;
    border-radius: 0 0 5px 5px;
    border-top: none;
  }
}
</style>
