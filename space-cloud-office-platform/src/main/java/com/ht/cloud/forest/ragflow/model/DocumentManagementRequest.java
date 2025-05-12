package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.io.File;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow文档管理请求体
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@Data
public class DocumentManagementRequest {

    /**
     * 创建数据集请求体
     */
    @Data
    public static class UploadDocumentRequest {
        /**
         * 文件
         */
        private File file;

        /**
         * 数据集ID
         */
        private String datasetId;
    }


}