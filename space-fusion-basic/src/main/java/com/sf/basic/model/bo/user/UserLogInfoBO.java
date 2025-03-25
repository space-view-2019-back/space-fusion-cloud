package com.sf.basic.model.bo.user;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class UserLogInfoBO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long userId;
    private String userName;
    private String action;
    private LocalDateTime time;

    public UserLogInfoBO(Long userId, String action) {
        super();
        this.userId = userId;
        this.action = action;
    }

    public UserLogInfoBO(Long userId, String userName, LocalDateTime time, String action) {
        super();
        this.userId = userId;
        this.userName = userName;

        this.time = time;
        this.action = action;
    }

}
