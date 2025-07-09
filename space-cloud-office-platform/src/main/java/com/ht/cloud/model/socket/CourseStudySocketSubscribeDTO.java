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
     * 数据iD，r_user_course_content的ID
     */
    @NotBlank
    private Long dataId;

    /**
     * 授权token
     */
    @NotBlank
    private String auth;


    /**
     * 当前用户登录的ID
     */
    private Long loginId;

    public String subscribeKey(){
        return String.format("sub_%s_%s",loginId,dataId);
    }

}
