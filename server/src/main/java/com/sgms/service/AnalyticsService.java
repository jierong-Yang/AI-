package com.sgms.service;

import com.sgms.common.Result;
import java.util.Map;

public interface AnalyticsService {
    Result getKpiOverview(Map<String, Object> claims);
    Result getGradeDistribution(Long courseId, String className);
    Result getGradeTrend(String className, Long courseId, Integer days);
    Result getRanking(Long courseId, String className, Integer topN);
    Result getCompare(String classNames, Long courseId);
}
