package com.sf.biz.model.vo.budget;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.DataTypeEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.apache.poi.util.StringUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BudgetConfigPreviewDetailVO {

    /*============数据量大，统一缩写===========*/

    /**
     * ID X轴
     */
    private Long rowId;

    /**
     * ID Y轴
     */
    private Long columnId;


    /**
     * 名称
     */
    private String name;

    /**
     * 列分组名（如：上年 / 本年），仅表头列使用
     */
    private String groupName;


    /**
     * 配置类型 0 常规 1 小计 2 合计 3 可输入
     */
    private BudgetConfigTypeEnum configType;


    /**
     * 填写值
     */
    private String value;


    /**
     * 操作类型
     */
    private OperationTypeEnum operationType;


    /**
     * 操作类型
     */
    private DataTypeEnum dataType;


    /**
     * 序号
     */
    @JsonIgnore
    private Integer sort;

    /**
     * 序号
     */
    @JsonIgnore
    private Integer level;

    /**
     * 父级ID
     */
    @JsonIgnore
    private Long parentId;

    /**
     * 本行自身的金额单元格（科目行汇总值）
     * <p>有明细时，科目行的金额放在这里；明细行仍用 children 放金额单元格。</p>
     */
    private List<BudgetConfigPreviewDetailVO> valueList = new ArrayList<>();

    /**
     * 子节点
     */
    private List<BudgetConfigPreviewDetailVO> children = new ArrayList<>();

    public BudgetConfigPreviewDetailVO(BudgetConfigTypeEnum configType, String name, Long rowId,Long parentId,Integer level,Integer sort) {
        this.configType = configType;
        this.name = name;
        this.rowId = rowId;
        this.columnId = level.longValue();
        this.parentId = parentId;
        this.sort = sort;
        this.level = level;
    }

    public BudgetConfigPreviewDetailVO(Long columnId, String name) {
        this.columnId = columnId;
        this.name = name;
        this.configType = BudgetConfigTypeEnum.NORMAL;
        this.operationType = OperationTypeEnum.NORMAL;
    }

    public BudgetConfigPreviewDetailVO addChildren(BudgetConfigPreviewDetailVO Vo) {
        BudgetConfigPreviewDetailVO configPreviewDetailVO = new BudgetConfigPreviewDetailVO(Vo.getColumnId(), StrUtil.EMPTY);
        configPreviewDetailVO.setDataType(Vo.getDataType());
        configPreviewDetailVO.setConfigType(BudgetConfigTypeEnum.INPUT);
        return configPreviewDetailVO;
    }

    public BudgetConfigPreviewDetailVO(Integer columnId, String name) {
        this(columnId.longValue(), name);
    }


    public BudgetConfigPreviewDetailVO(Integer columnId, String name, DataTypeEnum dataType) {
        this(columnId, name);
        this.dataType = dataType;
    }

    public static BudgetConfigPreviewDetailVO  makeCopy(Integer columnId, String name, DataTypeEnum dataType) {
        BudgetConfigPreviewDetailVO vo = new BudgetConfigPreviewDetailVO(columnId,name,dataType);
        vo.setConfigType(BudgetConfigTypeEnum.COPY);
        return vo;
    }
}
