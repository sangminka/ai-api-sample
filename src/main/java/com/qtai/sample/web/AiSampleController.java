package com.qtai.sample.web;

import com.qtai.sample.external.llm.LlmClient;
import com.qtai.sample.external.llm.dto.LlmCompletionRequest;
import com.qtai.sample.external.llm.dto.LlmCompletionResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sample/ai")
// 이 클래스는 Spring IoC 컨테이너에 Controller Bean으로 등록됨
// 기본 주소는 http://localhost:8080/sample/ai
public class AiSampleController {

	// LlmClient 타입의 Bean을 보관하는 필드
	// 실제로는 LlmClient 구현체인 DeepSeekLlmClient가 들어옴
	private final LlmClient llmClient;

	// 생성자 주입 DI
	// Spring이 AiSampleController를 만들 때 LlmClient Bean을 찾아서 넣어줌
	public AiSampleController(LlmClient llmClient) {
		this.llmClient = llmClient;
	}

	// POST http://localhost:8080/sample/ai/complete 요청을 받음
	@PostMapping("/complete")
	public LlmCompletionResponse complete(@Valid @RequestBody LlmCompletionRequest request) {
		// 요청 DTO를 LLM 클라이언트에 넘기고, 응답 DTO를 반환함
		return llmClient.complete(request);
	}
}