import { localAxios } from "@/util/http-commons";

const url = "/api/reviews";

export const reviewApi = {
  // 리뷰 상세 조회
  getReviewDetail: async (reviewId) => {
    try {
      const response = await localAxios.get(`${url}/${reviewId}`);
      return response.data.data;
    } catch (error) {
      console.error("리뷰 상세 조회 실패:", error);
      throw error;
    }
  },

  // 리뷰 작성
  createReview: async (formData) => {
    try {
      const response = await localAxios.post(url, formData, {
        headers: {
          "Content-Type": undefined, // 브라우저가 자동으로 boundary를 포함한 올바른 multipart/form-data 헤더를 생성
        },
      });
      return response;
    } catch (error) {
      console.error("리뷰 작성 실패:", error);
      throw error;
    }
  },

  // 리뷰 목록 조회
  getReviews: async (params) => {
    try {
      const response = await localAxios.get(url, { params });
      return response.data;
    } catch (error) {
      console.error("리뷰 목록 조회 실패:", error);
      throw error;
    }
  },

  // 리뷰 수정
  updateReview: async (reviewId, formData) => {
    try {
      const response = await localAxios.patch(`${url}/${reviewId}`, formData, {
        headers: {
          "Content-Type": undefined,
        },
      });
      return response;
    } catch (error) {
      console.error("리뷰 수정 실패:", error);
      throw error;
    }
  },

  // 리뷰 삭제
  deleteReview: async (reviewId) => {
    try {
      await localAxios.delete(`${url}/${reviewId}`);
    } catch (error) {
      console.error("리뷰 삭제 실패:", error);
      throw error;
    }
  },

  // 좋아요 토글
  toggleLike: async (reviewId) => {
    try {
      const response = await localAxios.post(`${url}/${reviewId}/like`);
      return response.data;
    } catch (error) {
      console.error("좋아요 토글 실패:", error);
      throw error;
    }
  },

  // 댓글 작성
  createComment: async (reviewId, content) => {
    try {
      await localAxios.post(`${url}/${reviewId}/comments`, { content });
    } catch (error) {
      console.error("댓글 작성 실패:", error);
      throw error;
    }
  },

  // 댓글 수정
  updateComment: async (reviewId, commentId, content) => {
    try {
      await localAxios.patch(`${url}/${reviewId}/comments/${commentId}`, {
        content,
      });
    } catch (error) {
      console.error("댓글 수정 실패:", error);
      throw error;
    }
  },

  // 댓글 삭제
  deleteComment: async (reviewId, commentId) => {
    try {
      await localAxios.delete(`${url}/${reviewId}/comments/${commentId}`);
    } catch (error) {
      console.error("댓글 삭제 실패:", error);
      throw error;
    }
  },
};
