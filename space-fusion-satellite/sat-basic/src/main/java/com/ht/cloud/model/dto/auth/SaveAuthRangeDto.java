package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.enums.AuthRangeEnum;
import com.ht.cloud.model.enums.AuthTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "保存授权范围请求参数")
public class SaveAuthRangeDto extends QuerySatelliteDTO {

    /**
     * id
     */
    @Schema(description = "授权范围ID，新增时为空，更新时必填")
    private Long id;

    /**
     * 授权名称
     */
    @NotBlank
    @Schema(description = "授权名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String authName;

    /**
     * 分组名称
     */
    @Schema(description = "分组名称")
    private String groupName;

    /**
     * 授权类型
     */
    @NotNull
    @Schema(description = "授权类型", requiredMode = Schema.RequiredMode.REQUIRED)
    private AuthTypeEnum authType;

    /**
     * 授权范围
     */
    @NotNull
    @Schema(description = "授权范围（PUBLIC/PRIVATE），默认私有", requiredMode = Schema.RequiredMode.REQUIRED)
    private AuthRangeEnum authRange = AuthRangeEnum.PRIVATE;

    /**
     * 关联ID
     */
    @Schema(description = "单个关联参数ID")
    private Long refId;

    /**
     * 关联ID集合
     */
    @Schema(description = "关联参数ID集合")
    private List<Long> refIds = new ArrayList<>();

    /**
     * 授权ID集合
     */
    @Schema(description = "授权ID集合")
    private List<Long> authIds;

    /**
     * 授权详情
     */
    @Schema(description = "授权详情")
    private String authDetail;

    public RAuthRange transEty(Long createAt) {
        RAuthRange rAuthRange = new RAuthRange(id, authName, getSatelliteId(), authType, authRange, createAt, authIds, authDetail);
        rAuthRange.setGroupName(groupName);
        return rAuthRange;
    }


}
