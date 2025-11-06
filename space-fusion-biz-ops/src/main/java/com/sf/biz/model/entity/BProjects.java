package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import com.sf.biz.model.bo.DiffJsonData;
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
     * 唯一标识ID，主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 项目的全称
     */
    private String projectName;

    /**
     * 项目的缩写或简称
     */
    private String projectAbbreviation;

    /**
     * 项目的唯一业务编号
     */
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
     * 项目的负责人姓名
     */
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
    private Long  versionId;

    /**
     * 删除标识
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
