package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BaseEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;


    /**
     * 创建时间
     */
    protected LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    protected Long createdBy;

    /**
     * 更新时间
     */
    protected LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    protected Long updatedBy;

    /**
     * 删除标识
     */
    protected DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;

    public void pushCreatedInfo(Long createdBy) {
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
        this.pushUpdatedInfo(createdBy);
    }

    public void pushUpdatedInfo(Long updatedBy) {
        this.updatedBy = updatedBy;
        this.updatedAt = LocalDateTime.now();
    }
}
