package com.ht.cloud.model.vo.ding;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingProcessPrivateDataVo {

    private Map<String, String> cardParamMap;

}
