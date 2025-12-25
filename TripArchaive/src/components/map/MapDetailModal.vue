<script setup>
import { ref, onMounted, watch, defineProps, defineEmits } from "vue";
import * as d3 from "d3-geo";
import { select } from "d3-selection";
import { useMapStore } from "@/stores/mapStore";
import { PROVINCE_CODES } from "@/constants/mapConstants";
import BaseModal from "@/components/common/BaseModal.vue";

const props = defineProps({
  isVisible: {
    type: Boolean,
    required: true,
  },
  provinceName: {
    type: String,
    default: "",
  },
  provinceTitle: {
    type: String,
    default: "",
  },
  municipalityGeoData: {
    type: Object,
    default: null,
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

const emit = defineEmits(["close", "city-click"]);

const mapStore = useMapStore();
const detailSvgRef = ref(null);

const getRegionColor = (regionKey) => {
  if (!props.useGlobalStore) {
    return props.customRegionColors[regionKey] || "#E8E8E8";
  }
  return mapStore.regionColors[regionKey] || "#E8E8E8";
};

const renderDetailMap = () => {
  if (!detailSvgRef.value || !props.municipalityGeoData || !props.provinceName)
    return;

  try {
    const geoData = props.municipalityGeoData;
    const provinceCities = geoData.features.filter((f) => {
      const code = f.properties.code;
      const pName = props.provinceName;

      const targetPrefix = Object.keys(PROVINCE_CODES).find(
        (key) => PROVINCE_CODES[key] === pName
      );

      if (targetPrefix) {
        return code.startsWith(targetPrefix);
      }
      return false;
    });

    if (props.provinceName === "경상북도") {
      const dokdoFeature = {
        type: "Feature",
        properties: {
          name: "독도",
          parentName: "독도",
          code: "37999",
        },
        geometry: {
          type: "Point",
          coordinates: [131.86955, 37.24293],
        },
      };
      provinceCities.push(dokdoFeature);
    }

    const svg = select(detailSvgRef.value);
    svg.selectAll("*").remove();

    const width = 700;
    const height = 600;
    const padding = 50;

    const projection = d3.geoMercator().fitExtent(
      [
        [padding, padding],
        [width - padding, height - padding],
      ],
      {
        type: "FeatureCollection",
        features: provinceCities,
      }
    );

    const path = d3.geoPath().projection(projection);
    path.pointRadius(5);

    const mapLayer = svg.append("g").attr("class", "map-layer");
    const labelLayer = svg.append("g").attr("class", "label-layer");

    mapLayer
      .selectAll("path")
      .data(provinceCities)
      .enter()
      .append("path")
      .attr("d", path)
      .attr("fill", (d) => {
        // [수정] 키 생성 시 짧은 도/시 이름 사용 (예: 부산 해운대구)
        // props.provinceTitle은 이미 짧은 이름(예: 부산)으로 넘어옴 (KoreaMap.vue에서 처리됨)
        // 하지만 안전을 위해 한 번 더 확인하거나 props.provinceName(부산광역시)을 변환

        // KoreaMap.vue에서 :provinceTitle="provinceNames[selectedProvince] || selectedProvince"로 넘김
        // 따라서 props.provinceTitle을 사용하는 것이 안전함.
        const shortProv = props.provinceTitle || props.provinceName;
        return getRegionColor(`${shortProv} ${d.properties.parentName}`);
      })
      .attr("stroke", "var(--cy-text-light)")
      .attr("stroke-width", 1)
      .attr("class", "city-path")
      .attr("data-city", (d) => d.properties.parentName)
      .style("cursor", "pointer")
      .on("click", function (event, d) {
        emit("city-click", {
          event: event,
          provinceName: props.provinceName,
          cityName: d.properties.parentName,
        });
      })
      .on("mouseover", function (event, d) {
        mapLayer
          .selectAll(`path[data-city="${d.properties.parentName}"]`)
          .attr("stroke", "var(--cy-orange)")
          .attr("stroke-width", 2)
          .raise();

        const tooltip = select(".detail-modal").select(".retro-tooltip");
        if (!tooltip.empty()) {
          tooltip
            .style("display", "block")
            .style("left", event.pageX + 15 + "px")
            .style("top", event.pageY - 10 + "px");

          tooltip.select(".tooltip-content").text(d.properties.parentName);
        }
      })
      .on("mouseout", function (event, d) {
        mapLayer
          .selectAll(`path[data-city="${d.properties.parentName}"]`)
          .attr("stroke", "var(--cy-text-light)")
          .attr("stroke-width", 1);

        select(".detail-modal")
          .select(".retro-tooltip")
          .style("display", "none");
      });

    const cityGroups = {};
    provinceCities.forEach((f) => {
      const pName = f.properties.parentName;
      if (!cityGroups[pName]) {
        cityGroups[pName] = [];
      }
      cityGroups[pName].push(f);
    });

    const labels = Object.keys(cityGroups).map((name) => {
      const groupFeatures = cityGroups[name];
      const collection = { type: "FeatureCollection", features: groupFeatures };
      const center = projection(d3.geoCentroid(collection));
      return { name, x: center[0], y: center[1] };
    });

    labelLayer
      .selectAll("text")
      .data(labels)
      .enter()
      .append("text")
      .attr("x", (d) => d.x)
      .attr("y", (d) => d.y)
      .attr("text-anchor", "middle")
      .attr("font-size", "12px")
      .attr("font-family", "var(--cy-font-family)")
      .attr("fill", "var(--cy-text-black)")
      .attr("pointer-events", "none")
      .style(
        "text-shadow",
        "1px 1px 0 var(--cy-white), -1px -1px 0 var(--cy-white), 1px -1px 0 var(--cy-white), -1px 1px 0 var(--cy-white)"
      )
      .text((d) => d.name);
  } catch (error) {
    console.error("Error loading detail map:", error);
  }
};

onMounted(() => {
  if (props.isVisible) {
    renderDetailMap();
  }
});

watch(
  () => [
    props.isVisible,
    props.municipalityGeoData,
    mapStore.regionColors,
    props.customRegionColors,
  ],
  async () => {
    if (props.isVisible && props.municipalityGeoData) {
      // Need a small tick for svg to be in DOM if it was v-if'ed
      setTimeout(() => renderDetailMap(), 50);
    }
  },
  { deep: true }
);
</script>

<template>
  <BaseModal
    :show="isVisible"
    :title="(provinceTitle || provinceName) + ' - 상세 지도'"
    maxWidth="800px"
    @close="$emit('close')"
  >
    <div class="detail-modal">
      <!-- Status Bar Area -->
      <div class="modal-status-bar retro-font">
        <span class="status-icon">📍</span>
        <span class="status-msg">지역을 클릭하여 색상을 변경하세요</span>
        <span class="status-province">{{ provinceTitle || provinceName }}</span>
      </div>

      <div class="detail-map-container">
        <svg ref="detailSvgRef" viewBox="0 0 700 600" class="detail-map"></svg>
        <!-- Retro Tooltip Style -->
        <div class="retro-tooltip">
          <div class="tooltip-bar"></div>
          <div class="tooltip-content"></div>
        </div>
      </div>

      <div class="modal-footer-actions">
        <button @click="$emit('close')" class="retro-close-btn retro-font">
          <span class="btn-text">CANCEL [ESC]</span>
        </button>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.detail-modal {
  padding: 10px;
  display: flex;
  flex-direction: column;
  background-color: #f0f0f0;
  gap: 10px;
}

/* Status Bar */
.modal-status-bar {
  background: #222;
  color: #00ff00;
  padding: 8px 15px;
  font-size: 11px;
  display: flex;
  align-items: center;
  gap: 10px;
  border: 1px solid #555;
  box-shadow: inset 2px 2px 0px rgba(0, 0, 0, 0.5);
}

.status-icon {
  animation: blink 1s steps(2, start) infinite;
}

.status-province {
  margin-left: auto;
  color: var(--cy-cyan);
}

@keyframes blink {
  to {
    visibility: hidden;
  }
}

.detail-map-container {
  position: relative;
  flex: 1;
  width: 100%;
  min-height: 500px;
  background-color: #fff;
  border: 2px solid #555;
  box-shadow: inset 5px 5px 15px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.detail-map {
  max-width: 95%;
  max-height: 95%;
  width: auto;
  height: auto;
}

/* Retro Tooltip */
.retro-tooltip {
  position: fixed;
  display: none;
  z-index: 10000;
  pointer-events: none;
  min-width: 80px;
  background: white;
  border: 1px solid #333;
  box-shadow: 4px 4px 0px rgba(0, 0, 0, 0.2);
}

.tooltip-bar {
  height: 6px;
  background: var(--cy-cyan);
  border-bottom: 1px solid #333;
}

.tooltip-content {
  padding: 6px 10px;
  font-family: var(--cy-font-family);
  font-size: 11px;
  color: #333;
  text-align: center;
  font-weight: bold;
}

/* Footer Actions */
.modal-footer-actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 5px;
}

.retro-close-btn {
  background: #e0e0e0;
  border: 2px solid #555;
  border-right-color: #333;
  border-bottom-color: #333;
  padding: 8px 25px;
  cursor: pointer;
  font-size: 12px;
  color: #333;
  transition: all 0.1s;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.1);
}

.retro-close-btn:hover {
  background: #d0d0d0;
  transform: translate(1px, 1px);
  box-shadow: 1px 1px 0px rgba(0, 0, 0, 0.1);
}

.retro-close-btn:active {
  background: #c0c0c0;
  border: 2px solid #333;
  border-right-color: #555;
  border-bottom-color: #555;
  transform: translate(2px, 2px);
  box-shadow: none;
}

.city-path {
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.city-path:hover {
  filter: brightness(1.1);
}
</style>
