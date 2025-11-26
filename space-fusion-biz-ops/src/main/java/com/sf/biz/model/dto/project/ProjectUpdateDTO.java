package com.sf.biz.model.dto.project;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * 项目更新DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectUpdateDTO {

    /**
     * 项目ID
     */
    @NotNull(message = "项目ID不能为空")
    private Long id;

    /**
     * 项目的全称
     */
    @NotBlank(message = "项目名称不能为空")
    private String projectName;

    /**
     * 项目的缩写或简称
     */
    private String projectAbbreviation;

    /**
     * 项目的唯一业务编号
     */
    @NotBlank(message = "项目编号不能为空")
    private String projectNumber;

    /**
     * 该项目记录的编制人姓名
     */
    private String creatorUserId;

    /**
     * 记录的创建时间
     */
    private LocalDate creationDate;

    /**
     * 描述项目的一些关键属性或标签
     */
    private String projectAttributes;

    /**
     * 项目的经费来源，例如：国家拨款、自筹等
     */
    private String fundingSource;

    /**
     * 项目的最终用户或客户名称
     */
    private String customerName;

    /**
     * 项目立项的依据、背景文件或政策
     */
    private String establishmentBasis;

    /**
     * 项目的负责人ID
     */
    @NotNull(message = "项目负责人不能为空")
    private Long projectLeaderId;

    /**
     * 项目的预计研制周期
     */
    private String developmentCycle;

    /**
     * 项目完成后需要交付的成果物清单或描述
     */
    private String deliverables;

    /**
     * 项目的正式启动日期
     */
    private LocalDate startTime;

    /**
     * 项目所属的类别，例如：型号、武器装备、技术服务
     */
    private String projectCategory;

    /**
     * 项目的详细背景介绍
     */
    private String projectBackground;

    /**
     * 其他需要补充说明的事项
     */
    private String otherNotes;

    /**
     * 审批信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

}
