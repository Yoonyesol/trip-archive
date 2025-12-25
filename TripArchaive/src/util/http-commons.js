import axios from "axios";

const { VITE_API_BASE_URL } = import.meta.env;

const localAxios = axios.create({
  baseURL: VITE_API_BASE_URL || "http://localhost:8080",
  headers: {
    "Content-Type": "application/json;charset=utf-8",
  },
  withCredentials: true, // 쿠키를 자동으로 전송하도록 설정
});

// 요청 인터셉터
localAxios.interceptors.request.use(
  async (config) => {
    // 순환 의존성 방지를 위해 동적 임포트 사용
    const { useAuthStore } = await import("@/stores/auth");
    const authStore = useAuthStore();
    const token = authStore.accessToken;

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// 응답 인터셉터
localAxios.interceptors.response.use(
  async (response) => {
    // 응답 헤더에 새로운 토큰이 있다면 스토어 업데이트 (토큰 갱신/로테이션)
    const newAuthHeader = response.headers["authorization"];
    if (newAuthHeader) {
      const { useAuthStore } = await import("@/stores/auth");
      const authStore = useAuthStore();
      const newToken = newAuthHeader.replace("Bearer ", "");
      if (newToken) {
        authStore.accessToken = newToken;
      }
    }
    return response;
  },
  async (error) => {
    const { config, response } = error;

    // 401 에러이고, 아직 재시도하지 않은 요청이며, 리프레시 요청 자체가 아닌 경우
    if (
      response &&
      response.status === 401 &&
      !config._retry &&
      !config.url.includes("/api/auth/reissue")
    ) {
      config._retry = true;

      // console.log(
      //   "[Interceptor] 401 Unauthorized detected. Attempting to refresh token..."
      // );

      try {
        const { useAuthStore } = await import("@/stores/auth");
        const authStore = useAuthStore();

        // 토큰 갱신 시도
        const success = await authStore.refreshToken();

        if (success) {
          // console.log(
          //   "[Interceptor] Token refresh successful. Retrying original request..."
          // );
          // 갱신 성공 시, 새로운 토큰으로 헤더 업데이트 후 재요청
          config.headers.Authorization = `Bearer ${authStore.accessToken}`;
          return localAxios(config);
        }
      } catch (refreshError) {
        console.error("Refresh token failed:", refreshError);
        return Promise.reject(refreshError);
      }
    }
    return Promise.reject(error);
  }
);

export { localAxios };
