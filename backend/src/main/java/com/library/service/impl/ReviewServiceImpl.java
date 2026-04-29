package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.ErrorCode;
import com.library.common.Result;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.Review;
import com.library.entity.User;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.mapper.ReviewMapper;
import com.library.mapper.UserMapper;
import com.library.service.ReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Review> submitReview(Long userId, Long bookId, Integer rating, String comment) {
        Result<Boolean> canReviewResult = checkCanReview(userId, bookId);
        if (!canReviewResult.getCode().equals(200)) {
            return Result.error(canReviewResult.getCode(), canReviewResult.getMessage());
        }

        if (rating == null || rating < 1 || rating > 5) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "评分必须在1-5之间");
        }

        Review existingReview = reviewMapper.selectLatestByUserAndBook(userId, bookId);
        if (existingReview != null && !Review.STATUS_REJECTED.equals(existingReview.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "您已经对此书发表过评论，请等待审核或修改被拒绝的评论");
        }

        Review review = new Review();
        review.setUserId(userId);
        review.setBookId(bookId);
        review.setRating(rating);
        review.setComment(comment);
        review.setStatus(Review.STATUS_PENDING);
        review.setCreateTime(LocalDateTime.now());
        review.setUpdateTime(LocalDateTime.now());

        reviewMapper.insert(review);

        log.info("用户 {} 对图书 {} 提交评论，评分: {}", userId, bookId, rating);

        Review detail = reviewMapper.selectByIdWithDetails(review.getId());
        return Result.success("评论提交成功，等待审核", detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Review> approveReview(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            return Result.error(ErrorCode.NOT_FOUND.getCode(), "评论不存在");
        }

        if (!Review.STATUS_PENDING.equals(review.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "只有待审核的评论可以通过");
        }

        review.setStatus(Review.STATUS_APPROVED);
        review.setUpdateTime(LocalDateTime.now());
        reviewMapper.updateById(review);

        log.info("评论 {} 已通过审核", id);

        Review detail = reviewMapper.selectByIdWithDetails(id);
        return Result.success("评论已通过审核", detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Review> rejectReview(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            return Result.error(ErrorCode.NOT_FOUND.getCode(), "评论不存在");
        }

        if (!Review.STATUS_PENDING.equals(review.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "只有待审核的评论可以屏蔽");
        }

        review.setStatus(Review.STATUS_REJECTED);
        review.setUpdateTime(LocalDateTime.now());
        reviewMapper.updateById(review);

        log.info("评论 {} 已被屏蔽", id);

        Review detail = reviewMapper.selectByIdWithDetails(id);
        return Result.success("评论已被屏蔽", detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> deleteReview(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            return Result.error(ErrorCode.NOT_FOUND.getCode(), "评论不存在");
        }

        reviewMapper.deleteById(id);
        log.info("评论 {} 已被删除", id);

        return Result.success(true);
    }

    @Override
    public Result<Page<Review>> getReviewPage(Integer pageNum, Integer pageSize, Long bookId, Long userId, String status, String sortBy) {
        Page<Review> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        
        if (bookId != null) {
            wrapper.eq(Review::getBookId, bookId);
        }
        if (userId != null) {
            wrapper.eq(Review::getUserId, userId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(Review::getStatus, status);
        }
        
        if ("rating".equals(sortBy)) {
            wrapper.orderByDesc(Review::getRating).orderByDesc(Review::getCreateTime);
        } else {
            wrapper.orderByDesc(Review::getCreateTime);
        }

        Page<Review> resultPage = reviewMapper.selectPage(page, wrapper);
        
        List<Review> records = resultPage.getRecords();
        for (Review review : records) {
            fillReviewDetails(review);
        }

        return Result.success(resultPage);
    }

    @Override
    public Result<List<Review>> getApprovedReviewsByBookId(Long bookId, String sortBy) {
        List<Review> reviews = reviewMapper.selectReviewsWithDetails(bookId, null, Review.STATUS_APPROVED, sortBy);
        return Result.success(reviews);
    }

    @Override
    public Result<Boolean> checkCanReview(Long userId, Long bookId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }

        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getBookId, bookId)
                .eq(BorrowRecord::getStatus, BorrowRecord.STATUS_RETURNED);
        
        Long returnedCount = borrowRecordMapper.selectCount(wrapper);
        
        if (returnedCount == 0) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "您需要先借阅并归还此书才能发表评论");
        }

        Review existingReview = reviewMapper.selectLatestByUserAndBook(userId, bookId);
        if (existingReview != null && !Review.STATUS_REJECTED.equals(existingReview.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "您已提交评论，等待审核中");
        }

        return Result.success(true);
    }

    @Override
    public Result<Map<String, Object>> getBookRatingStats(Long bookId) {
        Map<String, Object> stats = new HashMap<>();
        
        Double avgRating = reviewMapper.selectAverageRatingByBookId(bookId);
        Integer reviewCount = reviewMapper.selectReviewCountByBookId(bookId);
        
        stats.put("bookId", bookId);
        stats.put("averageRating", avgRating != null ? avgRating : 0.0);
        stats.put("reviewCount", reviewCount != null ? reviewCount : 0);
        
        return Result.success(stats);
    }

    @Override
    public Result<List<Map<String, Object>>> getHotBooks(Integer limit) {
        List<Map<String, Object>> hotBooks = new ArrayList<>();
        
        LambdaQueryWrapper<BorrowRecord> borrowWrapper = new LambdaQueryWrapper<>();
        borrowWrapper.ge(BorrowRecord::getBorrowDate, LocalDateTime.now().minusDays(7).toLocalDate());
        
        List<BorrowRecord> recentBorrows = borrowRecordMapper.selectList(borrowWrapper);
        
        Map<Long, Integer> borrowCountMap = new HashMap<>();
        for (BorrowRecord record : recentBorrows) {
            borrowCountMap.merge(record.getBookId(), 1, Integer::sum);
        }

        List<Book> allBooks = bookMapper.selectList(
                new LambdaQueryWrapper<Book>().eq(Book::getStatus, Book.STATUS_NORMAL)
        );

        for (Book book : allBooks) {
            Map<String, Object> bookInfo = new HashMap<>();
            bookInfo.put("id", book.getId());
            bookInfo.put("title", book.getTitle());
            bookInfo.put("author", book.getAuthor());
            bookInfo.put("coverUrl", book.getCoverUrl());
            
            Integer borrowCount = borrowCountMap.getOrDefault(book.getId(), 0);
            Double avgRating = reviewMapper.selectAverageRatingByBookId(book.getId());
            Integer reviewCount = reviewMapper.selectReviewCountByBookId(book.getId());
            
            if (avgRating == null) avgRating = 0.0;
            if (reviewCount == null) reviewCount = 0;
            
            bookInfo.put("borrowCount", borrowCount);
            bookInfo.put("averageRating", avgRating);
            bookInfo.put("reviewCount", reviewCount);
            
            double score = borrowCount * 10 + avgRating * 20;
            bookInfo.put("score", score);
            
            hotBooks.add(bookInfo);
        }

        hotBooks.sort((b1, b2) -> {
            double score1 = (double) b1.getOrDefault("score", 0.0);
            double score2 = (double) b2.getOrDefault("score", 0.0);
            return Double.compare(score2, score1);
        });

        if (limit != null && limit > 0 && hotBooks.size() > limit) {
            hotBooks = hotBooks.subList(0, limit);
        }

        return Result.success(hotBooks);
    }

    private void fillReviewDetails(Review review) {
        if (review.getBookId() != null) {
            Book book = bookMapper.selectById(review.getBookId());
            if (book != null) {
                review.setBookTitle(book.getTitle());
                review.setBookAuthor(book.getAuthor());
            }
        }
        if (review.getUserId() != null) {
            User user = userMapper.selectById(review.getUserId());
            if (user != null) {
                review.setUsername(user.getUsername());
                review.setUserName(user.getName());
            }
        }
    }
}
