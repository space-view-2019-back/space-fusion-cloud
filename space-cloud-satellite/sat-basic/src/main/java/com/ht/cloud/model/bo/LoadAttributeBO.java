package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.commons.lang3.StringUtils;

@Data
@EqualsAndHashCode(callSuper = false)
public class LoadAttributeBO {

    private String code;
    private String desc;
    private String value = StringUtils.EMPTY;

}
