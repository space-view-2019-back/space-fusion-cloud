package com.sf.biz.model.dto.project;

import com.sf.biz.model.enums.ProjectStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 项目关闭DTO
 * <p>字段集：项目ID、关闭类型（项目状态）、转订单金额。</p>
 * <p>关闭类型：2-转订单（需传转订单金额），3-关闭（不需要金额）。</p>
 *
 * @author Wh
 * @since 2026-12-17
 */
@Schema(description = "项目关闭DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCloseDTO {

    /**
     * 项目ID
     * <p>必填；待关闭项目的唯一标识</p>
     */
    @NotNull(message = "项目ID不能为空")
    @Schema(description = "项目ID，必填；待关闭项目的唯一标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long projectId;

    /**
     * 关闭类型（项目状态）
     * <p>必填；仅支持 2-转订单、3-关闭</p>
     */
    @NotNull(message = "关闭类型不能为空")
    @Schema(description = "关闭类型，必填；2-转订单 3-关闭", requiredMode = Schema.RequiredMode.REQUIRED)
    private ProjectStatusEnum closeType;

    /**
     * 转订单金额（万元）
     * <p>关闭类型为「转订单」时必填；关闭类型为「关闭」时不传</p>
     */
    @Digits(integer = 16, fraction = 2, message = "转订单金额最多保留2位小数")
    @Schema(description = "转订单金额（万元），关闭类型为转订单时必填，最多2位小数")
    private BigDecimal transferAmount;

}
