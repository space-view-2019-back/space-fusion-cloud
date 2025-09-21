package com.ht.cloud.model.bo;


import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class CxwPushConfig {

    @NotEmpty
    private List<CxwPushDetailConfig> detailConfigList;

}
