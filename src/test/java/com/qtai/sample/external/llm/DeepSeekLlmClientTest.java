package com.qtai.sample.external.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.qtai.sample.external.llm.dto.LlmCompletionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class DeepSeekLlmClientTest {

	@Test
	void completeSendsChatCompletionRequestAndReturnsFirstChoiceContent() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		DeepSeekLlmClient client = new DeepSeekLlmClient(
				builder,
				"https://api.deepseek.test",
				"test-api-key",
				"deepseek-v4-flash");

		server.expect(once(), requestTo("https://api.deepseek.test/chat/completions"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-api-key"))
				.andExpect(jsonPath("$.model").value("deepseek-v4-flash"))
				.andExpect(jsonPath("$.messages[0].role").value("user"))
				.andExpect(jsonPath("$.messages[0].content").value("hello"))
				.andExpect(jsonPath("$.max_tokens").value(256))
				.andExpect(jsonPath("$.temperature").value(0.2))
				.andRespond(withSuccess("""
						{
						  "choices": [
						    {
						      "message": {
						        "content": "sample response"
						      }
						    }
						  ]
						}
						""", MediaType.APPLICATION_JSON));

		var response = client.complete(new LlmCompletionRequest("hello", 256, 0.2));

		assertThat(response.content()).isEqualTo("sample response");
		server.verify();
	}

	@Test
	void completeThrowsWhenDeepSeekResponseHasNoMessageContent() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		DeepSeekLlmClient client = new DeepSeekLlmClient(
				builder,
				"https://api.deepseek.test",
				"test-api-key",
				"deepseek-v4-flash");

		server.expect(once(), requestTo("https://api.deepseek.test/chat/completions"))
				.andRespond(withSuccess("""
						{
						  "choices": []
						}
						""", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.complete(new LlmCompletionRequest("hello", 256, 0.2)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("DeepSeek response did not contain completion content");
		server.verify();
	}
}
