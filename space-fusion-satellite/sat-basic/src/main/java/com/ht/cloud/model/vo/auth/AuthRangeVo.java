package com.ht.cloud.model.vo.auth;

import com.ht.cloud.model.enums.AuthRangeEnum;
import com.ht.cloud.model.enums.AuthTypeEnum;
import lombok.Data;

@Data
public class AuthRangeVo {

    /**
     * 数据ID
     */
    private Long id;

    /**
     * 授权名称
     */
    private String authName;

    /**
     * 分组名
     */
    private String groupName;

    /**
     * 关联卫星
     */
    private Long satelliteId;

    /**
     * 授权类型
     */
    private AuthTypeEnum authType;

    /**
     * 授权范围
     */
    private AuthRangeEnum authRange;

    /**
     * 关联ID集合（JSON）
     */
    private String refIds;

    /**
     * 授权详情
     */
    private String authDetail;

    /**
     * 授权ID集合
     */
    private String authIds;

    /**
     * 可编辑（F:否|T:是）
     */
    private boolean edit;

    /**
     * 创建人
     */
    private Long createAt;

    /**
     * 创建人
     */
    private String createUser;

}
