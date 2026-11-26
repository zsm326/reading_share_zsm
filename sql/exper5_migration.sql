-- ============================================================
-- 实验五：书单表增加审计字段（最后修改人 / 最后修改时间）
-- 目标库：reading_share    数据库：MySQL 8.0
-- 执行方式：mysql -uroot -p123456 reading_share < sql/exper5_migration.sql
-- ============================================================

ALTER TABLE `book_list`
    ADD COLUMN `modify_by`   INT      DEFAULT NULL COMMENT '最后修改人id（取自登录会话，不接受表单传值）' AFTER `is_public`,
    ADD COLUMN `modify_time` DATETIME DEFAULT NULL COMMENT '最后修改时间' AFTER `modify_by`;

-- 校验：字段是否落库
SHOW COLUMNS FROM `book_list`;
