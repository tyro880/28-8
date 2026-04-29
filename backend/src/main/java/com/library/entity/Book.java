package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("book")
public class Book implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String author;

    private String isbn;

    private String publisher;

    private LocalDate publishDate;

    private Long categoryId;

    @TableField(exist = false)
    private String categoryName;

    private String description;

    private Integer totalQuantity;

    private Integer availableQuantity;

    private String location;

    private String coverUrl;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public static final Integer STATUS_NORMAL = 1;
    public static final Integer STATUS_OFFLINE = 0;
}
