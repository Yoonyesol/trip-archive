import { ref } from "vue";
import { defineStore } from "pinia";
import { localAxios } from "@/util/http-commons";
import { userApi } from "@/api/userApi";
import router from "@/router";

export const useAuthStore = defineStore("auth", () => {
  const accessToken = ref("");
  const user = ref(null);
  const isAuthenticated = ref(false);

  const login = async (username, password) => {
    // 테스트용 더미 로그인
    if (username === "1234" && password === "1234") {
      accessToken.value = "dummy_token";
      isAuthenticated.value = true;
      user.value = {
        id: "1234",
        name: "테스트유저",
        nickname: "일촌신청환영",
        intro: "안녕하세요! 테스트 미니홈피입니다.",
        profileImage: null,
      };
      return true;
    }

    try {
      const response = await localAxios.post("/api/auth/login", {
        username,
        password,
      });

      //console.log("Login Response Status:", response.status);

      // 204 Success
      if (response.status === 204) {
        const authHeader = response.headers["authorization"];
        if (authHeader) {
          accessToken.value = authHeader.replace("Bearer ", "");
          isAuthenticated.value = true;

          // Fetch Full User Info
          try {
            await fetchUserInfo();
          } catch (e) {
            console.error("Failed to fetch user info:", e);
            // Fallback: try to decode from token if fetch failed
            try {
              const base64Url = accessToken.value.split(".")[1];
              const base64 = base64Url.replace(/-/g, "+").replace(/_/g, "/");
              const jsonPayload = decodeURIComponent(
                window
                  .atob(base64)
                  .split("")
                  .map(function (c) {
                    return (
                      "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2)
                    );
                  })
                  .join("")
              );
              const payload = JSON.parse(jsonPayload);
              user.value = {
                id: payload.sub,
                name: payload.sub,
              };
            } catch (decodeError) {
              user.value = { id: username, name: username };
            }
          }

          return true;
        } else {
          console.warn(
            "로그인 응답에서 Authorization 헤더를 찾을 수 없습니다."
          );
          return false;
        }
      } else {
        // Unexpected success status
        return false;
      }
    } catch (error) {
      console.error("로그인 실패:", error);

      // Axios error handling
      if (error.response) {
        const status = error.response.status;
        if (status === 400) {
          throw {
            status: 400,
            message: "아이디 또는 비밀번호가 일치하지 않습니다.",
          };
        } else if (status === 500) {
          throw {
            status: 500,
            message: "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.",
          };
        } else {
          throw { status: status, message: `오류가 발생했습니다. (${status})` };
        }
      }
      throw error;
    }
  };

  const fetchUserInfo = async () => {
    try {
      const response = await localAxios.get("/api/users/userinfo");
      const data = response.data;
      if (data) {
        user.value = {
          id: data.username,
          name: data.nickname || data.username,
          nickname: data.nickname,
          intro: data.intro,
          profileImage: data.url,
        };
      }
      return user.value;
    } catch (error) {
      console.error("Fetch User Info Failed:", error);
      throw error;
    }
  };

  const refreshToken = async () => {
    // console.log(
    //   "[AuthStore] refreshToken() called. Sending reissue request..."
    // );
    try {
      // 리프레시 토큰은 쿠키에 담겨 있으므로 withCredentials: true로 자동 전송됨
      const response = await localAxios.post("/api/auth/reissue");
      const authHeader = response.headers["authorization"];
      if (authHeader) {
        accessToken.value = authHeader.replace("Bearer ", "");
        isAuthenticated.value = true;
        // console.log(
        //   "[AuthStore] Token reissue successful. New Access Token received."
        // );
        await fetchUserInfo();
        return true;
      }
      return false;
    } catch (error) {
      console.error("토큰 갱신 실패:", error);
      // 갱신 실패 시 로그아웃 처리
      await logout();
      return false;
    }
  };

  const logout = async () => {
    try {
      // 백엔드 로그아웃 API 호출
      // Authorization 헤더는 axios 인터셉터에서 자동으로 추가됨
      // refreshToken은 쿠키로 자동 전송됨 (withCredentials 설정)
      await localAxios.post("/api/auth/logout");
     // console.log("로그아웃 성공");
    } catch (error) {
      // API 호출 실패 시에도 로컬 상태는 초기화하여 로그아웃 진행
      console.error("로그아웃 API 호출 실패:", error);
    } finally {
      // 로컬 상태 초기화
      accessToken.value = "";
      user.value = null;
      isAuthenticated.value = false;
      router.push("/"); // 홈으로 리다이렉트
    }
  };

  const updateProfileImage = async (file) => {
    try {
      const response = await userApi.uploadProfileImage(file);

      // Update Token
      const authHeader = response.headers["authorization"];
      if (authHeader) {
        accessToken.value = authHeader.replace("Bearer ", "");
      }

      // Update User State
      const imageUrl = response.data;
      if (user.value) {
        user.value.profileImage = imageUrl;
      }

      return imageUrl;
    } catch (error) {
      console.error("프로필 이미지 업데이트 실패:", error);
      throw error;
    }
  };

  const deleteProfileImage = async () => {
    try {
      const response = await userApi.deleteProfileImage();
      const authHeader = response.headers["authorization"];
      if (authHeader) {
        accessToken.value = authHeader.replace("Bearer ", "");
      }

      if (user.value) {
        user.value.profileImage = null;
      }

      return response.data;
    } catch (error) {
      console.error("프로필 이미지 삭제 실패:", error);
      throw error;
    }
  };

  const signup = async (signupData) => {
    try {
      // username(이메일), password, nickname
      const response = await localAxios.post("/api/users/signup", signupData);

      // 201 Created
      if (response.status === 201) {
        return true;
      }
      return false;
    } catch (error) {
      console.error("회원가입 실패:", error);
      throw error;
    }
  };

  return {
    accessToken,
    user,
    isAuthenticated,
    login,
    signup,
    logout,
    refreshToken,
    fetchUserInfo,
    updateProfileImage,
    deleteProfileImage,
  };
});
