package com.wfms.vo;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.RandomUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.util.AESUtil;
import com.wfms.util.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkInputNotifyVO {

    /**
     * 所属用户
     */
    private Long userId;

    /**
     * 有效时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime validityTime;

    private String randomKey;

    public WorkInputNotifyVO(Long userId, LocalDateTime validityTime) {
        this.userId = userId;
        this.validityTime = validityTime;
        this.randomKey = RandomUtil.randomString(5);
    }

    public String toAesMessage() {
        return AESUtil.encrypt(JacksonUtil.toJsonString(this));
    }

    public static void main(String[] args) {
        System.out.println(new WorkInputNotifyVO(10004L, LocalDateTime.now().plusMonths(1)).toAesMessage());
    }
}
