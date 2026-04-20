package com.ht.cloud.model.dto.rag;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 知识库文件可访问性审批部门负责人表 新增/修改DTO
 *
 * @author Wh
 * @since 2026-04-09
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveBRagDatasetFileAccessApplyUserDTO {

    /**
     * 主键ID（修改时必传）
     */
    private Long id;

    /**
     * 用户id列表
     */
    @NotEmpty(message = "用户id列表不能为空")
    private List<Long> userList;

    /**
     * 部门id
     */
    @NotNull(message = "部门id不能为空")
    private Long deptId;
}