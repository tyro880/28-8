package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.ErrorCode;
import com.library.common.Result;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.User;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.mapper.UserMapper;
import com.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BorrowServiceImpl extends ServiceImpl<BorrowRecordMapper, BorrowRecord> implements BorrowService {

    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final UserMapper userMapper;

    private static final int BORROW_DAYS = 30;
    private static final int MAX_BORROW_COUNT = 5;
    private static final BigDecimal DAILY_FINE = new BigDecimal("0.5");

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Result<BorrowRecord> borrowBook(Long userId, Long bookId) {
        Book book = bookMapper.selectByIdWithLock(bookId);
        
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        if (Book.STATUS_OFFLINE.equals(book.getStatus())) {
            return Result.error(ErrorCode.BOOK_NOT_AVAILABLE.getCode(), "该图书已下架");
        }

        Result<Boolean> canBorrowResult = checkCanBorrowInternal(userId, bookId);
        if (!canBorrowResult.getCode().equals(200)) {
            return canBorrowResult;
        }

        int updateCount = bookMapper.decreaseStock(bookId);
        if (updateCount <= 0) {
            log.warn("用户 {} 借阅图书 {} 失败，库存不足", userId, bookId);
            return Result.error(ErrorCode.BOOK_NOT_AVAILABLE.getCode(), ErrorCode.BOOK_NOT_AVAILABLE.getMessage());
        }

        LocalDate borrowDate = LocalDate.now();
        LocalDate dueDate = borrowDate.plusDays(BORROW_DAYS);

        BorrowRecord record = new BorrowRecord();
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setBorrowDate(borrowDate);
        record.setDueDate(dueDate);
        record.setStatus(BorrowRecord.STATUS_BORROWED);
        record.setFineAmount(BigDecimal.ZERO);
        record.setFinePaid(0);

        borrowRecordMapper.insert(record);

        log.info("用户 {} 借阅图书 {} 成功，借阅日期: {}, 应还日期: {}", userId, bookId, borrowDate, dueDate);

        BorrowRecord detail = borrowRecordMapper.selectByIdWithDetails(record.getId());
        return Result.success("借阅成功", detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BorrowRecord> returnBook(Long recordId) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            return Result.error(ErrorCode.BORROW_RECORD_NOT_FOUND.getCode(),
                    ErrorCode.BORROW_RECORD_NOT_FOUND.getMessage());
        }

        if (BorrowRecord.STATUS_RETURNED.equals(record.getStatus())) {
            return Result.error(ErrorCode.BORROW_ALREADY_RETURNED.getCode(),
                    ErrorCode.BORROW_ALREADY_RETURNED.getMessage());
        }

        LocalDate returnDate = LocalDate.now();
        record.setReturnDate(returnDate);

        if (returnDate.isAfter(record.getDueDate())) {
            long overdueDays = ChronoUnit.DAYS.between(record.getDueDate(), returnDate);
            BigDecimal fine = DAILY_FINE.multiply(BigDecimal.valueOf(overdueDays));
            record.setFineAmount(fine);
            record.setStatus(BorrowRecord.STATUS_OVERDUE);
            log.info("用户 {} 还书，逾期 {} 天，罚款 {}", record.getUserId(), overdueDays, fine);
        } else {
            record.setStatus(BorrowRecord.STATUS_RETURNED);
            log.info("用户 {} 还书成功", record.getUserId());
        }

        borrowRecordMapper.updateById(record);

        int updateCount = bookMapper.increaseStock(record.getBookId());
        if (updateCount <= 0) {
            log.warn("还书时更新图书库存失败，bookId: {}", record.getBookId());
        }

        BorrowRecord detail = borrowRecordMapper.selectByIdWithDetails(record.getId());
        return Result.success("还书成功", detail);
    }

    @Override
    public Result<Page<BorrowRecord>> getBorrowPage(Integer pageNum, Integer pageSize, Long userId, String status) {
        Page<BorrowRecord> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(BorrowRecord::getUserId, userId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(BorrowRecord::getStatus, status);
        }
        wrapper.orderByDesc(BorrowRecord::getCreateTime);

        Page<BorrowRecord> resultPage = borrowRecordMapper.selectPage(page, wrapper);
        
        List<BorrowRecord> records = resultPage.getRecords();
        for (BorrowRecord record : records) {
            fillRecordDetails(record);
        }

        return Result.success(resultPage);
    }

    @Override
    public Result<List<BorrowRecord>> getMyBorrowRecords(Long userId, String status) {
        List<BorrowRecord> records = borrowRecordMapper.selectRecordsWithDetails(userId, null, status);
        return Result.success(records);
    }

    @Override
    public Result<BorrowRecord> getBorrowRecordById(Long id) {
        BorrowRecord record = borrowRecordMapper.selectByIdWithDetails(id);
        if (record == null) {
            return Result.error(ErrorCode.BORROW_RECORD_NOT_FOUND.getCode(),
                    ErrorCode.BORROW_RECORD_NOT_FOUND.getMessage());
        }
        return Result.success(record);
    }

    @Override
    public Result<List<BorrowRecord>> getOverdueRecords() {
        List<BorrowRecord> records = borrowRecordMapper.selectOverdueRecords();
        return Result.success(records);
    }

    @Override
    public Result<Boolean> checkCanBorrow(Long userId, Long bookId) {
        return checkCanBorrowInternal(userId, bookId);
    }

    private Result<Boolean> checkCanBorrowInternal(Long userId, Long bookId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }

        if (User.STATUS_DISABLED.equals(user.getStatus())) {
            return Result.error(ErrorCode.USER_DISABLED.getCode(), ErrorCode.USER_DISABLED.getMessage());
        }

        int activeCount = borrowRecordMapper.countActiveBorrowByUser(userId);
        if (activeCount >= MAX_BORROW_COUNT) {
            return Result.error(ErrorCode.BOOK_NOT_AVAILABLE.getCode(),
                    String.format("您已借阅 %d 本图书，最多只能借阅 %d 本", activeCount, MAX_BORROW_COUNT));
        }

        int existBorrow = borrowRecordMapper.countActiveBorrowByUserAndBook(userId, bookId);
        if (existBorrow > 0) {
            return Result.error(ErrorCode.BOOK_ALREADY_BORROWED.getCode(),
                    ErrorCode.BOOK_ALREADY_BORROWED.getMessage());
        }

        return Result.success(true);
    }

    @Override
    public Result<Integer> getActiveBorrowCount(Long userId) {
        int count = borrowRecordMapper.countActiveBorrowByUser(userId);
        return Result.success(count);
    }

    private void fillRecordDetails(BorrowRecord record) {
        if (record.getBookId() != null) {
            Book book = bookMapper.selectById(record.getBookId());
            if (book != null) {
                record.setBookTitle(book.getTitle());
                record.setBookAuthor(book.getAuthor());
            }
        }
        if (record.getUserId() != null) {
            User user = userMapper.selectById(record.getUserId());
            if (user != null) {
                record.setUsername(user.getUsername());
                record.setUserName(user.getName());
            }
        }
    }
}
