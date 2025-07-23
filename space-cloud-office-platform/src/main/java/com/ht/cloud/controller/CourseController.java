package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.enums.CourseContentTypeEnum;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.dto.course.CourseContentDTO;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.dto.course.SaveCourseDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.course.PlayCourseContentVO;
import com.ht.cloud.model.vo.course.PlayCourseVO;
import com.ht.cloud.model.vo.course.ShowCourseContentVO;
import com.ht.cloud.model.vo.course.ShowCourseDetailVO;
import com.ht.cloud.model.vo.file.FileCacheVO;
import com.ht.cloud.model.vo.file.FileShowVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DataAuthEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private IRDataAuthService dataAuthService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRUserCourseService userCourseService;

    private final List<String> accessSuffix = StrUtil.split("mp3|wav|flac|ogg|m4a|aac|wma|opus|alac|amr|aiff|pcm|mp4|ppt|pptx|pdf|doc|docx|xls|xlsx", "|");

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
            CourseContentTypeEnum contentType = CourseContentTypeEnum.PPT;
            if (!"ppt|pptx|pdf|doc|docx|xls|xlsx".contains(prefix)) {
                contentType = CourseContentTypeEnum.VIDEO;
            }
            return CommonResponse.success(new FileCacheVO(oldFileName, newFileName, tempDirFile.getPath(), contentType).showVO());
        } catch (IOException e) {
            log.error("报告课程附件失败！", e);
        }
        return CommonResponse.error("报告课程附件失败");
    }

    /**
     * 保存课件
     *
     * @param saveCourseDTO
     * @return
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存课件", satellite = false)
    public CommonResponse<String> save(@RequestBody @Valid SaveCourseDTO saveCourseDTO) {
        saveCourseDTO.setUpdatedBy(SpaceFusionStpUtil.getLoginId());
        EntityValidateUtil.valid(saveCourseDTO.getCourseContentList());
        if (!saveCourseDTO.isAssignAll()) {
            EntityValidateUtil.valid(saveCourseDTO.getAssignInfo());
            //再校验ID是否正确
        }
        //用通用的权限校验规则
        if (!levelDictService.allDictId(LevelDictTypeEnum.COURSE_TYPE).contains(saveCourseDTO.getCategoryId())) {
            return CommonResponse.error("categoryId");
        }
        String storagePath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_COURSE_FILE_CFG, RemoteFileCfg.class).getStoragePath();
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
        List<Long> saveIds = saveCourseDTO.getCourseContentList().stream().map(CourseContentDTO::getSubId).filter(ObjectUtil::isNotNull).toList();
        if (CollectionUtil.isNotEmpty(saveIds)) {
            saveIds.forEach(item -> {
                if (!cacheIds.contains(item)) {
                    throw new InvalidParamException("异常范围ID：" + item);
                }
            });
        }
        cacheIds.removeIf(saveIds::contains);
        courseService.saveData(saveCourseDTO, cacheIds, storagePath);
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
        if (!queryDto.isUser()) {
            if (SpaceFusionStpUtil.isCommonUser()) {
                queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
            } else {
                queryDto.setUserId(null);
            }
        } else {
            LoginUserInfo loginUserInfo = SpaceFusionStpUtil.getLoginInfo();
            queryDto.setUserId(loginUserInfo.getUserId());
            queryDto.setDeptId(loginUserInfo.getDeptId());
        }
        Page<BCourse> dataPage = courseService.listPage(queryDto);


        if (CollectionUtil.isNotEmpty(dataPage.getRecords())) {
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            dataPage.getRecords().forEach(data -> {
                data.setCreatInfo(userBasicInfoVoMap.get(data.getCreatedBy()));
            });
            if (queryDto.isUser()) {
                Map<Long, UserCourseStatusEnum> userStatusMap = userCourseService.lambdaQuery()
                        .eq(RUserCourse::getUserId, queryDto.getUserId())
                        .in(RUserCourse::getCourseId, dataPage.getRecords().stream().map(BCourse::getId).toList())
                        .isNull(RUserCourse::getTrainingId)
                        .list().stream().collect(Collectors.toMap(RUserCourse::getCourseId, RUserCourse::getStatus));

                dataPage.getRecords().forEach(data -> {
                    data.setStudyStatus(userStatusMap.getOrDefault(data.getId(), UserCourseStatusEnum.ING));
                });
            }
        }

        return CommonResponse.success(dataPage);
    }


    /**
     * 显示详情
     *
     * @return
     */
    @SatPermission(apiDesc = "显示详情", satellite = false)
    @GetMapping("/showDetail")
    public CommonResponse<ShowCourseDetailVO> showDetail(@RequestParam Long dataId) {
        if (ObjectUtil.isNull(courseService.getById(dataId))) {
            return CommonResponse.errorID();
        }
        List<ShowCourseContentVO> showCourseContentVOS = courseContentService.lambdaQuery().eq(RCourseContent::getCourseId, dataId).list()
                .stream().map(item -> new ShowCourseContentVO(item.getId(), item.getSubTitle()
                        , new FileCacheVO(item.getFileName(), item.getStorageName()).aesKey()
                )).toList();
        ShowCourseDetailVO showCourseDetailVO = new ShowCourseDetailVO(showCourseContentVOS);
        List<RDataAuth> rDataAuths = dataAuthService.lambdaQuery().eq(RDataAuth::getRefId, dataId).list();
        showCourseDetailVO.setAssignAll(rDataAuths.stream().filter(item -> ObjectUtil.isNull(item.getAssignId())).count() == 1);
        rDataAuths.stream().collect(Collectors.groupingBy(RDataAuth::isUserFlag)).forEach((key, val) -> {
            showCourseDetailVO.getAssignInfo().add(new KpiExamPlanRangeInfoDTO(val.stream().map(RDataAuth::getAssignId).toList(), key));
        });
        return CommonResponse.success(showCourseDetailVO);
    }

    /**
     * 显示播放详情
     *
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "显示播放详情", satellite = false)
    @GetMapping("/showPlayDetail")
    public CommonResponse<PlayCourseVO> showPlayDetail(@RequestParam Long dataId) {
        return CommonResponse.success(courseService.showPlayDetail(List.of(dataId), null).getFirst());
    }


    /**
     * 删除课程
     *
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "删除课程", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        courseService.lambdaUpdate().eq(BCourse::getId, id).set(BCourse::getDelFlag, DeleteFlagEnum.REMOVE).update();
        return CommonResponse.success();
    }

}