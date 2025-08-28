package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.enums.AuthRangeEnum;
import com.ht.cloud.model.enums.AuthTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class SaveAuthRangeDto extends QuerySatelliteDTO {

    /**
     * id
     */
    private Long id;

    /**
     * 授权名称
     */
    @NotBlank
    private String authName;

    /**
     * 分组名称
     */
    private String groupName;

    /**
     * 授权类型
     */
    @NotNull
    private AuthTypeEnum authType;

    /**
     * 授权范围
     */
    @NotNull
    private AuthRangeEnum authRange = AuthRangeEnum.PRIVATE;

    /**
     * 关联ID
     */
    private Long refId;

    /**
     * 关联ID集合
     */
    private List<Long> refIds = new ArrayList<>();

    /**
     * 授权ID集合
     */
    private List<Long> authIds;

    /**
     * 授权详情
     */
    private String authDetail;

    public RAuthRange transEty(Long createAt) {
        RAuthRange rAuthRange = new RAuthRange(id, authName, getSatelliteId(), authType, authRange, createAt, authIds, authDetail);
        rAuthRange.setGroupName(groupName);
        return rAuthRange;
    }


}
