<template>
  <div class="collaborative-cursors">
    <div
      v-for="[username, cursor] in cursorPositions"
      :key="username"
      class="remote-cursor"
      :style="{
        left: cursor.x + 'px',
        top: cursor.y + 'px',
        '--cursor-color': cursor.color || '#FF6B6B',
      }"
    >
      <!-- Cursor Icon (SVG) -->
      <svg
        width="20"
        height="20"
        viewBox="0 0 24 24"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
      >
        <path
          d="M5.65376 12.3673H5.46026L5.31717 12.4976L0.500002 16.8829L0.500002 1.19841L11.7841 12.3673H5.65376Z"
          :fill="cursor.color || '#FF6B6B'"
          stroke="white"
          stroke-width="1.5"
        />
      </svg>
      <!-- Nickname Label -->
      <div
        class="cursor-label"
        :style="{ backgroundColor: cursor.color || '#FF6B6B' }"
      >
        {{ cursor.nickname }}
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted } from "vue";
import { useCollaborationStore } from "@/stores/collaborationStore";

const props = defineProps({
  map: {
    type: Object,
    default: null,
  },
});

const collaborationStore = useCollaborationStore();
const cursorPositions = ref(new Map()); // username -> { x, y, color, nickname }

/**
 * 위도/경도를 픽셀 좌표로 변환
 */
const updatePixelPositions = () => {
  if (!props.map) return;

  const projection = props.map.getProjection();
  const newPositions = new Map();

  collaborationStore.cursors.forEach((data, username) => {
    const latlng = new kakao.maps.LatLng(data.lat, data.lng);
    const pixelPos = projection.containerPointFromCoords(latlng);

    newPositions.set(username, {
      x: pixelPos.x,
      y: pixelPos.y,
      nickname: data.nickname,
      color: data.color,
    });
  });

  cursorPositions.value = newPositions;
};

// 실시간 데이터나 지도가 변할 때 좌표 갱신
watch(() => collaborationStore.cursors, updatePixelPositions, { deep: true });

onMounted(() => {
  if (props.map) {
    /* global kakao */
    kakao.maps.event.addListener(
      props.map,
      "zoom_changed",
      updatePixelPositions
    );
    kakao.maps.event.addListener(
      props.map,
      "bounds_changed",
      updatePixelPositions
    );
  }
});

onUnmounted(() => {
  if (props.map) {
    kakao.maps.event.removeListener(
      props.map,
      "zoom_changed",
      updatePixelPositions
    );
    kakao.maps.event.removeListener(
      props.map,
      "bounds_changed",
      updatePixelPositions
    );
  }
});
</script>

<style scoped>
.collaborative-cursors {
  pointer-events: none;
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 10; /* 마커보다는 위에, 오버레이보다는 아래에 */
  overflow: hidden;
}

.remote-cursor {
  position: absolute;
  transition: all 0.1s linear;
  pointer-events: none;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  z-index: 100;
}

.remote-cursor svg {
  filter: drop-shadow(0 2px 3px rgba(0, 0, 0, 0.4));
}

.cursor-label {
  margin-left: 14px;
  margin-top: 4px;
  padding: 2px 8px;
  border-radius: 4px;
  color: white;
  font-size: 11px;
  white-space: nowrap;
  font-weight: 600;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
