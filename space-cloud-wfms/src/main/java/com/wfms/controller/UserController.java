package com.wfms.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.aliyun.dingtalkcontact_1_0.models.GetUserResponseBody;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.taobao.api.ApiException;
import com.wfms.bo.CommonResponse;
import com.wfms.bo.UserLoginBO;
import com.wfms.bo.UserLoginLimit;
import com.wfms.constant.RedisGlobalConstant;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.constant.UserRoleGlobalConstant;
import com.wfms.dto.user.QueryUserDTO;
import com.wfms.dto.user.UserDTO;
import com.wfms.dto.user.UserStatusDTO;
import com.wfms.entity.BDept;
import com.wfms.entity.DEnumerate;
import com.wfms.entity.SUser;
import com.wfms.entity.SUserLoginLog;
import com.wfms.enums.UserStatusEnum;
import com.wfms.service.*;
import com.wfms.util.*;
import com.wfms.vo.SelectVO;
import com.wfms.vo.WorkInputNotifyVO;
import com.wfms.vo.ding.DepartmentInfoVO;
import com.wfms.vo.user.LoginUserVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/user")
@Api(tags = "用户相关接口")
public class UserController {

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private ISUserLoginLogService userLoginLogService;

    @Autowired
    private ISSmsCodeLogService smsCodeLogService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IDEnumerateService enumerateService;

    @Value("${spring.profiles.active}")
    private String activeProfile;

    private String loginSuccess(SUser user, String ip) {
        /* 更新登录时间 */
        userService.lambdaUpdate().eq(SUser::getId, user.getId())
                .set(SUser::getLastLoginTime, LocalDateTime.now())
                .update();
        /* 记录用户登录日志 */
        Long userId = user.getId();
        /* 用户登录 */
        StpUtil.login(userId);
        /* 获取用户权限 */
        this.refreshPermission(userId);
        /* 登录日志写入 */
        userLoginLogService.save(SUserLoginLog.builder().loginIp(ip).userId(userId).build());
        return StpUtil.getTokenInfo().getTokenValue();
    }

    /**
     * 登录
     */
    @ApiOperation(value = "手机验证码登录")
    @PostMapping("/loginByMobile")
    public CommonResponse<String> loginByMobile(@RequestBody @Valid UserLoginBO userLogin, HttpServletRequest request) {
        String mobile = userLogin.getMobile();
        if (!RegexUtil.isMobile(mobile)) {
            return CommonResponse.error("手机号码格式错误");
        }
        String checkCode = String.format(RedisGlobalConstant.STRING_SMC_USER_MOBILE_LOGIN, mobile);
        if ("dev".equals(activeProfile)) {
            redisService.set(checkCode, userLogin.getSmsCode());
        }
        Object cacheCode = redisService.get(checkCode);
        if (ObjectUtil.isNull(cacheCode)) {
            return CommonResponse.error("验证码已失效，请重新发送");
        }

        UserLoginLimit loginLimit = JacksonUtil.parseObject(enumerateService.getValue("LOGIN_LIMIT_CFG"), UserLoginLimit.class);
        String userLock = String.format(RedisGlobalConstant.STRING_SMC_USER_MOBILE_LOCK, mobile);
        Object lockObject = redisService.get(userLock);

        UserLoginLimit curLoginLimit = new UserLoginLimit(0, loginLimit.getWaitMinute());
        if (ObjectUtil.isNotNull(lockObject)) {
            curLoginLimit = JacksonUtil.parseObject(lockObject.toString(), UserLoginLimit.class);
        }
        LocalDateTime now = LocalDateTime.now();

        if (ObjectUtil.isNotNull(curLoginLimit.getWaitTime())
                && now.isBefore(curLoginLimit.getWaitTime())) {
            return CommonResponse.error(String.format("手机号被锁定，请于【%s】之后登录，当前时间 %s", LocalDateTimeUtil.formatNormal(curLoginLimit.getWaitTime())
                    , LocalDateTimeUtil.formatNormal(now)));
        }
        /* 校验用户密码 */
        boolean isValid = userLogin.getSmsCode().equals(cacheCode.toString());
        if (!isValid) {
            curLoginLimit.setErrorSize(curLoginLimit.getErrorSize() + 1);
            if (curLoginLimit.getErrorSize() >= loginLimit.getErrorSize()) {
                curLoginLimit.setWaitTime(now.plusMinutes(loginLimit.getWaitMinute()));
            }
            redisService.set(userLock, JacksonUtil.toJsonString(curLoginLimit), 60L * curLoginLimit.getWaitMinute());
            return CommonResponse.error("验证码错误，请确认!");
        } else {
            //成功，清除校验
            redisService.del(userLock);
            redisService.del(checkCode);
        }
        /* 再次获取用户，并校验 */
        SUser user = this.userService
                .lambdaQuery()
                .eq(SUser::getMobile, mobile)
                .last(SystemGlobalConstant.LAST_ONE)
                .one();
        /* 判断用户是否存在与用户状态 */
        String errorDesc = "该手机号不支持登录！";
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error(errorDesc);
        }
        switch (user.getStatus()) {
            case ENABLED:
                // do nothing
                break;
            default:
                return CommonResponse.error(errorDesc);
        }
        /* 获取当前登录用户Token，并返还给前端 */
        return CommonResponse.success(loginSuccess(user, ServletUtil.getClientIP(request, null)));
    }

    /**
     * 刷新用户权限
     */
    @ApiOperation(value = "刷新用户权限")
    @PostMapping(value = "/refreshPermission")
    public CommonResponse<?> refreshPermission(Long userId) {
        SUser user = this.userService.getById(userId);
        if (ObjectUtil.isNull(user)) {
            throw new RuntimeException(String.format("刷新权限的用户[%s]不存在", userId));
        }
        String deptInfo = SystemGlobalConstant.UNKNOWN;
        if (ObjectUtil.isNotNull(user.getDeptId())) {
            BDept dept = deptService.getById(user.getDeptId());
            if (ObjectUtil.isNotNull(dept)) {
                deptInfo = dept.getDeptInfo();
            }
        }
        /* 更新session */
        SaSession session = StpUtil.getSessionByLoginId(userId, true);
        session.set("userInfo", LoginUserVO.newVo(user, deptInfo));
        return CommonResponse.success();
    }

    /**
     * 发送验证码
     */
    @ApiOperation(value = "发送验证码")
    @PostMapping("/sendSmsCode")
    public CommonResponse<String> sendSmsCode(@RequestParam String mobile) {
        /* 入参校验 */
        if (StrUtil.isEmpty(mobile)) {
            return CommonResponse.error("手机号为空！");
        }
        if (!RegexUtil.isMobile(mobile)) {
            return CommonResponse.error("手机号码格式错误");
        }

        String checkCode = String.format(RedisGlobalConstant.STRING_SMC_USER_MOBILE_LOGIN, mobile);
        if (redisService.hasKey(checkCode)) {
            return CommonResponse.error("验证码已发送至手机，请留意查看！");
        }
        /* 获取用户列表 */
        SUser user = this.userService
                .lambdaQuery()
                .eq(SUser::getMobile, mobile)
                .last(SystemGlobalConstant.LAST_ONE)
                .one();
        /* 判断用户是否存在与用户状态 */
        String errorDesc = "该手机号不支持发送验证码！";
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error(errorDesc);
        }
        switch (user.getStatus()) {
            case ENABLED:
                // do nothing
                break;
            default:
                return CommonResponse.error(errorDesc);
        }
        //发送验证码
        List<String> mobileList = new ArrayList<>();
        mobileList.add(mobile);
        String randomCode = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        int exTime = 10;
        boolean isSuccess = SmsUtil.sendSms(1, exTime, mobileList, randomCode);
        if (isSuccess) {
            redisService.set(checkCode, randomCode, 60 * exTime);
            smsCodeLogService.saveLog(mobile, randomCode, 1, exTime);
            return CommonResponse.success("验证码已发送至手机，请留意查看！");
        }
        return CommonResponse.error("发送失败，请稍后尝试");
    }

    /**
     * 用户登出
     */
    @PostMapping("/logout")
    @ApiOperation(value = "退出登录")
    public CommonResponse<?> logout() {
        StpUtil.logout();
        return CommonResponse.success();
    }

    @PostMapping("/getUserInfo")
    @ApiOperation(value = "获取用户详细")
    public CommonResponse<LoginUserVO> getUserInfo() {
        return CommonResponse.success(QxStpUtil.getUserInfo());
    }

    @PostMapping("/addUser")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    @ApiOperation(value = "添加用户")
    public CommonResponse<?> addUser(@RequestBody SUser user) {
        userService.save(user);
        return CommonResponse.success();
    }

    @PostMapping(value = "/saveOrUpdate")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    @ApiOperation(value = "添加/修改用户")
    public CommonResponse<Object> saveOrUpdate(@Valid @RequestBody UserDTO updateDto) throws ApiException {

        /* 判断是否为新建用户 */
        SUser user = updateDto.trEty();
        if (StrUtil.isNotBlank(updateDto.getPosition())) {
            String value = enumerateService.getValue("POSITION_LIST");
            List<SelectVO> selectVOS = JacksonUtil.jsonToList(value, SelectVO.class);
            Set<String> systemGroupSet = selectVOS.stream().map(SelectVO::getValue).collect(Collectors.toSet());
            if (!systemGroupSet.contains(updateDto.getPosition())) {
                selectVOS.add(new SelectVO(updateDto.getPosition()));
                enumerateService.lambdaUpdate().eq(DEnumerate::getLabel, "POSITION_LIST").set(DEnumerate::getValue, JacksonUtil.toJsonString(selectVOS)).update();
            }
            user.setPosition(updateDto.getPosition());
        }

        int count = userService.lambdaQuery().select(SUser::getMobile).ne(!updateDto.isAdd(), SUser::getId, user.getId()).eq(SUser::getMobile, updateDto.getMobile()).count();
        if (count > 0) {
            return CommonResponse.error("手机号已存在");
        }
        if (updateDto.isAdd()) {
            DepartmentInfoVO deptInfo = DingDingUtil.dingUtil.getDingDingUserInfo(updateDto.getMobile());
            //钉钉ID
            user.setDingId(deptInfo.getDingId());
            user.setAvatar(deptInfo.getAvatar());
            user.setCreateTime(LocalDateTime.now());
            user.setStatus(UserStatusEnum.ENABLED);
            userService.save(user);
        } else {
            SUser checkUser = userService.getById(user.getId());
            if (ObjectUtil.isEmpty(user)) {
                return CommonResponse.errorId();
            }
            if (checkUser.getMobile().equals(updateDto.getMobile())) {
                //手机号码更换，重置钉钉ID
                DepartmentInfoVO deptInfo = DingDingUtil.dingUtil.getDingDingUserInfo(updateDto.getMobile());
                //钉钉ID
                user.setDingId(deptInfo.getDingId());
                user.setAvatar(deptInfo.getAvatar());
            }
            this.userService.updateById(user);
        }
        refreshPermission(user.getId());
        return CommonResponse.success();
    }

    /**
     * 获取所有用户列表
     */
    @PostMapping(value = "/getUserList")
    @ApiOperation(value = "获取用户列表-分页")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<Page<SUser>> getUserListByPage(@RequestBody QueryUserDTO query) {
        if (CollectionUtil.isEmpty(query.getRoleIds())) {
            query.setRoleIds(null);
        }
        Page<SUser> retPage = userService.listPage(query);
        List<SUser> userList = retPage.getRecords();
        if (CollectionUtil.isEmpty(userList)) {
            return CommonResponse.success(retPage);
        }
        if (query.isQueryDetail()) {
            List<Long> userIds = userList.stream().map(item -> item.getId()).collect(Collectors.toList());
            Map<Long, SUserLoginLog> userLoginLogMap = userLoginLogService.getLastLoginInfo(userIds);
            //设置在线状态
            userList.forEach(user -> {
                user.setLastLoginLog(userLoginLogMap.get(user.getId()));
                if (ObjectUtil.isNotEmpty(StpUtil.getSessionByLoginId(user.getId(), false))) {
                    user.setOnLine(true);
                }
            });
        }
        userList.sort(Comparator.comparing(SUser::isOnLine).reversed().thenComparing(SUser::getNickname));
        return CommonResponse.success(retPage);
    }


    /**
     * 强制注销用户
     */
    @PostMapping(value = "/userLogout")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    @ApiOperation(value = "注销用户")
    public CommonResponse<?> userLogout(@ApiParam(value = "用户ID", required = true) @RequestParam("userId") Long userId) {
        SUser user = userService.getById(userId);
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error("ID错误");
        }
        StpUtil.logout(userId);
        return CommonResponse.success();
    }


    /**
     * 修改用户状态
     *
     * @param userDto
     * @param request
     * @return
     */
    @ApiOperation(value = "修改用户状态")
    @PostMapping("/changeUserStatus")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<?> changeUserStatus(@Valid @RequestBody UserStatusDTO userDto, HttpServletRequest request) {
        SUser user = userService.getById(userDto.getUserId());
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error("ID错误");
        }
        boolean isUpdateSuccess = userService.lambdaUpdate().eq(SUser::getId, userDto.getUserId()).ne(SUser::getStatus, userDto.getStatus()).set(SUser::getStatus, userDto.getStatus()).update();
        if (isUpdateSuccess && !UserStatusEnum.ENABLED.equals(userDto.getStatus())) {
            StpUtil.logout(userDto.getUserId());
        }
        return CommonResponse.success();
    }

    @ApiOperation(value = "获取所有用户")
    @PostMapping("/getAllUser")
    public CommonResponse<Map<Long, SUser>> getAllUser() {
        return CommonResponse.success(userService.getSelectUser(new HashSet<>()));
    }

    @ApiOperation(value = "获取登录地址")
    @RequestMapping(value = "/getDingLoginUrl", method = RequestMethod.GET)
    public CommonResponse<String> getDingLoginUrl() {
        return CommonResponse.success(DingDingUtil.dingUtil.getDingLoginUrl());
    }

    /**
     * 获取用户token
     *
     * @param authCode
     * @return
     * @throws Exception
     */
    @ApiOperation(value = "钉钉回调", hidden = true)
    //接口地址：注意/auth与钉钉登录与分享的回调域名地址一致
    @RequestMapping(value = "/auth", method = RequestMethod.GET)
    public RedirectView getAccessToken(@RequestParam(value = "authCode") String authCode
            , @RequestParam(value = "state") String state, HttpServletRequest request) throws Exception {
        GetUserResponseBody userResponseBody = DingDingUtil.dingUtil.getUserInfo(authCode);
        /* 获取用户列表 */
        SUser user = this.userService
                .lambdaQuery()
                .eq(SUser::getMobile, userResponseBody.getMobile())
                .last(SystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isNotNull(user)) {
            StpUtil.login(user.getId());
            loginSuccess(user, ServletUtil.getClientIP(request, null));
            state += StpUtil.getTokenInfo().getTokenValue();
        }
        RedirectView redirectView = new RedirectView();
        redirectView.setUrl(state);
        return redirectView;
    }

    @ApiOperation(value = "token登录")
    @PostMapping(value = "/loginByToken")
    public CommonResponse<String> loginByToken(@ApiParam(name = "授权码") @RequestParam(value = "authCode") String authCode) throws Exception {
        String decData = AESUtil.decrypt(authCode);
        if (StrUtil.isEmpty(decData)) {
            return CommonResponse.error("授权码错误");
        }
        WorkInputNotifyVO workInputNotifyVO = JacksonUtil.parseObject(decData, WorkInputNotifyVO.class);
//        if (LocalDateTimeUtil.now().isAfter(workInputNotifyVO.getValidityTime())) {
//            log.error("授权码已过期,授权码信息 {}", decData);
//            return CommonResponse.error("授权码已过期");
//        }
        SUser user = this.userService.getById(workInputNotifyVO.getUserId());

        if (UserStatusEnum.ENABLED.equals(user.getStatus())) {
            if (ObjectUtil.isNotNull(user)) {

                String token = StpUtil.getTokenValueByLoginId(user.getId());

                Object loginId = StpUtil.getLoginIdByToken(token);
                if (ObjectUtil.isNotNull(loginId)) {
                    return CommonResponse.success(loginId.toString());
                }
                StpUtil.login(user.getId());
                /* 获取用户权限 */
                this.refreshPermission(user.getId());
            }
        }
        return CommonResponse.success(StpUtil.getTokenInfo().getTokenValue());
    }

}
