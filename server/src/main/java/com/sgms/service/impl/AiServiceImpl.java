package com.sgms.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sgms.ai.AiPrompts;
import com.sgms.service.AiService;
import com.sgms.service.impl.ai.AiKnowledgeService;
import com.sgms.service.impl.ai.AiMemoryService;
import com.sgms.service.impl.ai.AiToolExecutor;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiServiceImpl implements AiService {
    private ChatClient chatClient;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AiMemoryService aiMemoryService;

    @Autowired
    private AiKnowledgeService aiKnowledgeService;

    @Autowired
    private AiToolExecutor aiToolExecutor;

    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;

    @Value("${sgms.ai.enabled:true}")
    private boolean aiEnabled;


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
        aiKnowledgeService.seedKnowledgeIfEmpty();
    }

    @Override
    public reactor.core.publisher.Flux<String> streamAssistant(Map<String, Object> data) {
        if (!aiEnabled) {
            return reactor.core.publisher.Flux.just("{\"type\":\"error\",\"content\":\"AI功能已关闭\"}");
        }

        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        String role = claims != null ? String.valueOf(claims.get("role")) : "UNKNOWN";
        Long userId = claims != null && claims.get("id") != null ? Long.valueOf(claims.get("id").toString()) : null;
        String question = data != null && data.get("question") != null ? data.get("question").toString() : "";

        if (question.isBlank()) {
            return reactor.core.publisher.Flux.just("{\"type\":\"error\",\"content\":\"问题不能为空\"}");
        }

        return reactor.core.publisher.Flux.defer(() -> {
            try {
                if (claims != null) {
                    ThreadLocalUtil.set(claims);
                }

                aiMemoryService.saveMemory(userId, role, "user", question);
                String memoryContext = aiMemoryService.buildMemoryContext(userId);
                String ragContext = aiKnowledgeService.buildRagContext(question);

                reactor.core.publisher.Flux<String> thinkingFlux = reactor.core.publisher.Flux.just(
                    "{\"type\":\"thinking\",\"content\":\"正在分析意图...\"}");

                String plannerResponse;
                try {
                    plannerResponse = chatClient.prompt()
                        .system(AiPrompts.plannerSystemPrompt())
                        .user(buildPlannerUserPrompt(question, role, claims, memoryContext, ragContext))
                        .call()
                        .content();
                } catch (Exception e) {
                    return reactor.core.publisher.Flux.just(
                        "{\"type\":\"error\",\"content\":\"AI服务不可用: " + escapeJson(e.getMessage()) + "\"}");
                }

                Map<String, Object> plan = parseJson(plannerResponse);

                if (plan != null && "tool_call".equals(plan.get("type"))) {
                    List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) plan.get("tool_calls");
                    if (toolCalls != null && !toolCalls.isEmpty()) {
                        List<Map<String, Object>> toolResults = new ArrayList<>();
                        for (Map<String, Object> call : toolCalls) {
                            String name = call.get("name") == null ? "" : call.get("name").toString();
                            Map<String, Object> args = call.get("args") instanceof Map ? (Map<String, Object>) call.get("args") : new HashMap<>();
                            Object result;
                            try {
                                result = aiToolExecutor.normalizeToolResult(aiToolExecutor.executeTool(name, args, claims));
                            } catch (Exception ex) {
                                result = Map.of("error", ex.getMessage() == null ? "工具执行失败" : ex.getMessage());
                            }
                            Map<String, Object> tr = new HashMap<>();
                            tr.put("name", name);
                            tr.put("result", result);
                            toolResults.add(tr);
                        }

                        String toolStartJson;
                        String toolEndJson;
                        try {
                            toolStartJson = "{\"type\":\"tool_start\",\"tool_calls\":" + objectMapper.writeValueAsString(toolCalls) + "}";
                            toolEndJson = "{\"type\":\"tool_end\",\"results\":" + objectMapper.writeValueAsString(toolResults) + "}";
                        } catch (Exception ex) {
                            toolStartJson = "{\"type\":\"tool_start\",\"tool_calls\":[]}";
                            toolEndJson = "{\"type\":\"tool_end\",\"results\":[]}";
                        }

                        reactor.core.publisher.Flux<String> toolStartFlux = reactor.core.publisher.Flux.just(toolStartJson);
                        reactor.core.publisher.Flux<String> toolEndFlux = reactor.core.publisher.Flux.just(toolEndJson);

                        StringBuilder fullAnswer = new StringBuilder();
                        reactor.core.publisher.Flux<String> answerFlux = chatClient.prompt()
                            .system(AiPrompts.finalSystemPrompt())
                            .user(buildFinalUserPrompt(question, role, toolResults, memoryContext, ragContext))
                            .stream()
                            .content()
                            .map(chunk -> {
                                fullAnswer.append(chunk);
                                try {
                                    Map<String, String> m = new HashMap<>();
                                    m.put("type", "answer");
                                    m.put("content", chunk);
                                    return objectMapper.writeValueAsString(m);
                                } catch (Exception e) {
                                    return "{\"type\":\"answer\",\"content\":\"\"}";
                                }
                            });

                        return reactor.core.publisher.Flux.concat(
                            thinkingFlux, toolStartFlux, toolEndFlux, answerFlux
                        ).doFinally(signal -> {
                            aiMemoryService.saveMemory(userId, role, "assistant", fullAnswer.toString());
                            ThreadLocalUtil.remove();
                        });
                    }
                }

                // Simple answer (no tool calls)
                String answer = plan != null && plan.get("answer") != null
                    ? String.valueOf(plan.get("answer"))
                    : plannerResponse;
                aiMemoryService.saveMemory(userId, role, "assistant", answer);
                ThreadLocalUtil.remove();
                try {
                    Map<String, String> m = new HashMap<>();
                    m.put("type", "answer");
                    m.put("content", answer);
                    return reactor.core.publisher.Flux.concat(thinkingFlux,
                        reactor.core.publisher.Flux.just(objectMapper.writeValueAsString(m)));
                } catch (Exception e) {
                    return thinkingFlux;
                }
            } catch (Exception e) {
                ThreadLocalUtil.remove();
                return reactor.core.publisher.Flux.just(
                    "{\"type\":\"error\",\"content\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private Map<String, Object> parseJson(String text) {
        if (text == null) return null;
        String cleaned = text.trim();
        if (cleaned.startsWith("```")) {
            int firstLine = cleaned.indexOf("\n");
            if (firstLine > -1) {
                cleaned = cleaned.substring(firstLine + 1);
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
            cleaned = cleaned.trim();
        }
        try {
            return objectMapper.readValue(cleaned, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    private String buildPlannerUserPrompt(String question, String role, Map<String, Object> claims, String memoryContext, String ragContext) {
        Map<String, Object> userInfo = new HashMap<>();
        if (claims != null) {
            userInfo.put("role", claims.get("role"));
            userInfo.put("name", claims.get("name"));
            userInfo.put("id", claims.get("id"));
        } else {
            userInfo.put("role", role);
        }
        try {
            String json = objectMapper.writeValueAsString(userInfo);
            return "用户问题: " + question + "\n用户信息: " + escapeTemplate(json) + "\n记忆: " + escapeTemplate(memoryContext) + "\n检索资料: " + escapeTemplate(ragContext);
        } catch (Exception e) {
            return "用户问题: " + question + "\n用户信息: " + escapeTemplate(String.valueOf(userInfo)) + "\n记忆: " + escapeTemplate(memoryContext) + "\n检索资料: " + escapeTemplate(ragContext);
        }
    }

    private String buildFinalUserPrompt(String question, String role, List<Map<String, Object>> toolResults, String memoryContext, String ragContext) {
        try {
            String json = objectMapper.writeValueAsString(toolResults);
            return "用户问题: " + question + "\n用户角色: " + role + "\n工具结果: " + escapeTemplate(json) + "\n记忆: " + escapeTemplate(memoryContext) + "\n检索资料: " + escapeTemplate(ragContext);
        } catch (Exception e) {
            return "用户问题: " + question + "\n用户角色: " + role + "\n工具结果: " + escapeTemplate(String.valueOf(toolResults)) + "\n记忆: " + escapeTemplate(memoryContext) + "\n检索资料: " + escapeTemplate(ragContext);
        }
    }

    private String escapeTemplate(String value) {
        if (value == null) return "";
        return value.replace("{", "\\{").replace("}", "\\}");
    }
}
