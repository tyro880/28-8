package com.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.Result;
import com.library.entity.Review;

import java.util.List;
import java.util.Map;

public interface ReviewService extends IService<Review> {

    Result<Review> submitReview(Long userId, Long bookId, Integer rating, String comment);

    Result<Review> approveReview(Long id);

    Result<Review> rejectReview(Long id);

    Result<Boolean> deleteReview(Long id);

    Result<Page<Review>> getReviewPage(Integer pageNum, Integer pageSize, Long bookId, Long userId, String status, String sortBy);

    Result<List<Review>> getApprovedReviewsByBookId(Long bookId, String sortBy);

    Result<Boolean> checkCanReview(Long userId, Long bookId);

    Result<Map<String, Object>> getBookRatingStats(Long bookId);

    Result<List<Map<String, Object>>> getHotBooks(Integer limit);
}
