package com.ht.cloud.model.dto.seq;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "删除用户遥测序列请求参数")
public class RemoveUserSeqDTO extends QuerySatelliteDTO {

    /**
     * 主键-雪花算法
     */
    @Schema(description = "序列ID")
    private Long id;

}
