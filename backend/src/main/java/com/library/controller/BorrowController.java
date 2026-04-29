package com.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.Result;
import com.library.entity.BorrowRecord;
import com.library.service.BorrowService;
import com.library.util.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/borrow")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;
    private final JwtUtils jwtUtils;

    @PostMapping("/borrow")
    public Result<BorrowRecord> borrowBook(@RequestBody Map<String, Long> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long bookId = params.get("bookId");
        return borrowService.borrowBook(userId, bookId);
    }

    @PostMapping("/return/{recordId}")
    public Result<BorrowRecord> returnBook(@PathVariable Long recordId) {
        return borrowService.returnBook(recordId);
    }

    @GetMapping("/list")
    public Result<Page<BorrowRecord>> getBorrowList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String status) {
        return borrowService.getBorrowPage(pageNum, pageSize, userId, status);
    }

    @GetMapping("/my")
    public Result<Page<BorrowRecord>> getMyBorrowRecords(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.getBorrowPage(pageNum, pageSize, userId, status);
    }

    @GetMapping("/{id}")
    public Result<BorrowRecord> getBorrowRecordById(@PathVariable Long id) {
        return borrowService.getBorrowRecordById(id);
    }

    @GetMapping("/check/{bookId}")
    public Result<Boolean> checkCanBorrow(@PathVariable Long bookId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.checkCanBorrow(userId, bookId);
    }

    @GetMapping("/active-count")
    public Result<Integer> getActiveBorrowCount(HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.getActiveBorrowCount(userId);
    }

    @GetMapping("/overdue")
    public Result<List<BorrowRecord>> getOverdueRecords() {
        return borrowService.getOverdueRecords();
    }

    @PostMapping("/reserve")
    public Result<BorrowRecord> reserveBook(@RequestBody Map<String, Long> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long bookId = params.get("bookId");
        return borrowService.reserveBook(userId, bookId);
    }

    @PostMapping("/cancel-reservation/{recordId}")
    public Result<Boolean> cancelReservation(@PathVariable Long recordId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.cancelReservation(userId, recordId);
    }

    @PostMapping("/admin-cancel-reservation/{recordId}")
    public Result<Boolean> adminCancelReservation(@PathVariable Long recordId) {
        return borrowService.adminCancelReservation(recordId);
    }

    @GetMapping("/reservation-queue/{bookId}")
    public Result<List<BorrowRecord>> getReservationQueue(@PathVariable Long bookId) {
        return borrowService.getReservationQueue(bookId);
    }

    @GetMapping("/my-reservations")
    public Result<List<BorrowRecord>> getMyReservations(HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.getMyReservations(userId);
    }

    @GetMapping("/check-reserve/{bookId}")
    public Result<Boolean> checkCanReserve(@PathVariable Long bookId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.checkCanReserve(userId, bookId);
    }

    @PostMapping("/borrow-reserved/{recordId}")
    public Result<BorrowRecord> borrowReservedBook(@PathVariable Long recordId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return borrowService.borrowReservedBook(userId, recordId);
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
