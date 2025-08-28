package com.ht.cloud.model.dto.seq;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import lombok.Data;

@Data
public class RemoveUserSeqDTO extends QuerySatelliteDTO {

    /**
     * 主键-雪花算法
     */
    private Long id;

}
