package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import com.ht.cloud.model.enums.WatchDataType;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */
@Data
@NoArgsConstructor
public class SWatchRuleLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 规则ID
     */
    private Long ruleId;

    /**
     * 审批状态
     */
    private ApplyStatus applyStatus;

    /**
     * 操作状态
     */
    private OperateType operateType;

    /**
     * 描述
     */
    private String description;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 审核信息
     */
    private String applyInfo;

    /**
     * 校对信息
     */
    private String verifyInfo;


    /**
     * 版本号
     */
    private Long versionId;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    private String dataInfo;

    private WatchDataType dataType;

    private Long transmitUserId;

}
