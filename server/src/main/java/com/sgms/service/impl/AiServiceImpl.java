package com.sgms.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sgms.service.AiService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiServiceImpl implements AiService {

    private ChatClient chatClient;

    @Value("${spring.ai.dashscope.api-key:}")
    private String apiKey;

    @Value("${sgms.ai.prompts.class-analysis-stream:}")
    private String classAnalysisStreamPrompt;

    @Value("${sgms.ai.prompts.class-analysis:}")
    private String classAnalysisPrompt;

    @Value("${sgms.ai.prompts.student-advice:}")
    private String studentAdvicePrompt;
    
    @Value("${sgms.ai.enabled:true}")
    private boolean aiEnabled;
    
    @Value("${sgms.ai.use-mock:false}")
    private boolean aiUseMock;
    
    @Value("${sgms.ai.max-input-length:4000}")
    private int maxInputLength;

    @Autowired
    public void setChatClientBuilder(ChatClient.Builder builder) {
        this.chatClient = builder.build();
        System.out.println("AI Service: ChatClient initialized: " + (this.chatClient != null));
    }
    
    @jakarta.annotation.PostConstruct
    public void init() {
        System.out.println("AI Service: API Key present: " + (apiKey != null && !apiKey.isEmpty() && !apiKey.contains("placeholder")));
        if (apiKey != null && apiKey.length() > 10) {
            System.out.println("AI Service: API Key prefix: " + apiKey.substring(0, 5) + "...");
        }
        
        // Self-test
        try {
            System.out.println("AI Service: Starting self-test...");
            String response = chatClient.prompt().user("Hello").call().content();
            System.out.println("AI Service: Self-test success! Response: " + response);
        } catch (Exception e) {
            System.err.println("AI Service: Self-test FAILED!");
            e.printStackTrace();
        }
    }

    @Override
    public reactor.core.publisher.Flux<String> generateClassAnalysisStream(Map<String, Object> data) {
        String promptText = classAnalysisStreamPrompt;
        if (!aiEnabled) {
            return reactor.core.publisher.Flux.just("{\"text\":\"AI功能已关闭\"}");
        }
        if (aiUseMock) {
            return reactor.core.publisher.Flux.just("{\"text\":\"AI演示模式已启用\"}");
        }
        if (promptText == null || promptText.isBlank()) {
            return reactor.core.publisher.Flux.just("{\"text\":\"AI提示词未配置\"}");
        }

        try {
            String finalPrompt = buildPrompt(promptText, data);
            
            return chatClient.prompt()
                .user(finalPrompt)
                .stream()
                .content()
                .map(content -> {
                    try {
                        return new ObjectMapper().writeValueAsString(Map.of("text", content));
                    } catch (Exception e) {
                        return "{\"text\":\"\"}";
                    }
                });
        } catch (Exception e) {
            e.printStackTrace();
            return reactor.core.publisher.Flux.just("{\"text\":\"生成报告时发生错误: " + e.getMessage() + "\"}");
        }
    }

    @Override
    public Map<String, Object> generateClassAnalysis(Map<String, Object> data) {
        String promptText = classAnalysisPrompt;
        if (!aiEnabled) {
            throw new RuntimeException("AI功能已关闭");
        }
        if (aiUseMock) {
            return getMockClassAnalysis();
        }
        if (promptText == null || promptText.isBlank()) {
            throw new RuntimeException("AI提示词未配置");
        }
            
        return callAi(promptText, data);
    }

    @Override
    public Map<String, Object> generateStudentAdvice(Map<String, Object> data) {
        String promptText = studentAdvicePrompt;
        if (!aiEnabled) {
            throw new RuntimeException("AI功能已关闭");
        }
        if (aiUseMock) {
            return getMockStudentAdvice();
        }
        if (promptText == null || promptText.isBlank()) {
            throw new RuntimeException("AI提示词未配置");
        }
            
        return callAi(promptText, data);
    }

    private Map<String, Object> callAi(String promptText, Map<String, Object> data) {
        System.out.println("AI Service: Calling AI with data: " + data);
        try {
            String finalPrompt = buildPrompt(promptText, data);
            
            String response = chatClient.prompt()
                .user(finalPrompt)
                .call()
                .content();
            
            System.out.println("AI Service: Response received: " + response);
            
            // Clean up markdown code blocks if present
            response = response.replace("```json", "").replace("```", "").trim();
            return new ObjectMapper().readValue(response, Map.class);
        } catch (Exception e) {
            System.err.println("AI Service Error Stack Trace:");
            e.printStackTrace();
            throw new RuntimeException("AI服务调用失败: " + e.getMessage());
        }
    }
    
    private String buildPrompt(String promptText, Map<String, Object> data) throws Exception {
        String json = new ObjectMapper().writeValueAsString(data);
        if (maxInputLength > 0 && json.length() > maxInputLength) {
            json = json.substring(0, maxInputLength);
        }
        return promptText.replace("{data}", json);
    }

    private Map<String, Object> getMockClassAnalysis() {
        Map<String, Object> mock = new HashMap<>();
        mock.put("analysis", "（演示模式）该班级整体成绩表现良好，平均分处于中上水平。方差较大说明学生之间存在一定差距，部分学生基础薄弱。");
        mock.put("key_findings", List.of("平均分超过历史水平", "及格率达到90%", "两极分化趋势明显"));
        mock.put("suggestions", List.of("建议开展优生带差生的小组学习活动", "加强基础知识的日常测验"));
        return mock;
    }
    
    private Map<String, Object> getMockStudentAdvice() {
        Map<String, Object> mock = new HashMap<>();
        mock.put("progress_analysis", "（演示模式）你的数学成绩有明显提升，说明最近的学习方法很有效。");
        mock.put("regression_analysis", "英语成绩略有下滑，可能是词汇量积累不足导致的。");
        mock.put("advices", List.of("每天坚持背诵30个英语单词", "整理数学错题本，每周复习一次", "保持目前的理科学习节奏"));
        mock.put("encouragement", "保持热爱，奔赴山海！你的努力终将获得回报。");
        return mock;
    }
}
