package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 项目详情VO
 * <p>字段集：项目名称、项目代号、项目类型、项目分类、用户、项目负责人、用户初步诉求、项目状态类型</p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目详情VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectVO {

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long id;

    /**
     * 项目名称
     * <p>必填；项目全称，最长 200 字</p>
     */
    @Schema(description = "项目名称，必填；项目全称，最长200字")
    private String projectName;

    /**
     * 项目代号
     * <p>由系统按项目类型的编号规则自动生成，如 XH21015</p>
     */
    @Schema(description = "项目代号，必填；系统自动生成，如 XH21015")
    private String projectNumber;

    /**
     * 项目类型
     * <p>枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发</p>
     */
    @Schema(description = "项目类型，必填；枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发")
    private ProjectCodeRule projectCategory;

    /**
     * 项目分类
     * <p>枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务</p>
     */
    @Schema(description = "项目分类，必填；枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务")
    private ProjectProductCategoryEnum productCategory;

    /**
     * 用户
     * <p>委托方/客户单位名称</p>
     */
    @Schema(description = "用户，必填；委托方/客户单位名称")
    private String userName;

    /**
     * 项目负责人
     * <p>人员ID</p>
     */
    @Schema(description = "项目负责人人员ID，必填")
    private Long projectLeaderId;

    /**
     * 项目负责人姓名
     */
    @Schema(description = "项目负责人姓名")
    private String projectLeaderName;

    /**
     * 责任部门
     * <p>部门ID</p>
     */
    @Schema(description = "责任部门ID，必填；部门主数据ID")
    private Long responsibleDeptId;

    /**
     * 责任部门名称
     * <p>按部门ID回填</p>
     */
    @Schema(description = "责任部门名称")
    private String responsibleDeptName;

    /**
     * 用户初步诉求
     */
    @Schema(description = "用户初步诉求，非必填")
    private String userInitialDemand;

    /**
     * 项目类型
     * <p>必填；枚举：1-开拓项目，2-立项项目</p>
     */
    @Schema(description = "项目类型，必填；枚举：1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

    /**
     * 项目状态
     * <p>枚举：1-推进中 2-转订单 3-关闭；创建时初始化为「推进中」</p>
     */
    @Schema(description = "项目状态；枚举：1-推进中 2-转订单 3-关闭")
    private ProjectStatusEnum projectStatus;

    /**
     * 转订单金额（万元）
     * <p>状态流转为「转订单」时写入，创建时为空</p>
     */
    @Schema(description = "转订单金额（万元），非必填；状态为转订单时写入")
    private BigDecimal orderAmount;

    /**
     * 合同总额（万元）
     * <p>在研字段</p>
     */
    @Schema(description = "合同总额（万元），在研字段")
    private BigDecimal contractAmount;

    /**
     * 是否签署合同
     * <p>在研字段；true-是，false-否</p>
     */
    @Schema(description = "是否签署合同，在研字段；true-是，false-否")
    private Boolean signedContract;

    /**
     * 交付时间
     * <p>在研字段</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "交付时间，在研字段")
    private LocalDate deliveryDate;

    /**
     * 直接成本支出上限额（万元）
     * <p>在研字段；为空表示不设上限</p>
     */
    @Schema(description = "直接成本支出上限额（万元），在研字段；为空表示不设上限")
    private BigDecimal directCostLimit;

    /**
     * 人工支出上限额（万元）
     * <p>在研字段；为空表示不设上限</p>
     */
    @Schema(description = "人工支出上限额（万元），在研字段；为空表示不设上限")
    private BigDecimal laborCostLimit;

    /**
     * 间接分摊支出上限额（万元）
     * <p>在研字段；为空表示不设上限</p>
     */
    @Schema(description = "间接分摊支出上限额（万元），在研字段；为空表示不设上限")
    private BigDecimal indirectAllocationLimit;

    /**
     * 目标利润（万元）
     * <p>在研字段</p>
     */
    @Schema(description = "目标利润（万元），在研字段")
    private BigDecimal targetProfit;

    /**
     * 已收款（万元）
     * <p>在研字段</p>
     */
    @Schema(description = "已收款（万元），在研字段")
    private BigDecimal receivedAmount;

    /**
     * 到期未收款（万元）
     * <p>在研字段</p>
     */
    @Schema(description = "到期未收款（万元），在研字段")
    private BigDecimal dueUnreceivedAmount;

    /**
     * 直接成本支出（万元）
     * <p>在研字段；实际发生额</p>
     */
    @Schema(description = "直接成本支出（万元），在研字段；实际发生额")
    private BigDecimal directCostAmount;

    /**
     * 人工支出（万元）
     * <p>在研字段；实际发生额</p>
     */
    @Schema(description = "人工支出（万元），在研字段；实际发生额")
    private BigDecimal laborCostAmount;

    /**
     * 间接分摊支出（万元）
     * <p>在研字段；实际发生额</p>
     */
    @Schema(description = "间接分摊支出（万元），在研字段；实际发生额")
    private BigDecimal indirectAllocationAmount;

    /**
     * 是否来源于同步数据
     */
    @Schema(description = "是否来源于同步数据")
    private boolean fromSync;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    @Schema(description = "创建人ID")
    private Long createdBy;

    /**
     * 创建人姓名
     */
    @Schema(description = "创建人姓名")
    private String createdByName;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    @Schema(description = "更新人ID")
    private Long updatedBy;

    /**
     * 更新人姓名
     */
    @Schema(description = "更新人姓名")
    private String updatedByName;

}
