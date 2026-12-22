package com.sf.biz.model.vo.project;

import com.sf.biz.model.dto.project.ProjectWeeklyProgressDTO;
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 项目导入解析行
 * <p>字段名与 {@link com.sf.biz.model.dto.project.ProjectCreateDTO} 保持一致（驼峰），
 * 前端可直接取用填充项目草稿，不落库。</p>
 * <p>字段集：项目代号、项目名称、项目类型、项目分类、用户、项目负责人、责任部门、用户初步诉求、项目状态类型，
 * 以及在研扩展字段（合同总额、是否签署合同、交付时间、直接/人工/间接支出上限额、目标利润、
 * 已收款、到期未收款与直接/人工/间接实际支出额）。</p>
 * <p><b>中文名说明</b>：{@code projectCategory} 的中文名为「项目类型」，
 * {@code productCategory} 的中文名为「项目分类」，{@code projectType} 的中文名为「项目状态类型」。</p>
 * <p>人员与部门类字段返回名称（{@code projectLeaderName}、{@code responsibleDeptName}），
 * 由前端映射为主数据 ID 后再调用创建接口。</p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Schema(description = "项目导入解析行，字段与项目创建DTO一致")
@Data
public class ProjectImportRowVO {

    /**
     * Excel 行号（从 1 开始，便于前端定位）
     */
    @Schema(description = "Excel 行号")
    private Integer rowNum;

    /**
     * 项目代号（模板列名：项目代号，选填）
     * <p>作为同一性判据：传入时命中已有项目则复用该记录并转为在研，未命中则以该代号新建；
     * 留空则由系统按项目类型的编号规则自动生成</p>
     */
    @Schema(description = "项目代号，选填；传入时命中已有项目则复用该记录并转为在研，未命中则以该代号新建；留空则由系统按项目类型自动生成")
    private String projectNumber;

    /**
     * 项目名称（模板列名：项目名称）
     */
    @Schema(description = "项目名称")
    private String projectName;

    /**
     * 项目类型（模板列名：项目类型，可填标识或中文名）
     */
    @Schema(description = "项目类型：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号生成规则")
    private ProjectCodeRule projectCategory;

    /**
     * 项目分类（模板列名：项目分类，可填标识或中文名）
     */
    @Schema(description = "项目分类：1-整星/平台 2-单机产品/软件 3-地面设备/服务")
    private ProjectProductCategoryEnum productCategory;

    /**
     * 用户（模板列名：用户）
     */
    @Schema(description = "用户，委托方/客户单位名称")
    private String userName;

    /**
     * 项目负责人姓名（模板填写真实姓名）
     */
    @Schema(description = "项目负责人姓名，模板填写的真实姓名原文")
    private String projectLeaderName;

    /**
     * 项目负责人ID
     * <p>由姓名解析得到；姓名未匹配到人员时为空</p>
     */
    @Schema(description = "项目负责人ID，由负责人姓名解析得到")
    private Long projectLeaderId;

    /**
     * 责任部门名称（模板填写真实部门名称）
     */
    @Schema(description = "责任部门名称，模板填写的部门名称原文")
    private String responsibleDeptName;

    /**
     * 责任部门ID
     * <p>由部门名称解析得到；名称未匹配到部门时为空</p>
     */
    @Schema(description = "责任部门ID，由部门名称解析得到")
    private Long responsibleDeptId;

    /**
     * 用户初步诉求（模板列名：用户初步诉求）
     */
    @Schema(description = "用户初步诉求")
    private String userInitialDemand;

    /**
     * 项目状态类型：1-市场开拓，2-在研（签约转化）
     * <p>新版模板不含该列，由导入接口的 {@code type} 参数指定；在研行需补齐在研扩展字段</p>
     */
    @Schema(description = "项目状态类型：1-市场开拓，2-在研（签约转化）；由导入接口的 type 参数指定")
    private ProjectTypeEnum projectType;

    /**
     * 合同总额（万元）（模板列名：合同总额）
     */
    @Schema(description = "合同总额（万元），在研字段")
    private BigDecimal contractAmount;

    /**
     * 是否签署合同（模板列名：是否签署合同）
     */
    @Schema(description = "是否签署合同，在研字段")
    private Boolean signedContract;

    /**
     * 交付时间（模板列名：交付时间，格式 yyyy-MM-dd）
     */
    @Schema(description = "交付时间，在研字段，格式 yyyy-MM-dd")
    private LocalDate deliveryDate;

    /**
     * 直接成本支出上限额（万元）（模板列名：直接成本支出上限额）
     */
    @Schema(description = "直接成本支出上限额（万元），在研字段")
    private BigDecimal directCostLimit;

    /**
     * 人工支出上限额（万元）（模板列名：人工支出上限额）
     */
    @Schema(description = "人工支出上限额（万元），在研字段")
    private BigDecimal laborCostLimit;

    /**
     * 间接分摊支出上限额（万元）（模板列名：间接分摊支出上限额）
     */
    @Schema(description = "间接分摊支出上限额（万元），在研字段")
    private BigDecimal indirectAllocationLimit;

    /**
     * 目标利润（万元）（模板列名：目标利润）
     */
    @Schema(description = "目标利润（万元），在研字段")
    private BigDecimal targetProfit;

    /**
     * 已收款（万元）（模板列名：已收款）
     */
    @Schema(description = "已收款（万元），在研字段")
    private BigDecimal receivedAmount;

    /**
     * 到期未收款（万元）（模板列名：到期未收款）
     */
    @Schema(description = "到期未收款（万元），在研字段")
    private BigDecimal dueUnreceivedAmount;

    /**
     * 直接成本支出（万元）（模板列名：直接成本支出）
     */
    @Schema(description = "直接成本支出（万元），在研字段；实际发生额")
    private BigDecimal directCostAmount;

    /**
     * 人工支出（万元）（模板列名：人工支出）
     */
    @Schema(description = "人工支出（万元），在研字段；实际发生额")
    private BigDecimal laborCostAmount;

    /**
     * 间接分摊支出（万元）（模板列名：间接分摊支出）
     */
    @Schema(description = "间接分摊支出（万元），在研字段；实际发生额")
    private BigDecimal indirectAllocationAmount;

    /**
     * 周进展列表
     * <p>来自模板中的动态列「本周工作进展（截至X月X日）」，按周期先后排序；
     * 项目创建时随项目一并落库，后续按项目ID取列表。</p>
     */
    @Schema(description = "周进展列表，来源为模板动态列「本周工作进展（截至X月X日）」")
    private List<ProjectWeeklyProgressDTO> weeklyProgress;

}
