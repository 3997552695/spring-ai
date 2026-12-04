package com.hqyj.dashboard;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据看板聚合服务。
 *
 * <p>只读取老师提供的 customer / orders / sales 三张表，不创建、不修改任何表。
 * 所有金额、数量均来自数据库聚合结果，无写操作。</p>
 */
@Service
public class DashboardService {

    private static final int TOP_CUSTOMERS_LIMIT = 10;

    private final JdbcTemplate jdbcTemplate;

    public DashboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 一次返回看板所需的全部聚合数据，避免前端多次请求。
     */
    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary());
        result.put("salesTrend", salesTrend());
        result.put("categorySales", categorySales());
        result.put("ordersTrend", ordersTrend());
        result.put("paymentMethods", paymentMethods());
        result.put("customerGender", customerGender());
        result.put("customerAge", customerAge());
        result.put("topCustomers", topCustomers());
        return result;
    }

    /** 核心指标：销售总额、订单总数、销售件数、客户总数、平均客单价。 */
    private Map<String, Object> summary() {
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT COALESCE(SUM(total_sales), 0)          AS total_sales,
                       COALESCE(SUM(total_orders), 0)         AS total_orders,
                       COALESCE(SUM(total_quantity_sold), 0)  AS total_quantity
                FROM sales
                """);

        double totalSales = doubleOf(row.get("total_sales"));
        long totalOrders = longOf(row.get("total_orders"));
        Long customerCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer", Long.class);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalSales", round2(totalSales));
        summary.put("totalOrders", totalOrders);
        summary.put("totalQuantitySold", longOf(row.get("total_quantity")));
        summary.put("totalCustomers", customerCount == null ? 0L : customerCount);
        summary.put("averageOrderValue",
                totalOrders == 0 ? 0.0 : round2(totalSales / totalOrders));
        return summary;
    }

    /** 月度销售趋势：sales 表按 year 汇总（year 为 2023-01 这类文本）。 */
    private List<Map<String, Object>> salesTrend() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT `year`                        AS month,
                       SUM(total_sales)              AS sales,
                       SUM(total_orders)             AS orders,
                       SUM(total_quantity_sold)      AS quantity
                FROM sales
                GROUP BY `year`
                ORDER BY `year`
                """);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", String.valueOf(row.get("month")));
            item.put("sales", round2(doubleOf(row.get("sales"))));
            item.put("orders", longOf(row.get("orders")));
            item.put("quantity", longOf(row.get("quantity")));
            result.add(item);
        }
        return result;
    }

    /** 各品类销售额，按销售额从高到低。 */
    private List<Map<String, Object>> categorySales() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT category,
                       SUM(total_sales)  AS sales,
                       SUM(total_orders) AS orders
                FROM sales
                GROUP BY category
                ORDER BY sales DESC
                """);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("category", String.valueOf(row.get("category")));
            item.put("sales", round2(doubleOf(row.get("sales"))));
            item.put("orders", longOf(row.get("orders")));
            result.add(item);
        }
        return result;
    }

    /** 订单月度趋势：order_date 是 YYYY-MM-DD 文本，截取前 7 位按月分组。 */
    private List<Map<String, Object>> ordersTrend() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT SUBSTRING(order_date, 1, 7)     AS month,
                       COUNT(*)                        AS orders,
                       COALESCE(SUM(total_amount), 0)  AS amount
                FROM orders
                WHERE order_date IS NOT NULL AND order_date <> ''
                GROUP BY SUBSTRING(order_date, 1, 7)
                ORDER BY month
                """);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", String.valueOf(row.get("month")));
            item.put("orders", longOf(row.get("orders")));
            item.put("amount", round2(doubleOf(row.get("amount"))));
            result.add(item);
        }
        return result;
    }

    /** 支付方式分布。 */
    private List<Map<String, Object>> paymentMethods() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT payment_method                      AS method,
                       COUNT(*)                            AS orders,
                       COALESCE(SUM(total_amount), 0)      AS amount
                FROM orders
                GROUP BY payment_method
                ORDER BY orders DESC
                """);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("method", String.valueOf(row.get("method")));
            item.put("orders", longOf(row.get("orders")));
            item.put("amount", round2(doubleOf(row.get("amount"))));
            result.add(item);
        }
        return result;
    }

    /** 客户性别分布。 */
    private List<Map<String, Object>> customerGender() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT gender,
                       COUNT(*) AS count
                FROM customer
                GROUP BY gender
                ORDER BY count DESC
                """);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("gender", String.valueOf(row.get("gender")));
            item.put("count", longOf(row.get("count")));
            result.add(item);
        }
        return result;
    }

    /** 客户年龄分布，按年龄段排序。 */
    private List<Map<String, Object>> customerAge() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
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
                ORDER BY FIELD(age_range, '25岁以下', '25-34岁', '35-44岁', '45岁及以上', '未知')
                """);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("range", String.valueOf(row.get("age_range")));
            item.put("count", longOf(row.get("count")));
            result.add(item);
        }
        return result;
    }

    /** 累计消费最高的前 10 位客户。 */
    private List<Map<String, Object>> topCustomers() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT user_id, username, total_spent, order_count
                FROM customer
                ORDER BY total_spent DESC
                LIMIT ?
                """, TOP_CUSTOMERS_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("userId", longOf(row.get("user_id")));
            item.put("username", String.valueOf(row.get("username")));
            item.put("totalSpent", round2(doubleOf(row.get("total_spent"))));
            item.put("orderCount", longOf(row.get("order_count")));
            result.add(item);
        }
        return result;
    }

    private static long longOf(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static double doubleOf(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
