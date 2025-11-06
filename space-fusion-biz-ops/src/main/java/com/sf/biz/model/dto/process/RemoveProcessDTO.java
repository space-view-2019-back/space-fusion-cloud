package com.sf.biz.model.dto.process;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.model.vo.process.SfProcessNodeVo;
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
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemoveProcessDTO {

    @NotNull
    private Long dataId;

    /**
     * 审批信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

}
