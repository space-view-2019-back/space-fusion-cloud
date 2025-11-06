package com.sf.biz.model.vo.version;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.DataVersionHandleEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataVersionQueryVO {

    /**
     * ID
     */
    private Long id;

    /**
     * 版本类型
     */
    private DataVersionEnum versionType;

    /**
     * 数据ID
     */
    private Long dataId;

    /**
     * 版本数据（JSON）
     */
    private String versionData;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;


    /**
     * 改变数据（JSON）
     */
    private String changeData;

    /**
     * 处理类型（1数据变动，2审批回退）
     */
    private DataVersionHandleEnum handleType;

    /**
     * 请求ID
     */
    private  Long requestId;


}
