package com.ht.cloud.model.entity;

import com.ht.cloud.model.dto.ding.CustomCardDataDTO;

import java.util.Map;


public abstract class DingCardEntity {

    public abstract void putCardParams(Map<String, CustomCardDataDTO> customCardDataMaps);

}
