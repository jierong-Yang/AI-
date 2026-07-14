package com.sgms.service.impl.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgms.mapper.AiMemoryMapper;
import com.sgms.pojo.AiMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AiMemoryService {
    private static final int MEMORY_LIMIT = 100;
    private static final int MEMORY_CONTEXT_LIMIT = 20;

    @Autowired
    private AiMemoryMapper aiMemoryMapper;

    public void saveMemory(Long userId, String role, String type, String content) {
        if (userId == null || content == null || content.isBlank()) {
            return;
        }
        AiMemory memory = new AiMemory();
        memory.setUserId(userId);
        memory.setRole(role);
        memory.setType(type);
        memory.setContent(content);
        memory.setCreateTime(LocalDateTime.now());
        aiMemoryMapper.insert(memory);
        trimMemory(userId);
    }

    public String buildMemoryContext(Long userId) {
        if (userId == null) {
            return "";
        }
        LambdaQueryWrapper<AiMemory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiMemory::getUserId, userId)
            .orderByDesc(AiMemory::getId)
            .last("limit " + MEMORY_CONTEXT_LIMIT);
        List<AiMemory> list = aiMemoryMapper.selectList(wrapper);
        if (list.isEmpty()) {
            return "";
        }
        List<AiMemory> ordered = new ArrayList<>(list);
        java.util.Collections.reverse(ordered);
        StringBuilder sb = new StringBuilder();
        for (AiMemory memory : ordered) {
            sb.append("[").append(memory.getType()).append("] ").append(memory.getContent()).append("\n");
        }
        return sb.toString().trim();
    }

    private void trimMemory(Long userId) {
        LambdaQueryWrapper<AiMemory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiMemory::getUserId, userId)
            .orderByDesc(AiMemory::getId)
            .last("limit " + (MEMORY_LIMIT + 1));
        List<AiMemory> list = aiMemoryMapper.selectList(wrapper);
        if (list.size() <= MEMORY_LIMIT) {
            return;
        }
        List<Long> ids = list.subList(MEMORY_LIMIT, list.size()).stream().map(AiMemory::getId).toList();
        if (!ids.isEmpty()) {
            aiMemoryMapper.deleteBatchIds(ids);
        }
    }
}
