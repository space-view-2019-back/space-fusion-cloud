package com.sf.basic.model.bo.user;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLoginLimit implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 最大错误次数
     */
    @Builder.Default
    private Integer errorSize = 3;

    /**
     * 等待分钟
     */
    @Builder.Default
    private Integer waitMinute = 10;

    /**
     * 等待时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime waitTime;

    public UserLoginLimit(Integer errorSize, Integer waitMinute) {
        this.errorSize = errorSize;
        this.waitMinute = waitMinute;
    }
}
