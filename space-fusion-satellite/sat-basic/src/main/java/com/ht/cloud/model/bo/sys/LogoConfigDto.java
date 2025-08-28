package com.ht.cloud.model.bo.sys;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LogoConfigDto {

    /**
     * 用户来源
     */
    private String source;

    /**
     * 菜单Logo
     */
    private String menuLogo = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/sat-manager/system/qxsj-menu-logo.png";

    /**
     * 大屏Logo
     */
    private String screenLogo = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/sat-manager/system/qxsj-screen-logo.png";

    public LogoConfigDto(String source) {
        this.source = source;
    }
}
