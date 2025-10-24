package com.sf.form.model.vo;

import com.sf.form.model.entity.BWaveModel;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 型号主表VO
 *
 * @author Wh
 * @since 2025-10-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BWaveModelVO extends BWaveModel {

    /**
     * 创建人姓名
     */
    private String createByName;

    /**
     * 更新人姓名
     */
    private String updateByName;
}
