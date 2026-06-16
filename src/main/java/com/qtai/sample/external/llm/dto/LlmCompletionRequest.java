package com.qtai.sample.external.llm.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

// 클라이언트가 llm 서버에 요청하는 DTO
// 질문은 반드시 있어야 한다.
// 답변 최대 길이는 1 이상 8192 이하만 허용한다.
// 답변 랜덤성은 0.0 이상 2.0 이하만 허용한다.
public record LlmCompletionRequest(
		@NotBlank String prompt,
		@Positive @Max(8192) Integer maxTokens,
		@DecimalMin("0.0") @DecimalMax("2.0") Double temperature) {

	// 사용자가 maxTokens를 안 보내면 512로 처리한다.
	// 사용자가 temperature를 안 보내면 0.2로 처리한다.
	// temperature는 낮을수록 램덤성이 낮다.
	public LlmCompletionRequest {
		if (maxTokens == null) {
			maxTokens = 512;
		}
		if (temperature == null) {
			temperature = 0.2;
		}
	}
}
