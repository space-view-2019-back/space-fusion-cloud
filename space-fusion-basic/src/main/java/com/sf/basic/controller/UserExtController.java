package com.sf.basic.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sf.basic.model.dto.user.BUserInfoImportDTO;
import com.sf.basic.model.dto.user.BatchUserParentDTO;
import com.sf.basic.model.dto.user.UserInfoDTO;
import com.sf.basic.model.dto.user.UserParentDTO;
import com.sf.basic.model.entity.BUserInfo;
import com.sf.basic.model.entity.BUserInfoEdu;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.vo.user.UserBuExtVO;
import com.sf.basic.service.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.model.vo.user.UserInfoVO;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户扩展管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/userExt")
@SatPermission(apiDesc = "用户扩展管理控制器 ")
public class UserExtController {
    @Autowired
    private ISUserService userService;

    @Autowired
    private ISUserExtService userExtService;

    @Autowired
    private IBUserInfoService userInfoService;

    @Autowired
    private IBUserInfoEduService userInfoEduService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private IDSysDictService dictService;

    /**
     * 新增或编辑用户扩展数据
     */
    @PostMapping(value = "/saveOrUpdate")
    @SatPermission(apiDesc = "新增或编辑用户扩展数据", satellite = false)
    public CommonResponse<Object> saveOrUpdate(@Valid @RequestBody UserInfoDTO userExtDTO) {
        return userInfoService.saveOrUpdateData(userExtDTO);
    }

    /**
     * 指定用户上级id
     */
    @PostMapping(value = "/updateParentId")
    @SatPermission(apiDesc = "指定用户上级id", satellite = false)
    public CommonResponse<Object> updateParentId(@Valid @RequestBody UserParentDTO userParentDTO) {

        // 必须传一个
        if(Objects.isNull(userParentDTO.getParentId()) && Objects.isNull(userParentDTO.getBuParentId())){
            throw new InvalidParamException("请指定用户上级id或者业务上级id");
        }

        // 查询是否存在用户
        SUser user = userService.lambdaQuery().eq(SUser::getId, userParentDTO.getUserId()).one();
        if(Objects.isNull(user)){
            throw new InvalidParamException("用户不存在");
        }
        if(Objects.nonNull(userParentDTO.getParentId())){
            // 上级不能是自己
            if(user.getId().equals(userParentDTO.getParentId())){
                throw new InvalidParamException("上级用户不能是自己");
            }
            // 查询是否存在上级
            SUser parent = userService.lambdaQuery().eq(SUser::getId, userParentDTO.getParentId()).one();
            if(Objects.isNull(parent)){
                throw new InvalidParamException("上级用户不存在");
            }
        }
        if(Objects.nonNull(userParentDTO.getBuParentId())){
            // 业务上级不能是自己
            if(user.getId().equals(userParentDTO.getBuParentId())){
                throw new InvalidParamException("业务上级用户不能是自己");
            }
            // 查询是否存在上级
            SUser parent = userService.lambdaQuery().eq(SUser::getId, userParentDTO.getBuParentId()).one();
            if(Objects.isNull(parent)){
                throw new InvalidParamException("业务上级用户不存在");
            }
        }
        // 更新数据（条件更新）
        LambdaUpdateWrapper<SUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SUser::getId, userParentDTO.getUserId());

        // 仅当 parentId 存在时更新该字段
        if (Objects.nonNull(userParentDTO.getParentId())) {
            updateWrapper.set(SUser::getParentId, userParentDTO.getParentId());
        }

        // 仅当 buParentId 存在时更新该字段
        if (Objects.nonNull(userParentDTO.getBuParentId())) {
            updateWrapper.set(SUser::getBuParentId, userParentDTO.getBuParentId());
        }

        boolean updated = userService.update(updateWrapper);
        if (!updated) {
            throw new InvalidParamException("更新用户上级id失败");
        }
        return CommonResponse.success();

    }

    /**
     * 批量指定用户上级id
     */
    @PostMapping(value = "/batchUpdateParentId")
    @SatPermission(apiDesc = "批量指定用户上级id", satellite = false)
    public CommonResponse<Object> batchUpdateParentId(@Valid @RequestBody BatchUserParentDTO batchUserParentDTO) {

        // 必须传一个
        if(Objects.isNull(batchUserParentDTO.getParentId()) && Objects.isNull(batchUserParentDTO.getBuParentId())){
            throw new InvalidParamException("请指定用户上级id或者业务上级id");
        }

        // 查询是否存在用户
        List<SUser> userList = userService.lambdaQuery().in(SUser::getId, batchUserParentDTO.getUserIdList()).list();
        if(CollectionUtil.isEmpty(userList)){
            throw new InvalidParamException("勾选用户不存在");
        }
        // 判断勾选用户和查出来的是否一致，如果不一致，需要抛出异常，并且提示序号几用户不存在，userList和getUserIdList顺序可能不一致
        if(!(userList.size() == batchUserParentDTO.getUserIdList().size())){
            // 找出不存在的用户ID
            List<Long> foundUserIds = userList.stream().map(SUser::getId).collect(Collectors.toList());
            List<Long> notFoundUserIds = batchUserParentDTO.getUserIdList().stream()
                    .filter(id -> !foundUserIds.contains(id))
                    .collect(Collectors.toList());
            
            throw new InvalidParamException("用户ID为 " + notFoundUserIds + " 的用户不存在");
        }
        
        if(Objects.nonNull(batchUserParentDTO.getParentId())){
            // 查询是否存在上级
            SUser parent = userService.lambdaQuery().eq(SUser::getId, batchUserParentDTO.getParentId()).one();
            if(Objects.isNull(parent)){
                throw new InvalidParamException("上级用户不存在");
            }
            
            // 逐个判断不能是自己
            for (SUser user : userList) {
                if(user.getId().equals(batchUserParentDTO.getParentId())){
                    throw new InvalidParamException("[" + parent.getNickname() + "]的上级不能是自己");
                }
            }
        }
        
        if(Objects.nonNull(batchUserParentDTO.getBuParentId())){
            // 查询是否存在业务上级
            SUser buParent = userService.lambdaQuery().eq(SUser::getId, batchUserParentDTO.getBuParentId()).one();
            if(Objects.isNull(buParent)){
                throw new InvalidParamException("业务上级用户不存在");
            }
            
            // 逐个判断不能是自己
            for (SUser user : userList) {
                if(user.getId().equals(batchUserParentDTO.getBuParentId())){
                    throw new InvalidParamException("[" + buParent.getNickname() + "]的业务上级不能是自己");
                }
            }
        }
        
        // 更新数据（条件更新）
        LambdaUpdateWrapper<SUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(SUser::getId, batchUserParentDTO.getUserIdList());

        // 仅当 parentId 存在时更新该字段
        if (Objects.nonNull(batchUserParentDTO.getParentId())) {
            updateWrapper.set(SUser::getParentId, batchUserParentDTO.getParentId());
        }

        // 仅当 buParentId 存在时更新该字段
        if (Objects.nonNull(batchUserParentDTO.getBuParentId())) {
            updateWrapper.set(SUser::getBuParentId, batchUserParentDTO.getBuParentId());
        }

        boolean updated = userService.update(updateWrapper);
        if (!updated) {
            throw new InvalidParamException("更新用户上级id失败");
        }
        return CommonResponse.success();

    }

    /**
     * 查询指定用户业务扩展数据
     */
    @PostMapping(value = "/getUserBuExtInfo")
    @SatPermission(apiDesc = "查询指定用户业务扩展数据", satellite = false)
    public CommonResponse<UserBuExtVO> getUserBuExtInfo(@RequestParam Long userId) {
        BUserInfo userInfo = userInfoService.lambdaQuery().eq(BUserInfo::getUserId, userId).one();
        UserBuExtVO userBuExtVO = new UserBuExtVO();
        userBuExtVO.setUserId(userId);
        userBuExtVO.setTechGroup(userInfo.getJobPosition());
        return CommonResponse.success(userBuExtVO);
    }

    /**
     * 配置专业组
     */
/*    @PostMapping(value = "/configTechGroup")
    @SatPermission(apiDesc = "配置专业组", satellite = false)
    public CommonResponse<?> configTechGroup(@Valid @RequestBody UserTechGroupDTO userTechGroupDTO) {
        // 校验用户是否存在
        Long userId = userTechGroupDTO.getUserId();
        SUser user = userService.lambdaQuery().eq(SUser::getId, userId).one();
        if (Objects.isNull(user)) {
            throw new InvalidParamException("用户不存在");
        }
        // 配置
        boolean update = userService.lambdaUpdate().eq(SUser::getId, userId).set(SUser::getTechGroup, userTechGroupDTO.getTechGroup()).update();
        if (!update) {
            throw new InvalidParamException("配置用户专业组失败");
        }
        return CommonResponse.success();
    }*/

    /**
     * 批量导入用户扩展信息Excel并保存到数据库
     */
    @PostMapping("/importExcel")
    @SatPermission(apiDesc = "批量导入用户扩展信息Excel", satellite = false)
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {

            // 使用ExcelUtils工具读取指定sheet和DTO
            List<BUserInfoImportDTO> dataList = com.sf.basic.utils.ExcelUtils.readerSheetData(
                    reader,
                    "花名册",
                    BUserInfoImportDTO.class
            );

            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }

            // 根据部门名称+姓名获取用户ID的逻辑
            // 这里需要实现根据部门名称和姓名查询用户ID的逻辑
//            Map<String, Long> userIdMap = getUserIdByDeptAndName();
            
            List<BUserInfo> validList = new ArrayList<>();
            List<BUserInfoEdu> validEduList = new ArrayList<>();
            int rowNum = 2; // Excel首行为表头

            dataList.forEach(bUserInfoImportDTO -> {
                String nickname = bUserInfoImportDTO.getNickname();
                if(StrUtil.isNotBlank(nickname)){
                    bUserInfoImportDTO.setNickname(nickname.trim());
                }
            });

            List<String> nikeNameList = dataList.stream().map(BUserInfoImportDTO::getNickname).toList();
            // 按昵称查出所有用户
            List<SUser> userList = userService.lambdaQuery().in(SUser::getNickname, nikeNameList).list();
            if(CollectionUtil.isEmpty(userList)){
                return CommonResponse.error("未找到任何用户");
            }
            // userList转成nickName->userId map
            Map<String, Long> nickNameMap = userList.stream().collect(Collectors.toMap(SUser::getNickname, v -> v.getId()));
            List<Long> userIdList = userList.stream().map(SUser::getId).toList();

            List<BUserInfo> userInfoList = userInfoService.lambdaQuery().in(BUserInfo::getUserId, userIdList).list();
            // 转成userId->userInfo map
            Map<Long, BUserInfo> userInfoMap = userInfoList.stream().collect(Collectors.toMap(BUserInfo::getUserId, v -> v));

            for (BUserInfoImportDTO dto : dataList) {
                // 基本校验：部门名称、姓名不能为空
                if (StrUtil.isBlank(dto.getNickname())) {
                    return CommonResponse.error("第" + rowNum + "行数据姓名不能为空");
                }

                // 获取用户ID
                String userKey = dto.getNickname();
                Long userId = nickNameMap.get(userKey);
                if (userId == null) {
                    log.info("第" + rowNum + "行数据姓名查不到用户id，姓名："+userKey);
                    continue;
                }

                // 检查该用户是否已存在扩展信息
                BUserInfo existingUserInfo = userInfoMap.get(userId);
                boolean isUpdate = existingUserInfo != null;

                // 日期格式转换
                LocalDate tenurePeriod = parseDate(dto.getTenurePeriod(), rowNum, "任职时间");
                LocalDate partyJoinDate = parseDate(dto.getPartyJoinDate(), rowNum, "入党时间");
                LocalDate workStartDate = parseDate(dto.getWorkStartDate(), rowNum, "参加工作时间");
                LocalDate highestGradDate = parseDate(dto.getHighestGradDate(), rowNum, "毕业时间");
                LocalDate secondGradDate = parseDate(dto.getSecondGradDate(), rowNum, "次高学历毕业时间");
                LocalDate titleEvalDate = parseDate(dto.getTitleEvalDate(), rowNum, "职称评定时间");
                LocalDate joinCompanyDate = parseDate(dto.getJoinCompanyDate(), rowNum, "入公司时间");

                // DTO转实体
                BUserInfo userInfo = isUpdate ? existingUserInfo : new BUserInfo();
                userInfo.setUserId(userId);
                userInfo.setIdNumber(dto.getIdNumber());
                userInfo.setJobPosition(dto.getJobPosition());
                userInfo.setTenurePeriod(tenurePeriod);
                userInfo.setNativePlace(dto.getNativePlace());
                userInfo.setBirthplace(dto.getBirthplace());
                userInfo.setPoliticalStatus(dto.getPoliticalStatus());
                userInfo.setPartyJoinDate(partyJoinDate);
                userInfo.setWorkStartDate(workStartDate);
                userInfo.setProfessionalTitle(dto.getProfessionalTitle());
                userInfo.setTitleCategory(dto.getTitleCategory());
                userInfo.setTitleSeries(dto.getTitleSeries());
                userInfo.setTitleEvalDate(titleEvalDate);
                userInfo.setEthnicity(dto.getEthnicity());
                userInfo.setMaritalStatus(dto.getMaritalStatus());
                userInfo.setJoinCompanyDate(joinCompanyDate);
                userInfo.setHouseholdRegistration(dto.getHouseholdRegistration());
                userInfo.setPersonnelCategory1(dto.getPersonnelCategory1());
                userInfo.setPersonnelCategory2(dto.getPersonnelCategory2());
                userInfo.setSpecialFlag(dto.getSpecialFlag());
                userInfo.setPersonnelCategory(dto.getPersonnelCategory());
                userInfo.setTechnicalLevel(dto.getTechnicalLevel());
                userInfo.setLandline(dto.getLandline());
                userInfo.setSpecificCategory(dto.getSpecificCategory());

                validList.add(userInfo);

                // 教育信息
                if(StrUtil.isNotBlank(dto.getHighestSchool())){
                    BUserInfoEdu userInfoEdu = new BUserInfoEdu();
                    userInfoEdu.setUserId(userId);
                    userInfoEdu.setSchool(dto.getHighestSchool());
                    userInfoEdu.setDegree(dto.getHighestDegree());
                    userInfoEdu.setEducation(dto.getHighestEducation());
                    userInfoEdu.setGradDate(highestGradDate);
                    userInfoEdu.setMajor(dto.getHighestMajor());
                    validEduList.add(userInfoEdu);
                }
                if(StrUtil.isNotBlank(dto.getSecondSchool())){
                    BUserInfoEdu userInfoEdu = new BUserInfoEdu();
                    userInfoEdu.setUserId(userId);
                    userInfoEdu.setSchool(dto.getSecondSchool());
                    userInfoEdu.setGradDate(secondGradDate);
                    validEduList.add(userInfoEdu);
                }
                rowNum++;
            }
            CommonResponse response = userInfoService.importExcelData(validList, validEduList);
            return response;
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
    }

    /**
     * 这个方法需要根据实际的业务逻辑来实现
     */
    private Map<String, Long> getUserIdByDeptAndName() {
        // 示例逻辑：
        // 1. 获取所有部门名称和姓名
        // 2. 根据部门名称获取部门ID
        // 3. 根据部门ID和姓名查询用户
        // 4. 返回 "部门名称_姓名" -> userId 的映射

//        Map<Long,String> deptIdMap = deptService.deptMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userService.basicInfoMapAll(new ArrayList<>());
        // 转换成deptId_deptName -> UserBasicInfoVo userId map
        Map<String, Long> deptNameUserBasicInfoVoMap = userBasicInfoVoMap.entrySet()
                .stream().collect(Collectors.toMap(entry -> entry.getValue().getNickname(), entry -> entry.getValue().getId()));
        return deptNameUserBasicInfoVoMap;
    }

    /**
     * 解析日期字符串
     */
    private LocalDate parseDate(String dateStr, int rowNum, String fieldName) {
        if (StrUtil.isBlank(dateStr)) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (DateTimeParseException e) {
            log.error("第{}行 {} 格式错误，请使用yyyy-MM-dd格式，如：2023-12-01",rowNum,fieldName);
            return   parseDateChineseYM(dateStr, rowNum, fieldName);
        }
    }

    /**
     * 解析日期字符串（中文年月）
     */
    private LocalDate parseDateChineseYM(String dateStr, int rowNum, String fieldName) {
        if (StrUtil.isBlank(dateStr)) {
            return null;
        }
        if(!dateStr.contains("日")){
            dateStr = dateStr + "01日";
        }
        try {
            return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy年MM月dd日"));
        } catch (DateTimeParseException e) {
            log.error("第{}行 {} 格式错误，请使用yyyy年MM月格式，如：2023-12-01",rowNum,fieldName);
        }
        return null;
    }



    /**
     * 获取指定用户扩展Info信息
     * @param userIds 空就是查所有
     * @return Map<Long, UserInfoVO>
     */
    @PostMapping("/getUserInfoMap")
    @SatPermission(apiDesc = "获取指定用户扩展Info信息", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Map<Long, UserInfoVO>> getUserInfoMap(@RequestBody List<Long> userIds) {
        return userInfoService.getUserInfoMap(userIds);
    }


    /**
     * 导入模板下载
     */
    @SatPermission(apiDesc = "导入模板下载", satellite = false)
    @PostMapping("/templateDownload")
    public CommonResponse<String> templateDownload() {
        return CommonResponse.success(dictService.getValue("ROSTER_IMPORT_USER_INFO_TEMPLATE_URL"));
    }
}