package com.sf.biz.model.dto.ops;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 经营管理总览 - 回款统计查询参数
 * <p>汇总接口与项目明细接口共用本参数：汇总口径 = 命中筛选条件的项目集合的合计，
 * 因此两接口数字始终对得上。</p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "经营管理总览-回款统计查询参数")
@Data
@NoArgsConstructor
public class OpsReceiptQueryDTO {

    @Schema(description = "关键字，非必填；按项目名称、项目编号模糊匹配")
    private String projectQuery;

    @Schema(description = "项目状态类型，非必填；1-市场开拓，2-签约转化（在研）")
    private ProjectTypeEnum projectType;

    @Schema(description = "年度计划回款所属年度，非必填；默认当前年")
    private Integer year;

    @Schema(description = "页码，非必填；默认 1")
    private Long current = 1L;

    @Schema(description = "每页条数，非必填；默认 10")
    private Long size = 10L;

    /**
     * 年度起始日，服务端按 year 计算，不对外暴露
     */
    @JsonIgnore
    private LocalDate yearStart;

    /**
     * 年度截止日（含当日），服务端按 year 计算，不对外暴露
     */
    @JsonIgnore
    private LocalDate yearEnd;

    /**
     * 到期判定基准日，服务端取当天，不对外暴露
     */
    @JsonIgnore
    private LocalDate today;

}
