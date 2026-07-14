package com.sgms.controller;

import com.sgms.annotation.RateLimiter;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.service.AiService;
import com.sgms.service.impl.ai.AiKnowledgeService;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    @Autowired
    private AiKnowledgeService aiKnowledgeService;

    @RateLimiter(time = 60, count = 20)
    @PostMapping(value = "/assistant/stream", produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    public reactor.core.publisher.Flux<String> assistantStream(@RequestBody Map<String, Object> data) {
        return aiService.streamAssistant(data);
    }

    @PostMapping("/knowledge/seed-default")
    public Result seedDefaultKnowledge(@RequestParam(required = false) Integer count,
                                       @RequestParam(defaultValue = "true") Boolean clear) {
        requireAdmin();
        if (Boolean.TRUE.equals(clear)) {
            aiKnowledgeService.clearKnowledge();
        }
        int inserted = aiKnowledgeService.seedDefaultKnowledge(count);
        return Result.success(Map.of("inserted", inserted));
    }

    private void requireAdmin() {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims == null || !RoleEnum.ADMIN.name().equals(String.valueOf(claims.get("role")))) {
            throw new RuntimeException("无权操作");
        }
    }
}
