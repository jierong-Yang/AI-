package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.service.AnalyticsService;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/analytics")
public class AnalyticsController {

    @Autowired
    private AnalyticsService analyticsService;

    @GetMapping("/kpi")
    public Result kpiOverview() {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        return analyticsService.getKpiOverview(claims);
    }

    @GetMapping("/grades/distribution")
    public Result distribution(@RequestParam(required = false) Long courseId,
                               @RequestParam(required = false) String className) {
        return analyticsService.getGradeDistribution(courseId, className);
    }

    @GetMapping("/grades/trend")
    public Result trend(@RequestParam(required = false) String className,
                        @RequestParam(required = false) Long courseId,
                        @RequestParam(required = false, defaultValue = "180") Integer days) {
        return analyticsService.getGradeTrend(className, courseId, days);
    }

    @GetMapping("/grades/ranking")
    public Result ranking(@RequestParam Long courseId,
                          @RequestParam(required = false) String className,
                          @RequestParam(required = false, defaultValue = "20") Integer topN) {
        return analyticsService.getRanking(courseId, className, topN);
    }

    @GetMapping("/grades/compare")
    public Result compare(@RequestParam String classNames,
                          @RequestParam Long courseId) {
        return analyticsService.getCompare(classNames, courseId);
    }
}
