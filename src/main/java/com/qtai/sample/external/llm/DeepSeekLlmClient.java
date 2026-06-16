package com.qtai.sample.external.llm;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.qtai.sample.external.llm.dto.LlmCompletionRequest;
import com.qtai.sample.external.llm.dto.LlmCompletionResponse;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Component
// IOC 에 등록록
public class DeepSeekLlmClient implements LlmClient {

	// RestClient = 우리 서버 밖으로 요청을 보내는 도구
	private final RestClient restClient;
	private final String model;

	@Autowired
	public DeepSeekLlmClient(
			// Spring이 제공하는 RestClient.Builder를 주입받는다.
			RestClient.Builder builder,

			// Spring 설정값 deepseek.base-url을 가져온다.
			@Value("${deepseek.base-url}") String baseUrl,

			// Spring 설정값 deepseek.api-key를 가져온다.
			// application.yml에서는 DEEPSEEK_API_KEY 환경변수로 연결되어 있다.
			@Value("${deepseek.api-key}") String apiKey,

			// Spring 설정값 deepseek.model을 가져온다.
			@Value("${deepseek.model}") String model,

			// Spring 설정값 deepseek.timeout-ms를 가져온다.
			@Value("${deepseek.timeout-ms}") long timeoutMs) {

		// timeoutMs를 Duration으로 바꾸고 builder에 timeout 설정을 적용한 뒤,
		// 아래의 4개짜리 생성자를 호출한다.
		this(applyTimeout(builder, Duration.ofMillis(timeoutMs)), baseUrl, apiKey, model);
	}

	DeepSeekLlmClient(
			RestClient.Builder builder,
			String baseUrl,
			String apiKey,
			String model) {

		// API key가 비어 있으면 DeepSeek 호출이 불가능하므로 바로 실패시킨다.
		if (!StringUtils.hasText(apiKey)) {
			throw new IllegalStateException("DEEPSEEK_API_KEY must be configured");
		}

		this.restClient = builder
				// DeepSeek API 기본 주소를 설정한다.
				.baseUrl(baseUrl)

				// 모든 요청에 Authorization: Bearer {apiKey} 헤더를 붙인다.
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)

				// 요청 body를 JSON으로 보낸다고 설정한다.
				.defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)

				// 설정이 끝난 RestClient를 만든다.
				.build();

		// 나중에 DeepSeek 요청 body에 넣을 model 값을 저장한다.
		this.model = model;
	}

	// LlmClient 인터페이스에서 정의한 complete 메서드를 구현한다.
	@Override
	public LlmCompletionResponse complete(LlmCompletionRequest request) {
		// DeepSeek chat completions API에 POST 요청을 만든다.
		DeepSeekChatResponse response = restClient.post()
				// baseUrl 뒤에 붙을 경로를 설정한다.
				.uri("/chat/completions")
				// DeepSeek API 요청 body를 만든다.
				.body(new DeepSeekChatRequest(
						// DeepSeek 요청에 사용할 모델명
						model,
						// 사용자 역할의 메시지로 prompt를 담는다.
						List.of(new DeepSeekMessage("user", request.prompt())),
						// 요청에 담긴 최대 토큰 수
						request.maxTokens(),
						// 요청에 담긴 temperature 값
						request.temperature()))
				// 요청을 보내고 응답을 받는다.
				.retrieve()
				// 응답 JSON body를 DeepSeekChatResponse 자바 객체로 변환한다.
				.body(DeepSeekChatResponse.class);

		// DeepSeek 응답에서 실제 답변 텍스트만 꺼내 우리 응답 DTO로 감싼다.
		return new LlmCompletionResponse(extractContent(response));
	}

	// DeepSeek 응답에서 실제 답변 텍스트(content)를 꺼낸다.
	private static String extractContent(DeepSeekChatResponse response) {
		// 응답 자체가 없거나, choices 배열이 없거나, 비어 있으면 실패 처리한다.
		if (response == null || response.choices() == null || response.choices().isEmpty()) {
			throw new IllegalStateException("DeepSeek response did not contain completion content");
		}

		// choices 배열의 첫 번째 결과를 가져온다.
		DeepSeekChoice firstChoice = response.choices().getFirst();

		// 첫 번째 결과에 message가 없거나, message.content가 비어 있으면 실패 처리한다.
		if (firstChoice.message() == null || !StringUtils.hasText(firstChoice.message().content())) {
			throw new IllegalStateException("DeepSeek response did not contain completion content");
		}

		// 첫 번째 결과의 실제 답변 텍스트를 반환한다.
		return firstChoice.message().content();
	}

	// RestClient.Builder에 DeepSeek 호출 timeout 설정을 적용한다.
	private static RestClient.Builder applyTimeout(RestClient.Builder builder, Duration timeout) {
		// HTTP 요청 설정 객체를 만든다.
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();

		// Duration을 RestClient 설정에 사용할 밀리초 값으로 변환한다.
		int timeoutMillis = toMillis(timeout);

		// 서버 연결 대기 시간 제한을 설정한다.
		requestFactory.setConnectTimeout(timeoutMillis);

		// 응답 수신 대기 시간 제한을 설정한다.
		requestFactory.setReadTimeout(timeoutMillis);

		// timeout 설정이 적용된 builder를 반환한다.
		return builder.requestFactory(requestFactory);
	}

	// Duration 타입의 timeout 값을 RestClient 설정에 사용할 int 밀리초 값으로 변환한다.
	private static int toMillis(Duration timeout) {
		// Duration을 밀리초 단위 long 값으로 변환한다.
		// 예: Duration.ofMillis(10000) -> 10000
		// 예: Duration.ofSeconds(10) -> 10000
		long millis = timeout.toMillis();

		// timeout은 1ms 이상이어야 한다.
		// 0 이하이면 "기다리지 않음" 또는 잘못된 설정이므로 허용하지 않는다.
		//
		// 또한 SimpleClientHttpRequestFactory의 timeout 설정은 int 값을 받기 때문에
		// int의 최대값보다 큰 밀리초 값은 넣을 수 없다.
		if (millis <= 0 || millis > Integer.MAX_VALUE) {
			throw new IllegalArgumentException(
					"timeout must be between 1 and " + Integer.MAX_VALUE + " milliseconds");
		}

		// 위 검사를 통과했으므로 long 값을 안전하게 int로 변환해서 반환한다.
		return (int) millis;
	}

	// DeepSeek /chat/completions API로 보낼 요청 body 구조
	private record DeepSeekChatRequest(
			// 사용할 DeepSeek 모델명
			// 예: "deepseek-v4-flash"
			String model,

			// 대화 메시지 목록
			// 여기서는 사용자 메시지 1개만 넣는다.
			List<DeepSeekMessage> messages,

			// DeepSeek API의 JSON 필드명은 "max_tokens"다.
			// Java 필드명은 maxTokens로 쓰고,
			// JSON으로 보낼 때는 "max_tokens"로 변환되게 한다.
			@JsonProperty("max_tokens") Integer maxTokens,

			// 응답의 랜덤성/다양성 정도
			// 낮을수록 안정적이고, 높을수록 다양해진다.
			Double temperature) {
	}

	// DeepSeek에 보낼 메시지 1개의 구조
	private record DeepSeekMessage(
			// 메시지 역할
			// 예: "user", "assistant", "system"
			String role,

			// 실제 메시지 내용
			// 예: 사용자가 입력한 prompt
			String content) {
	}

	// DeepSeek API에서 받은 응답 body 구조
	private record DeepSeekChatResponse(
			// DeepSeek가 반환한 답변 후보 목록
			// 보통 하나만 오지만 API 구조상 여러 개일 수 있다.
			List<DeepSeekChoice> choices) {
	}

	// choices 배열 안의 답변 후보 1개 구조
	private record DeepSeekChoice(
			// 답변 메시지
			DeepSeekResponseMessage message) {
	}

	// DeepSeek가 생성한 답변 메시지 구조
	private record DeepSeekResponseMessage(
			// 실제 답변 텍스트
			String content) {
	}
}
