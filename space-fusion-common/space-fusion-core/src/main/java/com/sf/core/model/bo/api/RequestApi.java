package com.sf.core.model.bo.api;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.enums.ApiTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestApi {

    /**
     * API路径（不含微服务名，是为了减少传输）
     */
    private String apiPath;

    /**
     * API 类型
     */
    private ApiTypeEnum type;

    /**
     * 卫星关联
     */
    private boolean satellite;

    public RequestApi(String apiPath, SatPermission permission) {
        this.apiPath = apiPath;
        this.type = permission.type();
        this.satellite = permission.satellite();
    }

    public RequestApi(ApiTypeEnum type) {
        this.type = type;
    }

    public boolean needValid() {
        return isSatellite() && ApiTypeEnum.OPEN_API.equals(type);
    }
}
