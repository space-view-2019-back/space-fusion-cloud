package com.ht.cloud.model.dto.rag;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 知识库主表
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Data
@NoArgsConstructor
public class UpdateRagChatAssistantDatasetDTO {

    /**
     * 外部聊天助手id
     */
    @NotBlank(message = "外部聊天助手id不能为空")
    private String chatOutId;

    /*
     * 关联的知识库id List
     */
    @NotEmpty(message = "关联的知识库id不能为空")
    private List<String> datasetOutIds;
}
