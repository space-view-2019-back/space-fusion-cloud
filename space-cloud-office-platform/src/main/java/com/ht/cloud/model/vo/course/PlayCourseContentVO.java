package com.ht.cloud.model.vo.course;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import com.ht.cloud.enums.CourseContentTypeEnum;
import com.ht.cloud.enums.TransCodingStatusEnum;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.RCourseContent;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayCourseContentVO {


    /**
     * 课程内容ID
     */
    private Long contentId;

    /**
     * 课程内容标题
     */
    private String contentTitle;

    /**
     * 模块时长（VIDEO为总时长，PPT 为页码）
     */
    private Integer durationSeconds;

    /**
     * 要求的最短观看时长（秒），VIDEO 为具体秒，PPT为页码X5
     */
    private Integer requiredViewSeconds;

    /**
     * 转码状态
     */
    private TransCodingStatusEnum transCodingStatus;

    /**
     * '模块类型 (''1: VIDEO'', ''0: PPT'')'
     */
    private CourseContentTypeEnum contentType;

    /**
     * 访问地址
     */
    private List<String> filePath;



    /*============用户关联学习==========*/
    /**
     *  课程内容学习状态 0 - 进行中 1 - 已结束
     */
    private UserCourseStatusEnum contentStatus =  UserCourseStatusEnum.ING;;

    /**
     * 累积观看时长（秒）
     */
    private Integer accumulatedSeconds = 0;

    /**
     * 上次观看结束的位置（秒）
     */
    private Integer lastPositionSeconds = 0;


    public PlayCourseContentVO(RCourseContent courseContent, String host, RUserCourseContent userCourseContent) {
        this.contentId = courseContent.getId();
        this.contentTitle = courseContent.getSubTitle();
        this.durationSeconds = courseContent.getDurationSeconds();
        this.requiredViewSeconds = courseContent.getRequiredViewSeconds();
        this.transCodingStatus = courseContent.getTransCodingStatus();
        this.contentType = courseContent.getContentType();
        this.filePath = JacksonUtil.jsonToList(courseContent.getStoragePath(),String.class).stream().map(item->host+item).toList();
        if(ObjectUtil.isNotNull(userCourseContent)){
            setUserInfo(userCourseContent);
        }
    }

    public void setUserInfo( RUserCourseContent userCourseContent) {
        this.contentStatus = userCourseContent.getStatus();
        this.accumulatedSeconds = userCourseContent.getAccumulatedSeconds();
        this.lastPositionSeconds = userCourseContent.getLastPositionSeconds();

    }

}
