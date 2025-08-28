package com.ht.cloud.model.bo.user;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class UserCacheInfo implements Serializable, Cloneable {

    private static final long serialVersionUID = 1L;

    private Map<Long, UserCacheSatellite> cacheSatelliteMap = new HashMap<>();

}
