package com.triparchive.trip_archive.controller;

import com.triparchive.trip_archive.dto.ReviewCreateRequestDto;
import com.triparchive.trip_archive.dto.ReviewUpdateRequestDto;
import com.triparchive.trip_archive.dto.ReviewDetailResponseDto;
import com.triparchive.trip_archive.dto.ReviewLikeResponseDto;
import com.triparchive.trip_archive.dto.CommentCreateRequestDto;
import com.triparchive.trip_archive.dto.ReviewListResponseDto;
import com.triparchive.trip_archive.exception.ReviewNotFoundException;
import com.triparchive.trip_archive.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public ResponseEntity<?> getReviews(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestParam(required = false) Long tripId,
            @RequestParam(required = false, defaultValue = "all") String scope,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String visibility,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "9") int size) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        if (page < 1 || size < 1 || size > 100) {
            return ResponseEntity.status(400).body(Map.of("statusCode", 400, "message", "잘못된 요청입니다."));
        }

        try {
            ReviewListResponseDto reviewList = reviewService.getReviewList(accessToken, tripId, scope, province, city,
                    visibility, sort, page, size);

            String message;
            if (tripId != null) {
                message = "여행(Trip ID " + tripId + ") 리뷰 목록 조회에 성공하였습니다.";
            } else if ("my".equals(scope)) {
                message = "내가 쓴 리뷰 목록 조회에 성공하였습니다.";
            } else if ("liked".equals(scope)) {
                message = "좋아요한 리뷰 목록 조회에 성공하였습니다.";
            } else {
                message = "리뷰 목록 조회에 성공하였습니다.";
            }

            Map<String, Object> response = new HashMap<>();
            response.put("message", message);
            response.put("data", reviewList);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Invalid Token")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<?> getReview(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId) {
        String accessToken = null;
        if (token != null && token.startsWith("Bearer ")) {
            accessToken = token.substring(7);
        }

        try {
            ReviewDetailResponseDto review = reviewService.getReviewDetail(accessToken, reviewId);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "리뷰 상세 조회에 성공하였습니다.");
            response.put("data", review);

            return ResponseEntity.ok(response);

        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            if (e.getMessage() != null && e.getMessage().contains("로그인")) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", e.getMessage()));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createReview(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @ModelAttribute ReviewCreateRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            reviewService.createReview(accessToken, requestDto);

            return ResponseEntity.status(201).body(Map.of("message", "리뷰 작성에 성공하였습니다."));

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (Exception e) {
            // Handle max upload size exception usually globally, but here general catch
            if (e != null && e.getMessage() != null && e.getMessage().contains("Maximum upload size exceeded")) {
                return ResponseEntity.status(413).body(Map.of("statusCode", 413, "message", "업로드 파일 크기가 너무 큽니다."));
            }
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @PatchMapping(value = "/{reviewId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateReview(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId,
            @ModelAttribute ReviewUpdateRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            reviewService.updateReview(accessToken, reviewId, requestDto);
            return ResponseEntity.ok(Map.of("message", "리뷰 수정에 성공하였습니다."));

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        } catch (Exception e) {
            if (e != null && e.getMessage() != null && e.getMessage().contains("Maximum upload size exceeded")) {
                return ResponseEntity.status(413).body(Map.of("statusCode", 413, "message", "업로드 파일 크기가 너무 큽니다."));
            }
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<?> deleteReview(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            reviewService.deleteReview(accessToken, reviewId);
            return ResponseEntity.noContent().build();

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @PostMapping("/{reviewId}/like")
    public ResponseEntity<?> toggleLike(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            ReviewLikeResponseDto responseDto = reviewService.toggleLike(accessToken, reviewId);
            String message = responseDto.getIsLiked() ? "좋아요를 눌렀습니다." : "좋아요를 취소했습니다.";
            return ResponseEntity.ok(Map.of("message", message, "data", responseDto));

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @PostMapping("/{reviewId}/comments")
    public ResponseEntity<?> createComment(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId,
            @RequestBody CommentCreateRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            reviewService.createComment(accessToken, reviewId, requestDto);
            return ResponseEntity.status(201).build();

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            // 400 with errors object as per PRD
            return ResponseEntity.badRequest()
                    .body(Map.of("statusCode", 400, "message", "입력값이 올바르지 않습니다.", "errors",
                            List.of(Map.of("field", "content", "value",
                                    requestDto.getContent() != null ? requestDto.getContent() : "null", "message",
                                    e.getMessage()))));
        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @PatchMapping("/{reviewId}/comments/{commentId}")
    public ResponseEntity<?> updateComment(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId,
            @PathVariable Long commentId,
            @RequestBody CommentCreateRequestDto requestDto) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            reviewService.updateComment(accessToken, reviewId, commentId, requestDto);
            return ResponseEntity.status(204).build();

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            // 400 with errors object as per PRD
            return ResponseEntity.badRequest()
                    .body(Map.of("statusCode", 400, "message", "입력값이 올바르지 않습니다.", "errors",
                            List.of(Map.of("field", "content", "value",
                                    requestDto.getContent() != null ? requestDto.getContent() : "null", "message",
                                    e.getMessage()))));
        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @DeleteMapping("/{reviewId}/comments/{commentId}")
    public ResponseEntity<?> deleteComment(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable Long reviewId,
            @PathVariable Long commentId) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
        }
        String accessToken = token.substring(7);

        try {
            reviewService.deleteComment(accessToken, reviewId, commentId);
            return ResponseEntity.status(204).build();

        } catch (IllegalArgumentException e) {
            if ("Invalid Token".equals(e.getMessage())) {
                return ResponseEntity.status(401).body(Map.of("statusCode", 401, "message", "인증이 필요합니다. 로그인해주세요."));
            }
            return ResponseEntity.badRequest().body(Map.of("statusCode", 400, "message", e.getMessage()));
        } catch (ReviewNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("statusCode", 404, "message", e.getMessage()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("statusCode", 403, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("statusCode", 500, "message", "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }
}
