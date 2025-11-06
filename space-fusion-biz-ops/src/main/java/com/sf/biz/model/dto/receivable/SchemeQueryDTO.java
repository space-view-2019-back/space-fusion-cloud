package com.sf.biz.model.dto.receivable;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BRevenueScheme;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeQueryDTO extends Page<BRevenueScheme> {

    private String schemeName;

}
