package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.dto.course.SaveCourseDTO;
import com.ht.cloud.model.entity.BCourse;
import com.ht.cloud.dao.mapper.BCourseMapper;
import com.ht.cloud.model.entity.RCourseContent;
import com.ht.cloud.model.entity.RDataAuth;
import com.ht.cloud.service.IBCourseService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRCourseContentService;
import com.ht.cloud.service.IRDataAuthService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.enums.DataAuthEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
@Service
public class BCourseServiceImpl extends ServiceImpl<BCourseMapper, BCourse> implements IBCourseService {

    @Autowired
    private BCourseMapper courseMapper;

    @Autowired
    private IRCourseContentService courseContentService;

    @Autowired
    private IRDataAuthService dataAuthService;

    @Override
    public void saveData(SaveCourseDTO saveCourseDTO, List<Long> removeIds) {
        BCourse course = saveCourseDTO.transEty(saveCourseDTO.getUpdatedBy());
        save(course);
        List<RCourseContent> saveList = saveCourseDTO.transEnyList();
        if (CollectionUtil.isNotEmpty(saveList)) {
            courseContentService.saveBatch(saveList);
        }
        if (CollectionUtil.isNotEmpty(removeIds)) {
            courseContentService.lambdaUpdate().in(RCourseContent::getId, removeIds).set(RCourseContent::getDelFlag, DeleteFlagEnum.REMOVE).update();
        }
        dataAuthService.lambdaUpdate().eq(RDataAuth::getRefId, course.getId()).eq(RDataAuth::getDataType, DataAuthEnum.COURSE).remove();
        if (CollectionUtil.isNotEmpty(saveCourseDTO.getAssignInfo())) {

        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            //直接做授权，如果移除吊了用户，这个用户就看不到了
            List<RDataAuth> dataAuthList = new ArrayList<>();
            saveCourseDTO.getAssignInfo().forEach(item -> dataAuthList.addAll(item.transEty(DataAuthEnum.COURSE, course.getId())));
            dataAuthService.saveBatch(dataAuthList);
        });
    }

    @Override
    public Page<BCourse> listPage(QueryCourseDTO queryDto) {
        return courseMapper.listPage(queryDto);
    }
}
