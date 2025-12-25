package com.triparchive.trip_archive.mapper;

import com.triparchive.trip_archive.entity.Review;
import com.triparchive.trip_archive.dto.CommentDto;
import com.triparchive.trip_archive.dto.MapStatisticsDto;
import com.triparchive.trip_archive.dto.ReviewDetailResponseDto;
import com.triparchive.trip_archive.dto.ReviewLikeDto;
import com.triparchive.trip_archive.dto.ReviewResponseDto;
import com.triparchive.trip_archive.dto.ReviewSearchCondition;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;
import java.util.Map;

@Mapper
public interface ReviewMapper {
    MapStatisticsDto findTripStatistics(Long tripId);

    Map<String, Object> selectPlaceReviewStats(String placeName);

    List<Map<String, Object>> selectPlaceRatingDistribution(String placeName);
    List<ReviewResponseDto> selectReviews(ReviewSearchCondition condition);

    // Scope: My
    long countMyReviews(ReviewSearchCondition condition);
    List<ReviewResponseDto> selectMyReviews(ReviewSearchCondition condition);

    // Scope: Team
    long countTeamReviews(ReviewSearchCondition condition);
    List<ReviewResponseDto> selectTeamReviews(ReviewSearchCondition condition);

    // Scope: Liked
    long countLikedReviews(ReviewSearchCondition condition);
    List<ReviewResponseDto> selectLikedReviews(ReviewSearchCondition condition);

    // Scope: Public (All)
    long countPublicReviews(ReviewSearchCondition condition);
    List<ReviewResponseDto> selectPublicReviews(ReviewSearchCondition condition);

    List<String> selectImagesByReviewId(Long reviewId);

    ReviewDetailResponseDto selectReviewById(Long reviewId);

    List<ReviewLikeDto> selectReviewLikes(Long reviewId);

    List<CommentDto> selectReviewComments(Long reviewId);

    void insertReview(Review review);

    void insertReviewImages(Long reviewId, String imageUrl, int orderIndex);

    void updateReview(Review review);

    void deleteReviewImages(Long reviewId);

    void deleteReview(Long reviewId);

    int checkLike(Long reviewId, String username);

    void addLike(Long reviewId, String username);

    void removeLike(Long reviewId, String username);

    int countLikes(Long reviewId);

    void insertComment(Long reviewId, String username, String content);

    CommentDto selectCommentById(Long commentId);

    void updateComment(Long commentId, String content);

    void deleteComment(Long commentId);
}
