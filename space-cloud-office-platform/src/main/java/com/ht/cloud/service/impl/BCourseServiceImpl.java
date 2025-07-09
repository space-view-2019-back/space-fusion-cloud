package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.TransCodingStatusEnum;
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
import com.ht.cloud.service.LibreOfficeConversionService;
import com.ht.cloud.utils.PdfConverterUtil;
import com.ht.cloud.utils.VideoConverterUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.enums.DataAuthEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ws.schild.jave.EncoderException;

import java.io.File;
import java.io.IOException;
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
@Slf4j
@Service
public class BCourseServiceImpl extends ServiceImpl<BCourseMapper, BCourse> implements IBCourseService {

    @Autowired
    private BCourseMapper courseMapper;

    @Autowired
    private IRCourseContentService courseContentService;

    @Autowired
    private IRDataAuthService dataAuthService;

    @Autowired
    private LibreOfficeConversionService libreOfficeConversionService;

    @Override
    public void saveData(SaveCourseDTO saveCourseDTO, List<Long> removeIds,String storagePath) {
        BCourse course = saveCourseDTO.transEty(saveCourseDTO.getUpdatedBy());
        saveOrUpdate(course);
        List<RCourseContent> saveList = saveCourseDTO.transEnyList();
        if (CollectionUtil.isNotEmpty(saveList)) {
            courseContentService.saveOrUpdateBatch(saveList);
            saveList.stream().filter(item->item.getFileCache().isUpload()).forEach(item->{
               //判断是否有新文件，有新文件要进行转码处理
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    File srcFile = new File(storagePath,item.getStorageName());
                    TransCodingStatusEnum transCodingStatus = TransCodingStatusEnum.SUCCESS;
                    long durationSeconds = 0;
                    List<String> storagePaths = new ArrayList<>();
                    switch (item.getContentType()){
                        case PPT -> {
                            try {
                                String pdfPath = storagePath + FileUtil.getPrefix(srcFile);
                                File pdfFile = new File(pdfPath+".pdf"),imageOufFile = new File(pdfPath+File.separator);
                                libreOfficeConversionService.convertPdfFile(srcFile, pdfFile);
                                List<File>  imageList =  PdfConverterUtil.convert(pdfFile,imageOufFile,240);
                                durationSeconds = imageList.size();
                                String httpRootPath = imageOufFile.getName()+ File.separator;
                                storagePaths =  imageList.stream().map(itemFile->httpRootPath +itemFile.getName()).toList();
                            } catch (IOException e) {
                                transCodingStatus = TransCodingStatusEnum.FAIL;
                                log.error("文档转码失败",e);
                            }
                        }
                        case VIDEO -> {
                            File mp4File = new File(storagePath +"T"+srcFile.getName());
                            try {
                                VideoConverterUtil.convertToH264Mp4(srcFile,mp4File);
                                durationSeconds = VideoConverterUtil.getVideoDuration(mp4File);
                                storagePaths.add(mp4File.getName());
                            } catch (EncoderException e) {
                                transCodingStatus = TransCodingStatusEnum.FAIL;
                                log.error("视频转码失败",e);
                            }
                        }
                    }
                    courseContentService.lambdaUpdate().eq(RCourseContent::getId, item.getId())
                            .set(RCourseContent::getTransCodingStatus, transCodingStatus)
                            .set(RCourseContent::getDurationSeconds, durationSeconds)
                            .set(RCourseContent::getRequiredViewSeconds, durationSeconds * 3)
                            .set(RCourseContent::getStoragePath, JacksonUtil.toJsonString(storagePaths))
                            .update();

                });

            });
        }
        if (CollectionUtil.isNotEmpty(removeIds)) {
            courseContentService.lambdaUpdate().in(RCourseContent::getId, removeIds).remove();
        }
        dataAuthService.lambdaUpdate().eq(RDataAuth::getRefId, course.getId()).eq(RDataAuth::getDataType, DataAuthEnum.COURSE).remove();
        if (CollectionUtil.isNotEmpty(saveCourseDTO.getAssignInfo())) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                //直接做授权，如果移除吊了用户，这个用户就看不到了
                List<RDataAuth> dataAuthList = new ArrayList<>();
                if(saveCourseDTO.isAssignAll()){
                    saveCourseDTO.getAssignInfo().forEach(item -> dataAuthList.addAll(item.transEty(DataAuthEnum.COURSE, course.getId())));
                }else {
                    dataAuthList.add(new RDataAuth(DataAuthEnum.COURSE,course.getId(),null,false));
                }
                dataAuthService.saveBatch(dataAuthList);
            });
        }
    }

    @Override
    public Page<BCourse> listPage(QueryCourseDTO queryDto) {
        return courseMapper.listPage(queryDto);
    }
}
