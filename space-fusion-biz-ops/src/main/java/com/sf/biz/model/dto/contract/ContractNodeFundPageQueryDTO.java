package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.ContractNodeFundPageVO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 已收款 / 已付款合同节点分页查询DTO
 * <p>
 * 数据范围由服务端按登录人决定：
 * 管理人员（超管 / 本模块管理员）可查全部节点；
 * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
 * </p>
 * <p>
 * 口径说明：
 * <ul>
 *     <li>{@code RECEIVABLE}（收款）：节点存在「已确认」的节点收款单（b_contract_node_receipt），
 *     年份按<b>收款日期</b>筛选，金额为该年份内已确认收款金额合计</li>
 *     <li>{@code EXPENDITURE}（付款）：节点存在「已确认」的节点付款单（b_appropriation_request），
 *     年份按<b>付款日期</b>筛选，金额为该年份内已确认付款金额合计</li>
 * </ul>
 *
 * @since 2026-12-19
 */
@Schema(description = "已收款/已付款合同节点分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodeFundPageQueryDTO extends Page<ContractNodeFundPageVO> {

    /**
     * 合同类型：RECEIVABLE-查已收款节点，EXPENDITURE-查已付款节点
     */
    @NotNull(message = "合同类型不能为空")
    @Schema(description = "合同类型，必填：RECEIVABLE-已收款，EXPENDITURE-已付款")
    private ContractNatureEnum contractNature;

    /**
     * 年份，为空表示不限年份
     */
    @Schema(description = "年份，非必填；为空表示不限年份")
    private Integer year;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID，非必填")
    private Long projectId;

    /**
     * 合同ID
     */
    @Schema(description = "合同ID，非必填")
    private Long contractId;

    /**
     * 节点名称（模糊匹配）
     */
    @Schema(description = "节点名称，模糊匹配，非必填")
    private String nodeName;

    /**
     * 项目负责人ID
     * <p>由服务端按登录人写入，前端传值无效</p>
     */
    @Schema(hidden = true)
    private Long projectLeaderId;

    /**
     * 合同类型字面值（由服务端从 contractNature 取值写入，供 SQL 使用）
     */
    @Schema(hidden = true)
    private String natureValue;

    /**
     * 年份起始日期（由服务端按 year 计算写入）
     */
    @Schema(hidden = true)
    private LocalDate yearStart;

    /**
     * 年份结束日期（由服务端按 year 计算写入）
     */
    @Schema(hidden = true)
    private LocalDate yearEnd;
}
