-- =============================================================
-- 数据看板模块（成员 B）— 只读校验脚本
-- 数据库：agent_08_03
--
-- 本模块只读取老师提供的 customer / orders / sales 三张表，
-- 不新增、不修改、不删除任何表结构与数据。
-- 本文件的 SQL 用于开发前确认字段和接口聚合结果，
-- 不参与应用启动，也不需要重复执行建表。
-- =============================================================

USE agent_08_03;

-- 1. 确认字段（接口只使用下列字段）
DESC customer;
DESC orders;
DESC sales;

-- 2. KPI：销售总额 / 订单总数 / 销售件数 / 客户总数 / 平均客单价
SELECT COALESCE(SUM(total_sales), 0)         AS total_sales,
       COALESCE(SUM(total_orders), 0)        AS total_orders,
       COALESCE(SUM(total_quantity_sold), 0) AS total_quantity,
       (SELECT COUNT(*) FROM customer)       AS total_customers,
       CASE
           WHEN SUM(total_orders) = 0 THEN 0
           ELSE ROUND(SUM(total_sales) / SUM(total_orders), 2)
       END                                   AS average_order_value
FROM sales;

-- 3. 月度销售趋势（对应 /dashboard/overview 的 salesTrend）
SELECT `year`                   AS month,
       SUM(total_sales)         AS sales,
       SUM(total_orders)        AS orders,
       SUM(total_quantity_sold) AS quantity
FROM sales
GROUP BY `year`
ORDER BY `year`;

-- 4. 品类销售额（对应 categorySales）
SELECT category,
       SUM(total_sales)  AS sales,
       SUM(total_orders) AS orders
FROM sales
GROUP BY category
ORDER BY sales DESC;

-- 5. 订单月度趋势（对应 ordersTrend）
SELECT SUBSTRING(order_date, 1, 7)    AS month,
       COUNT(*)                       AS orders,
       COALESCE(SUM(total_amount), 0) AS amount
FROM orders
WHERE order_date IS NOT NULL AND order_date <> ''
GROUP BY SUBSTRING(order_date, 1, 7)
ORDER BY month;

-- 6. 支付方式分布（对应 paymentMethods）
SELECT payment_method                 AS method,
       COUNT(*)                       AS orders,
       COALESCE(SUM(total_amount), 0) AS amount
FROM orders
GROUP BY payment_method
ORDER BY orders DESC;

-- 7. 客户性别分布（对应 customerGender）
SELECT gender,
       COUNT(*) AS count
FROM customer
GROUP BY gender
ORDER BY count DESC;

-- 8. 客户年龄分布（对应 customerAge）
SELECT CASE
           WHEN age IS NULL THEN '未知'
           WHEN age < 25    THEN '25岁以下'
           WHEN age < 35    THEN '25-34岁'
           WHEN age < 45    THEN '35-44岁'
           ELSE '45岁及以上'
       END      AS age_range,
       COUNT(*) AS count
FROM customer
GROUP BY age_range
ORDER BY FIELD(age_range, '25岁以下', '25-34岁', '35-44岁', '45岁及以上', '未知');

-- 9. 消费 Top 10 客户（对应 topCustomers）
SELECT user_id, username, total_spent, order_count
FROM customer
ORDER BY total_spent DESC
LIMIT 10;
