package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class QueryParamBO {
    private Integer queryType;
    private List<Long> satelliteIds;
    private List<Long> userIds;
    private List<Long> paramIds;
}
