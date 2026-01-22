package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 人事导入kpi数据
 * </p>
 *
 * @author Wh
 * @since 2026-01-22
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_kpi_import_record")
public class BKpiImportRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考核名称
     */
    private String planName;

    /**
     * 当前考核用户id
     */
    private Long examUserId;

    /**
     * 级别
     */
    private String level;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 更新人ID
     */
    private Long updateBy;

    /**
     * 导入人用户Id
     */
    private Long importUserId;
}
