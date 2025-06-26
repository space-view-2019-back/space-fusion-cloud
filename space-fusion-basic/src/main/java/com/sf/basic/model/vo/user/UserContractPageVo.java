package com.sf.basic.model.vo.user;

import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.model.entity.SUserContract;
import lombok.Data;

@Data
public class UserContractPageVo extends SUserContract {
    /**
     * 用户名
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;

}
