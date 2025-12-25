import { ref } from "vue";
import { defineStore } from "pinia";
import { userApi } from "@/api/userApi";

export const useUserStore = defineStore("user", () => {
  // 상태
  const nickname = ref("TripLover");
  const profileImage = ref(null); // URL 또는 base64 문자열
  const password = ref("1234"); // 시뮬레이션을 위한 기본 비밀번호
  const intro = ref("안녕하세요! 여행을 좋아하는 TripLover입니다.");

  // 액션
  const updateNickname = async (newNickname) => {
    try {
      await userApi.updateNickname(newNickname);
      nickname.value = newNickname;
      return true;
    } catch (error) {
      console.error("닉네임 수정 실패:", error);
      return false;
    }
  };

  const updateProfileImage = (newImage) => {
    profileImage.value = newImage;
  };

  const updateIntro = async (newIntro) => {
    try {
      await userApi.updateIntro(newIntro);
      intro.value = newIntro;
      return true;
    } catch (error) {
      console.error("자기소개 수정 실패:", error);
      return false;
    }
  };

  const checkPassword = (inputPassword) => {
    return password.value === inputPassword;
  };

  const updatePassword = async (currentPassword, newPassword) => {
    try {
      await userApi.updatePassword(currentPassword, newPassword);
      password.value = newPassword;
      return { success: true };
    } catch (error) {
      console.error("비밀번호 변경 실패:", error);
      return { success: false, error };
    }
  };

  return {
    nickname,
    profileImage,
    password,
    intro,
    updateNickname,
    updateProfileImage,
    updateIntro,
    checkPassword,
    updatePassword,
  };
});
