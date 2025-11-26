package com.sf.form.model.vo;

import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.FormStatusEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 动态表单元数据VO
 * 用于返回表单元数据信息给前端
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@Accessors(chain = true)
public class DynamicFormMetadataListVO extends DynamicFormMetadata {

    /**
     * 分组名称
     */
    private String groupName;

    /**
     * 表单状态显示文本
     */
    private String formStatusText;


    /**
     * 根据状态枚举设置状态文本
     */
    public DynamicFormMetadataListVO setFormStatusWithText(FormStatusEnum status) {
        this.setFormStatus(status);
        if (status != null) {
            this.formStatusText = status.getDesc();
        } else {
            this.formStatusText = "未知状态";
        }
        return this;
    }
} 