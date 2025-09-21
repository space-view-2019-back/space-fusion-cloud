package com.ht.cloud.model.bo;


import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParamVerifyInfo {

    private Long paramId;

    private Long userId;

    private BParam param;

    private BParamData paramData;

    private List<Object> valueList;
}
