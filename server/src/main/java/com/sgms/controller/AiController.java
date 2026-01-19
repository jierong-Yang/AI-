package com.sgms.controller;

import com.sgms.annotation.RateLimiter;
import com.sgms.common.Result;
import com.sgms.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    @RateLimiter(time = 60, count = 20)
    @PostMapping("/class-analysis")
    public Result getClassAnalysis(@RequestBody Map<String, Object> data) {
        return Result.success(aiService.generateClassAnalysis(data));
    }
    
    @RateLimiter(time = 60, count = 20)
    @PostMapping(value = "/class-analysis/stream", produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    public reactor.core.publisher.Flux<String> getClassAnalysisStream(@RequestBody Map<String, Object> data) {
        return aiService.generateClassAnalysisStream(data);
    }

    @RateLimiter(time = 60, count = 20)
    @PostMapping("/student-advice")
    public Result getStudentAdvice(@RequestBody Map<String, Object> data) {
        return Result.success(aiService.generateStudentAdvice(data));
    }
}
