package com.wfms.entity.base;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.util.QxStpUtil;

import java.time.LocalDateTime;

public class BaseEntity {

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    protected Long id;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    protected LocalDateTime createTime;

    /**
     * 创建人ID
     */
    protected Long createUserId;

    /**
     * 更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    protected LocalDateTime updateTime;

    /**
     * 更新人ID
     */
    protected Long updateUserId;

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public Long getCreateUserId() {
        return createUserId;
    }

    public void setCreateUserId(Long createUserId) {
        this.createUserId = createUserId;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Long getUpdateUserId() {
        return updateUserId;
    }

    public void setUpdateUserId(Long updateUserId) {
        this.updateUserId = updateUserId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public boolean isAdd() {
        return ObjectUtil.isNull(id);
    }

    public void setCreateInfo() {
        this.createTime = LocalDateTime.now();
        this.createUserId = SpaceFusionStpUtil.getLoginId();
    }

    public void setUpdateInfo() {
        this.updateTime = LocalDateTime.now();
        this.updateUserId = SpaceFusionStpUtil.getLoginId();
    }

}
