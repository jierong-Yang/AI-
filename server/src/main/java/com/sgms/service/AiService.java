package com.sgms.service;

import java.util.Map;

public interface AiService {
    Map<String, Object> generateClassAnalysis(Map<String, Object> data);
    
    /**
     * Generate class analysis report via streaming (Server-Sent Events)
     * @param data Class statistics data
     * @return Flux of string tokens
     */
    reactor.core.publisher.Flux<String> generateClassAnalysisStream(Map<String, Object> data);

    Map<String, Object> generateStudentAdvice(Map<String, Object> data);
}
