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
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 项目信息主表
 * </p>
 * <p>
 * 字段集（V0.5）：项目名称、项目类型、项目分类、用户、项目代号、项目负责人、用户初步诉求；
 * 运行字段：项目类型、审计列、流程列。
 * </p>
 * <p>
 * 本表同时承载「项目」与「在研项目」两种形态：{@code projectType = 2}（签约转化）即在研项目，
 * 在研专属字段为合同总额、是否签署合同、交付时间、直接/人工/间接支出上限额、目标利润，
 * 以及已收款、到期未收款与直接/人工/间接实际支出额。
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
     * 项目名称
     * <p>必填；项目全称，最长 200 字，全系统唯一</p>
     */
    private String projectName;

    /**
     * 项目代号
     * <p>由系统按 {@link ProjectCodeRule} 自动生成：前缀+2位年份+3位顺序号，如 XH21015；创建后不可修改</p>
     */
    private String projectNumber;

    /**
     * 项目类型
     * <p>必填；枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号的生成规则</p>
     */
    private ProjectCodeRule projectCategory;

    /**
     * 项目分类
     * <p>必填；枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务；
     * 与「项目类型」相互独立：项目类型决定项目代号的生成规则，项目分类标记产品线</p>
     */
    private ProjectProductCategoryEnum productCategory;

    /**
     * 用户
     * <p>必填；委托方/客户单位名称，最长 200 字</p>
     */
    @TableField("undertaking_unit")
    private String userName;

    /**
     * 项目负责人
     * <p>必填；人员ID，项目第一责任人，用于审批节点解析、看板与数据范围</p>
     */
    private Long projectLeaderId;

    /**
     * 责任部门
     * <p>必填；部门ID，对应 basic 模块 b_dept 主数据</p>
     */
    private Long responsibleDeptId;

    /**
     * 用户初步诉求
     * <p>非必填；客户提出的原始需求描述，最长 1000 字</p>
     */
    @TableField("user_initial_demand")
    private String userInitialDemand;

    /**
     * 项目类型
     * <p>必填；枚举：1-开拓项目，2-立项项目</p>
     */
    private ProjectTypeEnum projectType;

    /**
     * 项目状态
     * <p>枚举：1-推进中 2-转订单 3-关闭；创建时初始化为「推进中」</p>
     */
    private ProjectStatusEnum projectStatus;

    /**
     * 转订单金额（万元）
     * <p>非必填；创建时为空，状态流转为「转订单」时写入</p>
     */
    private BigDecimal orderAmount;

    /**
     * 合同总额（万元）
     * <p>在研项目字段；非必填；为空表示未填写</p>
     */
    private BigDecimal contractAmount;

    /**
     * 是否签署合同
     * <p>在研项目字段；非必填；true-是，false-否</p>
     */
    private Boolean signedContract;

    /**
     * 交付时间
     * <p>在研项目字段；非必填</p>
     */
    private LocalDate deliveryDate;

    /**
     * 直接成本支出上限额（万元）
     * <p>在研项目字段；非必填；为空表示不设上限</p>
     */
    private BigDecimal directCostLimit;

    /**
     * 人工支出上限额（万元）
     * <p>在研项目字段；非必填；为空表示不设上限</p>
     */
    private BigDecimal laborCostLimit;

    /**
     * 间接分摊支出上限额（万元）
     * <p>在研项目字段；非必填；为空表示不设上限</p>
     */
    private BigDecimal indirectAllocationLimit;

    /**
     * 目标利润（万元）
     * <p>在研项目字段；非必填</p>
     */
    private BigDecimal targetProfit;

    /**
     * 已收款（万元）
     * <p>在研项目字段；非必填；为空表示未填写</p>
     */
    private BigDecimal receivedAmount;

    /**
     * 到期未收款（万元）
     * <p>在研项目字段；非必填；为空表示未填写</p>
     */
    private BigDecimal dueUnreceivedAmount;

    /**
     * 直接成本支出（万元）
     * <p>在研项目字段；非必填；实际发生额，为空表示未填写</p>
     */
    private BigDecimal directCostAmount;

    /**
     * 人工支出（万元）
     * <p>在研项目字段；非必填；实际发生额，为空表示未填写</p>
     */
    private BigDecimal laborCostAmount;

    /**
     * 间接分摊支出（万元）
     * <p>在研项目字段；非必填；实际发生额，为空表示未填写</p>
     */
    private BigDecimal indirectAllocationAmount;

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
