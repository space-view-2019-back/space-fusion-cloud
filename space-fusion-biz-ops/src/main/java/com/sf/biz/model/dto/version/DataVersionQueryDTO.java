package com.sf.biz.model.dto.version;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.BRevenueScheme;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.DataVersionHandleEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataVersionQueryDTO extends Page<BDataVersion> {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;
}
