package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-11-14
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_ding_process")
public class RDingProcess  implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 数据ID
     */
    private Long dataId;

    /**
     * 钉钉流程ID
     */
    private Long dingInstancesId;

    /**
     * 钉钉CODE，用于聚合
     */
    private String processCode;

    public RDingProcess(Long dataId, Long dingInstancesId, String processCode) {
        this.dataId = dataId;
        this.dingInstancesId = dingInstancesId;
        this.processCode = processCode;
    }

}
