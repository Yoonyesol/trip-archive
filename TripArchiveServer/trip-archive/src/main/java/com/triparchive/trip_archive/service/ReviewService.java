package com.triparchive.trip_archive.service;

import com.triparchive.trip_archive.dto.CommentDto;

import com.triparchive.trip_archive.dto.PaginationDto;
import com.triparchive.trip_archive.dto.ReviewDetailResponseDto;
import com.triparchive.trip_archive.dto.ReviewLikeDto;
import com.triparchive.trip_archive.dto.ReviewListResponseDto;
import com.triparchive.trip_archive.dto.ReviewResponseDto;
import com.triparchive.trip_archive.dto.ReviewSearchCondition;
import com.triparchive.trip_archive.dto.ReviewLikeResponseDto;
import com.triparchive.trip_archive.dto.CommentCreateRequestDto;
import com.triparchive.trip_archive.dto.ReviewCreateRequestDto;
import com.triparchive.trip_archive.dto.ReviewUpdateRequestDto;
import com.triparchive.trip_archive.entity.Review;
import com.triparchive.trip_archive.exception.ReviewNotFoundException;
import com.triparchive.trip_archive.mapper.ReviewMapper;
import com.triparchive.trip_archive.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final FirebaseStorageService firebaseStorageService;

    @Transactional(readOnly = true)
    public ReviewListResponseDto getReviewList(String token, Long tripId, String scope, String province, String city,
            String visibility, String sort, int page, int size) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String myUsername = jwtTokenProvider.getUsername(token);

        if (scope == null || scope.isEmpty()) {
            scope = "all";
        }

        // Sorting default
        if (sort == null || sort.isEmpty()) {
            sort = "latest";
        }

        int offset = (page - 1) * size;

        ReviewSearchCondition condition = ReviewSearchCondition.builder()
                .tripId(tripId)
                .scope(scope)
                .province(province)
                .city(city)
                .visibility(visibility) // Although public/team queries enforce visibility, this might be useful for extra filtering if needed
                .sort(sort)
                .myUsername(myUsername)
                .offset(offset)
                .limit(size)
                .build();

        long totalItems;
        List<ReviewResponseDto> reviews;

        switch (scope) {
            case "my":
                totalItems = reviewMapper.countMyReviews(condition);
                reviews = reviewMapper.selectMyReviews(condition);
                break;
            case "team":
                totalItems = reviewMapper.countTeamReviews(condition);
                reviews = reviewMapper.selectTeamReviews(condition);
                break;
            case "liked":
                totalItems = reviewMapper.countLikedReviews(condition);
                reviews = reviewMapper.selectLikedReviews(condition);
                break;
            case "all":
            default:
                totalItems = reviewMapper.countPublicReviews(condition);
                reviews = reviewMapper.selectPublicReviews(condition);
                break;
        }

        for (ReviewResponseDto review : reviews) {
            List<String> images = reviewMapper.selectImagesByReviewId(review.getReviewId());
            review.setImages(images);
        }
        System.out.println("wtf");
        int totalPages = (int) Math.ceil((double) totalItems / size);

        PaginationDto pagination = PaginationDto.builder()
                .currentPage(page)
                .totalPages(totalPages)
                .totalItems(totalItems)
                .pageSize(size)
                .build();

        return ReviewListResponseDto.builder()
                .reviews(reviews)
                .pagination(pagination)
                .build();
    }

    @Transactional(readOnly = true)
    public ReviewDetailResponseDto getReviewDetail(String token, Long reviewId) {
        String myUsername = null;
        if (token != null && jwtTokenProvider.validateToken(token)) {
            myUsername = jwtTokenProvider.getUsername(token);
        }

        ReviewDetailResponseDto review = reviewMapper.selectReviewById(reviewId);
        if (review == null) {
            throw new ReviewNotFoundException("해당 리뷰를 찾을 수 없습니다.");
        }

        boolean isMyReview = false;
        if (myUsername != null) {
            isMyReview = myUsername.equals(review.getAuthorUsername());
        }

        // Visibility check
        if (!Boolean.TRUE.equals(review.getIsPublic()) && !isMyReview) {
            throw new SecurityException("이 리뷰를 볼 권한이 없습니다.");
        }

        // Fill other details
        review.setImages(reviewMapper.selectImagesByReviewId(reviewId));
        review.setLikes(reviewMapper.selectReviewLikes(reviewId));
        review.setComments(reviewMapper.selectReviewComments(reviewId));

        review.setIsMyReview(isMyReview);

        // isLiked
        boolean isLiked = false;
        if (myUsername != null) {
            // We can check if myUsername exists in likes list
            for (ReviewLikeDto like : review.getLikes()) {
                if (like.getUsername().equals(myUsername)) {
                    isLiked = true;
                    break;
                }
            }
        }
        review.setIsLiked(isLiked);

        return review;
    }

    @Transactional
    public void createReview(String token, ReviewCreateRequestDto requestDto) throws IOException {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Validation
        if (requestDto.getRegion() == null || requestDto.getRegion().isEmpty()) {
            throw new IllegalArgumentException("여행 지역은 필수 입력 항목입니다.");
        }
        if (requestDto.getRating() == null || requestDto.getRating() < 1 || requestDto.getRating() > 5) {
            throw new IllegalArgumentException("별점은 필수 입력 항목이며, 1부터 5 사이의 정수여야 합니다.");
        }
        if (requestDto.getVisibility() == null || (!requestDto.getVisibility().equals("PUBLIC") &&
                !requestDto.getVisibility().equals("PRIVATE") && !requestDto.getVisibility().equals("TEAM"))) {
            throw new IllegalArgumentException("공개 여부는 PUBLIC, PRIVATE, TEAM 중 하나여야 합니다.");
        }
        if ("TEAM".equals(requestDto.getVisibility()) && requestDto.getTripId() == null) {
            throw new IllegalArgumentException("visibility가 TEAM으로 설정된 경우, tripId는 필수입니다.");
        }
        if (requestDto.getStartDate() == null) {
            throw new IllegalArgumentException("여행 시작일은 필수입니다.");
        }
        if (requestDto.getEndDate() != null && requestDto.getEndDate().isBefore(requestDto.getStartDate())) {
            throw new IllegalArgumentException("여행 종료일은 시작일보다 빠를 수 없습니다.");
        }
        List<MultipartFile> images = requestDto.getImages();
        if (images != null && images.size() > 3) {
            throw new IllegalArgumentException("이미지는 최대 3개까지만 업로드 가능합니다.");
        }

        // Region parsing (Province City)
        String[] regionParts = requestDto.getRegion().split(" ");
        String province = regionParts[0];
        String city = regionParts.length > 1 ? regionParts[1] : "";

        Review review = new Review();
        review.setUsername(username);
        review.setTripId(requestDto.getTripId());
        review.setContent(requestDto.getContent());
        review.setPlaceName(requestDto.getPlaceName());
        review.setProvince(province);
        review.setCity(city);
        review.setRating(requestDto.getRating());
        review.setStartDate(requestDto.getStartDate());
        review.setEndDate(requestDto.getEndDate());
        review.setVisibility(requestDto.getVisibility());

        reviewMapper.insertReview(review);
        Long reviewId = review.getReviewId();

        // Image Upload
        if (images != null && !images.isEmpty()) {
            List<String> imageUrls = new ArrayList<>();
            for (MultipartFile file : images) {
                if (!file.isEmpty()) {
                    imageUrls.add(firebaseStorageService.uploadFile(file));
                }
            }

            for (int i = 0; i < imageUrls.size(); i++) {
                reviewMapper.insertReviewImages(reviewId, imageUrls.get(i), i);
            }
        }
    }

    @Transactional
    public void updateReview(String token, Long reviewId, ReviewUpdateRequestDto requestDto) throws IOException {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Check review exists
        ReviewDetailResponseDto existingReview = reviewMapper.selectReviewById(reviewId);
        if (existingReview == null) {
            throw new ReviewNotFoundException("해당 리뷰를 찾을 수 없습니다.");
        }

        // Check ownership
        if (!existingReview.getAuthorUsername().equals(username)) {
            throw new SecurityException("리뷰를 수정할 권한이 없습니다.");
        }

        // Validation (Partial update, so check only if provided)
        String province = null;
        String city = null;
        if (requestDto.getRegion() != null) {
            if (requestDto.getRegion().isEmpty()) {
                throw new IllegalArgumentException("여행 지역은 필수 입력 항목입니다.");
            }
            String[] regionParts = requestDto.getRegion().split(" ");
            province = regionParts[0];
            city = regionParts.length > 1 ? regionParts[1] : "";
        }

        if (requestDto.getRating() != null && (requestDto.getRating() < 1 || requestDto.getRating() > 5)) {
            throw new IllegalArgumentException("별점은 1부터 5 사이의 정수여야 합니다.");
        }

        if (requestDto.getVisibility() != null && (!requestDto.getVisibility().equals("PUBLIC") &&
                !requestDto.getVisibility().equals("PRIVATE") && !requestDto.getVisibility().equals("TEAM"))) {
            throw new IllegalArgumentException("공개 여부는 PUBLIC, PRIVATE, TEAM 중 하나여야 합니다.");
        }

        // Check date logic
        LocalDate start = requestDto.getStartDate() != null ? requestDto.getStartDate() : existingReview.getStartDate();
        LocalDate end = requestDto.getEndDate() != null ? requestDto.getEndDate() : existingReview.getEndDate();
        if (end != null && start != null && end.isBefore(start)) {
            throw new IllegalArgumentException("여행 종료일은 시작일보다 빠를 수 없습니다.");
        }

        Review review = new Review();
        review.setReviewId(reviewId);
        review.setContent(requestDto.getContent());
        review.setPlaceName(requestDto.getPlaceName());
        review.setRating(requestDto.getRating());
        review.setStartDate(requestDto.getStartDate());
        review.setEndDate(requestDto.getEndDate());
        review.setVisibility(requestDto.getVisibility());
        review.setTripId(requestDto.getTripId());

        if (province != null) {
            review.setProvince(province);
            review.setCity(city);
        }

        reviewMapper.updateReview(review);

        // Images Logic
        List<MultipartFile> newImages = requestDto.getImages();
        List<String> urlsToKeep = requestDto.getExistingUrls();

        // DTO에서 이미지를 수정하려는 의도(newImages != null || urlsToKeep != null)가 있다면 로직 수행
        if (newImages != null || urlsToKeep != null) {

            // null을 빈 리스트로 처리하여 로직 단순화
            if (newImages == null) {
                newImages = new ArrayList<>();
            }
            if (urlsToKeep == null) {
                urlsToKeep = new ArrayList<>();
            }

            // 최종 이미지 개수 확인 (남길 이미지 + 새 이미지)
            if (urlsToKeep.size() + newImages.size() > 3) {
                throw new IllegalArgumentException("총 이미지는 최대 3개까지만 업로드 가능합니다.");
            }

            // 2. 기존 이미지 URL 전체 조회
            List<String> oldImageUrls = reviewMapper.selectImagesByReviewId(reviewId);

            // 3. 삭제할 이미지 (남길 목록에 없는 기존 이미지) 처리
            for (String url : oldImageUrls) {
                if (!urlsToKeep.contains(url)) {
                    // 실제 파일 삭제
                    firebaseStorageService.deleteFile(url);
                }
            }

            // 4. DB에서 해당 리뷰의 모든 이미지 레코드 삭제 (순서 재정렬 및 교체를 위해)
            reviewMapper.deleteReviewImages(reviewId);

            // 5. 남길 이미지 URL을 포함하여 최종 목록 생성 (urlsToKeep의 순서가 유지됨)
            List<String> finalImageUrls = new ArrayList<>(urlsToKeep);

            // 6. 새 이미지 업로드 및 최종 목록에 추가
            for (MultipartFile file : newImages) {
                if (!file.isEmpty()) {
                    String newUrl = firebaseStorageService.uploadFile(file);
                    finalImageUrls.add(newUrl);
                }
            }

            // 7. 최종 이미지 목록을 순서대로 DB에 재삽입
            for (int i = 0; i < finalImageUrls.size(); i++) {
                reviewMapper.insertReviewImages(reviewId, finalImageUrls.get(i), i);
            }
        }
    }

    @Transactional
    public void deleteReview(String token, Long reviewId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Check review exists
        ReviewDetailResponseDto existingReview = reviewMapper.selectReviewById(reviewId);
        if (existingReview == null) {
            throw new ReviewNotFoundException("해당 리뷰를 찾을 수 없습니다.");
        }

        // Check ownership
        if (!existingReview.getAuthorUsername().equals(username)) {
            throw new SecurityException("리뷰를 삭제할 권한이 없습니다.");
        }

        // Remove images from Firebase
        List<String> imageUrls = reviewMapper.selectImagesByReviewId(reviewId);
        for (String url : imageUrls) {
            firebaseStorageService.deleteFile(url);
        }

        // Delete from DB (Cascading handles review_images)
        reviewMapper.deleteReview(reviewId);
    }

    @Transactional
    public ReviewLikeResponseDto toggleLike(String token, Long reviewId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Check review exists
        ReviewDetailResponseDto review = reviewMapper.selectReviewById(reviewId);
        if (review == null) {
            throw new ReviewNotFoundException("해당 리뷰를 찾을 수 없습니다.");
        }

        // Toggle Logic
        int existingLike = reviewMapper.checkLike(reviewId, username);
        boolean isLiked;

        if (existingLike > 0) {
            reviewMapper.removeLike(reviewId, username);
            isLiked = false;
        } else {
            reviewMapper.addLike(reviewId, username);
            isLiked = true;
        }

        int likesCount = reviewMapper.countLikes(reviewId);

        return ReviewLikeResponseDto.builder()
                .reviewId(reviewId)
                .isLiked(isLiked)
                .likesCount(likesCount)
                .build();
    }

    @Transactional
    public void createComment(String token, Long reviewId, CommentCreateRequestDto requestDto) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Validation
        if (requestDto.getContent() == null || requestDto.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("댓글 내용은 필수입니다.");
        }
        if (requestDto.getContent().length() > 500) {
            throw new IllegalArgumentException("댓글 내용은 500자를 초과할 수 없습니다.");
        }

        // Check review exists
        ReviewDetailResponseDto review = reviewMapper.selectReviewById(reviewId);
        if (review == null) {
            throw new ReviewNotFoundException("해당 리뷰를 찾을 수 없습니다.");
        }

        // Insert
        reviewMapper.insertComment(reviewId, username, requestDto.getContent());
    }

    @Transactional
    public void updateComment(String token, Long reviewId, Long commentId, CommentCreateRequestDto requestDto) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Validation
        if (requestDto.getContent() == null || requestDto.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("댓글 내용은 필수입니다.");
        }
        if (requestDto.getContent().length() > 500) {
            throw new IllegalArgumentException("댓글 내용은 500자를 초과할 수 없습니다.");
        }

        // Check comment
        CommentDto comment = reviewMapper.selectCommentById(commentId);
        if (comment == null) {
            throw new ReviewNotFoundException("해당 댓글을 찾을 수 없습니다.");
        }

        // Check review matching (optional but good for consistency)
        // Check ownership
        if (!comment.getUsername().equals(username)) {
            throw new SecurityException("댓글 수정 권한이 없습니다.");
        }

        // Update
        reviewMapper.updateComment(commentId, requestDto.getContent());
    }

    @Transactional
    public void deleteComment(String token, Long reviewId, Long commentId) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new IllegalArgumentException("Invalid Token");
        }
        String username = jwtTokenProvider.getUsername(token);

        // Check comment
        CommentDto comment = reviewMapper.selectCommentById(commentId);
        if (comment == null) {
            throw new ReviewNotFoundException("해당 댓글을 찾을 수 없습니다.");
        }

        // Check ownership
        if (!comment.getUsername().equals(username)) {
            throw new SecurityException("댓글 삭제 권한이 없습니다.");
        }

        // Delete
        reviewMapper.deleteComment(commentId);
    }
}
