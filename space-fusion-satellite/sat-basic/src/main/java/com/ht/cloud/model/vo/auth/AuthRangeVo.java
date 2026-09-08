package com.ht.cloud.model.vo.auth;

import com.ht.cloud.model.enums.AuthRangeEnum;
import com.ht.cloud.model.enums.AuthTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "授权范围信息返回对象")
public class AuthRangeVo {

    /**
     * 数据ID
     */
    @Schema(description = "授权范围ID")
    private Long id;

    /**
     * 授权名称
     */
    @Schema(description = "授权名称")
    private String authName;

    /**
     * 分组名
     */
    @Schema(description = "分组名称")
    private String groupName;

    /**
     * 关联卫星
     */
    @Schema(description = "关联卫星ID")
    private Long satelliteId;

    /**
     * 授权类型
     */
    @Schema(description = "授权类型")
    private AuthTypeEnum authType;

    /**
     * 授权范围
     */
    @Schema(description = "授权范围（PUBLIC/PRIVATE）")
    private AuthRangeEnum authRange;

    /**
     * 关联ID集合（JSON）
     */
    @Schema(description = "关联参数ID集合（JSON字符串）")
    private String refIds;

    /**
     * 授权详情
     */
    @Schema(description = "授权详情")
    private String authDetail;

    /**
     * 授权ID集合
     */
    @Schema(description = "授权ID集合")
    private String authIds;

    /**
     * 可编辑（F:否|T:是）
     */
    @Schema(description = "是否可编辑（F:否|T:是）")
    private boolean edit;

    /**
     * 创建人
     */
    @Schema(description = "创建人ID")
    private Long createAt;

    /**
     * 创建人
     */
    @Schema(description = "创建人名称")
    private String createUser;

}
