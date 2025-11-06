package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同节点更新DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceivableContractNodeUpdateDTO {
    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long id;

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 200, message = "节点名称长度不能超过200字符")
    private String nodeName;

    /**
     * 计划时间
     */
    @NotNull(message = "计划时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate plannedDate;


    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate actualCompletionDate;


}
