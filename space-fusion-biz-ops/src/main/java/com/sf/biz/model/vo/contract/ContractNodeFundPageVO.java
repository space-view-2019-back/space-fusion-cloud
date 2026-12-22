package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 已收款 / 已付款合同节点分页列表VO
 * <p>
 * 含节点自身信息 + 所属合同/标的/项目信息 + 项目负责人 + 收/付款实绩。
 * </p>
 *
 * @since 2026-12-19
 */
@Data
@Schema(description = "已收款/已付款合同节点分页列表VO")
public class ContractNodeFundPageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点ID
     */
    @Schema(description = "节点ID")
    private Long id;

    /**
     * 合同ID
     */
    @Schema(description = "合同ID")
    private Long contractId;

    /**
     * 合同名称
     */
    @Schema(description = "合同名称")
    private String contractName;

    /**
     * 合同编号
     */
    @Schema(description = "合同编号")
    private String contractNumber;

    /**
     * 合同类型
     */
    @Schema(description = "合同类型：RECEIVABLE-项目收款合同，EXPENDITURE-项目付款合同")
    private ContractNatureEnum contractNature;

    /**
     * 合同标的ID
     */
    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    /**
     * 标的内容
     */
    @Schema(description = "标的内容")
    private String subjectContent;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 项目名称
     */
    @Schema(description = "项目名称")
    private String projectName;

    /**
     * 项目负责人ID（节点负责人）
     */
    @Schema(description = "项目负责人ID，即节点负责人")
    private Long projectLeaderId;

    /**
     * 项目负责人姓名（节点负责人）
     */
    @Schema(description = "项目负责人姓名，即节点负责人")
    private String projectLeaderName;

    /**
     * 节点名称
     */
    @Schema(description = "节点名称")
    private String nodeName;

    /**
     * 计划时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计划时间")
    private LocalDate plannedDate;

    /**
     * 节点金额（含税），单位：万元
     */
    @Schema(description = "节点金额（含税），单位：万元")
    private BigDecimal taxNodeAmount;

    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "实际完成时间")
    private LocalDate actualCompletionDate;

    /**
     * 节点状态
     */
    @Schema(description = "节点状态")
    private ContractNodeStatusEnum nodeStatus;

    /**
     * 本次口径金额（万元）
     * <p>收款：该年份内已确认收款金额合计；付款：节点累计拨款金额合计</p>
     */
    @Schema(description = "本次口径金额（万元）：收款=所选年份已确认收款金额合计，付款=节点累计拨款金额合计")
    private BigDecimal fundAmount;

    /**
     * 节点累计金额（万元）
     * <p>收款：全部年份已确认收款金额合计；付款：同 fundAmount</p>
     */
    @Schema(description = "节点累计金额（万元）：收款=累计已确认收款金额，付款=累计拨款金额")
    private BigDecimal fundTotalAmount;

    /**
     * 收/付款笔数
     */
    @Schema(description = "收/付款笔数")
    private Long fundCount;

    /**
     * 收/付款日期
     * <p>收款：所选年份内最近一次收款日期；付款：节点付款日期</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "收/付款日期")
    private LocalDate fundDate;

    /**
     * 是否已足额结清（累计金额 ≥ 节点含税金额）
     */
    @Schema(description = "是否已足额结清")
    private Boolean settled;
}
