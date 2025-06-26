package com.sf.basic.model.vo.user;

import com.sf.basic.model.entity.SUserAward;
import com.sf.basic.model.entity.SUserCertificate;
import lombok.Data;

@Data
public class UserCertificatePageVo extends SUserCertificate {
    /**
     * 用户名
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;

}
