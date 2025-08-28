package com.ht.cloud.model.bo;

import com.sf.core.model.bo.user.LoginUserInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUserAuthSatellite {

    private LoginUserInfo userInfo;

    private List<Long> satelliteIds;

    public boolean isCommonUser() {
        return userInfo.isCommonUser();
    }

    public LoginUserAuthSatellite(LoginUserInfo userInfo) {
        this.userInfo = userInfo;
        this.satelliteIds = new ArrayList<>();
    }
}
