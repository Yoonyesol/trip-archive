<script setup>
import {
  ref,
  computed,
  onMounted,
  watch,
  nextTick,
  defineProps,
  defineEmits,
} from "vue";
import { useMapStore } from "../stores/mapStore";
import * as d3 from "d3-geo";
import { select } from "d3-selection";
import { zoom as d3Zoom } from "d3-zoom";
import { PROVINCE_NAMES, PROVINCE_CODES } from "@/constants/mapConstants";
import { COLOR_PALETTE } from "@/constants/colors";

// Import new modal components
import MapDetailModal from "./map/MapDetailModal.vue";
import MapColorPickerModal from "./map/MapColorPickerModal.vue";
import MapReviewConfirmModal from "./map/MapReviewConfirmModal.vue";

const props = defineProps({
  mode: {
    type: String,
    default: "coloring", // 'coloring' | 'select'
  },
  showReviewBtn: {
    type: Boolean,
    default: false,
  },
  useGlobalStore: {
    type: Boolean,
    default: true,
  },
  customRegionColors: {
    type: Object,
    default: () => ({}),
  },
});

const emit = defineEmits([
  "select",
  "request-review",
  "update-color",
  "view-region-feed",
]);

const mapStore = useMapStore();
const svgRef = ref(null);
const showDetailModal = ref(false);
const selectedProvince = ref(null);
const selectedProvinceData = ref(null);

// Zoom state
const currentZoom = ref(null);

const provinceGeoData = ref(null);
const municipalityGeoData = ref(null);

// Color Picker State
const showColorPicker = ref(false);
const targetCity = ref(null);
const pickerPosition = ref({ x: 0, y: 0 });

const colorPalette = COLOR_PALETTE;

// Province name mapping
const provinceNames = PROVINCE_NAMES;

// Confirm Review Modal State
const showConfirmReviewModal = ref(false);
const confirmReviewTarget = ref(null);

const handleProvinceClick = async (feature) => {
  const provinceName = feature.properties.name;

  if (props.mode === "select") {
    emit("select", provinceNames[provinceName] || provinceName);
    return;
  }

  selectedProvince.value = provinceName;
  selectedProvinceData.value = feature;
  showDetailModal.value = true;
};

// Handle city click from MapDetailModal
const handleCityClick = ({ event, provinceName, cityName }) => {
  const uniqueKey = `${provinceName} ${cityName}`;
  targetCity.value = uniqueKey;

  pickerPosition.value = {
    x: event.clientX,
    y: event.clientY,
  };

  showColorPicker.value = true;
};

const handleSelectColor = async (colorHex) => {
  if (targetCity.value) {
    if (!props.useGlobalStore) {
      // Local mode: emit event instead of using store
      emit("update-color", { region: targetCity.value, color: colorHex });
    } else {
      // Global store mode
      if (colorHex === "#E8E8E8") {
        await mapStore.removeRegionColor(targetCity.value);
      } else {
        try {
          await mapStore.setRegionColor(targetCity.value, colorHex);

          // Show confirmation modal for review
          confirmReviewTarget.value = targetCity.value;
          showConfirmReviewModal.value = true;
        } catch (error) {
          alert("색칠 저장에 실패했습니다.");
          console.error(error);
        }
      }
    }
    renderMap(); // Re-render main map to update colors
  }
  showColorPicker.value = false;
  targetCity.value = null;
};

const handleConfirmReview = () => {
  if (confirmReviewTarget.value) {
    emit("request-review", confirmReviewTarget.value);
    closeDetailModal();
  }
  closeConfirmReviewModal();
};

const closeConfirmReviewModal = () => {
  showConfirmReviewModal.value = false;
  confirmReviewTarget.value = null;
};

const closeDetailModal = () => {
  showDetailModal.value = false;
  selectedProvince.value = null;
  selectedProvinceData.value = null;
  showColorPicker.value = false;
};

const requestReviewForCity = () => {
  if (targetCity.value) {
    emit("request-review", targetCity.value);
    showColorPicker.value = false;
    closeDetailModal();
  }
};

const goToRegionFeed = () => {
  if (targetCity.value) {
    emit("view-region-feed", targetCity.value);
    showColorPicker.value = false;
    closeDetailModal();
  }
};

const getRegionColor = (regionKey) => {
  if (!props.useGlobalStore) {
    return props.customRegionColors[regionKey] || "#E8E8E8";
  }
  return mapStore.regionColors[regionKey] || "#E8E8E8";
};

const getProvinceColor = (provinceName) => {
  return "#E8E8E8";
};

// Check if the target city has been colored (not default gray)
const isRegionColored = computed(() => {
  if (!targetCity.value) return false;
  const color = mapStore.regionColors[targetCity.value];
  return color && color !== "#E8E8E8";
});

const guideText = computed(() => {
  if (!props.useGlobalStore) {
    return "🎨 우리 팀의 전국 지도 색칠하기 - 방문 체크를 하면 지도 색상이 채워집니다.";
  }
  return "💡 지역을 클릭하여 나만의 색으로 채워보세요!";
});

const renderMap = async () => {
  if (!svgRef.value || !provinceGeoData.value) return;

  try {
    const geoData = provinceGeoData.value;
    const svg = select(svgRef.value);
    svg.selectAll("*").remove();

    const width = 900;
    const height = 800;

    const projection = d3
      .geoMercator()
      .center([128, 36])
      .scale(6500)
      .translate([width / 2, height / 2]);

    const path = d3.geoPath().projection(projection);

    const g = svg.append("g");
    const cityLayer = svg.append("g");
    const labelLayer = svg.append("g");

    g.selectAll("path")
      .data(geoData.features)
      .enter()
      .append("path")
      .attr("d", path)
      .attr("fill", (d) => getProvinceColor(d.properties.name))
      .attr("stroke", "var(--cy-text-black)")
      .attr("stroke-width", 1.5)
      .attr("class", "region-path")
      .style("cursor", "pointer")
      .on("click", function (event, d) {
        handleProvinceClick(d);
      })
      .on("mouseover", function (event, d) {
        select(this).attr("stroke", "var(--cy-orange)").attr("stroke-width", 3);
      })
      .on("mouseout", function (event, d) {
        select(this)
          .attr("stroke", "var(--cy-text-black)")
          .attr("stroke-width", 1.5);
      });

    if (municipalityGeoData.value) {
      const visitedFeatures = municipalityGeoData.value.features.filter((f) => {
        const pName = f.properties.parentName;
        const fullProv = f.properties.province;
        const shortProv = provinceNames[fullProv] || fullProv;
        const key = `${shortProv} ${pName}`;

        if (!props.useGlobalStore) {
          return props.customRegionColors[key];
        }
        return mapStore.regionColors[key];
      });

      cityLayer
        .selectAll("path")
        .data(visitedFeatures)
        .enter()
        .append("path")
        .attr("d", path)
        .attr("fill", (d) => {
          const pName = d.properties.parentName;
          const fullProv = d.properties.province;
          const shortProv = provinceNames[fullProv] || fullProv;
          return getRegionColor(`${shortProv} ${pName}`);
        })
        .attr("stroke", "rgba(0, 0, 0, 0.1)")
        .attr("stroke-width", 0.5)
        .attr("pointer-events", "none");
    }

    labelLayer
      .selectAll("text")
      .data(geoData.features)
      .enter()
      .append("text")
      .attr("x", (d) => {
        const [x, y] = path.centroid(d);
        if (d.properties.name === "충청남도") return x - 10;
        return x;
      })
      .attr("y", (d) => {
        const [x, y] = path.centroid(d);
        if (d.properties.name === "경기도") return y + 25;
        if (d.properties.name === "충청남도") return y + 10;
        return y;
      })
      .attr("text-anchor", "middle")
      .attr("font-size", "14px")
      .attr("font-family", "var(--cy-font-family)")
      .attr("font-weight", "bold")
      .attr("fill", "var(--cy-text-black)")
      .attr("pointer-events", "none")
      .text((d) => provinceNames[d.properties.name] || d.properties.name);

    const dokdoCoords = [131.86955, 37.24293];
    const [dokdoX, dokdoY] = projection(dokdoCoords);

    const dokdoGroup = svg.append("g").attr("class", "dokdo-group");

    dokdoGroup
      .append("circle")
      .attr("cx", dokdoX)
      .attr("cy", dokdoY)
      .attr("r", 3)
      .attr(
        "fill",
        mapStore.regionColors["경상북도 독도"] || getProvinceColor("경상북도")
      )
      .attr("stroke", "var(--cy-text-black)")
      .attr("stroke-width", 1)
      .style("cursor", "pointer")
      .on("click", function () {
        const gyeongbukFeature = geoData.features.find(
          (f) => f.properties.name === "경상북도"
        );
        if (gyeongbukFeature) handleProvinceClick(gyeongbukFeature);
      })
      .on("mouseover", function () {
        select(this).attr("stroke", "#FF8A00").attr("stroke-width", 2);
      })
      .on("mouseout", function () {
        select(this)
          .attr("stroke", "var(--cy-text-black)")
          .attr("stroke-width", 1);
      });

    labelLayer
      .append("text")
      .attr("x", dokdoX)
      .attr("y", dokdoY + 15)
      .attr("text-anchor", "middle")
      .attr("font-size", "10px")
      .attr("font-family", "var(--cy-font-family)")
      .attr("font-weight", "bold")
      .attr("fill", "var(--cy-text-black)")
      .style(
        "text-shadow",
        "1px 1px 0 var(--cy-white), -1px -1px 0 var(--cy-white), 1px -1px 0 var(--cy-white), -1px 1px 0 var(--cy-white)"
      )
      .text("독도");

    // Add zoom functionality
    const zoomBehavior = d3Zoom()
      .scaleExtent([1, 4]) // Min zoom: 1x, Max zoom: 4x
      .on("zoom", (event) => {
        g.attr("transform", event.transform);
        cityLayer.attr("transform", event.transform);
        labelLayer.attr("transform", event.transform);
        dokdoGroup.attr("transform", event.transform);
      });

    svg.call(zoomBehavior);
    currentZoom.value = zoomBehavior;
  } catch (error) {
    console.error("Error loading map:", error);
  }
};

// Zoom control functions
const zoomIn = () => {
  if (svgRef.value && currentZoom.value) {
    select(svgRef.value)
      .transition()
      .duration(300)
      .call(currentZoom.value.scaleBy, 1.3);
  }
};

const zoomOut = () => {
  if (svgRef.value && currentZoom.value) {
    select(svgRef.value)
      .transition()
      .duration(300)
      .call(currentZoom.value.scaleBy, 0.7);
  }
};

const resetZoom = () => {
  if (svgRef.value && currentZoom.value) {
    select(svgRef.value)
      .transition()
      .duration(500)
      .call(currentZoom.value.transform, { k: 1, x: 0, y: 0 });
  }
};

onMounted(async () => {
  try {
    const [provRes, muniRes] = await Promise.all([
      fetch("/skorea_provinces_geo_simple.json"),
      fetch("/skorea_municipalities_geo_simple.json"),
    ]);

    provinceGeoData.value = await provRes.json();
    const rawMuniData = await muniRes.json();
    // Pre-process municipality data same as before
    const codeToProvince = PROVINCE_CODES;

    rawMuniData.features.forEach((f) => {
      const name = f.properties.name;
      const code = f.properties.code;
      const prefix = code.substring(0, 2);
      f.properties.province = codeToProvince[prefix] || "";
      if (
        name.includes("시") &&
        name.includes("구") &&
        name.indexOf("시") < name.indexOf("구")
      ) {
        f.properties.parentName = name.substring(0, name.indexOf("시") + 1);
      } else if (name === "청원군") {
        f.properties.parentName = "청주시";
      } else {
        f.properties.parentName = name;
      }
    });
    municipalityGeoData.value = rawMuniData;
    renderMap();
  } catch (error) {
    console.error("Error loading map data:", error);
  }
});

watch(
  [() => mapStore.regionColors, () => props.customRegionColors],
  () => {
    renderMap();
  },
  { deep: true }
);
</script>

<template>
  <div class="korea-map-container">
    <svg ref="svgRef" viewBox="0 0 900 800" class="korea-map"></svg>

    <!-- Detail Modal Component -->
    <Teleport to="body">
      <MapDetailModal
        v-if="showDetailModal"
        :isVisible="showDetailModal"
        :provinceName="selectedProvince"
        :provinceTitle="provinceNames[selectedProvince] || selectedProvince"
        :municipalityGeoData="municipalityGeoData"
        :useGlobalStore="useGlobalStore"
        :customRegionColors="customRegionColors"
        @close="closeDetailModal"
        @city-click="handleCityClick"
      />
    </Teleport>

    <!-- Color Picker Modal Component -->
    <Teleport to="body">
      <MapColorPickerModal
        v-if="showColorPicker"
        :isVisible="showColorPicker"
        :position="pickerPosition"
        :targetCity="targetCity"
        :colorPalette="colorPalette"
        :isRegionColored="isRegionColored"
        @close="showColorPicker = false"
        @select-color="handleSelectColor"
        @request-review="requestReviewForCity"
        @view-feed="goToRegionFeed"
      />
    </Teleport>

    <!-- Guide Text -->
    <div class="map-guide-text">
      {{ guideText }}
    </div>

    <!-- Zoom Controls -->
    <div class="zoom-controls">
      <button @click="zoomIn" class="zoom-btn" title="확대">
        <span>+</span>
      </button>
      <button @click="resetZoom" class="zoom-btn" title="초기화">
        <span>⊙</span>
      </button>
      <button @click="zoomOut" class="zoom-btn" title="축소">
        <span>−</span>
      </button>
    </div>

    <!-- Confirm Review Modal Component -->
    <Teleport to="body">
      <MapReviewConfirmModal
        v-if="showConfirmReviewModal"
        :isVisible="showConfirmReviewModal"
        :targetCityName="confirmReviewTarget?.split(' ')[1] || ''"
        @confirm="handleConfirmReview"
        @cancel="closeConfirmReviewModal"
        @close="closeConfirmReviewModal"
      />
    </Teleport>
  </div>
</template>

<style scoped>
.map-guide-text {
  position: absolute;
  top: 15px;
  right: 15px;
  background-color: white;
  padding: 8px 16px;
  border-radius: 4px;
  font-size: 13px;
  font-weight: bold;
  color: #333;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
  pointer-events: none;
  border: 2px solid #333;
  font-family: "DungGeunMo", sans-serif;
}

.zoom-controls {
  position: absolute;
  top: 60px;
  right: 15px;
  display: flex;
  flex-direction: column;
  gap: 5px;
  z-index: 100;
}

.zoom-btn {
  width: 35px;
  height: 35px;
  background-color: white;
  border: 2px solid #333;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: bold;
  color: #333;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.1);
  transition: all 0.2s;
}

.zoom-btn:hover {
  background-color: var(--cy-white);
  border-color: var(--cy-blue);
  color: var(--cy-blue);
  transform: scale(1.05);
}

.zoom-btn:active {
  transform: scale(0.95);
}

.popup-buttons {
  display: flex;
  gap: 5px;
  justify-content: center;
  margin-top: 10px;
}

.small-btn {
  font-size: 11px;
  padding: 4px 10px;
  width: 100%;
}

.korea-map-container {
  width: 100%;
  height: 100%;
  max-width: 900px;
  margin: 0 auto;
  position: relative;
  display: flex;
  flex-direction: column;
  background-color: transparent; /* Seamless background */
  box-sizing: border-box;
  padding: 10px;
  overflow: hidden;
}

.korea-map {
  width: 100%;
  height: 100%;
  flex: 1;
}

.region-path {
  transition: all 0.2s;
}
</style>
