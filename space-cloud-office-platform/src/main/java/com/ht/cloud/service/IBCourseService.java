package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.dto.course.SaveCourseDTO;
import com.ht.cloud.model.entity.BCourse;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.course.PlayCourseVO;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
public interface IBCourseService extends IService<BCourse> {

    void saveData(@Valid SaveCourseDTO saveCourseDTO, List<Long> removeIds,String storagePath);

    Page<BCourse> listPage(@Valid QueryCourseDTO queryDto);

    List<PlayCourseVO> showPlayDetail(List<Long> dataId,Long trainingId);
}
