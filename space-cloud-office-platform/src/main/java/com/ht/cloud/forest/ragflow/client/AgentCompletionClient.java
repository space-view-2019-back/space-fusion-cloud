package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.*;
import com.ht.cloud.forest.ragflow.model.ChatCompletionRequest;
import com.ht.cloud.forest.ragflow.model.ChatCompletionResponse;
import com.ht.cloud.forest.ragflow.model.ChatCompletionStreamResponse;

import java.io.InputStream;

/**
 * @description: OpenAI兼容代理补全API客户端
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Content-Type: application/json",
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface AgentCompletionClient {

    /**
     * 非流式代理补全
     * 
     * 使用示例:
     * ChatCompletionRequest request = ChatCompletionRequest.builder()
     *     .model("gpt-3.5-turbo")
     *     .messages(Arrays.asList(
     *         ChatCompletionRequest.Message.builder()
     *             .role("user")
     *             .content("Say this is a test!")
     *             .build()
     *     ))
     *     .stream(false)
     *     .build();
     * ChatCompletionResponse response = client.agentCompletion("agent123", request);
     * String content = response.getChoices().get(0).getMessage().getContent();
     * 
     * @param agentId 代理ID
     * @param request 请求体
     * @return 完整响应体
     */
    @Post("/api/v1/agents_openai/{agent_id}/chat/completions")
    ChatCompletionResponse agentCompletion(
        @Var("agent_id") String agentId,
        @JSONBody ChatCompletionRequest request
    );

    /**
     * 流式代理补全
     * 
     * 此方法返回原始输入流，由调用方自行处理。适用于需要自定义处理流式响应的场景。
     * 
     * 使用示例:
     * ChatCompletionRequest request = ChatCompletionRequest.builder()
     *     .model("gpt-3.5-turbo")
     *     .messages(Arrays.asList(
     *         ChatCompletionRequest.Message.builder()
     *             .role("user")
     *             .content("Say this is a test!")
     *             .build()
     *     ))
     *     .stream(true)
     *     .build();
     * 
     * InputStream stream = client.agentCompletionStream("agent123", request);
     * BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
     * String line;
     * while ((line = reader.readLine()) != null) {
     *     if (line.startsWith("data: ")) {
     *         String data = line.substring(6);
     *         if (data.equals("[DONE]")) {
     *             break;
     *         }
     *         // 解析JSON数据
     *         ObjectMapper mapper = new ObjectMapper();
     *         ChatCompletionStreamResponse response = mapper.readValue(data, ChatCompletionStreamResponse.class);
     *         
     *         // 处理数据块
     *         if (response.getChoices() != null && !response.getChoices().isEmpty()) {
     *             ChatCompletionStreamResponse.Delta delta = response.getChoices().get(0).getDelta();
     *             if (delta != null && delta.getContent() != null) {
     *                 System.out.print(delta.getContent());
     *             }
     *         }
     *     }
     * }
     * 
     * @param agentId 代理ID
     * @param request 请求体（stream字段需为true）
     * @return 原始响应输入流
     */
    @Post("/api/v1/agents_openai/{agent_id}/chat/completions")
    InputStream agentCompletionStream(
        @Var("agent_id") String agentId,
        @JSONBody ChatCompletionRequest request
    );
} 