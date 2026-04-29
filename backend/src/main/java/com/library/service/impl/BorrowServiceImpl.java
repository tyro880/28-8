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
import java.time.LocalDateTime;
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
    private static final int RESERVATION_EXPIRE_HOURS = 24;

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

        List<BorrowRecord> reservationQueue = getFirstReservation(record.getBookId());
        if (reservationQueue != null && !reservationQueue.isEmpty()) {
            BorrowRecord firstReservation = reservationQueue.get(0);
            firstReservation.setStatus(BorrowRecord.STATUS_AVAILABLE);
            firstReservation.setNotifyTime(LocalDateTime.now());
            borrowRecordMapper.updateById(firstReservation);
            log.info("图书 {} 已还书，通知预约用户 {} 可以借阅", record.getBookId(), firstReservation.getUserId());
        } else {
            int updateCount = bookMapper.increaseStock(record.getBookId());
            if (updateCount <= 0) {
                log.warn("还书时更新图书库存失败，bookId: {}", record.getBookId());
            }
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BorrowRecord> reserveBook(Long userId, Long bookId) {
        Result<Boolean> canReserveResult = checkCanReserve(userId, bookId);
        if (!canReserveResult.getCode().equals(200)) {
            return Result.error(canReserveResult.getCode(), canReserveResult.getMessage());
        }

        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        if (book.getAvailableQuantity() > 0) {
            return Result.error(ErrorCode.BOOK_HAS_STOCK.getCode(), ErrorCode.BOOK_HAS_STOCK.getMessage());
        }

        BorrowRecord reservation = new BorrowRecord();
        reservation.setUserId(userId);
        reservation.setBookId(bookId);
        reservation.setStatus(BorrowRecord.STATUS_RESERVED);
        reservation.setFineAmount(BigDecimal.ZERO);
        reservation.setFinePaid(0);

        borrowRecordMapper.insert(reservation);

        log.info("用户 {} 预约图书 {} 成功", userId, bookId);

        BorrowRecord detail = borrowRecordMapper.selectByIdWithDetails(reservation.getId());
        return Result.success("预约成功", detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> cancelReservation(Long userId, Long recordId) {
        BorrowRecord reservation = borrowRecordMapper.selectByIdWithLock(recordId);
        if (reservation == null) {
            return Result.error(ErrorCode.RESERVATION_NOT_FOUND.getCode(), ErrorCode.RESERVATION_NOT_FOUND.getMessage());
        }

        if (!reservation.getUserId().equals(userId)) {
            return Result.error(ErrorCode.RESERVATION_NOT_YOURS.getCode(), ErrorCode.RESERVATION_NOT_YOURS.getMessage());
        }

        if (!BorrowRecord.STATUS_RESERVED.equals(reservation.getStatus()) &&
            !BorrowRecord.STATUS_AVAILABLE.equals(reservation.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "只能取消待处理或待借阅的预约");
        }

        boolean wasAvailable = BorrowRecord.STATUS_AVAILABLE.equals(reservation.getStatus());
        Long bookId = reservation.getBookId();

        reservation.setStatus(BorrowRecord.STATUS_CANCELLED);
        reservation.setUpdateTime(LocalDateTime.now());
        borrowRecordMapper.updateById(reservation);

        log.info("用户 {} 取消预约记录 {}", userId, recordId);

        if (wasAvailable) {
            notifyNextReservation(bookId);
        }

        return Result.success(true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> adminCancelReservation(Long recordId) {
        BorrowRecord reservation = borrowRecordMapper.selectByIdWithLock(recordId);
        if (reservation == null) {
            return Result.error(ErrorCode.RESERVATION_NOT_FOUND.getCode(), ErrorCode.RESERVATION_NOT_FOUND.getMessage());
        }

        if (!BorrowRecord.STATUS_RESERVED.equals(reservation.getStatus()) &&
            !BorrowRecord.STATUS_AVAILABLE.equals(reservation.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "只能取消待处理或待借阅的预约");
        }

        boolean wasAvailable = BorrowRecord.STATUS_AVAILABLE.equals(reservation.getStatus());
        Long bookId = reservation.getBookId();

        reservation.setStatus(BorrowRecord.STATUS_CANCELLED);
        reservation.setUpdateTime(LocalDateTime.now());
        borrowRecordMapper.updateById(reservation);

        log.info("管理员取消预约记录 {}", recordId);

        if (wasAvailable) {
            notifyNextReservation(bookId);
        }

        return Result.success(true);
    }

    private void notifyNextReservation(Long bookId) {
        BorrowRecord nextReservation = borrowRecordMapper.selectFirstReservedByBookId(bookId);
        if (nextReservation != null) {
            nextReservation.setStatus(BorrowRecord.STATUS_AVAILABLE);
            nextReservation.setNotifyTime(LocalDateTime.now());
            nextReservation.setUpdateTime(LocalDateTime.now());
            borrowRecordMapper.updateById(nextReservation);
            log.info("顺延通知：图书 {} 可借阅，通知用户 {}", bookId, nextReservation.getUserId());
        } else {
            int updateCount = bookMapper.increaseStock(bookId);
            if (updateCount <= 0) {
                log.warn("顺延通知时更新图书库存失败，bookId: {}", bookId);
            }
        }
    }

    @Override
    public Result<List<BorrowRecord>> getReservationQueue(Long bookId) {
        cleanupExpiredReservations();
        
        List<BorrowRecord> queue = borrowRecordMapper.selectRecordsWithDetails(null, bookId, BorrowRecord.STATUS_RESERVED);
        
        List<BorrowRecord> availableRecords = borrowRecordMapper.selectRecordsWithDetails(null, bookId, BorrowRecord.STATUS_AVAILABLE);
        queue.addAll(0, availableRecords);

        for (int i = 0; i < queue.size(); i++) {
            queue.get(i).setQueuePosition(i + 1);
            fillRecordDetails(queue.get(i));
        }

        return Result.success(queue);
    }

    @Override
    public Result<List<BorrowRecord>> getMyReservations(Long userId) {
        cleanupExpiredReservations();
        
        List<BorrowRecord> reservedRecords = borrowRecordMapper.selectRecordsWithDetails(userId, null, BorrowRecord.STATUS_RESERVED);
        List<BorrowRecord> availableRecords = borrowRecordMapper.selectRecordsWithDetails(userId, null, BorrowRecord.STATUS_AVAILABLE);
        
        for (BorrowRecord record : reservedRecords) {
            int position = getReservationPosition(record.getBookId(), record.getId());
            record.setQueuePosition(position);
            fillRecordDetails(record);
        }
        
        for (BorrowRecord record : availableRecords) {
            record.setQueuePosition(0);
            fillRecordDetails(record);
        }

        availableRecords.addAll(reservedRecords);
        return Result.success(availableRecords);
    }

    @Override
    public Result<Boolean> checkCanReserve(Long userId, Long bookId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }

        if (User.STATUS_DISABLED.equals(user.getStatus())) {
            return Result.error(ErrorCode.USER_DISABLED.getCode(), ErrorCode.USER_DISABLED.getMessage());
        }

        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        if (Book.STATUS_OFFLINE.equals(book.getStatus())) {
            return Result.error(ErrorCode.BOOK_NOT_AVAILABLE.getCode(), "该图书已下架");
        }

        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getBookId, bookId)
                .in(BorrowRecord::getStatus, BorrowRecord.STATUS_RESERVED, BorrowRecord.STATUS_AVAILABLE, BorrowRecord.STATUS_BORROWED);

        Long existCount = borrowRecordMapper.selectCount(wrapper);
        if (existCount > 0) {
            return Result.error(ErrorCode.RESERVATION_ALREADY_EXISTS.getCode(), ErrorCode.RESERVATION_ALREADY_EXISTS.getMessage());
        }

        return Result.success(true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Result<BorrowRecord> borrowReservedBook(Long userId, Long recordId) {
        BorrowRecord reservation = borrowRecordMapper.selectByIdWithLock(recordId);
        if (reservation == null) {
            return Result.error(ErrorCode.RESERVATION_NOT_FOUND.getCode(), ErrorCode.RESERVATION_NOT_FOUND.getMessage());
        }

        if (!reservation.getUserId().equals(userId)) {
            return Result.error(ErrorCode.RESERVATION_NOT_YOURS.getCode(), ErrorCode.RESERVATION_NOT_YOURS.getMessage());
        }

        if (!BorrowRecord.STATUS_AVAILABLE.equals(reservation.getStatus())) {
            return Result.error(ErrorCode.PARAM_ERROR.getCode(), "该预约还未轮到您借阅或已被取消");
        }

        Result<Boolean> canBorrowResult = checkCanBorrowInternal(userId, reservation.getBookId());
        if (!canBorrowResult.getCode().equals(200)) {
            return canBorrowResult;
        }

        LocalDate borrowDate = LocalDate.now();
        LocalDate dueDate = borrowDate.plusDays(BORROW_DAYS);

        reservation.setBorrowDate(borrowDate);
        reservation.setDueDate(dueDate);
        reservation.setStatus(BorrowRecord.STATUS_BORROWED);
        reservation.setUpdateTime(LocalDateTime.now());

        borrowRecordMapper.updateById(reservation);

        log.info("用户 {} 借阅已预约的图书 {} 成功", userId, reservation.getBookId());

        BorrowRecord detail = borrowRecordMapper.selectByIdWithDetails(reservation.getId());
        return Result.success("借阅成功", detail);
    }

    private List<BorrowRecord> getFirstReservation(Long bookId) {
        List<BorrowRecord> availableRecords = borrowRecordMapper.selectRecordsWithDetails(null, bookId, BorrowRecord.STATUS_AVAILABLE);
        if (availableRecords != null && !availableRecords.isEmpty()) {
            return availableRecords;
        }

        List<BorrowRecord> reservedRecords = borrowRecordMapper.selectRecordsWithDetails(null, bookId, BorrowRecord.STATUS_RESERVED);
        if (reservedRecords != null && !reservedRecords.isEmpty()) {
            return reservedRecords;
        }

        return null;
    }

    private int getReservationPosition(Long bookId, Long recordId) {
        List<BorrowRecord> queue = borrowRecordMapper.selectRecordsWithDetails(null, bookId, BorrowRecord.STATUS_RESERVED);
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).getId().equals(recordId)) {
                return i + 1;
            }
        }
        return -1;
    }

    @Transactional(rollbackFor = Exception.class)
    public void cleanupExpiredReservations() {
        List<BorrowRecord> expiredRecords = borrowRecordMapper.selectExpiredAvailableReservations(RESERVATION_EXPIRE_HOURS);
        if (expiredRecords == null || expiredRecords.isEmpty()) {
            return;
        }

        for (BorrowRecord record : expiredRecords) {
            BorrowRecord lockedRecord = borrowRecordMapper.selectByIdWithLock(record.getId());
            if (lockedRecord == null || !BorrowRecord.STATUS_AVAILABLE.equals(lockedRecord.getStatus())) {
                continue;
            }

            Long bookId = lockedRecord.getBookId();
            
            lockedRecord.setStatus(BorrowRecord.STATUS_CANCELLED);
            lockedRecord.setUpdateTime(LocalDateTime.now());
            borrowRecordMapper.updateById(lockedRecord);
            
            log.info("清理过期预约：用户 {} 预约的图书 {}，已超过 {} 小时未借阅，标记为已取消",
                    lockedRecord.getUserId(), bookId, RESERVATION_EXPIRE_HOURS);

            notifyNextReservation(bookId);
        }
    }
}
