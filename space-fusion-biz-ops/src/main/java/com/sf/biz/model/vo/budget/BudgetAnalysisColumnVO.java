package com.sf.biz.model.vo.budget;

import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.DataTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 项目预算完成分析表列定义
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "项目预算完成分析表列定义")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BudgetAnalysisColumnVO {

    @Schema(description = "列号，从 1 开始")
    private Integer columnId;

    @Schema(description = "列名")
    private String name;

    @Schema(description = "分组名：上年 / 本年；科目列无分组")
    private String groupName;

    @Schema(description = "数据类型")
    private DataTypeEnum dataType;

    @Schema(description = "配置类型：0-常规，3-可输入，4-金额列，6-自动计算")
    private BudgetConfigTypeEnum configType;

    public static BudgetAnalysisColumnVO of(Integer columnId, String name, String groupName,
                                            DataTypeEnum dataType, BudgetConfigTypeEnum configType) {
        return new BudgetAnalysisColumnVO(columnId, name, groupName, dataType, configType);
    }

}
