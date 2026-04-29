package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.ErrorCode;
import com.library.common.Result;
import com.library.entity.Book;
import com.library.mapper.BookMapper;
import com.library.service.BookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookServiceImpl extends ServiceImpl<BookMapper, Book> implements BookService {

    private final BookMapper bookMapper;

    @Override
    public Result<Page<Book>> getBookPage(Integer pageNum, Integer pageSize, String keyword, Long categoryId, Integer status) {
        Page<Book> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                .like(Book::getTitle, keyword)
                .or()
                .like(Book::getAuthor, keyword)
            );
        }
        if (categoryId != null) {
            wrapper.eq(Book::getCategoryId, categoryId);
        }
        if (status != null) {
            wrapper.eq(Book::getStatus, status);
        }
        wrapper.orderByDesc(Book::getCreateTime);

        Page<Book> resultPage = bookMapper.selectPage(page, wrapper);
        
        List<Book> records = resultPage.getRecords();
        for (Book book : records) {
            fillCategoryName(book);
        }

        return Result.success(resultPage);
    }

    private void fillCategoryName(Book book) {
        if (book.getCategoryId() != null) {
            Book detail = bookMapper.selectBookWithCategoryById(book.getId());
            if (detail != null && detail.getCategoryName() != null) {
                book.setCategoryName(detail.getCategoryName());
            }
        }
    }

    @Override
    public Result<Book> getBookById(Long id) {
        Book book = bookMapper.selectBookWithCategoryById(id);
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }
        return Result.success(book);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Book> addBook(Book book) {
        book.setStatus(Book.STATUS_NORMAL);
        book.setAvailableQuantity(book.getTotalQuantity());
        book.setCreateTime(LocalDateTime.now());
        book.setUpdateTime(LocalDateTime.now());

        bookMapper.insert(book);
        log.info("新增图书: {}", book.getTitle());

        return Result.success("添加成功", book);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Book> updateBook(Book book) {
        Book existBook = bookMapper.selectById(book.getId());
        if (existBook == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        if (book.getTotalQuantity() != null && !book.getTotalQuantity().equals(existBook.getTotalQuantity())) {
            int diff = book.getTotalQuantity() - existBook.getTotalQuantity();
            int newAvailable = existBook.getAvailableQuantity() + diff;
            book.setAvailableQuantity(Math.max(0, newAvailable));
        }

        book.setUpdateTime(LocalDateTime.now());
        bookMapper.updateById(book);
        log.info("更新图书: {}", book.getTitle());

        return Result.success("更新成功", book);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> deleteBook(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        bookMapper.deleteById(id);
        log.info("删除图书: {}", book.getTitle());

        return Result.success(true);
    }

    @Override
    public Result<List<Book>> searchBooks(String keyword, Long categoryId) {
        List<Book> books = bookMapper.searchBooks(keyword, categoryId, Book.STATUS_NORMAL);
        return Result.success(books);
    }

    @Override
    public Result<List<Book>> getAllAvailableBooks() {
        List<Book> books = bookMapper.selectAllAvailableBooksWithCategory();
        return Result.success(books);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> updateStock(Long bookId, int change) {
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            return Result.error(ErrorCode.BOOK_NOT_FOUND.getCode(), ErrorCode.BOOK_NOT_FOUND.getMessage());
        }

        int newAvailable = book.getAvailableQuantity() + change;
        if (newAvailable < 0) {
            return Result.error(ErrorCode.BOOK_NOT_AVAILABLE.getCode(), ErrorCode.BOOK_NOT_AVAILABLE.getMessage());
        }

        book.setAvailableQuantity(newAvailable);
        book.setUpdateTime(LocalDateTime.now());
        bookMapper.updateById(book);

        log.info("图书 {} 库存更新: 变化量 {}", book.getTitle(), change);
        return Result.success(true);
    }
}
