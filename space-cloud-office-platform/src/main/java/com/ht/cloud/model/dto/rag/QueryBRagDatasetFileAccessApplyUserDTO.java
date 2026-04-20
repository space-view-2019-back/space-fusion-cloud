package com.ht.cloud.model.dto.rag;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyUser;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 知识库文件可访问性审批部门负责人表 分页查询DTO
 *
 * @author Wh
 * @since 2026-04-09
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryBRagDatasetFileAccessApplyUserDTO extends Page<BRagDatasetFileAccessApplyUser> {

    private static final long serialVersionUID = 1L;

    /**
     * 部门id
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long deptId;
}