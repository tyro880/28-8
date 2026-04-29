package com.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.Result;
import com.library.entity.Review;
import com.library.service.ReviewService;
import com.library.util.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final JwtUtils jwtUtils;

    @PostMapping("/submit")
    public Result<Review> submitReview(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        
        Long bookId = params.get("bookId") != null ? Long.valueOf(params.get("bookId").toString()) : null;
        Integer rating = params.get("rating") != null ? Integer.valueOf(params.get("rating").toString()) : null;
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";
        
        return reviewService.submitReview(userId, bookId, rating, comment);
    }

    @PutMapping("/approve/{id}")
    public Result<Review> approveReview(@PathVariable Long id) {
        return reviewService.approveReview(id);
    }

    @PutMapping("/reject/{id}")
    public Result<Review> rejectReview(@PathVariable Long id) {
        return reviewService.rejectReview(id);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> deleteReview(@PathVariable Long id) {
        return reviewService.deleteReview(id);
    }

    @GetMapping("/list")
    public Result<Page<Review>> getReviewList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long bookId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "createTime") String sortBy) {
        return reviewService.getReviewPage(pageNum, pageSize, bookId, userId, status, sortBy);
    }

    @GetMapping("/book/{bookId}")
    public Result<List<Review>> getBookReviews(
            @PathVariable Long bookId,
            @RequestParam(required = false, defaultValue = "createTime") String sortBy) {
        return reviewService.getApprovedReviewsByBookId(bookId, sortBy);
    }

    @GetMapping("/check/{bookId}")
    public Result<Boolean> checkCanReview(@PathVariable Long bookId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return reviewService.checkCanReview(userId, bookId);
    }

    @GetMapping("/stats/{bookId}")
    public Result<Map<String, Object>> getBookRatingStats(@PathVariable Long bookId) {
        return reviewService.getBookRatingStats(bookId);
    }

    @GetMapping("/hot")
    public Result<List<Map<String, Object>>> getHotBooks(
            @RequestParam(defaultValue = "10") Integer limit) {
        return reviewService.getHotBooks(limit);
    }

    @GetMapping("/{id}")
    public Result<Review> getReviewById(@PathVariable Long id) {
        Review review = reviewService.getById(id);
        if (review == null) {
            return Result.error("评论不存在");
        }
        return Result.success(review);
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        String token = getTokenFromRequest(request);
        if (token != null && jwtUtils.validateToken(token)) {
            return jwtUtils.getUserIdFromToken(token);
        }
        return null;
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
