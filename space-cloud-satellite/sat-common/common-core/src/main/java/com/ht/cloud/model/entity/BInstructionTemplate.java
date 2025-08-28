package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.InstructionTemplateType;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-06
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BInstructionTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板描述
     */
    private String description;

    /**
     * 创建人ID，对应s_user表ID
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人id
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 卫星ID，对应b_satellite表ID
     */
    private Long satelliteId;

    /**
     * 模板类型，1-数传 2-成像
     */
    private InstructionTemplateType type;

    /**
     * 模板显示顺序
     */
    private Integer sort;

    /**
     * 对外开放API
     */
    private boolean openApi;

    /**
     * 模板创建人
     */
    @TableField(exist = false)
    private UserBasicInfoVo createUser;

    /**
     * 模板更新人
     */
    @TableField(exist = false)
    private UserBasicInfoVo updateUser;

    /**
     * 任务模板中含有的块种类数据
     */
    @TableField(exist = false)
    private List<BBlockCategory> blockCategoryList;

    public BInstructionTemplate(Long id, String name, String description, Long satelliteId, InstructionTemplateType type) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.satelliteId = satelliteId;
        this.type = type;
        this.sort = 0;
    }

}
