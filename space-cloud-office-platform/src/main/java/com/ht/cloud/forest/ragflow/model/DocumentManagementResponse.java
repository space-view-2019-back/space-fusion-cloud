package com.ht.cloud.forest.ragflow.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow文档管理响应体
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@Data
public class DocumentManagementResponse {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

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
     * 上传文档响应数据
     */
    @Data
    public static class UploadDocumentResponseData {
        /**
         * 文档ID
         */
        private String id;

        /**
         * 文档名称
         */
        private String name;

        /**
         * 文档状态
         */
        private String status;
    }

    /**
     * 解析文档响应数据
     */
    @Data
    public static class ParseDocumentResponseData {

    }
}