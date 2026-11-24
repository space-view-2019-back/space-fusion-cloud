package com.sf.biz.model.dto.receivable;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeCreateDTO {

    /**
     * 计划名称
     */
    @Size(max = 100, message = "计划名称"+"长度不能超过200字符")
    private String schemeName;

/*
    */
/**
     * 审批信息
     *//*

    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;
*/

    /**

     * 合同节点列表
     */
    @Valid
    @NotNull(message = "合同节点列表不能为空")
    @Size(min = 1, message = "至少需要一个合同节点")
    private List<SchemeNodeDTO> contractNodes;


}
