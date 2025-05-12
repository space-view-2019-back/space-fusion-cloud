package com.ht.cloud.forest.ragflow.model;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

import java.util.Collections;
import java.util.List;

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
         * 文档类型
         */
        private String type;

        /**
         * 文档大小
         */
        private Long size;

        /**
         * 文档位置
         */
        private String location;

        /**
         * 缩略图
         */
        private String thumbnail;

        /**
         * 数据集ID
         */
        private String dataset_id;

        /**
         * 创建者ID
         */
        private String created_by;

        /**
         * 分块方法
         */
        private String chunk_method;

        /**
         * 文档状态
         */
        private String run;

        /**
         * 解析配置
         */
        private ParserConfig parser_config;

        /**
         * 解析配置
         */
        @Data
        public static class ParserConfig {
            /**
             * 分块token数量
             */
            private Integer chunk_token_num;

            /**
             * 分隔符
             */
            private String delimiter;

            /**
             * Excel是否转HTML
             */
            private Boolean html4excel;

            /**
             * 布局识别方法
             */
            private String layout_recognize;

            /**
             * Raptor配置
             */
            private RaptorConfig raptor;

            /**
             * Raptor配置
             */
            @Data
            public static class RaptorConfig {
                /**
                 * 是否使用Raptor
                 */
                private Boolean use_raptor;
            }
        }
    }

    /**
     * 解析文档响应数据
     */
    @Data
    public static class ParseDocumentResponseData {

    }
}