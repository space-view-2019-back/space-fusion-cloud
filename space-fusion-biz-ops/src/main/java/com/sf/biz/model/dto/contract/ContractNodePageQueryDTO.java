package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.vo.contract.ContractNodePageVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 合同节点分页查询DTO
 * <p>
 * 数据范围由服务端按登录人决定：
 * 管理人员（超管 / 本模块管理员）可查全部节点；
 * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
 * </p>
 */
@Schema(description = "合同节点分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodePageQueryDTO extends Page<ContractNodePageVO> {

    /**
     * 合同ID
     */
    @Schema(description = "合同ID，非必填")
    private Long contractId;

    /**
     * 合同标的ID
     */
    @Schema(description = "合同标的ID，非必填")
    private Long contractSubjectId;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID，非必填")
    private Long projectId;

    /**
     * 节点名称（模糊匹配）
     */
    @Schema(description = "节点名称，模糊匹配，非必填")
    private String nodeName;

    /**
     * 是否逾期
     * <p>true-仅返回逾期节点；false-仅返回未逾期节点；不传-返回全部。</p>
     * <p>逾期口径与列表返回的 {@code overdue} 标记一致：计划时间当天 18:00 之前不算逾期。</p>
     */
    @Schema(description = "是否逾期：true-仅返回逾期节点，false-仅返回未逾期节点，不传-返回全部", example = "true")
    private Boolean overdue;

    /**
     * 是否已结清
     * <p>口径为「剩余金额」而非节点状态：剩余金额 = 节点金额（tax_node_amount）− 已确认收付款额（tax_valid_node_amount）。</p>
     * <p>之所以不按 node_status = 'SETTLED' 判定：确认收/付款流程中，只要存在一笔已确认单据（金额小于节点金额也算），
     * 节点即被置为 SETTLED，部分收款节点会被整节点剔除，导致已收与未收同时漏统计。</p>
     * <p>true-仅返回无剩余金额的节点；false-仅返回仍有剩余金额的节点；不传-返回全部。</p>
     */
    @Schema(description = "是否已结清：true-仅已结清，false-仅未结清，不传-返回全部（口径为剩余金额，非节点状态）", example = "false")
    private Boolean settled;

    /**
     * 计划时间起（含）
     */
    @Schema(description = "计划时间起（含），非必填", example = "2026-01-01")
    private LocalDate plannedDateStart;

    /**
     * 计划时间止（含）
     */
    @Schema(description = "计划时间止（含），非必填", example = "2026-12-31")
    private LocalDate plannedDateEnd;

    /**
     * 逾期判定基准日期（计划时间早于该日期即视为逾期）
     * <p>由服务端按当前时间计算，前端传值无效。</p>
     */
    @Schema(hidden = true)
    private LocalDate overdueBefore;

    /**
     * 项目负责人ID
     * <p>由服务端按登录人写入，前端传值无效</p>
     */
    @Schema(hidden = true)
    private Long projectLeaderId;
}
