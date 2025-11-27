package com.sf.schedule.model.vo;

import com.sf.schedule.model.entity.DynamicFormMetadata;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 动态表单元数据VO
 * 用于返回表单元数据信息给前端
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@Accessors(chain = true)
public class DynamicFormMetadataInGroupVO extends DynamicFormMetadata {

} 