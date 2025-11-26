package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.core.model.enums.SfProcessStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_data_process")
@NoArgsConstructor
@AllArgsConstructor
public class RDataProcess implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 请求ID，每次流程传教，都要生成一个
     */
    private Long requestId;

    /**
     * 原数据ID
     */
    private Long dataId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 最后更新人
     */
    private LocalDateTime updatedAt;

    /**
     * 最后更新时间
     */
    private Long updatedBy;


    /**
     * 审批流程ID（OA）
     */
    private Long processId;

    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;

    /**
     * 流程锁定
     */
    private boolean processLock;

    public RDataProcess(Long requestId, Long dataId) {
        this.requestId = requestId;
        this.dataId = dataId;
        this.createdAt = LocalDateTime.now();
        this. processStatus = SfProcessStatusEnum.IN_PROGRESS;
        this.processLock  = true;
        this.id  = IdUtil.getSnowflakeNextId();
    }

    public static RDataProcess createCompletedEty(Long requestId, Long dataId) {
        RDataProcess rDataProcess = new RDataProcess(requestId, dataId);
        rDataProcess.setProcessStatus(SfProcessStatusEnum.COMPLETED);
        return rDataProcess;
    }
}
