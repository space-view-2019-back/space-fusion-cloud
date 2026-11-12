package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 项目信息主表
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
@TableName("b_projects")
public class BProjects implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 唯一标识ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 日期
     * <p>必填；单据或立项记录的填报日期，默认当天，可修改；用于检索与归集口径</p>
     */
    private LocalDate creationDate;

    /**
     * 项目名称
     * <p>必填；项目全称，用于立项与合同对应，最长 200 字</p>
     */
    private String projectName;

    /**
     * 项目编号
     * <p>必填；项目唯一编号，全系统唯一；作为财经侧项目对照键，最长 100 字</p>
     */
    private String projectNumber;

    /**
     * 业务类型
     * <p>必填；按公司业务分类归口（领域与属性组合）</p>
     * <p>存字典值（d_custom_dict.value）</p>
     */
    private String businessType;

    /**
     * 项目类型属性
     * <p>必填；项目性质分类，与「项目类型」（开拓项目/立项项目）为不同维度</p>
     * <p>存字典值（d_custom_dict.value）</p>
     */
    private String projectTypeAttr;

    /**
     * 立项依据
     * <p>必填；项目立项所依据的合同、批复或任务书，最长 500 字；可关联附件</p>
     */
    private String establishmentBasis;

    /**
     * 承研单位
     * <p>必填；实际承担研制任务的单位，最长 200 字</p>
     */
    private String undertakingUnit;

    /**
     * 项目负责人
     * <p>必填；项目第一责任人，创建项目时绑定；用于审批节点解析、看板与数据范围</p>
     */
    private Long projectLeaderId;

    /**
     * 经费渠道
     * <p>必填；经费的出资方向或渠道，最长 100 字；可与「任务来源」并存</p>
     */
    private String fundingChannel;

    /**
     * 经费概算（万元）
     * <p>必填；项目立项批准的预算总额，≥0，精度 2 位小数；立项项目作为预算编制的校验参照</p>
     */
    private BigDecimal budgetEstimate;

    /**
     * 预计总成本（万元）
     * <p>必填；测算的项目总成本，≥0，精度 2 位小数</p>
     */
    private BigDecimal estimatedTotalCost;

    /**
     * 预留费用（万元）
     * <p>必填；概算与成本的差额，作为风险及机动预留；默认按「经费概算 − 预计总成本」计算，允许人工修正</p>
     */
    private BigDecimal reservedCost;

    /**
     * 预留费用（万元）系统计算值
     * <p>系统写入，不参与人工修正；与 {@link #reservedCost} 并存留痕</p>
     */
    private BigDecimal reservedCostCalc;

    /**
     * 研制开始时间
     * <p>必填；研制工作正式启动日期，须 ≤ 研制结束时间</p>
     */
    private LocalDate devStartDate;

    /**
     * 研制结束时间
     * <p>必填；研制工作计划完成日期，须 ≥ 研制开始时间</p>
     */
    private LocalDate devEndDate;

    /**
     * 时长（天）
     * <p>必填；研制周期自然天数，默认按「研制结束时间 − 研制开始时间」计算（含首尾两日），允许人工修正</p>
     */
    private Integer devDurationDays;

    /**
     * 时长（天）系统计算值
     * <p>系统写入，不参与人工修正；与 {@link #devDurationDays} 并存留痕</p>
     */
    private Integer devDurationDaysCalc;

    /**
     * 交付物
     * <p>必填；需向委托方交付的成果或服务，最长 500 字</p>
     */
    private String deliverables;

    /**
     * 项目启动时间
     * <p>非必填；项目实际开工或执行启动日期，默认取研制开始时间，可修改</p>
     */
    private LocalDate startTime;

    /**
     * 项目类别
     * <p>必填；合同或业务性质分类</p>
     * <p>存字典值（d_custom_dict.value）</p>
     */
    private String projectCategory;

    /**
     * 进度安排
     * <p>非必填；关键交付节点与质量保障约定，最长 1000 字</p>
     */
    private String schedulePlan;

    /**
     * 其他需要说明的事项
     * <p>非必填；特殊约定、风险提示等补充说明，最长 1000 字</p>
     */
    private String otherNotes;

    /**
     * 项目类型
     * <p>必填；决定是否可编制项目预算、默认立项审批链终审人与看板统计分类</p>
     * <p>枚举：1-开拓项目，2-立项项目</p>
     */
    private ProjectTypeEnum projectType;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     * 是否来源于同步数据
     */
    private boolean fromSync;

    /**
     * 请求ID
     */
    private Long requestId;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 删除标识：0-正常，1-删除
     */
    private DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;


    /**
     * 更改JSON
     */
    @TableField(exist = false)
    private Map<Long, DiffJsonData> diffJsonData = new HashMap<>();


    public void resetVersion() {
        versionId = IdUtil.getSnowflakeNextId();
    }

    public void resetRequestId() {
        requestId = IdUtil.getSnowflakeNextId();
    }

}
