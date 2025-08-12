package com.sf.basic.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sf.basic.constant.RedisGlobalConstant;
import com.sf.basic.model.bo.user.UserLoginLimit;
import com.sf.basic.model.bo.user.UserPwdLoginBO;
import com.sf.basic.model.dto.user.CheckAccountDTO;
import com.sf.basic.model.dto.user.QueryUserDTO;
import com.sf.basic.model.dto.user.UserDTO;
import com.sf.basic.model.dto.user.UserExtDTO;
import com.sf.basic.model.dto.user.UserLoginDto;
import com.sf.basic.model.dto.user.UserParentDTO;
import com.sf.basic.model.dto.user.UserReCaptchaDto;
import com.sf.basic.model.dto.user.UserStatusDTO;
import com.sf.basic.model.dto.user.UserTechGroupDTO;
import com.sf.basic.model.dto.user.BUserInfoImportDTO;
import com.sf.basic.model.entity.BUserInfo;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserExt;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.basic.model.vo.resource.ResourceVo;
import com.sf.basic.model.vo.user.UserBuExtVO;
import com.sf.basic.model.vo.user.UserDingInfoVo;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IBUserInfoService;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.service.ISSmsCodeLogService;
import com.sf.basic.service.ISUserExtService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.thread.WorkUserSync;
import com.sf.basic.utils.DingDingUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.basic.utils.SmsUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.io.InputStream;
import java.io.IOException;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import org.springframework.web.multipart.MultipartFile;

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
    private IBDeptService deptService;

    /**
     * 新增或编辑用户扩展数据
     */
    @PostMapping(value = "/saveOrUpdate")
    @SatPermission(apiDesc = "新增或编辑用户扩展数据", satellite = false)
    public CommonResponse<Object> saveOrUpdate(@Valid @RequestBody UserExtDTO userExtDTO) {
        // 校验用户是否存在
        Long userId = userExtDTO.getUserId();
        SUser user = this.userService.lambdaQuery().eq(SUser::getId, userId).one();
        if(Objects.isNull(user)){
            throw new InvalidParamException("用户不存在");
        }
        boolean isCreate = Objects.isNull(userExtDTO.getId());
        if(!isCreate){
            // 查询是否存在
            BUserInfo userInfo = userInfoService.lambdaQuery().eq(BUserInfo::getId, userExtDTO.getId()).one();
            if(Objects.isNull(userInfo)){
                throw new InvalidParamException("编辑的扩展数据不存在");
            }
            if(!userId.equals(userInfo.getUserId())){
                throw new InvalidParamException("用户id不一致");
            }
        }
        if(isCreate){
            // 保存
            BUserInfo userInfo = new BUserInfo();
            BeanUtils.copyProperties(userExtDTO, userInfo);
            boolean saved = userInfoService.save(userInfo);
            if(!saved){
                throw new InvalidParamException("保存用户扩展数据失败");
            }
        } else {
            // 更新
            BUserInfo userInfo = new BUserInfo();
            BeanUtils.copyProperties(userExtDTO, userInfo);
            boolean updated = userInfoService.updateById(userInfo);
            if(!updated){
                throw new InvalidParamException("更新用户扩展数据失败");
            }
        }
        return CommonResponse.success();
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
     * 查询指定用户业务扩展数据
     */
    @PostMapping(value = "/getUserBuExtInfo")
    @SatPermission(apiDesc = "查询指定用户业务扩展数据", satellite = false)
    public CommonResponse<UserBuExtVO> getUserBuExtInfo(@RequestParam Long userId) {
        SUser sUser = userService.lambdaQuery().eq(SUser::getId, userId).one();
        UserBuExtVO userBuExtVO = new UserBuExtVO();
        userBuExtVO.setUserId(userId);
        userBuExtVO.setTechGroup(sUser.getTechGroup());
        return CommonResponse.success(userBuExtVO);
    }

    /**
     * 配置专业组
     */
    @PostMapping(value = "/configTechGroup")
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
    }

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
                    "Sheet1",
                    BUserInfoImportDTO.class
            );

            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }

            // TODO: 根据部门名称+姓名获取用户ID的逻辑
            // 这里需要实现根据部门名称和姓名查询用户ID的逻辑
            Map<String, Long> userIdMap = getUserIdByDeptAndName();
            
            List<BUserInfo> validList = new ArrayList<>();
            int rowNum = 2; // Excel首行为表头

            for (BUserInfoImportDTO dto : dataList) {
                // 基本校验：部门名称、姓名不能为空
                if (StrUtil.isBlank(dto.getDeptName()) || StrUtil.isBlank(dto.getNickname())) {
                    return CommonResponse.error("第" + rowNum + "行数据部门或姓名不能为空");
                }

                // 获取用户ID
                String userKey = dto.getDeptName() + "_" + dto.getNickname();
                Long userId = userIdMap.get(userKey);
                if (userId == null) {
                    return CommonResponse.error("第" + rowNum + "行数据：部门[" + dto.getDeptName() + "]中的用户[" + dto.getNickname() + "]不存在");
                }

                // 检查该用户是否已存在扩展信息
                BUserInfo existingUserInfo = userInfoService.lambdaQuery().eq(BUserInfo::getUserId, userId).one();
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
                userInfo.setHighestSchool(dto.getHighestSchool());
                userInfo.setHighestDegree(dto.getHighestDegree());
                userInfo.setHighestEducation(dto.getHighestEducation());
                userInfo.setHighestGradDate(highestGradDate);
                userInfo.setHighestMajor(dto.getHighestMajor());
                userInfo.setSecondSchool(dto.getSecondSchool());
                userInfo.setSecondMajor(dto.getSecondMajor());
                userInfo.setSecondGradDate(secondGradDate);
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

                validList.add(userInfo);
                rowNum++;
            }

            // 批量保存或更新
            boolean result = userInfoService.saveOrUpdateBatch(validList);
            return result ? CommonResponse.success() : CommonResponse.error("批量保存失败");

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

        Map<Long,String> deptIdMap = deptService.deptMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userService.basicInfoMap(new ArrayList<>());
        // 转换成deptId_deptName -> UserBasicInfoVo userId map
        Map<String, Long> deptNameUserBasicInfoVoMap = userBasicInfoVoMap.entrySet()
                .stream().collect(Collectors.toMap(entry -> deptIdMap.get(entry.getValue().getDeptId()) + "_" + entry.getValue().getNickname(), entry -> entry.getValue().getId()));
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
            throw new InvalidParamException("第" + rowNum + "行" + fieldName + "格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
        }
    }
}