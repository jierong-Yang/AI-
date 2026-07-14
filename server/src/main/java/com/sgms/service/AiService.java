package com.sgms.service;

import java.util.Map;

public interface AiService {
    reactor.core.publisher.Flux<String> streamAssistant(Map<String, Object> data);
}
