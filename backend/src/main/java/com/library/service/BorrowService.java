package com.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.Result;
import com.library.entity.BorrowRecord;

import java.util.List;

public interface BorrowService extends IService<BorrowRecord> {

    Result<BorrowRecord> borrowBook(Long userId, Long bookId);

    Result<BorrowRecord> returnBook(Long recordId);

    Result<Page<BorrowRecord>> getBorrowPage(Integer pageNum, Integer pageSize, Long userId, String status);

    Result<List<BorrowRecord>> getMyBorrowRecords(Long userId, String status);

    Result<BorrowRecord> getBorrowRecordById(Long id);

    Result<List<BorrowRecord>> getOverdueRecords();

    Result<Boolean> checkCanBorrow(Long userId, Long bookId);

    Result<Integer> getActiveBorrowCount(Long userId);

    Result<BorrowRecord> reserveBook(Long userId, Long bookId);

    Result<Boolean> cancelReservation(Long userId, Long recordId);

    Result<Boolean> adminCancelReservation(Long recordId);

    Result<List<BorrowRecord>> getReservationQueue(Long bookId);

    Result<List<BorrowRecord>> getMyReservations(Long userId);

    Result<Boolean> checkCanReserve(Long userId, Long bookId);

    Result<BorrowRecord> borrowReservedBook(Long userId, Long recordId);

    void cleanupExpiredReservations();
}
