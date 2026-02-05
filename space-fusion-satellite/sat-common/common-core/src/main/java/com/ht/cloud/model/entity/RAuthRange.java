package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.enums.AuthRangeEnum;
import com.ht.cloud.model.enums.AuthTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-11-14
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_auth_range")
public class RAuthRange implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 授权名称
     */
    private String authName;

    /**
     * 分组名称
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
    private List<Long> authIds;

    /**
     * 创建人
     */
    private Long createAt;

    public static List<Long> transListId(String refIds) {
        if (StrUtil.isBlank(refIds)) {
            return new ArrayList<>();
        }
        return JacksonUtil.jsonToList(refIds, Long.class);
    }

    public String transRefId(List<Long> refIds) {
        List<Long> list = transListId(this.refIds);
        refIds.forEach(item->{
            if (!list.contains(item)) {
                list.add(item);
            }
        });
        return JacksonUtil.toJsonString(list);
    }

    public RAuthRange(Long id, String authName, Long satelliteId, AuthTypeEnum authType, AuthRangeEnum authRange, Long createAt, List<Long> authIds, String authDetail) {
        this.id = id;
        this.authName = authName;
        this.satelliteId = satelliteId;
        this.authType = authType;
        this.authRange = authRange;
        this.createAt = createAt;
        this.authIds = authIds;
        this.authDetail = authDetail;
    }


}
