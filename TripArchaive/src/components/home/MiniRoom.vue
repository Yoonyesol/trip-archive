<script setup>
import { ref, computed, onMounted } from "vue";
import walkingTravelerSrc from "@/assets/walking-pixel-traveler.png";
import dancingTravelerSrc from "@/assets/dancing-pixel-traveler.png";
import bgAirport from "@/assets/pixel-airport.png";
import bgBeachPixel from "@/assets/pixel-beach-room.jpg";
import swimmerSrc from "@/assets/pixel-swimmer.png";
import beachBallPlayersSrc from "@/assets/pixel-beach-ball.png";
import bgCityNight from "@/assets/pixel-city-night.jpg";
import RetroSkeleton from "@/components/common/RetroSkeleton.vue";

const props = defineProps({
  profileImage: {
    type: String,
    required: true,
  },
  myImages: {
    type: Array,
    default: () => [],
  },
});

const backgrounds = [
  { id: "beach", name: "해변", src: bgBeachPixel },
  { id: "airport", name: "공항", src: bgAirport },
  { id: "city", name: "도시", src: bgCityNight },
  { id: "random", name: "추억", src: null }, // Placeholder for random photo
];

const currentBgIndex = ref(0);
const currentBackground = computed(() => {
  const bg = backgrounds[currentBgIndex.value];
  if (bg.id === "random") {
    // Pick a random photo from props.myImages
    if (props.myImages.length > 0) {
      const randomImg =
        props.myImages[Math.floor(Math.random() * props.myImages.length)];
      return { ...bg, src: randomImg, isPhoto: true };
    } else {
      // Fallback if no photos
      return backgrounds[0];
    }
  }
  return bg;
});

const toggleBackground = () => {
  currentBgIndex.value = (currentBgIndex.value + 1) % backgrounds.length;
};

const currentMood = computed(() => {
  const moods = {
    airport: "여행 준비 중~ ✈️",
    beach: "힐링 모드 🌊",
    city: "도심 탐험 중 🌃",
    random: "추억 회상 중 📸",
  };
  return moods[currentBackground.value.id] || "오늘도 화이팅! 💪";
});

// --- Dynamic Background Removal Logic ---
// --- Dynamic Background Removal Logic ---
const processedWalkingTraveler = ref(walkingTravelerSrc);
const processedDancingTraveler = ref(dancingTravelerSrc);
const processedSwimmer = ref(swimmerSrc);
const processedBeachBallPlayers = ref(beachBallPlayersSrc);
const isCharactersLoading = ref(true);

const removeWhiteBackground = (imageSrc) => {
  return new Promise((resolve) => {
    const img = new Image();
    img.crossOrigin = "anonymous";
    img.src = imageSrc;
    img.onload = () => {
      const canvas = document.createElement("canvas");
      canvas.width = img.width;
      canvas.height = img.height;
      const ctx = canvas.getContext("2d");
      ctx.drawImage(img, 0, 0);

      const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
      const data = imageData.data;
      const width = canvas.width;
      const height = canvas.height;

      // Helper to get pixel index
      const getIndex = (x, y) => (y * width + x) * 4;

      // Helper to check if pixel is "background-like" (White or Light Grey Checkerboard)
      const isBackground = (r, g, b) => {
        const isWhite = r > 240 && g > 240 && b > 240;
        // Check for neutral grey typical of checkerboards (e.g., 204, 238)
        const isGrey =
          r > 190 && r < 245 && Math.abs(r - g) < 15 && Math.abs(g - b) < 15;
        return isWhite || isGrey;
      };

      // Visited array to keep track
      const visited = new Uint8Array(width * height);

      // Flood Fill Queue (Start from 4 corners)
      const stack = [
        [0, 0],
        [width - 1, 0],
        [0, height - 1],
        [width - 1, height - 1],
      ];

      while (stack.length > 0) {
        const [x, y] = stack.pop();

        // Bounds check
        if (x < 0 || x >= width || y < 0 || y >= height) continue;

        const offset = y * width + x;
        if (visited[offset]) continue;
        visited[offset] = 1;

        const idx = offset * 4;
        const r = data[idx];
        const g = data[idx + 1];
        const b = data[idx + 2];
        const a = data[idx + 3];

        // If transparent, it's valid background, continue to neighbors
        if (a === 0) {
          stack.push([x + 1, y], [x - 1, y], [x, y + 1], [x, y - 1]);
          continue;
        }

        if (isBackground(r, g, b)) {
          // Make transparent
          data[idx + 3] = 0;
          // Add neighbors
          stack.push([x + 1, y], [x - 1, y], [x, y + 1], [x, y - 1]);
        }
      }

      ctx.putImageData(imageData, 0, 0);
      resolve(canvas.toDataURL("image/png"));
    };
    img.onerror = () => {
      resolve(imageSrc);
    };
  });
};

onMounted(async () => {
  // Process all pixel character images on mount
  const results = await Promise.all([
    removeWhiteBackground(walkingTravelerSrc),
    removeWhiteBackground(dancingTravelerSrc),
    removeWhiteBackground(swimmerSrc),
    removeWhiteBackground(beachBallPlayersSrc),
  ]);

  processedWalkingTraveler.value = results[0];
  processedDancingTraveler.value = results[1];
  processedSwimmer.value = results[2];
  processedBeachBallPlayers.value = results[3];

  // Mark loading as complete after processing
  isCharactersLoading.value = false;
});
</script>

<template>
  <section class="cy-section mini-room-section">
    <h3 class="section-title retro-font">
      Mini Room
      <span class="cy-subtitle express retro-font">EXPRESS YOURSELF</span>
    </h3>
    <div class="mini-room-container shadow-retro">
      <!-- Background Image -->
      <img
        :src="currentBackground.src || backgrounds[0].src"
        class="mini-room-bg"
        :class="{ 'photo-bg': currentBackground.isPhoto }"
        alt="Miniroom Background"
      />

      <!-- Background Controls -->
      <button class="bg-change-btn" @click="toggleBackground" title="배경 변경">
        🎨 배경: {{ currentBackground.name }}
      </button>

      <!-- Skeleton Overlay while characters are loading -->
      <div v-if="isCharactersLoading" class="character-skeleton-overlay">
        <RetroSkeleton width="100%" height="100%" borderRadius="0px" />
      </div>

      <!-- Character Overlay (Hide if photo background) -->
      <div class="character-overlay" v-if="!currentBackground.isPhoto">
        <!-- 1. Walking Character (Cozy Room) -->
        <div v-if="currentBackground.id === 'cozy'" class="walking-container">
          <img
            :src="processedWalkingTraveler"
            alt="Walking Traveler"
            class="pixel-character walking-character"
          />
        </div>

        <!-- 2. Dancing Character (Airport) -->
        <div
          v-else-if="currentBackground.id === 'airport'"
          class="dancing-container"
        >
          <img
            :src="processedDancingTraveler"
            alt="Dancing Traveler"
            class="pixel-character dancing-character"
          />
          <div class="dance-shadow"></div>
        </div>

        <!-- 3. Beach Theme (Beach) -->
        <div
          v-else-if="currentBackground.id === 'beach'"
          class="beach-container"
        >
          <!-- Swimmer -->
          <img
            :src="processedSwimmer"
            class="pixel-character swimmer-character"
            alt="Swimmer"
          />
          <!-- Beach Ball Players -->
          <img
            :src="processedBeachBallPlayers"
            class="pixel-character ball-players-character"
            alt="Ball Players"
          />
        </div>

        <!-- 4. Default Profile Character (only for random/未知 backgrounds) -->
        <img
          v-else-if="currentBackground.id !== 'city'"
          :src="profileImage"
          alt="Me"
          class="my-character"
        />
      </div>

      <div class="miniroom-actions">
        <span class="action-item mood-item">💭 {{ currentMood }}</span>
        <span class="action-divider">|</span>
        <span class="action-item clickable" @click="toggleBackground"
          >배경바꾸기</span
        >
        <span class="action-divider">|</span>
        <span class="action-item">설정</span>
      </div>
    </div>
  </section>
</template>

<style scoped>
.cy-section {
  padding: 0;
  margin-bottom: 5px;
}

.section-title {
  font-size: 15px;
  color: var(--cy-blue-light);
  font-weight: bold;
  margin: 0 0 10px 0;
  display: flex;
  align-items: center;
}

.cy-subtitle {
  font-size: 10px;
  color: var(--cy-text-light);
  font-weight: normal;
  margin-left: 6px;
  text-transform: uppercase;
}

.mini-room-section {
  margin-top: 20px;
}

.mini-room-container {
  width: 100%;
  height: 450px;
  border: 1px solid var(--cy-border-light);
  border-radius: 4px;
  position: relative;
  background: var(--cy-grey);
  overflow: hidden;
  box-shadow: inset 2px 2px 0px rgba(255, 255, 255, 0.5),
    inset -2px -2px 0px rgba(0, 0, 0, 0.1);
}

.mini-room-bg {
  width: 100%;
  height: 100%;
  object-fit: cover;
  image-rendering: pixelated;
}

.mini-room-bg.photo-bg {
  object-fit: contain;
  background: black;
}

.bg-change-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid var(--cy-border-medium);
  border-radius: 3px;
  padding: 4px 8px;
  font-size: 11px;
  cursor: pointer;
  z-index: 20;
}
.bg-change-btn:hover {
  background: white;
  color: var(--cy-blue-light);
}

.character-skeleton-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 5;
  pointer-events: none;
}

.character-overlay {
  position: absolute;
  bottom: 0px;
  left: 0px;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.pixel-character {
  image-rendering: pixelated;
}

.my-character {
  position: absolute;
  bottom: 30px;
  left: 50%;
  transform: translateX(-50%);
  width: 60px;
  height: 60px;
  animation: bounce 2s infinite;
  filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.3));
}

/* 1. Walking Animation */
.walking-container {
  position: absolute;
  bottom: 20px;
  left: -100px;
  animation: walkAcross 15s linear infinite;
}

.walking-character {
  width: 100px;
  height: 100px;
  animation: pixel-bob 0.8s steps(2) infinite;
}

/* 2. Dancing Animation */
.dancing-container {
  position: absolute;
  bottom: 60px;
  left: 30%;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.dancing-character {
  width: 100px;
  height: 100px;
  animation: mini-dance 1.2s steps(2) infinite;
}

.dance-shadow {
  width: 30px;
  height: 6px;
  background: rgba(0, 0, 0, 0.15);
  border-radius: 50%;
  margin-top: -15px;
  animation: shadow-scale 1.2s infinite ease-in-out;
}

/* 3. Beach Theme Animations */
.beach-container {
  position: absolute;
  width: 100%;
  height: 100%;
}

.swimmer-character {
  position: absolute;
  bottom: 30%;
  right: 20%;
  width: 80px;
  height: auto;
  animation: swim-float 2s ease-in-out infinite alternate;
}

.ball-players-character {
  position: absolute;
  bottom: 5%;
  left: 32%;
  width: 140px;
  height: auto;
  animation: pixel-bob 1s steps(2) infinite;
}

@keyframes walkAcross {
  0% {
    transform: translateX(0) scaleX(1);
    left: -100px;
  }
  48% {
    transform: translateX(950px) scaleX(1);
  }
  50% {
    transform: translateX(950px) scaleX(-1);
  }
  98% {
    transform: translateX(0) scaleX(-1);
  }
  100% {
    transform: translateX(0) scaleX(1);
    left: -100px;
  }
}

@keyframes mini-dance {
  0%,
  100% {
    transform: translateY(0) rotate(0deg);
  }
  25% {
    transform: translateY(-10px) rotate(5deg) scaleX(1.05);
  }
  50% {
    transform: translateY(0) rotate(0deg);
  }
  75% {
    transform: translateY(-10px) rotate(-5deg) scaleX(0.95);
  }
}

@keyframes shadow-scale {
  0%,
  50%,
  100% {
    transform: scale(1);
    opacity: 0.15;
  }
  25%,
  75% {
    transform: scale(1.2);
    opacity: 0.25;
  }
}

/* Common Bobbing */
@keyframes pixel-bob {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-5px);
  }
}

/* Swimming Float */
@keyframes swim-float {
  0% {
    transform: translateY(0);
  }
  100% {
    transform: translateY(5px);
  }
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-6px);
  }
}

.miniroom-actions {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  background: rgba(255, 255, 255, 0.8);
  padding: 4px 10px;
  display: flex;
  gap: 8px;
  font-size: 11px;
  color: var(--cy-text-light);
  z-index: 15;
  border-top: 1px solid var(--cy-border-light);
}

.action-item {
  color: var(--cy-blue-light);
}

.action-item.mood-item {
  font-weight: bold;
  color: var(--cy-orange);
}

.action-item.clickable:hover {
  text-decoration: underline;
  cursor: pointer;
}
</style>
