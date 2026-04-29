package com.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.Result;
import com.library.entity.Book;

import java.util.List;

public interface BookService extends IService<Book> {

    Result<Page<Book>> getBookPage(Integer pageNum, Integer pageSize, String keyword, Long categoryId, Integer status);

    Result<Book> getBookById(Long id);

    Result<Book> addBook(Book book);

    Result<Book> updateBook(Book book);

    Result<Boolean> deleteBook(Long id);

    Result<List<Book>> searchBooks(String keyword, Long categoryId);

    Result<List<Book>> getAllAvailableBooks();

    Result<Boolean> updateStock(Long bookId, int change);
}
