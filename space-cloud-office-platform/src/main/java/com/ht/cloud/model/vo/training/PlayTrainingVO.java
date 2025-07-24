package com.ht.cloud.model.vo.training;

import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.BCourse;
import com.ht.cloud.model.entity.BTraining;
import com.ht.cloud.model.vo.course.PlayCourseContentVO;
import com.ht.cloud.model.vo.course.PlayCourseVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayTrainingVO {

    /**
     * 培训ID
     */
    private Long trainingId;

    /**
     *  培训标题
     */
    private String trainingTitle;

    /**
     *  课程学习状态 0 - 进行中 1 - 已结束
     */
    private UserCourseStatusEnum trainingStatus = UserCourseStatusEnum.ING;

    /**
     * 课程内容列表
     */
    private List<PlayCourseVO> courseVOS;

    public PlayTrainingVO(BTraining training) {
        this.trainingId = training.getId();
        this.trainingTitle = training.getTitle();
    }
}
