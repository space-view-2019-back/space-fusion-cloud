package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wang
 * @since 2023-03-24
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RParamReportPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long paramReportId;

    private Long permissionId;

    public RParamReportPermission(Long paramReportId, Long permissionId) {
        this.paramReportId = paramReportId;
        this.permissionId = permissionId;
    }
}
