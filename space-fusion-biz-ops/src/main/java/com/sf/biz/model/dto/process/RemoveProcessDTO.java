package com.sf.biz.model.dto.process;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 删除流程
 */
@Schema(description = "删除流程DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemoveProcessDTO {

    @NotNull
    @Schema(description = "数据ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dataId;

    /**
     * 审批信息
     */
/*    @NotEmpty
    @Schema(description = "审批信息，必填；审批流节点列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<SfProcessNodeVo> nodeVos;*/

}
