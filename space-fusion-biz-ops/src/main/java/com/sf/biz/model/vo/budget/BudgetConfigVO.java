package com.sf.biz.model.vo.budget;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BudgetConfigVO {

    /**
     * ID
     */
    private Long id;


    /**
     * 父级ID
     */
    @JsonIgnore
    private Long parentId;


    /**
     * 名称
     */
    private String name;


    /**
     * 序号
     */
    private Integer sort;


    /**
     * 层级
     */
    private Integer level;

    /**
     * 配置类型 0 常规 1 小计 2 合计 3 可输入
     */
    private BudgetConfigTypeEnum configType;



    /**
     * 配置类型 0 常规 1 小计 2 合计 3 可输入
     */


    private List<BudgetConfigVO> children = new ArrayList<>();

    public BudgetConfigVO(Long id, Long parentId, String name, Integer sort,Integer level, BudgetConfigTypeEnum configType) {
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.sort = sort;
        this.level = level;
        this.configType = configType;
    }
}
