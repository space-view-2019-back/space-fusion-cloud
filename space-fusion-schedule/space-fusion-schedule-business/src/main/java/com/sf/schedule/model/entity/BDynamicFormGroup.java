package com.sf.schedule.model.entity;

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
 * 动态表单分组字典表
 * </p>
 *
 * @author Wh
 * @since 2025-09-15
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_dynamic_form_group")
public class BDynamicFormGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 分组名称
     */
    private String groupName;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 删除标记：0=正常 1=已删除
     */
    private Integer delFlag;

    /**
     * 系统id
     */
    private Long systemId;

    /**
     * 排序号
     */
    private Integer sort;
}
