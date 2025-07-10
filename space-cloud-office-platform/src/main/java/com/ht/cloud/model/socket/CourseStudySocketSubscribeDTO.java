package com.ht.cloud.model.socket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.websocket.Session;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseStudySocketSubscribeDTO {


    /**
     * 课程内容ID
     */
    @NotBlank
    private Long dataId;

    /**
     * 授权token
     */
    @NotBlank
    private String auth;


    /**
     * 是否来源于培训
     */
    private boolean training;

    /**
     * 当前用户登录的ID
     */
    private Long loginId;

    public String subscribeKey(){
        return String.format("sub_%s_%s",loginId,dataId);
    }

}
