package com.sf.biz.model.dto.project;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 项目批量保存行DTO
 * <p>字段集与 {@link com.sf.biz.model.dto.project.ProjectCreateDTO} 一致，
 * 前端把「项目导入解析」接口返回的行数据原样回传即可。</p>
 * <p><b>人员与部门只接受 ID</b>：本 DTO 不含负责人/部门的名称字段，
 * 导入结果中的 {@code projectLeaderName}、{@code responsibleDeptName} 会被忽略，
 * 只以 {@code projectLeaderId}、{@code responsibleDeptId} 落库，不保存中文名称。</p>
 * <p>校验在服务端逐行汇总（见
 * {@link com.sf.biz.service.impl.ProjectImportServiceImpl#batchSave}）：
 * 除「用户初步诉求」「项目代号」外全部必填（项目代号留空时由系统按项目类型自动生成）；项目状态类型为「在研」（签约转化，2）时
 * 在研扩展字段必填，「市场开拓」（1）时忽略这些字段；任一行不合法则整批不落库。</p>
 * <p><b>中文名说明</b>：{@code projectCategory} 的中文名为「项目类型」，
 * {@code productCategory} 的中文名为「项目分类」，{@code projectType} 的中文名为「项目状态类型」。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "项目批量保存行，字段与项目创建DTO一致；负责人与部门只接受ID")
@Data
public class ProjectBatchSaveRowDTO {

    /**
     * Excel 行号（导入解析时返回，仅用于错误定位）
     * <p>非必填；不传时按提交顺序取序号</p>
     */
    @Schema(description = "Excel 行号，仅用于错误定位")
    private Integer rowNum;

    /**
     * 项目代号
     * <p>选填；作为同一性判据：命中已有项目则复用该记录并转为在研，未命中则以该代号新建；
     * 留空则由系统按项目类型的编号规则自动生成</p>
     */
    @Schema(description = "项目代号，选填；命中已有项目则复用该记录并转为在研，未命中则以该代号新建；留空则由系统按项目类型自动生成")
    private String projectNumber;

    /**
     * 项目名称（必填，最长 200 字）
     */
    @Schema(description = "项目名称，必填，最长200字")
    private String projectName;

    /**
     * 项目类型（必填，决定项目代号的生成规则）
     */
    @Schema(description = "项目类型，必填；枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发")
    private ProjectCodeRule projectCategory;

    /**
     * 项目分类（必填：1-整星/平台，2-单机产品/软件，3-地面设备/服务）
     */
    @Schema(description = "项目分类，必填；枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务")
    private ProjectProductCategoryEnum productCategory;

    /**
     * 用户（必填，委托方/客户单位名称，最长 200 字）
     */
    @Schema(description = "用户，必填；委托方/客户单位名称，最长200字")
    private String userName;

    /**
     * 项目负责人人员ID（必填，只接受ID，不接受中文姓名）
     */
    @Schema(description = "项目负责人人员ID，必填；只接受ID，不接受中文姓名")
    private Long projectLeaderId;

    /**
     * 责任部门ID（必填，只接受ID，不接受中文部门名）
     */
    @Schema(description = "责任部门ID，必填；只接受ID，不接受中文部门名")
    private Long responsibleDeptId;

    /**
     * 用户初步诉求（非必填，最长 1000 字）
     */
    @Schema(description = "用户初步诉求，非必填，最长1000字")
    private String userInitialDemand;

    /**
     * 项目状态类型（必填：1-市场开拓，2-在研/签约转化）
     */
    @Schema(description = "项目状态类型，必填；1-市场开拓，2-在研（签约转化）")
    private ProjectTypeEnum projectType;

    /**
     * 合同总额（万元）（在研字段，项目类型为2时必填）
     */
    @Schema(description = "合同总额（万元），在研字段，项目类型为2时必填")
    private BigDecimal contractAmount;

    /**
     * 是否签署合同（在研字段，项目类型为2时必填）
     */
    @Schema(description = "是否签署合同，在研字段，项目类型为2时必填")
    private Boolean signedContract;

    /**
     * 交付时间（在研字段，项目类型为2时必填，格式 yyyy-MM-dd）
     */
    @Schema(description = "交付时间，在研字段，项目类型为2时必填，格式 yyyy-MM-dd")
    private LocalDate deliveryDate;

    /**
     * 直接成本支出上限额（万元）（在研字段，项目类型为2时必填）
     */
    @Schema(description = "直接成本支出上限额（万元），在研字段，项目类型为2时必填")
    private BigDecimal directCostLimit;

    /**
     * 人工支出上限额（万元）（在研字段，项目类型为2时必填）
     */
    @Schema(description = "人工支出上限额（万元），在研字段，项目类型为2时必填")
    private BigDecimal laborCostLimit;

    /**
     * 间接分摊支出上限额（万元）（在研字段，项目类型为2时必填）
     */
    @Schema(description = "间接分摊支出上限额（万元），在研字段，项目类型为2时必填")
    private BigDecimal indirectAllocationLimit;

    /**
     * 目标利润（万元）（在研字段，项目类型为2时必填）
     */
    @Schema(description = "目标利润（万元），在研字段，项目类型为2时必填")
    private BigDecimal targetProfit;

    /**
     * 已收款（万元）（在研字段，非必填）
     */
    @Schema(description = "已收款（万元），在研字段，非必填")
    private BigDecimal receivedAmount;

    /**
     * 到期未收款（万元）（在研字段，非必填）
     */
    @Schema(description = "到期未收款（万元），在研字段，非必填")
    private BigDecimal dueUnreceivedAmount;

    /**
     * 直接成本支出（万元）（在研字段，非必填，实际发生额）
     */
    @Schema(description = "直接成本支出（万元），在研字段，非必填；实际发生额")
    private BigDecimal directCostAmount;

    /**
     * 人工支出（万元）（在研字段，非必填，实际发生额）
     */
    @Schema(description = "人工支出（万元），在研字段，非必填；实际发生额")
    private BigDecimal laborCostAmount;

    /**
     * 间接分摊支出（万元）（在研字段，非必填，实际发生额）
     */
    @Schema(description = "间接分摊支出（万元），在研字段，非必填；实际发生额")
    private BigDecimal indirectAllocationAmount;

    /**
     * 周进展列表（非必填，随项目一并落库）
     */
    @Schema(description = "周进展列表，非必填；来源为导入模板动态列「本周工作进展（截至X月X日）」")
    private List<ProjectWeeklyProgressDTO> weeklyProgress;

}
