package com.hqyj.dashboard;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 数据看板接口，统一前缀 /dashboard。
 *
 * <p>当前看板展示的是全量经营数据的只读聚合，不依赖某个登录用户，
 * 因此不读取 token；接口包含客户消费排行，请仅在内网/受信环境暴露。</p>
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 看板聚合数据：KPI、销售趋势、品类、订单、支付方式、客户画像、Top 客户。
     * GET /dashboard/overview
     */
    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return dashboardService.overview();
    }
}
