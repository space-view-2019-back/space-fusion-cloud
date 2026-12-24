package com.sf.biz.model.dto.project;

import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目创建DTO
 * <p>字段集：项目名称、项目类型、项目分类、用户、项目负责人、用户初步诉求、项目状态类型；
 * 在研字段：合同总额、是否签署合同、交付时间、直接/人工/间接支出上限额、目标利润、
 * 已收款、到期未收款与直接/人工/间接实际支出额。</p>
 * <p>项目代号可选：传入时按代号判定同一性——命中已有项目则复用该记录并转为在研（项目状态类型置为签约转化、
 * 项目状态置为推进中，原记录数据全部保留），未命中则以该代号新建；不传时由系统按项目类型对应的编号规则自动生成。</p>
 * <p>公共字段与项目状态类型的必填校验在服务端「新建」分支执行：命中已有项目时前端无需重复传入。</p>
 * <p><b>中文名说明</b>：字段名沿用历史命名 {@code projectCategory}（中文名「项目类型」）、
 * {@code productCategory}（中文名「项目分类」）、{@code projectType}（中文名「项目状态类型」）。</p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目创建DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCreateDTO {

    /**
     * 项目代号
     * <p>非必填；最长 100 字。传入时作为同一性判据：命中已有项目则复用该记录并转为在研
     * （项目状态置为推进中），未命中则以该代号新建；不传则由系统按编号规则自动生成</p>
     */
    @Size(max = 100, message = "项目代号长度不能超过100字符")
    @Schema(description = "项目代号，非必填；传入时命中已有项目则复用该记录并转为在研，未命中则以该代号新建；不传则系统自动生成")
    private String projectNumber;

    /**
     * 项目名称
     * <p>新建时必填；最长 200 字；全系统唯一</p>
     */
    @Size(max = 200, message = "项目名称长度不能超过200字符")
    @Schema(description = "项目名称，新建时必填，最长200字，全系统唯一")
    private String projectName;

    /**
     * 项目类型
     * <p>新建时必填；传标识（1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发），决定项目代号的生成规则</p>
     */
    @Schema(description = "项目类型，新建时必填；枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号生成规则")
    private ProjectCodeRule projectCategory;

    /**
     * 项目分类
     * <p>新建时必填；传标识（1-整星/平台 2-单机产品/软件 3-地面设备/服务），标记项目所属产品线</p>
     */
    @Schema(description = "项目分类，新建时必填；枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务")
    private ProjectProductCategoryEnum productCategory;

    /**
     * 用户
     * <p>新建时必填；委托方/客户单位名称，最长 200 字</p>
     */
    @Size(max = 200, message = "用户长度不能超过200字符")
    @Schema(description = "用户，新建时必填；委托方/客户单位名称，最长200字")
    private String userName;

    /**
     * 项目负责人
     * <p>新建时必填；人员ID</p>
     */
    @Schema(description = "项目负责人人员ID，新建时必填；项目第一责任人")
    private Long projectLeaderId;

    /**
     * 责任部门
     * <p>新建时必填；部门ID（basic 模块 b_dept 主数据）</p>
     */
    @Schema(description = "责任部门ID，新建时必填；部门主数据ID")
    private Long responsibleDeptId;

    /**
     * 用户初步诉求
     * <p>非必填；客户提出的原始需求描述，最长 1000 字</p>
     */
    @Size(max = 1000, message = "用户初步诉求长度不能超过1000字符")
    @Schema(description = "用户初步诉求，非必填；客户提出的原始需求描述，最长1000字")
    private String userInitialDemand;

    /**
     * 项目状态类型
     * <p>新建时必填；枚举：1-开拓项目，2-立项项目（签约转化，即在研）。
     * 命中已有项目代号时忽略入参，强制置为签约转化</p>
     */
    @Schema(description = "项目状态类型，新建时必填；枚举：1-开拓项目 2-立项项目（签约转化，即在研）；命中已有项目代号时强制置为签约转化")
    private ProjectTypeEnum projectType;

    /**
     * 合同总额（万元）
     * <p>在研字段；非必填；最多两位小数</p>
     */
    @Digits(integer = 16, fraction = 2, message = "合同总额最多两位小数")
    @Schema(description = "合同总额（万元），在研字段，非必填；最多两位小数")
    private BigDecimal contractAmount;

    /**
     * 是否签署合同
     * <p>在研字段；非必填；true-是，false-否</p>
     */
    @Schema(description = "是否签署合同，在研字段，非必填；true-是，false-否")
    private Boolean signedContract;

    /**
     * 交付时间
     * <p>在研字段；非必填</p>
     */
    @Schema(description = "交付时间，在研字段，非必填，格式 yyyy-MM-dd")
    private LocalDate deliveryDate;

    /**
     * 直接成本支出上限额（万元）
     * <p>在研字段；非必填；为空表示不设上限</p>
     */
    @Digits(integer = 16, fraction = 2, message = "直接成本支出上限额最多两位小数")
    @Schema(description = "直接成本支出上限额（万元），在研字段，非必填；为空表示不设上限")
    private BigDecimal directCostLimit;

    /**
     * 人工支出上限额（万元）
     * <p>在研字段；非必填；为空表示不设上限</p>
     */
    @Digits(integer = 16, fraction = 2, message = "人工支出上限额最多两位小数")
    @Schema(description = "人工支出上限额（万元），在研字段，非必填；为空表示不设上限")
    private BigDecimal laborCostLimit;

    /**
     * 间接分摊支出上限额（万元）
     * <p>在研字段；非必填；为空表示不设上限</p>
     */
    @Digits(integer = 16, fraction = 2, message = "间接分摊支出上限额最多两位小数")
    @Schema(description = "间接分摊支出上限额（万元），在研字段，非必填；为空表示不设上限")
    private BigDecimal indirectAllocationLimit;

    /**
     * 目标利润（万元）
     * <p>在研字段；非必填</p>
     */
    @Digits(integer = 16, fraction = 2, message = "目标利润最多两位小数")
    @Schema(description = "目标利润（万元），在研字段，非必填")
    private BigDecimal targetProfit;

    /**
     * 已收款（万元）
     * <p>在研字段；非必填</p>
     */
    @Digits(integer = 16, fraction = 2, message = "已收款最多两位小数")
    @Schema(description = "已收款（万元），在研字段，非必填")
    private BigDecimal receivedAmount;

    /**
     * 到期未收款（万元）
     * <p>在研字段；非必填</p>
     */
    @Digits(integer = 16, fraction = 2, message = "到期未收款最多两位小数")
    @Schema(description = "到期未收款（万元），在研字段，非必填")
    private BigDecimal dueUnreceivedAmount;

    /**
     * 直接成本支出（万元）
     * <p>在研字段；非必填；实际发生额</p>
     */
    @Digits(integer = 16, fraction = 2, message = "直接成本支出最多两位小数")
    @Schema(description = "直接成本支出（万元），在研字段，非必填；实际发生额")
    private BigDecimal directCostAmount;

    /**
     * 人工支出（万元）
     * <p>在研字段；非必填；实际发生额</p>
     */
    @Digits(integer = 16, fraction = 2, message = "人工支出最多两位小数")
    @Schema(description = "人工支出（万元），在研字段，非必填；实际发生额")
    private BigDecimal laborCostAmount;

    /**
     * 间接分摊支出（万元）
     * <p>在研字段；非必填；实际发生额</p>
     */
    @Digits(integer = 16, fraction = 2, message = "间接分摊支出最多两位小数")
    @Schema(description = "间接分摊支出（万元），在研字段，非必填；实际发生额")
    private BigDecimal indirectAllocationAmount;

    /**
     * 创建时间
     * <p>非必填；前端可显式指定历史创建时间（如数据补录），格式 yyyy-MM-dd HH:mm:ss；
     * 不传时由后端以系统当前时间落库</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间，非必填；不传则以后端系统当前时间落库，格式 yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 周进展列表
     * <p>非必填；来源为项目导入模板的动态列「本周工作进展（截至X月X日）」。
     * 随项目一并落库：以「项目ID + 周期截止日」为唯一标识，同周期重复提交只覆盖内容。</p>
     */
    @Valid
    @Schema(description = "周进展列表，非必填；来源为导入模板动态列「本周工作进展（截至X月X日）」")
    private List<ProjectWeeklyProgressDTO> weeklyProgress;

}
