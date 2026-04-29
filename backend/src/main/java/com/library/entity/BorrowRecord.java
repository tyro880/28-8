package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("borrow_record")
public class BorrowRecord implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String userName;

    private Long bookId;

    @TableField(exist = false)
    private String bookTitle;

    @TableField(exist = false)
    private String bookAuthor;

    @TableField(exist = false)
    private Integer queuePosition;

    private LocalDate borrowDate;

    private LocalDate dueDate;

    private LocalDate returnDate;

    private String status;

    private LocalDateTime notifyTime;

    private BigDecimal fineAmount;

    private Integer finePaid;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public static final String STATUS_BORROWED = "borrowed";
    public static final String STATUS_RETURNED = "returned";
    public static final String STATUS_OVERDUE = "overdue";
    public static final String STATUS_RESERVED = "reserved";
    public static final String STATUS_AVAILABLE = "available";
    public static final String STATUS_CANCELLED = "cancelled";
}
