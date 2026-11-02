package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.forest.ragflow.client.ChatCompletionClient;
import com.ht.cloud.forest.ragflow.model.ChatCompletionRequest;
import com.ht.cloud.forest.ragflow.model.ChatCompletionResponse;
import com.ht.cloud.model.dto.rag.OpenRagChatDTO;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;

/**
 * 对外聊天服务控制器
 * <p>
 * 供外部系统调用：使用字典中配置的内置聊天助手完成一次问答并直接返回结果。
 * 走 RagFlow 的 OpenAI 兼容接口（/chats_openai/{chat_id}/chat/completions），该接口无会话概念，
 * 历史上下文完全来自请求体的 messages，这里只传当前这一条用户消息，因此每次调用都是全新对话，
 * 不创建会话、不落库、不写文件。
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "对外聊天服务控制器")
@RequestMapping("/openRagChat")
public class OpenRagChatController {

    /**
     * 模型名称，RagFlow 该接口不做校验，由聊天助手自身配置决定，可传任意值
     */
    private static final String DEFAULT_MODEL = "ragflow";

    @Autowired
    private ChatCompletionClient chatCompletionClient;

    @Autowired
    private IDCustomDictService dictService;

    /**
     * 对外聊天服务
     *
     * @param request 请求参数（message）
     * @return 大模型回答内容
     */
    @SatPermission(apiDesc = "对外聊天服务", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/completion")
    public CommonResponse<String> chatCompletion(@RequestBody @Valid OpenRagChatDTO request) {
        // 校验业务类型，目前仅支持 s（卫星运管）
        if (request.getType() == null) {
            return CommonResponse.error("type 不支持");
        }

        // 获取内置聊天助手ID
        String chatId = getBuiltInChatAssistantId();
        if (StrUtil.isBlank(chatId)) {
            log.error("对外聊天服务：字典 {} 未配置内置聊天助手ID", OaCustomDictGlobalConstant.RAG_BUILT_IN_CHAT_ASSISTANT_ID);
            return CommonResponse.error("内置聊天助手未配置，请联系管理员");
        }

        // 组装请求：该接口要求 messages 非空且最后一条必须是 user
        ChatCompletionRequest chatCompletionRequest = ChatCompletionRequest.builder()
                .model(DEFAULT_MODEL)
                .messages(Collections.singletonList(ChatCompletionRequest.Message.builder()
                        .role("user")
                        .content(request.getMessage())
                        .build()))
                .stream(false)
                .build();

        try {
            ChatCompletionResponse chatCompletionResponse = chatCompletionClient.chatCompletion(chatId, chatCompletionRequest);
            if (chatCompletionResponse == null || CollectionUtil.isEmpty(chatCompletionResponse.getChoices())) {
                return CommonResponse.error("聊天助手未返回结果");
            }
            ChatCompletionResponse.Message message = chatCompletionResponse.getChoices().get(0).getMessage();
            if (message == null || message.getContent() == null) {
                return CommonResponse.error("聊天助手未返回结果");
            }
            return CommonResponse.success(message.getContent());
        } catch (Exception e) {
            log.error("对外聊天服务：对话失败", e);
            return CommonResponse.error("聊天服务异常：" + e.getMessage());
        }
    }

    /**
     * 获取字典中配置的内置聊天助手ID
     *
     * @return 聊天助手ID，未配置时返回 null
     */
    private String getBuiltInChatAssistantId() {
        DCustomDict customDict = dictService.lambdaQuery()
                .eq(DCustomDict::getLabel, OaCustomDictGlobalConstant.RAG_BUILT_IN_CHAT_ASSISTANT_ID)
                .one();
        if (customDict == null || StrUtil.isBlank(customDict.getValue())) {
            return null;
        }
        return customDict.getValue().trim();
    }
}
