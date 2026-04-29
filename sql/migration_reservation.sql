-- 图书馆管理系统数据库迁移脚本
-- 添加预约功能相关的字段和状态

-- 添加 notify_time 字段到 borrow_record 表
-- 注意：如果表已存在，需要单独执行此语句
-- ALTER TABLE `borrow_record` ADD COLUMN `notify_time` TIMESTAMP NULL COMMENT '通知时间（预约变为可借阅时的时间）' AFTER `status`;

-- 测试数据准备：将某本书的库存设为0，以便测试预约功能
-- 例如：将 '深入理解计算机系统' 的库存设为0
-- UPDATE `book` SET `available_quantity` = 0 WHERE `title` = '深入理解计算机系统';

-- 测试用例：
-- 1. 用 reader1 登录，预约一本库存为0的书
-- 2. 用 admin 登录，查看预约队列
-- 3. admin 归还一本相同的书（模拟还书流程）
-- 4. reader1 在"我的预约"中查看是否收到可借通知（状态变为 available，notify_time 被设置）
