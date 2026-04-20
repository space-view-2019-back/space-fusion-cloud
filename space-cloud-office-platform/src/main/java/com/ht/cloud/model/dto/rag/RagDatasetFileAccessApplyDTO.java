package com.ht.cloud.model.dto.rag;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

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
public class RagDatasetFileAccessApplyDTO {

    /**
     * 文件列表idList
     */
    @NotEmpty(message = "选中列表不能为空")
    private List<Long> fileIdList;

    /**
     * 知识库内部id
     */
    @NotNull(message = "知识库内部id不能为空")
    private Long datasetId;

    /**
     * 申请理由
     */
    @NotBlank(message = "申请理由不能为空")
    private String applyReason;

    /**
     * 节点列表
     */
    @Valid
    @NotEmpty(message = "节点列表不能为空")
    private List<SfProcessNodeVo> nodeVos;

    /**
     * 前端不传
     */
    private Long loginId;
}