package com.qtai.sample.external.llm;

import com.qtai.sample.external.llm.dto.LlmCompletionRequest;
import com.qtai.sample.external.llm.dto.LlmCompletionResponse;

public interface LlmClient {

	// LlmCompletionRequest를 받아서 LlmCompletionResponse를 반환하는 complete 함수가 있어야 한다.
	// 이 인터페이스를 구현하는 클래스는 complete 함수를 반드시 구현해야 한다.
	LlmCompletionResponse complete(LlmCompletionRequest request);
}
