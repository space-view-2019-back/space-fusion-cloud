package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sf.biz.model.bo.DiffJsonData;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_receivable_scheme")
public class BReceivableScheme implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 名称
     */
    private String schemeName;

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
     * 删除标识(1 删除 0 正常)
     */
    private DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;

    /**
     * 请求ID（发起审批）
     */
    private Long requestId;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 更改JSON
     */
    @TableField(exist = false)
    private Map<Long, DiffJsonData> diffJsonData = new HashMap<>();

    @TableField(exist = false)
    private List<RReceivableSchemeNode> nodeList = new ArrayList<>();

    public void resetVersion() {
        versionId = IdUtil.getSnowflakeNextId();
    }

    public void resetRequestId() {
        requestId = IdUtil.getSnowflakeNextId();
    }

}
