package com.ht.cloud.forest.ragflow.model;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public abstract class RagFlowCommonResponse {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 成功响应码
     */
    public static final int CODE_SUCCESS = 0;

    /**
     * HTTP错误码
     */
    public static final int CODE_BAD_REQUEST = 400;
    public static final int CODE_UNAUTHORIZED = 401;
    public static final int CODE_FORBIDDEN = 403;
    public static final int CODE_NOT_FOUND = 404;
    public static final int CODE_INTERNAL_SERVER_ERROR = 500;

    /**
     * 自定义错误码
     */
    public static final int CODE_INVALID_CHUNK_ID = 1001;
    public static final int CODE_CHUNK_UPDATE_FAILED = 1002;
    public static final int CODE_LAST_CONTENT_NOT_FROM_USER = 102;

    /**
     * 错误码与消息映射
     */
    private static final Map<Integer, String> ERROR_CODE_MESSAGES = new HashMap<>();

    static {

        OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        // 成功响应
        ERROR_CODE_MESSAGES.put(CODE_SUCCESS, "success");

        // HTTP错误码
        ERROR_CODE_MESSAGES.put(CODE_BAD_REQUEST, "Bad Request");
        ERROR_CODE_MESSAGES.put(CODE_UNAUTHORIZED, "Unauthorized");
        ERROR_CODE_MESSAGES.put(CODE_FORBIDDEN, "Forbidden");
        ERROR_CODE_MESSAGES.put(CODE_NOT_FOUND, "Not Found");
        ERROR_CODE_MESSAGES.put(CODE_INTERNAL_SERVER_ERROR, "Internal Server Error");

        // 自定义错误码
        ERROR_CODE_MESSAGES.put(CODE_INVALID_CHUNK_ID, "Invalid Chunk ID");
        ERROR_CODE_MESSAGES.put(CODE_CHUNK_UPDATE_FAILED, "Chunk update failed");
        ERROR_CODE_MESSAGES.put(CODE_LAST_CONTENT_NOT_FROM_USER, "The last content of this conversation is not from user.");
    }

    /**
     * 获取错误码对应的消息
     *
     * @param code 错误码
     * @return 错误消息，如果错误码不存在则返回"Unknown Error"
     */
    public static String getErrorMessage(int code) {
        return ERROR_CODE_MESSAGES.getOrDefault(code, "Unknown Error");
    }

    /**
     * 错误码描述
     */
    private static final Map<Integer, String> ERROR_CODE_DESCRIPTIONS = new HashMap<>();

    static {
        // 成功响应
        ERROR_CODE_DESCRIPTIONS.put(CODE_SUCCESS, "成功");

        // HTTP错误码
        ERROR_CODE_DESCRIPTIONS.put(CODE_BAD_REQUEST, "无效的请求参数");
        ERROR_CODE_DESCRIPTIONS.put(CODE_UNAUTHORIZED, "未授权访问");
        ERROR_CODE_DESCRIPTIONS.put(CODE_FORBIDDEN, "拒绝访问");
        ERROR_CODE_DESCRIPTIONS.put(CODE_NOT_FOUND, "资源未找到");
        ERROR_CODE_DESCRIPTIONS.put(CODE_INTERNAL_SERVER_ERROR, "服务器内部错误");

        // 自定义错误码
        ERROR_CODE_DESCRIPTIONS.put(CODE_INVALID_CHUNK_ID, "无效的数据块ID");
        ERROR_CODE_DESCRIPTIONS.put(CODE_CHUNK_UPDATE_FAILED, "数据块更新失败");
        ERROR_CODE_DESCRIPTIONS.put(CODE_LAST_CONTENT_NOT_FROM_USER, "对话的最后一条消息不是来自用户");
    }

    /**
     * 获取错误码对应的描述
     *
     * @param code 错误码
     * @return 错误描述，如果错误码不存在则返回"未知错误"
     */
    public static String getErrorDescription(int code) {
        return ERROR_CODE_DESCRIPTIONS.getOrDefault(code, "未知错误");
    }

    /**
     * 响应状态码
     */
    private Integer code;

    /**
     * 错误信息，成功时为null
     */
    private String message;

    /**
     * 响应数据
     */
    private Object data;
    
    /**
     * 判断响应是否成功
     * 
     * @return 如果响应码为0则返回true，否则返回false
     */
    public boolean isSuccess() {
        return CODE_SUCCESS == code;
    }

    /**
     * 获取指定类型的响应数据
     *
     * @param clazz 目标类型
     * @param <T> 类型参数
     * @return 转换后的数据对象
     */
    public <T> T getData(Class<T> clazz) {
        if (data == null) {
            return null;
        }
        return OBJECT_MAPPER.convertValue(data, clazz);
    }

    /**
     * 获取指定类型的响应数据List
     *
     * @param clazz 目标类型
     * @param <T> 类型参数
     * @return 转换后的数据对象
     */
    public <T> List<T> getDataList(Class<T> clazz) {
        if (data == null) {
            return Collections.emptyList();
        }
        JavaType type = OBJECT_MAPPER.getTypeFactory()
                .constructCollectionType(List.class, clazz);
        return OBJECT_MAPPER.convertValue(data, type);
    }
}
