package com.sf.biz.model.vo.contract;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNatureEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同收藏列表VO（收藏信息 + 合同基础信息）
 */
@Schema(description = "合同收藏列表VO")
@Data
@NoArgsConstructor
public class ContractFavoriteVO {

    @Schema(description = "收藏记录ID")
    private Long favoriteId;

    @Schema(description = "合同ID")
    private Long contractId;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "合同编号")
    private String contractNumber;

    @Schema(description = "对方单位")
    private String counterpartyUnit;

    @Schema(description = "项目合同类型：RECEIVABLE-收款合同，EXPENDITURE-付款合同")
    private ContractNatureEnum contractNature;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "签署时间，格式 yyyy-MM-dd")
    private LocalDate signingDate;

    @Schema(description = "采购方式")
    private String procurementMethod;

    @Schema(description = "合同经办人ID")
    private Long contractHandlerId;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "收藏时间，格式 yyyy-MM-dd HH:mm:ss")
    private LocalDateTime favoritedAt;
}
