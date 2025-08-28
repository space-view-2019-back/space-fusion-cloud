package com.ht.cloud.model.bo.user;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UserCacheSatellite implements Serializable, Cloneable {

    private static final long serialVersionUID = 1L;

    private List<UserCachePackage> cachePackageList = new ArrayList<>();

    private Long satelliteId;

    public UserCacheSatellite(Long satelliteId) {
        this.satelliteId = satelliteId;
    }
}
