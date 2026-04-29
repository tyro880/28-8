package com.library.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未授权访问"),
    FORBIDDEN(403, "权限不足"),
    NOT_FOUND(404, "资源不存在"),
    SYSTEM_ERROR(500, "系统异常"),

    USERNAME_EXISTS(1001, "用户名已存在"),
    USERNAME_NOT_EXISTS(1002, "用户名不存在"),
    PASSWORD_ERROR(1003, "密码错误"),
    USER_DISABLED(1004, "用户已被禁用"),

    BOOK_NOT_FOUND(2001, "图书不存在"),
    BOOK_NOT_AVAILABLE(2002, "图书库存不足"),
    BOOK_ALREADY_BORROWED(2003, "您已借阅过此书"),

    BORROW_RECORD_NOT_FOUND(3001, "借阅记录不存在"),
    BORROW_ALREADY_RETURNED(3002, "此书已归还"),
    RESERVATION_ALREADY_EXISTS(3003, "您已预约此书"),
    RESERVATION_NOT_FOUND(3004, "预约记录不存在"),
    RESERVATION_NOT_YOURS(3005, "这不是您的预约记录"),
    BOOK_HAS_STOCK(3006, "该书有库存，可直接借阅无需预约"),

    CATEGORY_NOT_FOUND(4001, "分类不存在"),
    CATEGORY_HAS_BOOKS(4002, "分类下还有图书，无法删除");

    private final Integer code;
    private final String message;
}
