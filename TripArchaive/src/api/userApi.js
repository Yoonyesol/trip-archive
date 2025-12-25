import { localAxios } from "@/util/http-commons";

const url = "/api/users";

export const userApi = {
  // 자기소개 수정
  updateIntro: async (intro) => {
    try {
      const response = await localAxios.patch(`${url}/intro`, { intro });
      return response;
    } catch (error) {
      console.error("자기소개 수정 실패:", error);
      throw error;
    }
  },

  // 닉네임 수정
  updateNickname: async (nickname) => {
    try {
      const response = await localAxios.patch(`${url}/nickname`, { nickname });
      return response;
    } catch (error) {
      console.error("닉네임 수정 실패:", error);
      throw error;
    }
  },

  // 비밀번호 변경
  updatePassword: async (currentPassword, newPassword) => {
    try {
      const response = await localAxios.patch(`${url}/password`, {
        password: currentPassword,
        newPassword,
      });
      return response;
    } catch (error) {
      console.error("비밀번호 변경 실패:", error);
      throw error;
    }
  },

  // 프로필 이미지 업로드
  uploadProfileImage: async (file) => {
    try {
      const formData = new FormData();
      formData.append("file", file);

      const response = await localAxios.post(`${url}/profile`, formData, {
        headers: {
          "Content-Type": "multipart/form-data",
        },
      });
      return response;
    } catch (error) {
      console.error("프로필 이미지 업로드 실패:", error);
      throw error;
    }
  },

  // 프로필 이미지 삭제
  deleteProfileImage: async () => {
    try {
      const response = await localAxios.delete(`${url}/profile`);
      return response;
    } catch (error) {
      console.error("프로필 이미지 삭제 실패:", error);
      throw error;
    }
  },
};
