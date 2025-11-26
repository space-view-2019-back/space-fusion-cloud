package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class BaseVersionEntity extends BaseEntity {

    /**
     * 请求ID（发起审批）
     */
    protected Long requestId;

    /**
     * 版本ID
     */
    protected Long versionId;

    public void resetVersion() {
        versionId = IdUtil.getSnowflakeNextId();
    }

    public void resetRequestId() {
        requestId = IdUtil.getSnowflakeNextId();
    }

}
