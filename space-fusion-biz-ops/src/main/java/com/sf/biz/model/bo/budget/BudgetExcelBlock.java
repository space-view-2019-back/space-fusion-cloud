package com.sf.biz.model.bo.budget;

import com.sf.biz.model.enums.ProjectTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel 解析块：预研项目（=开拓项目）/ 型号项目（=立项项目）
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
public class BudgetExcelBlock {

    /**
     * 块名（预研项目 / 型号项目）
     */
    private String blockName;

    /**
     * 对应系统项目类型
     */
    private ProjectTypeEnum projectType;

    /**
     * 块根节点
     */
    private BudgetExcelNode root;

    /**
     * 块内全部节点（含根）
     */
    private List<BudgetExcelNode> nodes = new ArrayList<>();

}
