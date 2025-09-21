package com.ht.cloud.model.dto.station;

import com.ht.cloud.model.entity.RUserSubscribeGroup;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class QueryStationDTO {

    /**
     * 地面站运营商ID
     */
    private Long providerId;


    /**
     * 站点是否启用(t-启用 f-禁用)
     */
    private Boolean status;


    /**
     * 地面站名称
     */
    private String name;

}
