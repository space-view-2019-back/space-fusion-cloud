package com.sf.biz.model.dto.project;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 项目分页查询DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目分页查询DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPageQueryDTO extends Page<BProjects> {


    /**
     * 关键字
     * <p>非必填；按项目名称、项目代号模糊匹配</p>
     */
    @Schema(description = "关键字，非必填；按项目名称、项目代号模糊匹配")
    private String projectQuery;

    /**
     * 项目类型
     * <p>非必填；枚举：1-开拓项目，2-立项项目</p>
     */
    @Schema(description = "项目状态类型，非必填；枚举：1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

    /**
     * 项目类型
     * <p>非必填；枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发</p>
     */
    @Schema(description = "项目类型，非必填；枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发")
    private ProjectCodeRule projectCategory;

    /**
     * 项目分类
     * <p>非必填；枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务，精确匹配</p>
     */
    @Schema(description = "项目分类，非必填；枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务")
    private ProjectProductCategoryEnum productCategory;

    /**
     * 项目状态
     * <p>非必填；枚举：1-推进中 2-转订单 3-关闭，精确匹配</p>
     */
    @Schema(description = "项目状态，非必填；枚举：1-推进中 2-转订单 3-关闭")
    private ProjectStatusEnum projectStatus;

    /**
     * 项目负责人
     * <p>非必填；人员ID，精确匹配</p>
     */
    @Schema(description = "项目负责人人员ID，非必填；精确匹配")
    private Long projectLeaderId;

    /**
     * 是否签署合同
     * <p>在研字段；非必填；精确匹配，true-是，false-否</p>
     */
    @Schema(description = "是否签署合同，非必填；在研字段，精确匹配，true-是，false-否")
    private Boolean signedContract;

    /**
     * 交付时间-开始日期
     * <p>在研字段；非必填；范围过滤，闭区间（含当天）</p>
     */
    @Schema(description = "交付时间开始日期，非必填；在研字段，范围过滤，含当天，格式 yyyy-MM-dd")
    private LocalDate deliveryDateStart;

    /**
     * 交付时间-结束日期
     * <p>在研字段；非必填；范围过滤，闭区间（含当天）</p>
     */
    @Schema(description = "交付时间结束日期，非必填；在研字段，范围过滤，含当天，格式 yyyy-MM-dd")
    private LocalDate deliveryDateEnd;

}
