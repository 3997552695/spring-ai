-- 智能办公 Agent 演示数据库（仅课程演示使用）
CREATE DATABASE IF NOT EXISTS agent_08_03
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE agent_08_03;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS sales;
DROP TABLE IF EXISTS customer_behavior;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS customer;
DROP TABLE IF EXISTS user_info;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE user_info (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(50) NOT NULL COMMENT '用户名',
    department  VARCHAR(50) COMMENT '部门',
    position    VARCHAR(50) COMMENT '职位',
    phone       VARCHAR(20) COMMENT '手机号',
    email       VARCHAR(100) COMMENT '邮箱',
    hire_date   DATE COMMENT '入职日期',
    salary      DECIMAL(10, 2) COMMENT '月薪',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) COMMENT '员工信息表';

CREATE TABLE customer (
    id            INT PRIMARY KEY AUTO_INCREMENT COMMENT '客户ID',
    customer_name VARCHAR(50) NOT NULL COMMENT '客户姓名',
    gender        VARCHAR(10) COMMENT '性别',
    age           INT COMMENT '年龄',
    phone         VARCHAR(20) COMMENT '手机号',
    email         VARCHAR(100) COMMENT '邮箱',
    city          VARCHAR(50) COMMENT '城市',
    register_time DATETIME COMMENT '注册时间'
) COMMENT '客户表';

CREATE TABLE products (
    id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '产品ID',
    product_name VARCHAR(100) NOT NULL COMMENT '产品名称',
    category     VARCHAR(50) COMMENT '产品类别',
    price        DECIMAL(10, 2) COMMENT '单价',
    stock        INT COMMENT '库存',
    create_time  DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) COMMENT '产品表';

CREATE TABLE orders (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '订单ID',
    customer_id INT COMMENT '客户ID',
    product_id  INT COMMENT '产品ID',
    quantity    INT COMMENT '数量',
    amount      DECIMAL(10, 2) COMMENT '订单金额',
    order_time  DATETIME COMMENT '下单时间',
    status      VARCHAR(20) COMMENT '订单状态',
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_orders_product FOREIGN KEY (product_id) REFERENCES products (id)
) COMMENT '订单表';

CREATE TABLE customer_behavior (
    id            INT PRIMARY KEY AUTO_INCREMENT COMMENT '行为ID',
    customer_id   INT COMMENT '客户ID',
    behavior_type VARCHAR(20) COMMENT '行为类型：浏览/搜索/加购/下单/咨询',
    behavior_time DATETIME COMMENT '行为时间',
    remark        VARCHAR(200) COMMENT '备注',
    CONSTRAINT fk_behavior_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
) COMMENT '客户行为表';

CREATE TABLE sales (
    id         INT PRIMARY KEY AUTO_INCREMENT COMMENT '销售ID',
    product_id INT COMMENT '产品ID',
    quantity   INT COMMENT '销售数量',
    amount     DECIMAL(10, 2) COMMENT '销售金额',
    sale_date  DATE COMMENT '销售日期',
    region     VARCHAR(50) COMMENT '销售区域',
    CONSTRAINT fk_sales_product FOREIGN KEY (product_id) REFERENCES products (id)
) COMMENT '销售表';

INSERT INTO user_info (id, username, department, position, phone, email, hire_date, salary) VALUES
(1, '张伟', '技术部', 'Java工程师', '13800000001', 'zhangwei@example.com', '2021-03-15', 15000.00),
(2, '李娜', '市场部', '市场专员', '13800000002', 'lina@example.com', '2022-06-01', 9000.00),
(3, '王强', '销售部', '销售经理', '13800000003', 'wangqiang@example.com', '2020-09-10', 18000.00),
(4, '赵敏', '财务部', '会计', '13800000004', 'zhaomin@example.com', '2023-01-05', 10000.00),
(5, '刘洋', '人事部', 'HR专员', '13800000005', 'liuyang@example.com', '2022-11-20', 8500.00),
(6, '陈晨', '技术部', '架构师', '13800000006', 'chenchen@example.com', '2019-07-01', 25000.00);

INSERT INTO customer (id, customer_name, gender, age, phone, email, city, register_time) VALUES
(1, '林晓', '女', 28, '13900000001', 'linxiao@example.com', '成都', '2025-01-12 10:20:00'),
(2, '周杰', '男', 32, '13900000002', 'zhoujie@example.com', '重庆', '2025-02-03 14:05:00'),
(3, '吴倩', '女', 26, '13900000003', 'wuqian@example.com', '北京', '2025-03-18 09:30:00'),
(4, '郑浩', '男', 35, '13900000004', 'zhenghao@example.com', '上海', '2025-04-22 16:45:00'),
(5, '孙丽', '女', 30, '13900000005', 'sunli@example.com', '广州', '2025-05-09 11:10:00'),
(6, '马超', '男', 27, '13900000006', 'machao@example.com', '深圳', '2025-06-14 13:25:00'),
(7, '胡静', '女', 33, '13900000007', 'hujing@example.com', '杭州', '2025-07-21 15:40:00'),
(8, '高鹏', '男', 29, '13900000008', 'gaopeng@example.com', '武汉', '2025-08-30 10:55:00');

INSERT INTO products (id, product_name, category, price, stock) VALUES
(1, '笔记本电脑', '电子产品', 6999.00, 50),
(2, '无线鼠标', '电子产品', 129.00, 200),
(3, '机械键盘', '电子产品', 399.00, 150),
(4, '人体工学办公椅', '办公家具', 899.00, 80),
(5, '实木办公桌', '办公家具', 1599.00, 40),
(6, '护眼台灯', '办公用品', 199.00, 300),
(7, 'A4打印纸', '办公用品', 39.90, 500),
(8, '保温杯', '生活用品', 89.00, 260);

INSERT INTO orders (id, customer_id, product_id, quantity, amount, order_time, status) VALUES
(1, 1, 1, 2, 13998.00, '2026-11-02 10:12:00', '已完成'),
(2, 2, 6, 3, 597.00, '2026-11-03 11:20:00', '已完成'),
(3, 3, 4, 2, 1798.00, '2026-11-05 09:05:00', '已发货'),
(4, 4, 2, 5, 645.00, '2026-11-06 14:30:00', '已完成'),
(5, 5, 5, 1, 1599.00, '2026-11-08 16:10:00', '已支付'),
(6, 6, 3, 2, 798.00, '2026-11-09 10:45:00', '已完成'),
(7, 7, 7, 10, 399.00, '2026-11-11 13:15:00', '已发货'),
(8, 8, 8, 4, 356.00, '2026-11-12 15:50:00', '已完成'),
(9, 1, 6, 2, 398.00, '2026-11-15 09:40:00', '已完成'),
(10, 3, 2, 3, 387.00, '2026-11-18 11:05:00', '已支付'),
(11, 5, 1, 1, 6999.00, '2026-11-20 14:20:00', '已完成'),
(12, 2, 4, 1, 899.00, '2026-11-22 10:00:00', '已发货');

INSERT INTO customer_behavior (id, customer_id, behavior_type, behavior_time, remark) VALUES
(1, 1, '浏览', '2026-11-01 09:12:00', '浏览笔记本电脑详情页'),
(2, 2, '搜索', '2026-11-02 10:30:00', '搜索护眼台灯'),
(3, 3, '加购', '2026-11-04 15:20:00', '加入购物车：人体工学办公椅'),
(4, 4, '咨询', '2026-11-05 11:45:00', '咨询无线鼠标批量采购'),
(5, 5, '浏览', '2026-11-07 14:10:00', '浏览实木办公桌'),
(6, 6, '下单', '2026-11-09 10:50:00', '下单机械键盘'),
(7, 7, '搜索', '2026-11-10 09:25:00', '搜索打印纸'),
(8, 8, '加购', '2026-11-11 16:35:00', '加入购物车：保温杯'),
(9, 1, '下单', '2026-11-15 09:35:00', '复购护眼台灯'),
(10, 3, '浏览', '2026-11-17 13:05:00', '浏览无线鼠标'),
(11, 5, '下单', '2026-11-20 14:15:00', '下单笔记本电脑'),
(12, 2, '咨询', '2026-11-21 10:20:00', '咨询办公椅配送时间');

INSERT INTO sales (id, product_id, quantity, amount, sale_date, region) VALUES
(1, 1, 3, 20997.00, '2026-11-01', '华东'),
(2, 2, 10, 1290.00, '2026-11-02', '华北'),
(3, 3, 5, 1995.00, '2026-11-03', '华南'),
(4, 4, 4, 3596.00, '2026-11-05', '西南'),
(5, 5, 2, 3198.00, '2026-11-06', '华东'),
(6, 6, 8, 1592.00, '2026-11-08', '华中'),
(7, 7, 30, 1197.00, '2026-11-10', '华北'),
(8, 8, 12, 1068.00, '2026-11-12', '华南'),
(9, 1, 2, 13998.00, '2026-11-15', '西南'),
(10, 4, 3, 2697.00, '2026-11-18', '华东'),
(11, 6, 6, 1194.00, '2026-11-20', '华中'),
(12, 3, 4, 1596.00, '2026-11-22', '华北');