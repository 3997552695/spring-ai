-- 模块 A：待办 / 日程
-- 执行方式：mysql -uroot -p < db/modules/todo.sql
-- 依赖 db/init.sql 中已创建 agent_08_03 库和 app_user 表。

USE agent_08_03;

CREATE TABLE IF NOT EXISTS todo_item (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL COMMENT 'app_user.id',
    title       VARCHAR(200) NOT NULL COMMENT '待办标题',
    description VARCHAR(2000) NULL COMMENT '详细描述',
    due_date    DATETIME     NULL COMMENT '截止时间',
    completed   TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0 未完成，1 已完成',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_todo_item_user_status (user_id, completed, due_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '待办/日程表';
