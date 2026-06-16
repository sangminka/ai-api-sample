package com.qtai.sample.external.llm.dto;

// llm 응답 중 content 만 저장하는 dto
public record LlmCompletionResponse(String content) {
}
