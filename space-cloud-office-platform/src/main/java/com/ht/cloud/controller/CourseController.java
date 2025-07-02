package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.course.CourseContentDTO;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.dto.course.SaveCourseDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.file.FileCacheVO;
import com.ht.cloud.model.vo.file.FileShowVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 课程API
 */

@Slf4j
@RestController
@RequestMapping("/course")
@SatPermission(apiDesc = "课程API", satellite = false)
public class CourseController {

    @Autowired
    private IBCourseService courseService;

    @Autowired
    private IRCourseContentService courseContentService;


    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    private final List<String> accessSuffix = StrUtil.split("mp3|wav|flac|ogg|m4a|aac|wma|opus|alac|amr|aiff|pcm", "|");


    /**
     * 文件远程上传
     *
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传", satellite = false)
    public CommonResponse<FileShowVO> addFile(@RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!accessSuffix.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展:" + prefix);
        }
        File tempDirFile = new File(ServiceUtil.instance.getTempPath(), "course-temp");
        FileUtil.mkdir(tempDirFile);
        String oldFileName = file.getOriginalFilename(), newFileName = IdUtil.getSnowflakeNextIdStr() + "." + prefix;
        File tempFile = new File(tempDirFile.getPath(), newFileName);
        /* 文件写入  */
        try {
            file.transferTo(tempFile);
            log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());
            return CommonResponse.success(new FileCacheVO(oldFileName, newFileName, tempDirFile.getPath()).showVO());
        } catch (IOException e) {
            log.error("报告课程附件失败！", e);
        }
        return CommonResponse.error("报告课程附件失败");
    }

    /**
     * 保存课件
     * @param saveCourseDTO
     * @return
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存课件", satellite = false)
    public CommonResponse<String> save(@RequestBody @Valid SaveCourseDTO saveCourseDTO) {
        EntityValidateUtil.valid(saveCourseDTO.getCourseContentList());
        if(!saveCourseDTO.isAssignAll()){
            EntityValidateUtil.valid(saveCourseDTO.getAssignInfo());
            //再校验ID是否正确
        }

        if (!levelDictService.allDictId(LevelDictTypeEnum.COURSE_TYPE).contains(saveCourseDTO.getCategoryId())) {
            return CommonResponse.error("categoryId");
        }

        String storagePath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_AUDIO_FILE_CFG, RemoteFileCfg.class).getStoragePath();
        saveCourseDTO.getCourseContentList().forEach(item -> {
            try {
                FileCacheVO fileCacheVO = JacksonUtil.parseObject(AESUtil.decrypt(item.getFileKey()), FileCacheVO.class);
                if (ObjectUtil.isNull(fileCacheVO)) {
                    throw new InvalidParamException("fileKey 错误！！： " + item.getFileKey());
                }
                if (fileCacheVO.isUpload()) {
                    //如果是上传，需要处理文件
                    FileUtil.move(new File(fileCacheVO.getStoragePath(), fileCacheVO.getStorageName()), new File(storagePath, fileCacheVO.getStorageName()), Boolean.TRUE);
                    item.setFileCache(fileCacheVO);
                }
            } catch (Exception e) {
                throw new InvalidParamException("fileKey 错误！！： " + item.getFileKey());
            }
        });

        List<Long> cacheIds = new ArrayList<>();
        if (ObjectUtil.isNotNull(saveCourseDTO.getId())) {
            if (ObjectUtil.isNull(courseService.getById(saveCourseDTO.getId()))) {
                return CommonResponse.errorID();
            }
            cacheIds.addAll(courseContentService.lambdaQuery().select(RCourseContent::getId).eq(RCourseContent::getCourseId, saveCourseDTO.getId()).list().stream().map(RCourseContent::getId).toList());
        }

        List<Long> updateIds = saveCourseDTO.getCourseContentList().stream().map(CourseContentDTO::getSubId).filter(ObjectUtil::isNotNull).toList();

        if (CollectionUtil.isNotEmpty(updateIds)) {
            updateIds.forEach(item -> {
                if (!cacheIds.contains(item)) {
                    throw new InvalidParamException("异常范围ID：" + item);
                }
            });
        }
        cacheIds.removeIf(item -> !updateIds.contains(item));
        courseService.saveData(saveCourseDTO, cacheIds);
        return CommonResponse.success();
    }

    /**
     * 分页查询课程
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页查询录音信息列表
     */
    @SatPermission(apiDesc = "课程查询-分页", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BCourse>> listPage(@RequestBody @Valid QueryCourseDTO queryDto) {

        if(!queryDto.isUser()){
            if (SpaceFusionStpUtil.isCommonUser()) {
                queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
            } else {
                queryDto.setUserId(null);
            }
        }
        Page<BCourse> dataPage = courseService.listPage(queryDto);
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        dataPage.getRecords().forEach(data -> {
            data.setCreatInfo(userBasicInfoVoMap.get(data.getCreatedBy()));
            if(!queryDto.isUser()){
                data.setDelBtn(ObjectUtil.isNull(queryDto.getUserId()) || queryDto.getUserId().equals(data.getCreatedBy()));
            }
        });
        return CommonResponse.success(dataPage);
    }


}