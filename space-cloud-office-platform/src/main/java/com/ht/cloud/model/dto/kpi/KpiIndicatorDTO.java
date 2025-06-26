package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiIndicatorDTO {

    private Long id;

    /**
     * 指标名称，例如：服务满意度
     */
    @NotBlank(message = "指标名称不能为空")
    @Size(max = 50, message = "指标名称长度不能超过50个字符")
    private String name;

    /**
     * 指标编号，唯一，例如：KPI001
     */
    @NotBlank(message = "指标编号不能为空")
    private String code;

    /**
     * 指标分类ID，例如：客户服务类、财务类
     */
    @NotNull(message = "指标分类不能为空")
    private Long categoryId;

    /**
     * 指标性质：定性1 或 定量0
     */
    @NotNull(message = "指标性质不能为空")
    @Min(value = 0, message = "指标性质只能为0或1")
    @Max(value = 1, message = "指标性质只能为0或1")
    private Integer type;

    /**
     * 分值范围下限，默认0
     */
    @NotNull(message = "分值下限不能为空")
    @Min(value = 0, message = "分值下限不能小于0")
    @Max(value = 100, message = "分值上限必须小于100")
    private Integer scoreMin;

    /**
     * 分值范围上限，默认100
     */
    @NotNull(message = "分值上限不能为空")
    @Min(value = 1, message = "分值上限必须大于0")
    @Max(value = 100, message = "分值上限必须小于100")
    private Integer scoreMax;

    /**
     * 适用范围，部门ID整型数组
     */
    private String deptIds;

    /**
     * 适用范围，部门ID整型列表
     */
    @NotEmpty(message = "部门列表不能为空")
    private List<Long> deptIdList;

    /**
     * 指标说明，描述评分或评估细则
     */
    @Size(max = 1000, message = "指标说明长度不能超过1000个字符")
    private String description;

    /**
     * 处理数据方法
     */
    public void processData() {
        if(CollectionUtil.isNotEmpty(deptIdList)){
            // 转换成String List
            deptIds = JacksonUtil.toJsonString(deptIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            deptIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
    }


} 