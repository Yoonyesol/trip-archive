import { localAxios } from "@/util/http-commons";

const url = "/api/auth";

export const authApi = {
  // 인증 코드 전송 요청
  sendVerificationCode: async (username) => {
    try {
      const response = await localAxios.post(`${url}/send-code`, null, {
        params: { username },
      });
      return response;
    } catch (error) {
      console.error("인증 코드 전송 실패:", error);
      throw error;
    }
  },

  // 인증 코드 확인 요청
  verifyCode: async (username, code) => {
    try {
      const response = await localAxios.post(`${url}/verify-code`, null, {
        params: { username, code },
      });
      return response;
    } catch (error) {
      console.error("인증 코드 확인 실패:", error);
      throw error;
    }
  },
};
