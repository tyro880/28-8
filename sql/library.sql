-- 图书馆管理系统数据库脚本
-- 创建数据库
CREATE DATABASE IF NOT EXISTS library_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE library_system;

-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码',
    `name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
    `email` VARCHAR(100) COMMENT '邮箱',
    `phone` VARCHAR(20) COMMENT '手机号',
    `role` VARCHAR(20) NOT NULL DEFAULT 'reader' COMMENT '角色：admin-管理员，reader-读者',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
    `create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_username` (`username`),
    INDEX `idx_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 图书分类表
CREATE TABLE IF NOT EXISTS `category` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL COMMENT '分类名称',
    `description` VARCHAR(500) COMMENT '分类描述',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父分类ID，0表示顶级分类',
    `sort_order` INT DEFAULT 0 COMMENT '排序号',
    `create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书分类表';

-- 图书表
CREATE TABLE IF NOT EXISTS `book` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) NOT NULL COMMENT '书名',
    `author` VARCHAR(100) NOT NULL COMMENT '作者',
    `isbn` VARCHAR(50) COMMENT 'ISBN号',
    `publisher` VARCHAR(200) COMMENT '出版社',
    `publish_date` DATE COMMENT '出版日期',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `description` TEXT COMMENT '图书描述',
    `total_quantity` INT NOT NULL DEFAULT 0 COMMENT '总库存',
    `available_quantity` INT NOT NULL DEFAULT 0 COMMENT '可借数量',
    `location` VARCHAR(100) COMMENT '存放位置',
    `cover_url` VARCHAR(500) COMMENT '封面图片URL',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常，0-下架',
    `create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_title` (`title`),
    INDEX `idx_author` (`author`),
    INDEX `idx_category_id` (`category_id`),
    INDEX `idx_isbn` (`isbn`),
    FOREIGN KEY (`category_id`) REFERENCES `category`(`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书表';

-- 借阅记录表
CREATE TABLE IF NOT EXISTS `borrow_record` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `book_id` BIGINT NOT NULL COMMENT '图书ID',
    `borrow_date` DATE NOT NULL COMMENT '借阅日期',
    `due_date` DATE NOT NULL COMMENT '应还日期',
    `return_date` DATE COMMENT '实际还书日期',
    `status` VARCHAR(20) NOT NULL DEFAULT 'borrowed' COMMENT '状态：borrowed-借阅中，returned-已归还，overdue-已逾期，reserved-预约中，available-可借阅',
    `notify_time` TIMESTAMP NULL COMMENT '通知时间（预约变为可借阅时的时间）',
    `fine_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '罚款金额',
    `fine_paid` TINYINT DEFAULT 0 COMMENT '罚款是否已缴：1-已缴，0-未缴',
    `remark` VARCHAR(500) COMMENT '备注',
    `create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_book_id` (`book_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_borrow_date` (`borrow_date`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE RESTRICT,
    FOREIGN KEY (`book_id`) REFERENCES `book`(`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借阅记录表';

-- 初始化管理员账号 (密码: admin123，使用 BCrypt 加密)
INSERT INTO `user` (`username`, `password`, `name`, `email`, `phone`, `role`, `status`) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '系统管理员', 'admin@library.com', '13800138000', 'admin', 1);

-- 初始化测试读者账号 (密码: reader123)
INSERT INTO `user` (`username`, `password`, `name`, `email`, `phone`, `role`, `status`) VALUES
('reader1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '张三', 'zhangsan@example.com', '13800138001', 'reader', 1),
('reader2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '李四', 'lisi@example.com', '13800138002', 'reader', 1);

-- 初始化图书分类
INSERT INTO `category` (`name`, `description`, `parent_id`, `sort_order`) VALUES
('文学小说', '包含各类文学作品、小说等', 0, 1),
('科技计算机', '计算机科学、技术相关书籍', 0, 2),
('历史人文', '历史、哲学、人文社科类书籍', 0, 3),
('经济管理', '经济学、管理学相关书籍', 0, 4),
('教育学习', '教育、学习参考类书籍', 0, 5);

-- 初始化测试图书数据
INSERT INTO `book` (`title`, `author`, `isbn`, `publisher`, `publish_date`, `category_id`, `description`, `total_quantity`, `available_quantity`, `location`, `status`) VALUES
('三国演义', '罗贯中', '978-7-02-000220-7', '人民文学出版社', '1990-01-01', 1, '中国古典四大名著之一，讲述了东汉末年到西晋初年之间近百年的历史风云。', 10, 8, 'A区01架', 1),
('红楼梦', '曹雪芹', '978-7-02-000220-8', '人民文学出版社', '1990-01-01', 1, '中国古典四大名著之首，以贾宝玉、林黛玉、薛宝钗的爱情婚姻悲剧为主线。', 10, 10, 'A区01架', 1),
('Java编程思想', 'Bruce Eckel', '978-7-111-21382-6', '机械工业出版社', '2007-06-01', 2, 'Java学习经典著作，全面深入地介绍了Java语言的核心概念和特性。', 5, 3, 'B区02架', 1),
('深入理解计算机系统', 'Randal E.Bryant', '978-7-111-54493-7', '机械工业出版社', '2016-11-01', 2, '从程序员的视角全面理解计算机系统的运作原理。', 5, 5, 'B区02架', 1),
('人类简史', '尤瓦尔·赫拉利', '978-7-5086-5989-8', '中信出版社', '2017-02-01', 3, '从认知革命、农业革命到科学革命，讲述人类如何登上食物链顶端。', 8, 6, 'C区03架', 1);

-- 评论表
CREATE TABLE IF NOT EXISTS `review` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `book_id` BIGINT NOT NULL COMMENT '图书ID',
    `rating` INT NOT NULL COMMENT '评分：1-5星',
    `comment` TEXT COMMENT '评论内容',
    `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT '状态：pending-待审核，approved-已通过，rejected-已屏蔽',
    `create_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_book_id` (`book_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_create_time` (`create_time`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE RESTRICT,
    FOREIGN KEY (`book_id`) REFERENCES `book`(`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';
