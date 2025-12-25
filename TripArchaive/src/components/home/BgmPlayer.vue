<script setup>
import { ref, computed } from "vue";

// 1. Dynamic Import for all mp3 files in assets/music
const musicModules = import.meta.glob("@/assets/music/*.mp3", {
  eager: true,
  as: "url",
});

// 2. Build Playlist
const playlist = Object.keys(musicModules).map((path) => {
  // Extract filename as title (e.g., "/src/assets/music/IVE-LOVE DIVE.mp3" -> "IVE-LOVE DIVE")
  const fileName = path.split("/").pop();
  return {
    title: fileName ? fileName.replace(".mp3", "") : "Unknown Track",
    src: musicModules[path],
  };
});

const currentTrackIndex = ref(0);
const isPlaying = ref(false);
const progress = ref(0);
const currentTimeStr = ref("0:00");
const durationStr = ref("0:00");

// Audio Object
const bgm = new Audio();
// Initialize with first track if available
if (playlist.length > 0) {
  bgm.src = playlist[0].src;
}
bgm.loop = false;

// Update progress bar
bgm.addEventListener("timeupdate", () => {
  if (bgm.duration) {
    progress.value = (bgm.currentTime / bgm.duration) * 100;
    currentTimeStr.value = formatTime(bgm.currentTime);
  }
});

bgm.addEventListener("loadedmetadata", () => {
  durationStr.value = formatTime(bgm.duration);
});

// Auto-play next song when ended
bgm.addEventListener("ended", () => {
  nextSong();
});

const formatTime = (seconds) => {
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, "0")}`;
};

const playTrack = (index) => {
  if (index < 0 || index >= playlist.length) return;

  currentTrackIndex.value = index;
  bgm.src = playlist[index].src;
  bgm.load();

  bgm
    .play()
    .then(() => {
      isPlaying.value = true;
    })
    .catch((e) => console.error("Audio playback failed:", e));
};

const toggleBgm = () => {
  if (playlist.length === 0) return;

  if (isPlaying.value) {
    bgm.pause();
    isPlaying.value = false;
  } else {
    if (!bgm.src) {
      playTrack(currentTrackIndex.value);
    } else {
      bgm.play().catch((e) => console.error("Audio playback failed:", e));
      isPlaying.value = true;
    }
  }
};

const seek = (event) => {
  const percent = event.target.value;
  if (bgm.duration) {
    bgm.currentTime = (percent / 100) * bgm.duration;
  }
};

const prevSong = () => {
  if (playlist.length === 0) return;
  let newIndex = currentTrackIndex.value - 1;
  if (newIndex < 0) newIndex = playlist.length - 1;
  playTrack(newIndex);
};

const nextSong = () => {
  if (playlist.length === 0) return;
  let newIndex = currentTrackIndex.value + 1;
  if (newIndex >= playlist.length) newIndex = 0;
  playTrack(newIndex);
};

const currentTrackTitle = computed(() => {
  if (playlist.length === 0) return "No Music";
  return playlist[currentTrackIndex.value].title;
});
</script>

<template>
  <div class="bgm-player-container">
    <div class="player-wrapper">
      <!-- Top: Title Row -->
      <div class="title-row">
        <span class="cd-icon">💿</span>
        <div class="title-scroller">
          <span class="song-text">{{ currentTrackTitle }}</span>
        </div>
      </div>

      <!-- Bottom: Controls & Seek -->
      <div class="controls-row">
        <!-- Playback Buttons -->
        <div class="btn-group">
          <button class="icon-btn" @click="toggleBgm">
            {{ isPlaying ? "ll" : "▶" }}
          </button>
          <button class="icon-btn stop-btn" @click="prevSong">■</button>
          <button class="icon-btn" @click="prevSong">|&#60;</button>
          <button class="icon-btn" @click="nextSong">&#62;|</button>
        </div>

        <!-- Spacer / Volume Icon placeholder -->
        <span class="vol-icon">🔈</span>

        <!-- Seek Bar (Compact) -->
        <div class="seek-container">
          <input
            type="range"
            class="seek-slider"
            min="0"
            max="100"
            :value="progress"
            @input="seek"
          />
        </div>

        <!-- List Button (Visual only) -->
        <button class="list-btn">LIST</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bgm-player-container {
  margin-bottom: 8px;
  display: flex;
  justify-content: center;
}

.player-wrapper {
  background: var(--cy-grey);
  border: 1px solid var(--cy-border-medium);
  border-radius: 5px;
  padding: 4px;
  width: 100%;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}

/* --- Top Row --- */
.title-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 2px;
  background: white;
  border: 1px solid var(--cy-border-light);
  border-radius: 4px;
  padding: 2px 6px;
  height: 20px;
}

.cd-icon {
  font-size: 10px;
  color: var(--cy-text-light);
}

.title-scroller {
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  font-size: 11px;
  color: var(--cy-text-dark);
  height: 14px;
  display: flex;
  align-items: center;
}

.song-text {
  display: inline-block;
  animation: marquee 30s linear infinite;
  padding-left: 100%;
}

@keyframes marquee {
  0% {
    transform: translateX(0);
  }
  100% {
    transform: translateX(-100%);
  }
}

/* --- Bottom Row --- */
.controls-row {
  display: flex;
  align-items: center;
  gap: 4px;
  height: 16px;
  margin-top: 3px;
}

.btn-group {
  display: flex;
  gap: 2px;
}

.icon-btn {
  background: none;
  border: none;
  color: var(--cy-text-light);
  font-size: 9px;
  cursor: pointer;
  padding: 0;
  width: 12px;
  font-family: inherit;
  display: flex;
  align-items: center;
  justify-content: center;
}
.icon-btn:hover {
  color: var(--cy-blue-light);
}
.stop-btn {
  font-size: 8px;
}

.vol-icon {
  font-size: 9px;
  color: var(--cy-text-light);
  margin-left: 4px;
}

/* Seek Bar Customization */
.seek-container {
  flex: 1;
  display: flex;
  align-items: center;
}

.seek-slider {
  -webkit-appearance: none;
  width: 100%;
  height: 3px;
  background: var(--cy-border-light);
  border-radius: 2px;
  border: 1px solid var(--cy-cyan);
}

.seek-slider::-webkit-slider-thumb {
  -webkit-appearance: none;
  width: 6px;
  height: 8px;
  background: #fff;
  border: 1px solid var(--cy-text-light);
  border-radius: 1px;
  cursor: pointer;
}

.list-btn {
  background: var(--cy-border-light);
  border: 1px solid var(--cy-border-medium);
  border-radius: 2px;
  font-size: 8px;
  color: var(--cy-text-dark);
  padding: 0 3px;
  height: 12px;
  line-height: 10px;
  margin-left: 4px;
  cursor: pointer;
}
</style>
