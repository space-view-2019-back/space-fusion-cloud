package com.sf.core.model.bo.ding;

import cn.hutool.core.util.RandomUtil;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingCardNotifyVO {

    /**
     * 数据ID
     */
    private Long dataId;

    private String randomKey1;

    private String randomKey2;

    public DingCardNotifyVO(Long dataId) {
        this.randomKey1 = RandomUtil.randomString(10);
        this.dataId = dataId;
        this.randomKey2 = RandomUtil.randomString(10);
    }

    public String toAesMessage() {
        return AESUtil.encrypt(JacksonUtil.toJsonString(this));
    }

    public static void main(String[] args) {
        System.out.println(new DingCardNotifyVO(1555462090354814979L).toAesMessage());
    }

}
