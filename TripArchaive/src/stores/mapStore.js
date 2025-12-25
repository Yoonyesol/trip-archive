import { defineStore } from "pinia";
import { ref, computed } from "vue";
import { mapApi } from "@/api/mapApi";
import { reviewApi } from "@/api/reviewApi";
import { useModalStore } from "@/stores/modalStore";
import { useAuthStore } from "@/stores/auth";
import { REVIEW_SCOPE, REVIEW_SORT } from "@/constants/review";
import { COLOR_MAPPING } from "@/constants/colors";
import { splitRegion } from "@/utils/addressUtils";
import { PROVINCE_NAMES, PROVINCE_FILTER_MAP } from "@/constants/mapConstants";

export const useMapStore = defineStore("map", () => {
  // 지역 색상 추적
  const regionColors = ref({});

  // 나의 관광 리스트 (리뷰가 있는 지역)
  const myTourismList = ref([]);

  // 전역 리뷰 모의 데이터 (데이터베이스 시뮬레이션)
  // 전역 리뷰 데이터 (백엔드 연동)
  const globalReviews = ref([]);

  // 필터 및 페이지네이션 상태
  const currentScope = ref(REVIEW_SCOPE.ALL);
  const currentSort = ref(REVIEW_SORT.LATEST);
  const currentProvince = ref("전체");
  const currentCity = ref("전체");
  const currentTripId = ref(null);

  const currentPage = ref(1);
  const totalPages = ref(1);
  const totalItems = ref(0);
  const pageSize = ref(9);

  // 팀 지도 통계 데이터
  const teamStatistics = ref({
    reviewCount: 0,
    placeCount: 0,
    regionCount: 0,
  });

  const fetchReviews = async (resetPage = false) => {
    if (resetPage) currentPage.value = 1;

    const params = {
      page: currentPage.value,
      size: pageSize.value,
      sort: currentSort.value,
    };

    // Scope 처리
    if (currentTripId.value) {
      params.tripId = currentTripId.value;
      params.scope = REVIEW_SCOPE.TEAM;
    } else if (currentScope.value !== REVIEW_SCOPE.ALL) {
      params.scope = currentScope.value;
    }

    // 지역 필터 처리
    if (currentProvince.value !== "전체") {
      // API 호출 시 변환 (예: 강원도 -> 강원특별자치도)
      params.province =
        PROVINCE_FILTER_MAP[currentProvince.value] || currentProvince.value;
      if (currentCity.value !== "전체") {
        params.city = currentCity.value;
      }
    }

    try {
      const response = await reviewApi.getReviews(params);
      if (response && response.data) {
        globalReviews.value = response.data.reviews;

        // 좋아요 상태 동기화 (새로고침 시 유지)
        globalReviews.value.forEach((review) => {
          if (review.isLiked) {
            likedReviewIds.value.add(review.reviewId || review.id);
          }
        });

        const pagination = response.data.pagination;
        if (pagination) {
          currentPage.value = pagination.currentPage;
          totalPages.value = pagination.totalPages;
          totalItems.value = pagination.totalItems;
        }
      }
    } catch (error) {
      console.error("리뷰 데이터를 불러오는데 실패했습니다:", error);
      // 에러 처리 필요 시 추가
    }
  };

  const fetchReviewDetail = async (reviewId) => {
    try {
      const data = await reviewApi.getReviewDetail(reviewId);

      // 전역 리스트에 있는 항목이면 상세 정보로 업데이트 (댓글 등 동기화)
      const globalReview = globalReviews.value.find(
        (r) =>
          r.id === (data.id || data.reviewId) ||
          r.reviewId === (data.id || data.reviewId)
      );
      if (globalReview) {
        Object.assign(globalReview, data);
      }

      return data;
    } catch (error) {
      console.error("리뷰 상세 조회 실패:", error);
      return null;
    }
  };

  const setFilter = (scope, province, city, sort, tripId = null) => {
    currentScope.value = scope;
    currentProvince.value = province;
    currentCity.value = city;
    currentSort.value = sort;
    currentTripId.value = tripId;
    fetchReviews(true);
  };

  const setPage = (page) => {
    if (page >= 1 && page <= totalPages.value) {
      currentPage.value = page;
      fetchReviews();
    }
  };

  const fetchMapRegions = async () => {
    try {
      const response = await mapApi.getMapRegions();
      if (response && response.data && response.data.regions) {
        const regions = response.data.regions;
        const newColors = {};

        regions.forEach((r) => {
          // 행정구역 명칭 정규화 (예: 강원도 -> 강원, 서울특별시 -> 서울)
          const normalizedProv = PROVINCE_NAMES[r.province] || r.province;

          let key = normalizedProv;
          if (r.city && r.city !== r.province) {
            key = `${normalizedProv} ${r.city}`;
          }
          newColors[key] = r.color;
        });

        regionColors.value = newColors;
      }
    } catch (error) {
      console.error("Failed to fetch map regions:", error);
    }
  };

  /**
   * 특정 여행의 팀 지도 데이터 조회
   */
  const fetchTeamMapRegions = async (tripId) => {
    try {
      const response = await mapApi.getTeamMapRegions(tripId);
      // response.data is TripMapResponseDto { message, data: TripMapDataDto }
      if (response && response.data) {
        const tripMapData = response.data;
        const regions = tripMapData.regions || [];

        const newColors = {};
        regions.forEach((r) => {
          const normalizedProv = PROVINCE_NAMES[r.province] || r.province;

          let key = normalizedProv;
          if (r.city && r.city !== r.province) {
            key = `${normalizedProv} ${r.city}`;
          }
          newColors[key] = r.color;
        });

        regionColors.value = newColors;

        // 통계 데이터 업데이트
        if (tripMapData.statistics) {
          teamStatistics.value = tripMapData.statistics;
        }

        console.log(
          `%c📊 [팀 지도 데이터 로드] 여행ID: ${tripId}, 지역 수: ${regions.length}`,
          "color: #1DD1A1; font-weight: bold; background: #eefffb; padding: 2px 5px; border-radius: 3px;"
        );
      }
    } catch (error) {
      console.error("Failed to fetch team map regions:", error);
    }
  };

  // 최근 색칠한 지역 조회 (최대 5개, coloredAt 내림차순)
  const fetchRecentRegions = async () => {
    try {
      const response = await mapApi.getRecentRegions();
      if (response && response.data && response.data.recentRegions) {
        recentRegions.value = response.data.recentRegions;
      }
    } catch (error) {
      console.error("Failed to fetch recent regions:", error);
      // 인증 에러 등의 경우 빈 배열로 설정
      recentRegions.value = [];
    }
  };

  // TOP 5 지역 조회 (리뷰 개수 기준)
  const fetchTopRegions = async () => {
    try {
      const response = await mapApi.getTopRegions();
      if (response && response.data && response.data.topRegions) {
        topRegionsData.value = response.data.topRegions;
      }
    } catch (error) {
      console.error("Failed to fetch top regions:", error);
      // 인증 에러 등의 경우 빈 배열로 설정
      topRegionsData.value = [];
    }
  };

  // 최근 색칠된 지역 기록 (로컬)
  const recentColoredRegions = ref([]);

  // 최근 색칠한 지역 (백엔드에서 가져온 데이터)
  const recentRegions = ref([]);

  // TOP 5 지역 데이터 (백엔드에서 가져온 데이터)
  const topRegionsData = ref([]);

  const setRegionColor = async (regionName, color, tripId = null) => {
    if (tripId) {
      console.log(
        `%c🎨 [팀 지도 색칠] 지역: ${regionName}, 색상: ${color}, 여행ID: ${tripId}`,
        "color: #54A0FF; font-weight: bold; background: #f0f7ff; padding: 2px 5px; border-radius: 3px;"
      );
    }
    // 1. Prepare DTO
    // regionName format: "Province" or "Province City"
    const parts = regionName.split(" ");
    const rawProvince = parts[0];
    const province = PROVINCE_NAMES[rawProvince] || rawProvince; // 정규화 (강원도 -> 강원)
    const city = parts.length > 1 ? parts[1] : province;

    const mapRegionDto = {
      province: province,
      city: city,
      color: color,
      colorName: COLOR_MAPPING[color] || "Custom",
      tripId: tripId, // tripId 추가
    };

    // 정규화된 키로 로컬 상태 관리
    const normalizedKey =
      city && city !== province ? `${province} ${city}` : province;

    console.log("[mapStore] saveMapRegion DTO:", mapRegionDto);

    try {
      // 2. Call API
      await mapApi.saveMapRegion(mapRegionDto);

      // 3. Update Local State (개인 지도일 경우에만 UI 즉시 반영)
      if (!tripId) {
        regionColors.value[normalizedKey] = color;
      }

      // 관광 리스트에 없으면 추가 (Local logic)
      if (!myTourismList.value.find((item) => item.region === normalizedKey)) {
        myTourismList.value.push({
          region: normalizedKey,
          reviews: [],
        });
      }

      // 최근 기록에 추가 (로컬)
      const existingIndex = recentColoredRegions.value.findIndex(
        (item) => item.region === normalizedKey
      );
      if (existingIndex !== -1) {
        recentColoredRegions.value.splice(existingIndex, 1);
      }

      recentColoredRegions.value.unshift({
        region: normalizedKey,
        color: color,
      });

      if (recentColoredRegions.value.length > 5) {
        recentColoredRegions.value.pop();
      }

      // 최근 색칠한 지역 목록 새로고침 (백엔드 동기화)
      await fetchRecentRegions();

      // TOP 5 지역 목록 새로고침 (백엔드 동기화 - 색칠 횟수가 순위에 영향)
      await fetchTopRegions();

      return true; // Success indication
    } catch (error) {
      console.error("Failed to save map region color:", error);
      // alert("지도 색칠 저장에 실패했습니다."); // UI handling can be done here or in component
      throw error;
    }
  };

  const removeRegionColor = async (regionName, tripId = null) => {
    const parts = regionName.split(" ");
    const rawProvince = parts[0];
    const province = PROVINCE_NAMES[rawProvince] || rawProvince;
    const city = parts.length > 1 ? parts[1] : province;
    const normalizedKey =
      city && city !== province ? `${province} ${city}` : province;

    try {
      // POST API 호출 (#E8E8E8 전달 시 백엔드에서 삭제 처리됨)
      await setRegionColor(regionName, "#E8E8E8", tripId);

      // 로컬 상태에서도 즉시 삭제 (UI 반영)
      delete regionColors.value[normalizedKey];

      const index = recentColoredRegions.value.findIndex(
        (item) => item.region === normalizedKey
      );
      if (index !== -1) recentColoredRegions.value.splice(index, 1);

      const listIndex = myTourismList.value.findIndex(
        (item) => item.region === normalizedKey
      );
      if (listIndex !== -1) myTourismList.value.splice(listIndex, 1);
    } catch (error) {
      console.error("Failed to remove map region color:", error);
      throw error;
    }
  };

  const addReview = async (
    regionName,
    placeName,
    rating,
    reviewText,
    visibility, // "PRIVATE", "PUBLIC", "TEAM"
    startDate,
    endDate,
    imageFiles,
    tripId // NEW: tripId 추가
  ) => {
    const modalStore = useModalStore();

    const formData = new FormData();
    const { city } = splitRegion(regionName);

    formData.append("region", regionName); // "강원도 고성군" 형식 유지
    formData.append("city", city); // 별도의 city 필드 추가
    formData.append("placeName", placeName);
    formData.append("rating", rating);
    formData.append("content", reviewText);
    formData.append("startDate", startDate);
    formData.append("endDate", endDate);
    formData.append("visibility", visibility);

    // tripId가 있을 때만 추가 (null/"null" 방지)
    if (tripId) {
      formData.append("tripId", tripId);
    }

    if (imageFiles && imageFiles.length > 0) {
      imageFiles.forEach((file) => {
        if (file) formData.append("images", file);
      });
    }

    try {
      await reviewApi.createReview(formData);

      // 성공 모달
      // UnifiedReviewModal에서 호출하므로 여기서는 에러만 처리하거나 성공 메시지 띄우기?
      // 사용자는 "201 Created 받으면 성공. 성공 실패 시 에러도 커스텀레트로 모달로 사용자에게 알려줘"라고 함.
      // UnifiedReviewModal에서 mapStore.addReview를 호출하고 나서 modalStore.openAlert를 또 호출하고 있음 (이전 코드에서).
      // UnifiedReviewModal 코드를 수정했으므로, 여기서 처리하는게 깔끔함.
      // UnifiedReviewModal의 수정된 코드에서는 await mapStore.addReview() 만 하고 alert 호출을 store로 위임했는지 확인 필요.
      // 아까 수정한 UnifiedReviewModal에서는 await mapStore.addReview(...) 만 하고 alert 호출 코드 제거했음?
      // 아까 UnifiedReviewModal 수정에서 alert 호출부를 제거했음. (StartLine:284, TargetContent에 await modalStore.openAlert 포함되어 있었고, ReplacementContent에는 없음)
      // 따라서 여기서 호출해야 함.

      await modalStore.openAlert(
        "리뷰 작성에 성공하였습니다.",
        "성공",
        "success"
      );

      // 로컬 데이터 갱신 (선택사항, 백엔드 의존시 불필요할 수 있으나 UX 개선용)
      // 여기서는 생략하고 새로고침을 유도하거나, fetchReviews를 다시 호출
      await fetchReviews();

      return true;
    } catch (error) {
      console.error("리뷰 작성 에러:", error);

      let msg = "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.";
      let status = 500;

      if (error.response) {
        status = error.response.status;
        if (status === 401) msg = "인증이 필요합니다. 로그인해주세요.";
        else if (status === 413) msg = "업로드 파일 크기가 너무 큽니다.";
        else if (error.response.data && error.response.data.message) {
          msg = error.response.data.message;
        }
      }

      await modalStore.openAlert(msg, "오류", "error");
      throw error;
    }
  };

  const updateReview = async (reviewId, reviewData, images) => {
    const modalStore = useModalStore();
    try {
      const formData = new FormData();
      const { city } = splitRegion(reviewData.region);

      formData.append("region", reviewData.region);
      formData.append("city", city);
      formData.append("placeName", reviewData.placeName || "");
      formData.append("rating", reviewData.rating || 0);
      formData.append("content", reviewData.content || "");

      if (reviewData.startDate) {
        formData.append("startDate", reviewData.startDate);
      }
      if (reviewData.endDate) {
        formData.append("endDate", reviewData.endDate);
      }

      const visibility = reviewData.visibility?.toUpperCase() || "PUBLIC";
      formData.append("visibility", visibility);

      // TEAM 공개일 경우 tripId 필수
      if (visibility === "TEAM" && reviewData.tripId) {
        formData.append("tripId", reviewData.tripId);
      }

      if (images && images.length > 0) {
        images.forEach((file) => {
          formData.append("images", file);
        });
      }

      // 기존 이미지 URL 유지
      if (reviewData.existingUrls && reviewData.existingUrls.length > 0) {
        reviewData.existingUrls.forEach((url) => {
          formData.append("existingUrls", url);
        });
      }

      await reviewApi.updateReview(reviewId, formData);

      await modalStore.openAlert(
        "리뷰 수정에 성공하였습니다.",
        "성공",
        "success"
      );

      // 목록 새로고침
      await fetchReviews();
      return true;
    } catch (error) {
      console.error("리뷰 수정 실패:", error);
      let msg = "리뷰 수정 중 오류가 발생했습니다.";
      if (error.response) {
        if (error.response.status === 401) msg = "인증이 필요합니다.";
        else if (error.response.status === 403) msg = "수정 권한이 없습니다.";
        else if (error.response.data?.message)
          msg = error.response.data.message;
      }
      await modalStore.openAlert(msg, "오류", "error");
      throw error;
    }
  };

  // 리뷰 삭제
  const deleteReview = async (regionName, reviewId) => {
    const modalStore = useModalStore();
    if (!reviewId) {
      console.error("삭제할 리뷰 ID가 없습니다.");
      return;
    }

    try {
      await reviewApi.deleteReview(reviewId);

      // 내 리스트에서 삭제
      const item = myTourismList.value.find(
        (item) => item.region === regionName
      );
      if (item) {
        const index = item.reviews.findIndex((r) => r.id === reviewId);
        if (index !== -1) {
          item.reviews.splice(index, 1);
        }
      }

      // 전역 리스트에서도 삭제
      const globalIndex = globalReviews.value.findIndex(
        (r) => r.id === reviewId || r.reviewId === reviewId
      );
      if (globalIndex !== -1) {
        globalReviews.value.splice(globalIndex, 1);
      }

      await modalStore.openAlert(
        "리뷰가 삭제되었습니다.",
        "삭제 완료",
        "success"
      );

      // 통계 갱신
      await fetchRecentRegions();
      await fetchTopRegions();
      await fetchReviews(); // 목록 새로고침
    } catch (error) {
      console.error("리뷰 삭제 실패:", error);
      let msg = "리뷰 삭제 중 오류가 발생했습니다.";
      if (error.response) {
        if (error.response.status === 401) msg = "인증이 필요합니다.";
        else if (error.response.status === 403) msg = "삭제 권한이 없습니다.";
      }
      await modalStore.openAlert(msg, "오류", "error");
    }
  };

  // 특정 지역의 모든 리뷰 가져오기 (전역 공개 + 내 비공개)
  // 간단하게 "모든 리뷰" 탭을 위해 전역 공개 리뷰만 반환
  const getAllReviews = (regionName) => {
    return globalReviews.value.filter(
      (review) => review.region === regionName && review.isPublic
    );
  };

  // TOP 5 지역 (백엔드 데이터 사용)
  const topRegions = computed(() => {
    // 백엔드에서 가져온 topRegionsData를 기존 형식에 맞게 변환
    return topRegionsData.value.map((region) => ({
      region:
        region.city && region.city !== region.province
          ? `${region.province} ${region.city}`
          : region.province,
      hits: region.visitCount,
      rank: region.rank,
    }));
  });

  const regionsByColor = computed(() => {
    const groups = {};

    for (const [region, color] of Object.entries(regionColors.value)) {
      // [추가] Reset 색상(#E8E8E8)은 그룹에서 제외
      if (color === "#E8E8E8") continue;

      if (!groups[color]) {
        groups[color] = {
          colorHex: color,
          colorName: COLOR_MAPPING[color] || "Custom",
          regions: [],
        };
      }
      groups[color].regions.push(region);
    }

    return Object.values(groups);
  });

  // 좋아요한 리뷰 추적 (Set으로 reviewId 저장)
  const likedReviewIds = ref(new Set());

  // 좋아요한 리뷰 목록 (computed)
  const likedReviews = computed(() => {
    return globalReviews.value.filter((review) =>
      likedReviewIds.value.has(review.id)
    );
  });

  // 디바운싱 상태 관리 (reviewId -> { timer, count })
  const debounceMap = new Map();

  // 좋아요 토글 (Optimistic UI + Smart Debouncing)
  const toggleLike = async (reviewId) => {
    // 1. UI 즉시 반영 (Optimistic Updates)
    const review = globalReviews.value.find(
      (r) => r.id === reviewId || r.reviewId === reviewId
    );
    let isLikedNow = false;

    if (review) {
      review.isLiked = !review.isLiked;
      isLikedNow = review.isLiked;

      // 카운트 보정
      if (review.likesCount !== undefined) {
        review.likesCount += review.isLiked ? 1 : -1;
      }

      // likes 배열 보정 (Mock 데이터 호환)
      if (!review.likes) review.likes = [];
      if (review.isLiked) {
        // 이미 'me'가 있는지 확인
        if (!review.likes.some((l) => l.userId === "me")) {
          const authStore = useAuthStore();
          // 닉네임이 없거나 공백이면 '나'로 설정
          const myNick =
            (authStore.user?.nickname && authStore.user.nickname.trim()) ||
            "나";
          // 본인 좋아요는 맨 앞에 추가
          review.likes.unshift({ userId: "me", nickname: myNick });
        }
      } else {
        // 'me' 제거
        const myIndex = review.likes.findIndex((l) => l.userId === "me");
        if (myIndex !== -1) {
          review.likes.splice(myIndex, 1);
        }
      }
      if (review.likesCount !== undefined)
        review.likes.length = review.likesCount;
    }

    // Set 동기화
    if (likedReviewIds.value.has(reviewId)) {
      likedReviewIds.value.delete(reviewId);
    } else {
      likedReviewIds.value.add(reviewId);
    }
    likedReviewIds.value = new Set(likedReviewIds.value);

    // 2. 디바운싱 로직
    if (!debounceMap.has(reviewId)) {
      debounceMap.set(reviewId, { timer: null, count: 0 });
    }
    const status = debounceMap.get(reviewId);

    // 클릭 횟수 증가
    status.count++;

    // 기존 타이머 취소
    if (status.timer) clearTimeout(status.timer);

    // 새 타이머 설정
    status.timer = setTimeout(async () => {
      // 홀수 번 클릭일 때만 요청 전송
      // 짝수 번 클릭일 시 요청 Skip
      if (status.count % 2 !== 0) {
        try {
          const response = await reviewApi.toggleLike(reviewId);
          const { isLiked, likesCount } = response.data;

          // 서버 응답으로 최종 동기화 (정합성 보장)
          if (review) {
            review.isLiked = isLiked;
            review.likesCount = likesCount;
            if (review.likes) review.likes.length = likesCount;
          }

          // Set 최종 동기화
          if (isLiked) likedReviewIds.value.add(reviewId);
          else likedReviewIds.value.delete(reviewId);
          likedReviewIds.value = new Set(likedReviewIds.value);
        } catch (error) {
          console.error("좋아요 토글 에러:", error);
          // 에러 시 롤백 로직 등을 여기에 추가 가능 (현재는 알림만)
          const modalStore = useModalStore();
          // 401 아닐때만 에러 띄우기 (UX)
          if (error.response?.status === 401) {
            await modalStore.openAlert("로그인이 필요합니다.", "오류", "error");
          }
        }
      }

      // 메모리 정리
      debounceMap.delete(reviewId);
    }, 500);
  };

  // 좋아요 여부 확인
  const isLiked = (reviewId) => {
    return likedReviewIds.value.has(reviewId);
  };

  // 댓글 추가 (Optimistic UI)
  const addComment = async (reviewId, commentText) => {
    try {
      // 1. API 호출
      await reviewApi.createComment(reviewId, commentText);

      // 2. 로컬 상태 업데이트 (Optimistic Update)
      const authStore = useAuthStore();
      const currentUser = authStore.user;

      const newComment = {
        commentId: Date.now(),
        username: currentUser?.id,
        userId: currentUser?.id, // [FIX] 두 필드 모두 설정하여 호환성 확보
        nickname: currentUser?.nickname || "나",
        createAt: new Date().toISOString(),
        content: commentText,
      };

      // 전역 리스트에서 찾아서 추가
      const globalReview = globalReviews.value.find(
        (r) => r.id === reviewId || r.reviewId === reviewId
      );

      if (globalReview) {
        if (!globalReview.comments) globalReview.comments = [];
        globalReview.comments.push(newComment);

        // 댓글 수 카운트 증가 (UI 반영용)
        if (globalReview.commentsCount !== undefined) {
          globalReview.commentsCount++;
        } else {
          // commentsCount가 없을 경우 배열 길이로 초기화
          globalReview.commentsCount = globalReview.comments.length;
        }
      }
    } catch (error) {
      console.error("댓글 작성 실패:", error);
      const modalStore = useModalStore();
      await modalStore.openAlert(
        "댓글 작성 중 오류가 발생했습니다.",
        "오류",
        "error"
      );
    }
  };

  // 댓글 수정 (Optimistic UI)
  const updateComment = async (reviewId, commentId, content) => {
    try {
      await reviewApi.updateComment(reviewId, commentId, content);

      // 로컬 업데이트
      const globalReview = globalReviews.value.find(
        (r) => r.id === reviewId || r.reviewId === reviewId
      );
      if (globalReview && globalReview.comments) {
        const comment = globalReview.comments.find(
          (c) => c.commentId === commentId
        );
        if (comment) {
          comment.content = content;
        }
      }
    } catch (error) {
      console.error("댓글 수정 실패:", error);
      const modalStore = useModalStore();
      await modalStore.openAlert(
        "댓글 수정 중 오류가 발생했습니다.",
        "오류",
        "error"
      );
    }
  };

  // 댓글 삭제 (Optimistic UI)
  const deleteComment = async (reviewId, commentId) => {
    try {
      await reviewApi.deleteComment(reviewId, commentId);

      // 로컬 업데이트
      const globalReview = globalReviews.value.find(
        (r) => r.id === reviewId || r.reviewId === reviewId
      );
      if (globalReview && globalReview.comments) {
        const index = globalReview.comments.findIndex(
          (c) => c.commentId === commentId
        );
        if (index !== -1) {
          globalReview.comments.splice(index, 1);
          // 카운트 감소
          if (globalReview.commentsCount > 0) globalReview.commentsCount--;
        }
      }
    } catch (error) {
      console.error("댓글 삭제 실패:", error);
      const modalStore = useModalStore();
      await modalStore.openAlert(
        "댓글 삭제 중 오류가 발생했습니다.",
        "오류",
        "error"
      );
    }
  };

  const visitedRegions = computed(() => {
    return Object.keys(regionColors.value).map((key) => {
      // 키 형식: "도 시군구" 또는 "도" (도 단위 색칠이 허용된 경우, 현재는 시군구로 제한됨)
      // 실제 키는 "도 시군구" 예: "강원도 고성군"
      const [province, city] = key.split(" ");
      return {
        full: key,
        province: province,
        city: city || province, // 도만 키로 사용되는 경우 처리 (현재 로직에서는 드묾)
      };
    });
  });

  return {
    regionColors,
    recentColoredRegions,
    recentRegions,
    myTourismList,
    globalReviews,
    likedReviewIds,
    likedReviews,
    setRegionColor,
    removeRegionColor,
    addReview,
    updateReview,
    deleteReview,
    getAllReviews,
    toggleLike,
    isLiked,
    addComment,
    topRegions,
    topRegionsData,
    regionsByColor,
    visitedRegions,
    fetchReviews,
    fetchMapRegions,
    fetchTeamMapRegions,
    fetchRecentRegions,
    fetchTopRegions,
    teamStatistics,

    currentScope,
    currentSort,
    currentProvince,
    currentCity,
    currentTripId,
    currentPage,
    totalPages,
    totalItems,

    // Actions exposed
    setFilter,
    setPage,
    fetchReviewDetail,
    updateComment,
    deleteComment,
  };
});
