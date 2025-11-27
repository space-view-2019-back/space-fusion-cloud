package com.sf.schedule.model.vo;

import com.sf.schedule.model.entity.BDynamicFormGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 动态表单分组及表单列表VO
 * 继承DynamicFormGroupVO，扩展表单列表字段
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DynamicFormGroupWithFormsVO extends BDynamicFormGroup {

    /**
     * 表单列表
     */
    private List<DynamicFormMetadataInGroupVO> formList;
}

