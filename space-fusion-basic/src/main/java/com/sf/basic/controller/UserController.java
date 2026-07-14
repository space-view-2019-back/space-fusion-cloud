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
import com.aliyun.captcha20230305.Client;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaRequest;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.sf.basic.constant.RedisGlobalConstant;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.bo.user.SmUserLoginLimit;
import com.sf.basic.model.bo.user.UserLoginLimit;
import com.sf.basic.model.bo.user.UserPwdLoginBO;
import com.sf.basic.model.dto.user.*;
import com.sf.basic.model.entity.*;
import com.sf.basic.model.enums.SmsDisabledEnum;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.basic.model.vo.resource.ResourceVo;
import com.sf.basic.model.vo.user.RosterSUserVo;
import com.sf.basic.model.vo.user.UserDingInfoVo;
import com.sf.basic.service.*;
import com.sf.basic.socket.GlobalWebSocket;
import com.sf.basic.thread.WorkUserSync;
import com.sf.basic.utils.DingDingUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.basic.utils.SmsUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.bo.websocket.SendWebSocketMessage;
import com.sf.core.model.bo.websocket.WebSocketMsgTypeEnum;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户管理
 */
@Slf4j
@RestController
@RequestMapping("/user")
@SatPermission(apiDesc = "用户相关")
public class UserController {
    @Autowired
    private ISUserService userService;

    @Autowired
    private IDSysDictService sysDictService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private IRUserDeptService userDeptService;

    @Autowired
    private ISUserExtService userExtService;

    @Autowired
    private IBUserInfoService userInfoService;

    @Autowired
    private IBUserInfoEduService userInfoEduService;

    @Autowired
    private ISUserContractService userContractService;

    @Autowired
    private ISSmsCodeLogService smsCodeLogService;

    @Value("${spring.profiles.active}")
    private String activeProfile;

    /**
     * 用户密码登录。
     * <p>
     * 根据用户名和密码进行登录验证，验证成功后返回用户的 Token。
     *
     * @param loginBO 包含用户名和密码的登录请求对象。
     * @param request HTTP 请求对象，用于获取客户端信息。
     * @return CommonResponse<Map < String, String>> 成功时返回包含 Token 的通用响应对象。
     */
    @PostMapping("/login")
    @SatPermission(apiDesc = "API登录", type = ApiTypeEnum.WHITE_API)
    public CommonResponse<Map<String, String>> login(@RequestBody UserPwdLoginBO loginBO, HttpServletRequest request) {
        String userLock = String.format(RedisGlobalConstant.STRING_SMC_SF_BASIC_MOBILE_LOCK, loginBO.getUsername());
        /* 获取用户列表 */
        SUser user = this.userService
                .lambdaQuery()
                .eq(SUser::getUsername, loginBO.getUsername())
                .isNotNull(SUser::getPassword)
                .one();
        /* 判断用户是否存在与用户状态 */
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error("账号或密码错误！");
        }
        /* 校验用户密码 */
        boolean isValid = BCrypt.checkpw(loginBO.getPassword(), user.getPassword());
        validLoginLimit(userLock, isValid, "账号或密码错误！");
        validLoginUser(user, loginBO.getUsername(), request);
        /* 获取当前登录用户Token，并返还给前端 */
        Map<String, String> tokenMap = new HashMap<>();
        tokenMap.put("token", StpUtil.getTokenInfo().getTokenValue());
        return CommonResponse.success(tokenMap);
    }


    /**
     * 校验用户登录限制并处理登录失败次数。
     * <p>
     * 根据登录错误次数限制用户登录，若错误次数超限则锁定账户。成功登录时清除限制。
     *
     * @param userLock 用户登录限制的缓存键。
     * @param isValid  登录是否成功的标志。
     * @param errorMsg 登录失败时抛出的错误信息。
     * @throws InvalidParamException 如果账户被锁定或登录失败次数超限时抛出异常。
     */
    private void validLoginLimit(String userLock, boolean isValid, String errorMsg) {
        UserLoginLimit loginLimit = JacksonUtil.parseObject(sysDictService.getValue(SfCoreDictGlobalConstant.LOGIN_LIMIT_CFG), UserLoginLimit.class);
        Object lockObject = redisService.get(userLock);
        UserLoginLimit curLoginLimit = new UserLoginLimit(0, loginLimit.getWaitMinute());
        if (ObjectUtil.isNotNull(lockObject)) {
            curLoginLimit = JacksonUtil.parseObject(lockObject.toString(), UserLoginLimit.class);
        }
        LocalDateTime now = LocalDateTime.now();
        if (ObjectUtil.isNotNull(curLoginLimit.getWaitTime())
                && now.isBefore(curLoginLimit.getWaitTime())) {
            throw new InvalidParamException(String.format("账号被锁定，请于【%s】之后登录，当前时间 %s", LocalDateTimeUtil.formatNormal(curLoginLimit.getWaitTime())
                    , LocalDateTimeUtil.formatNormal(now)));
        }
        if (!isValid) {
            curLoginLimit.setErrorSize(curLoginLimit.getErrorSize() + 1);
            if (curLoginLimit.getErrorSize() >= loginLimit.getErrorSize()) {
                curLoginLimit.setWaitTime(now.plusMinutes(loginLimit.getWaitMinute()));
            }
            redisService.set(userLock, JacksonUtil.toJsonString(curLoginLimit), 60L * curLoginLimit.getWaitMinute());
            throw new InvalidParamException(errorMsg);
        } else {
            // 成功，清除校验
            redisService.del(userLock);
        }
    }

    /**
     * 校验用户状态并执行登录操作。
     * <p>
     * 检查用户是否存在及其状态，记录登录日志，并执行登录操作。
     *
     * @param user    用户对象 {@code SUser}。
     * @param userKey 用户标识（手机号或用户名）。
     * @param request HTTP 请求对象，用于获取客户端信息。
     * @throws InvalidParamException 如果用户不存在或状态不允许登录。
     */
    public void validLoginUser(SUser user, String userKey, HttpServletRequest request) {
        /* 判断用户是否存在与用户状态 */
        if (ObjectUtil.isEmpty(user)) {
            throw new InvalidParamException("禁止登录:" + userKey);
        }
        if (!UserStatusEnum.ENABLED.equals(user.getStatus())) {
            throw new InvalidParamException("禁止登录:" + userKey);
        }
        /* 记录用户登录日志 */
        Long userId = user.getId();
        String loginIp = CommonUtil.getClientIP(request);
        //!!!!!!
        // UserLogInfoBO logInfo = new UserLogInfoBO(userId, "登录系统--" + loginIp);
        // SServiceLog log = ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.USER_LOGIN, logInfo, userId, null, userId);
        // rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, log);

        /* 用户登录 */
        StpUtil.login(userId);
        /* 获取用户权限 */
        user.setProd(isProd());
        userService.refreshPermission(user);
        /* 更新登录信息 */
        String loginInfo = String.format("时间【%s】，IP【%s】", LocalDateTimeUtil.formatNormal(LocalDateTime.now()), loginIp);
        userService.lambdaUpdate().eq(SUser::getId, userId).set(SUser::getLoginInfo, loginInfo).update();
//        asyncPushReleaseLog(userId);
    }

    /**
     * 通过手机号和短信验证码登录。
     * <p>
     * 验证手机号和认证码的有效性，校验短信验证码，并完成用户登录操作。
     *
     * @param userLogin 包含手机号和验证码的登录请求对象。
     * @param request   HTTP 请求对象，用于传递请求上下文。
     * @return CommonResponse<String> 成功时返回登录后的 Token，失败时返回错误信息。
     */
    @SatPermission(apiDesc = "手机号登录", type = ApiTypeEnum.WHITE_API)
    @PostMapping("/loginByMobile")
    public CommonResponse<String> loginByMobile(@RequestBody @Valid UserLoginDto userLogin, HttpServletRequest request) {
        String mobile = userLogin.getMobile();
        validAuthCode(mobile, userLogin.getAuthCode());
        String checkCode = String.format(RedisGlobalConstant.STRING_SMC_USER_MOBILE_CAPTCHA, mobile);
        Object cacheCode = redisService.get(checkCode);
        if (ObjectUtil.isNull(cacheCode)) {
            return CommonResponse.error("验证码已失效，请重新发送");
        }
        String userLock = String.format(RedisGlobalConstant.STRING_SMC_SF_BASIC_MOBILE_LOCK, mobile);
        boolean isValid = userLogin.getSmsCode().equals(cacheCode.toString());
        validLoginLimit(userLock, isValid, "验证码错误，请确认!");
        redisService.del(checkCode);
        /* 再次获取用户，并校验 */
        SUser user = this.userService
                .lambdaQuery()
                .eq(SUser::getMobile, mobile)
                .one();
        user.setIntranetAccess( userLogin.getAuthCode().toCharArray()[0] == '1');
        validLoginUser(user, mobile, request);
        return CommonResponse.success(StpUtil.getTokenInfo().getTokenValue());
    }

    /**
     * 校验认证码的有效性。
     * <p>
     * 检查传入的认证码是否与缓存中的认证码匹配。
     *
     * @param mobile   手机号，用于获取缓存中的认证码。
     * @param authCode 用户提供的认证码。
     * @throws InvalidParamException 如果认证码不匹配时抛出异常。
     */
    private void validAuthCode(String mobile, String authCode) {
        String curAuthCode = ServiceUtil.authTokenCache.getIfPresent(mobile);
        if (!authCode.equals(curAuthCode)) {
            throw new InvalidParamException("人机校验失败：" + mobile);
        }
    }

    /**
     * 处理 reCAPTCHA 验证并发送短信验证码。
     * <p>
     * 校验 Google reCAPTCHA 响应，验证成功后发送短信验证码并缓存认证令牌。
     *
     * @param reCaptchaDto 包含 reCAPTCHA 响应和手机号的请求体。
     * @return CommonResponse<String> 成功时返回操作成功的通用响应对象，验证失败时返回错误信息。
     */
    @SatPermission(apiDesc = "人机校验", type = ApiTypeEnum.WHITE_API)
    @PostMapping("/reCaptcha")
    public CommonResponse<String> reCaptcha(@RequestBody @Valid UserReCaptchaDto reCaptchaDto) {
        Boolean googleSuccess =   reCaptchaResult(reCaptchaDto.getGoogleResponse());
        if (googleSuccess) {
            sendSmsCode(reCaptchaDto.getMobile());
            String authCode = "0"+IdUtil.randomUUID();
            ServiceUtil.authTokenCache.put(reCaptchaDto.getMobile(), authCode);
            return CommonResponse.success(authCode);
        }
        return CommonResponse.error("人机校验失败");
    }

    /**
     * <b>description</b> :
     * <p>使用凭据初始化账号Client</p>
     * @return Client
     *
     * @throws Exception
     */
    public static com.aliyun.captcha20230305.Client createClient() throws Exception {
        // 工程代码建议使用更安全的无AK方式，凭据配置方式请参见：https://help.aliyun.com/document_detail/378657.html。
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        // Endpoint 请参考 https://api.aliyun.com/product/captcha
        config.endpoint = "captcha.cn-shanghai.aliyuncs.com";
        config.accessKeyId = HWOBSUtil.accessKeyId;
        config.accessKeySecret = HWOBSUtil.secretAccessKey;
        return new com.aliyun.captcha20230305.Client(config);
    }

    public Boolean reCaptchaResult(String code)  {
        // ====================== 3. 发起请求） ======================
            try {
                com.aliyun.captcha20230305.Client client = createClient();
                com.aliyun.captcha20230305.models.VerifyCaptchaRequest verifyCaptchaRequest = new com.aliyun.captcha20230305.models.VerifyCaptchaRequest()
                        .setCaptchaVerifyParam(code);
                com.aliyun.teautil.models.RuntimeOptions runtime = new com.aliyun.teautil.models.RuntimeOptions();
                com.aliyun.captcha20230305.models.VerifyCaptchaResponse resp = client.verifyCaptchaWithOptions(verifyCaptchaRequest, runtime);
                System.out.println(new com.google.gson.Gson().toJson(resp));
                return   resp.body.success;
            } catch (Exception error) {
                log.error(error.getMessage());
            }
        return Boolean.FALSE;
    }

    /**
     * 人机校验SM
     * @param request
     * @param reCaptchaDto
     * @return
     */
    @SatPermission(apiDesc = "人机校验SM", type = ApiTypeEnum.WHITE_API)
    @PostMapping("/reCaptchaSm")
    public CommonResponse<String> reCaptchaSm(HttpServletRequest request, @RequestBody @Valid UserReCaptchaDto reCaptchaDto) {
        SmUserLoginLimit loginLimit = JacksonUtil.parseObject(sysDictService.getValue(SfCoreDictGlobalConstant.SM_LOGIN_LIMIT_CFG), SmUserLoginLimit.class);
        //判断IP请求来源，是否为商密网的网段
        String referer = request.getHeader("referer");
        if (StrUtil.isBlank(referer)
                || !referer.contains(loginLimit.getHostIp())) {
            log.error("referer 异常 {}",referer);
            return CommonResponse.error("Header 异常。") ;
        }

        String origin = request.getHeader("Origin");
        if (StrUtil.isBlank(origin)
                || !origin.contains(loginLimit.getHostIp())) {
            log.error("origin 异常 {}",origin);
            return CommonResponse.error("Header 异常。") ;
        }
        //再校验请求IP
        String loginIp = CommonUtil.getClientIP(request);

        loginLimit.getSmIpList().removeIf(item->!loginIp.contains(item));
        if(CollectionUtil.isEmpty(loginLimit.getSmIpList())){
            log.error("IP来源 异常 {}",loginIp);
            return CommonResponse.error("请求来源 异常。") ;
        }
        sendSmsCode(reCaptchaDto.getMobile());
        String authCode = "1"+IdUtil.randomUUID();
        ServiceUtil.authTokenCache.put(reCaptchaDto.getMobile(), authCode);
        return CommonResponse.success(authCode);
    }

    /**
     * 获取用户授权的路由列表。
     * <p>
     * 该方法从 Redis 中获取当前登录用户的路由缓存，并返回包含路由信息的列表。
     *
     * @return CommonResponse<List < ResourceVo>> 成功时返回包含路由列表的通用响应对象。
     */
    @SatPermission(apiDesc = "获取授权路由", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/getAuthRouters")
    public CommonResponse<List<ResourceVo>> getAuthRouters(@RequestBody @Valid QuerySystemDTO systemDTO) {
        List<ResourceVo> resourceVoList = new ArrayList<>();
        Long loginId = SpaceFusionStpUtil.getLoginId();
        //普通资源+公共资源
        addCacheRes(resourceVoList, loginId, systemDTO.getSystemId().toString());
        addCacheRes(resourceVoList, loginId, ServiceUtil.instance.getPubSystemId().toString());
        return CommonResponse.success(resourceVoList);
    }

    public void addCacheRes(List<ResourceVo> resourceVoList, Long loginId, String systemId) {
        /*路由缓存*/
        Object routersObj = redisService.hGet(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_RESOURCE_CODE, loginId), systemId);
        if (ObjectUtil.isNotNull(routersObj)) {
            resourceVoList.addAll(JacksonUtil.jsonToList(routersObj.toString(), ResourceVo.class));
        }
    }

    private boolean isProd() {
        return  activeProfile.equals("sm") || activeProfile.equals("prod");

    }

    /**
     * 发送短信验证码。
     * <p>
     * 校验手机号格式，检查用户状态，并向指定手机号发送短信验证码。
     *
     * @param mobile 要发送验证码的手机号。
     * @throws InvalidParamException 如果手机号格式错误、用户状态不允许或发送失败。
     */
    public void sendSmsCode(String mobile) {
        /* 入参校验 */
        if (!RegexUtil.isMobile(mobile)) {
            throw new InvalidParamException("手机号码格式错误");
        }
        String checkCode = String.format(RedisGlobalConstant.STRING_SMC_USER_MOBILE_CAPTCHA, mobile);
        /* 获取用户 */
        SUser user = this.userService
                .lambdaQuery()
                .eq(SUser::getMobile, mobile)
                .eq(SUser::getStatus, UserStatusEnum.ENABLED).one();
        /* 判断用户是否存在与用户状态 */
        String errorDesc = "该手机号不支持发送验证码！" + mobile;
        if (ObjectUtil.isEmpty(user)) {
            throw new InvalidParamException(errorDesc);
        }
        String randomCode = "123456";
        int exTime = 10;
        if (isProd()) {
            randomCode = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
            boolean smsDisabled = SmsDisabledEnum.DISABLED.equals(user.getSmsDisabled());
            if (!smsDisabled && !SmsUtil.sendSms(1, exTime, List.of(mobile), randomCode)) {
                throw new InvalidParamException("发送失败，请稍后尝试");
            }
        }
        redisService.set(checkCode, randomCode, 60 * exTime);
        smsCodeLogService.saveLog(mobile, randomCode, 1, exTime);
    }

//    private void asyncPushReleaseLog(Long userId) {
//        CachedThreadPoolSingleton.getInstance().execute(() -> {
//            RUserMessage userMessage = userMessageService.lambdaQuery().eq(RUserMessage::getLabel, "系统更新").orderByDesc(RUserMessage::getInsertTime).last("limit 1 offset 0").one();
//            if (ObjectUtil.isNotEmpty(userMessage)) {
//                RUserSubscribeMessage userSubscribeMessage = userSubscribeMessageService.lambdaQuery().eq(RUserSubscribeMessage::getUserId, userId).eq(RUserSubscribeMessage::getMessageId, userMessage.getId()).isNull(RUserSubscribeMessage::getReadTime).orderByDesc(RUserSubscribeMessage::getInsertTime).last("limit 1 offset 0").one();
//                if (ObjectUtil.isNotEmpty(userSubscribeMessage)) {
//                    SReleaseLog dbLog = releaseLogService.lambdaQuery().eq(SReleaseLog::getTitle, userMessage.getTitle()).eq(SReleaseLog::getUpdateTime, userMessage.getInsertTime()).orderByDesc(SReleaseLog::getUpdateTime).last("limit 1 offset 0").one();
//                    SReleaseLog pushLog = new SReleaseLog();
//                    pushLog.setAliasId(String.valueOf(userSubscribeMessage.getId()));
//                    pushLog.setReleaseTime(dbLog.getReleaseTime());
//                    pushLog.setContent(dbLog.getContent());
//                    pushLog.setTitle(dbLog.getTitle());
//                    Set<String> targetSet = Stream.of(userId).map(String::valueOf).collect(Collectors.toSet());
//                    RUserMessage pushMsg = new RUserMessage();
//                    pushMsg.setMsgType(MessageTypeEnum.SYS_VERSION);
//                    pushMsg.setMessage(JacksonUtil.toJsonString(pushLog));
//                    String pushInfo = JacksonUtil.toJsonString(pushMsg);
//                    WebSocketMessage webSocketMessage = new WebSocketMessage(WebSocketPushTypeEnum.RELEASE_LOG, targetSet, pushInfo);
//                    ThreadUtil.safeSleep(3000);
//                    rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG, webSocketMessage);
//                }
//            }
//        });
//    }

    /**
     * 删除用户。
     * <p>
     * 根据用户ID删除用户，将用户状态设置为禁用，并使用户登出。
     *
     * @param userId 要删除的用户ID。
     * @return CommonResponse<?> 成功时返回通用响应对象，若用户ID错误则返回错误信息。
     */
    @PostMapping(value = "/delete")
    @SatPermission(apiDesc = "删除用户")
    public CommonResponse<?> delete(@RequestParam("userId") Long userId) {
        SUser user = userService.getById(userId);
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error("userId错误");
        }
        StpUtil.logout(userId);
        userService.lambdaUpdate().set(SUser::getStatus, UserStatusEnum.DISABLED).update();
        return CommonResponse.success();
    }

    /**
     * 注销当前登录用户。
     * <p>
     * 注销当前登录用户的会话状态。
     *
     * @return CommonResponse<?> 成功时返回操作成功的通用响应对象。
     */
    @SatPermission(apiDesc = "退出登录", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping(value = "/logout")
    public CommonResponse<?> logout() {
        StpUtil.logout();
        return CommonResponse.success();
    }


    /**
     * 强制注销用户。
     * <p>
     * 根据用户ID强制注销用户登录状态。
     *
     * @param userId 要注销的用户ID。
     * @return CommonResponse<?> 成功时返回操作成功的通用响应对象。
     */
    @PostMapping(value = "/userLogout")
    @SatPermission(apiDesc = "注销用户")
    public CommonResponse<?> userLogout(@RequestParam("userId") Long userId) {
        SUser user = userService.getById(userId);
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error("ID错误");
        }
        StpUtil.logout(userId);
        return CommonResponse.success();
    }

    /**
     * 获取当前登录用户信息。
     * <p>
     * 返回当前登录用户的详细信息。
     *
     * @return CommonResponse<LoginUserInfo> 成功时返回包含用户信息的通用响应对象。
     */
    @PostMapping(value = "/getUserDetail")
    @SatPermission(apiDesc = "获取用户信息", type = ApiTypeEnum.PUBLIC_API)
    public CommonResponse<LoginUserInfo> getUserDetail() {
        return CommonResponse.success(SpaceFusionStpUtil.getLoginInfo().transVo());
    }

    /**
     * 获取用户下拉列表。
     * <p>
     * 返回用于选择的用户下拉列表数据。
     *
     * @return CommonResponse<List < VueSelectVO>> 成功时返回包含用户下拉列表的通用响应对象。
     */
    @SatPermission(apiDesc = "用户下拉列表")
    @PostMapping("/selectList")
    public CommonResponse<List<VueSelectVO>> selectList() {
        return CommonResponse.success(ServiceUtil.instance.getUserGroupList());
    }

    /**
     * 获取用户列表。
     * <p>
     * 根据查询条件获取用户分页列表，并设置每个用户的在线状态。
     *
     * @param query 用户查询条件对象。
     * @return CommonResponse<List < SUser>> 成功时返回包含用户列表的通用响应对象。
     */
    @SatPermission(apiDesc = "用户列表")
    @PostMapping(value = "/list")
    public CommonResponse<List<SUser>> list(@RequestBody QueryUserDTO query) {
        List<SUser> userList = userService.queryList(query);
        // 设置在线状态
        userList.forEach(user -> {
            if (ObjectUtil.isNotEmpty(StpUtil.getSessionByLoginId(user.getId(), false))) {
                user.setOnLine(true);
            }
            user.setDeptIdList(ServiceUtil.instance.getUserDeptPathMap().get(user.getId()));
            user.setDeptList(ServiceUtil.instance.getUserDeptPathMap().getOrDefault(user.getId(), new ArrayList<>()).stream().map(deptId ->
                    ServiceUtil.instance.getDeptNameMap().getOrDefault(deptId, "其他")).toList());
        });
        userList.sort(Comparator.comparing(SUser::isOnLine).reversed().thenComparing(SUser::getNickname));
        return CommonResponse.success(userList);
    }


    /**
     * 获取用户列表(花名册)
     * <p>
     * 根据查询条件获取用户分页列表，并设置每个用户的在线状态。
     *
     * @param query 用户查询条件对象。
     * @return CommonResponse<List < SUser>> 成功时返回包含用户列表的通用响应对象。
     */
    @SatPermission(apiDesc = "获取用户列表(花名册)")
    @PostMapping(value = "/rosterList")
    public CommonResponse<List<RosterSUserVo>> rosterList(@RequestBody QueryRosterUserDTO query) {

        Long deptId = query.getDeptId();
        if (Objects.nonNull(deptId)) {
            Map<Long, List<UserBasicInfoVo>> deptIdEmployeesInfo = deptService.getDeptIdEmployeesInfo(Arrays.asList(deptId));
            if (CollectionUtil.isEmpty(deptIdEmployeesInfo)) {
                return CommonResponse.success(new ArrayList<>());
            }
            // 根据deptIdEmployeesInfo Map获取所有用户id
            List<Long> userIdList = deptIdEmployeesInfo.values().stream().flatMap(List::stream).map(UserBasicInfoVo::getId).distinct().toList();
            query.setUserIdList(userIdList);
        }


        List<RosterSUserVo> userList = userService.queryRosterList(query);
        List<Long> userIdList = userList.stream().map(RosterSUserVo::getId).toList();

        // 转换成userId Map
        Map<Long, BUserInfo> userInfoMap = new HashMap<>();
        Map<Long, List<BUserInfoEdu>> userInfoEduMap = new HashMap<>();
        Map<Long, List<SUserContract>> userContractMap = new HashMap<>();

        // 查询扩展信息
        if (CollectionUtil.isNotEmpty(userIdList)) {
            List<BUserInfo> userInfoList = userInfoService.lambdaQuery().in(BUserInfo::getUserId, userIdList).list();
            if (CollectionUtil.isNotEmpty(userInfoList)) {
                userInfoMap.putAll(userInfoList.stream().collect(Collectors.toMap(BUserInfo::getUserId, v -> v)));
            }
            List<BUserInfoEdu> userInfoEduList = userInfoEduService.lambdaQuery().in(BUserInfoEdu::getUserId, userIdList).eq(BUserInfoEdu::getDeleteFlag, false).list();
            if (CollectionUtil.isNotEmpty(userInfoEduList)) {
                userInfoEduMap.putAll(userInfoEduList.stream().collect(Collectors.groupingBy(BUserInfoEdu::getUserId)));
            }
            // 获取合同信息
            List<SUserContract> userContractList = userContractService.lambdaQuery().in(SUserContract::getUserId, userIdList).eq(SUserContract::getDeleteFlag, false).list();
            if (CollectionUtil.isNotEmpty(userContractList)) {
                userContractMap.putAll(userContractList.stream().collect(Collectors.groupingBy(SUserContract::getUserId)));
            }
        }
        // 设置在线状态
        userList.forEach(user -> {
            if (ObjectUtil.isNotEmpty(StpUtil.getSessionByLoginId(user.getId(), false))) {
                user.setOnLine(true);
            }
//            user.setDeptPathList(ServiceUtil.instance.getDeptKeyMap().get(user.getDeptId()));
            BUserInfo userInfo = userInfoMap.get(user.getId());
            if (Objects.nonNull(userInfo)) {
                userInfo.makeIdCardInfoVo();
                user.setUserInfo(userInfo);
            }
            List<BUserInfoEdu> userInfoEduList = userInfoEduMap.get(user.getId());
            // 按毕业时间排倒序
            if (CollectionUtil.isNotEmpty(userInfoEduList)) {
                userInfoEduList.sort(Comparator.comparing(BUserInfoEdu::getGradDate, Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
                user.setHighestEducation(userInfoEduList.get(0).getEducation());
                user.setUserInfoEduList(userInfoEduList);
            } else {
                user.setUserInfoEduList(new ArrayList<>());
            }
            List<SUserContract> userContracts = userContractMap.get(user.getId());
            if (CollectionUtil.isNotEmpty(userContracts)) {
                // 拿到时间不为空的开始时间最小的数据，计算出入职时间
                SUserContract minContract = userContracts.stream().filter(contract -> ObjectUtil.isNotEmpty(contract.getStartDate())).min(Comparator.comparing(SUserContract::getStartDate)).orElse(null);
                if (Objects.nonNull(minContract)) {
                    user.setJoinCompanyDate(minContract.getStartDate());
                }
                // 拿到时间不为空的开始时间最大的数据
                SUserContract maxContract = userContracts.stream().filter(contract -> ObjectUtil.isNotEmpty(contract.getEndDate())).max(Comparator.comparing(SUserContract::getEndDate)).orElse(null);
                if (Objects.nonNull(maxContract)) {
                    user.setContractType(maxContract.getContractType());
                    user.setContractStartDate(maxContract.getStartDate());
                    user.setContractEndDate(maxContract.getEndDate());
                }
                user.setContractSignCount(Long.valueOf(userContracts.size()));
            }
        });
        userList.sort(Comparator.comparing(SUser::isOnLine).reversed().thenComparing(SUser::getNickname));
        return CommonResponse.success(userList);
    }

    /**
     * 获取来源列表。
     * <p>
     * 返回系统中用户的来源信息列表。
     *
     * @return CommonResponse<List < SelectVO>> 成功时返回包含来源列表的通用响应对象。
     */
    @SatPermission(apiDesc = "获取来源列表")
    @GetMapping(value = "/getSourceList")
    public CommonResponse<List<VueSelectVO>> getUserSourceList() {
        List<VueSelectVO> ret = new ArrayList<>();
        List<String> srcList = userService.getSourceList();
        if (CollectionUtil.isNotEmpty(srcList)) {
            srcList.stream().filter(item -> StrUtil.isNotBlank(item) && !SystemGlobalConstant.SYSTEM_COM_SOURCE.equals(item)).forEach(item -> {
                ret.add(new VueSelectVO(item, item));
            });
        }
        return CommonResponse.success(ret);
    }

    /**
     * 创建或更新用户。
     * <p>
     * 根据传入的用户信息进行用户的创建或更新操作。若用户ID为空，则创建新用户；否则更新现有用户。
     *
     * @param userDto 用户数据传输对象，包含用户的详细信息。
     * @return CommonResponse<Object> 成功时返回用户的ID。
     */
    @PostMapping(value = "/saveOrUpdate")
    @SatPermission(apiDesc = "创建或更新用户")
    public CommonResponse<Object> saveOrUpdate(@Valid @RequestBody UserDTO userDto) {
        /* 判断是否为新建用户 */
        LoginUserInfo loginUserInfo = SpaceFusionStpUtil.getLoginInfo();

        if (loginUserInfo.isSuperAdmin() && !UserRoleEnum.COMMON.equals(userDto.getRole())) {
            return CommonResponse.forbidden();
        }

        if (userService.checkAccount(userDto.checkAccountDTO())) {
            return CommonResponse.error("用户重复");
        }
        if (SystemGlobalConstant.SYSTEM_COM_SOURCE.equals(userDto.getSource())) {
            return CommonResponse.error("来源异常");
        }
        userDto.getDeptIds().forEach(item -> {
            if (!ServiceUtil.instance.getDeptNameMap().containsKey(item)) {
                throw new InvalidParamException("deptId： " + item);
            }
        });
        SUser user = userDto.transEty(loginUserInfo.getUserId());
        if (StrUtil.isNotBlank(user.getPassword())) {
            user.setPassword(BCrypt.hashpw(user.getPassword(), BCrypt.gensalt()));
        }
        if (ObjectUtil.isEmpty(userDto.getId())) {
            user.setApplyAt(loginUserInfo.getUserId());
            userService.save(user);
            String deptId = user.getDeptId().toString();
            VueSelectVO userVo = VueSelectVO.makeVo(user.getNickname(), user.getId(), user.getAvatar(), String.valueOf(user.getDeptId()));
            for (VueSelectVO item : ServiceUtil.instance.getUserGroupList()) {
                if (item.getValue().equals(deptId)) {
                    item.getChildren().add(userVo);
                    break;
                } else if (CollectionUtil.isNotEmpty(item.getChildren())) {
                    for (VueSelectVO child : item.getChildren()) {
                        if (child.getValue().equals(deptId)) {
                            child.getChildren().add(userVo);
                            break;
                        }
                    }
                }
            }
        } else {
            user.setId(userDto.getId());
            userService.updateById(user);
        }
        if (userDto.getDeptIds().size() > 1) {
            userDto.getDeptIds().removeFirst();
        }
        userDeptService.lambdaUpdate().eq(RUserDept::getUserId, user.getId()).remove();
        userDeptService.save(new RUserDept(user.getId(), userDto.getDeptIds().getLast(),Boolean.TRUE));
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            ServiceUtil.instance.initUserSelect();
        });
        return CommonResponse.success();
    }

    /**
     * 切换用户状态。
     * <p>
     * 根据用户ID切换用户的启用或禁用状态。
     *
     * @param userDto 包含用户ID和状态信息的对象。
     * @return CommonResponse<?> 操作成功时返回通用响应对象，若ID错误则返回错误信息。
     */
    @PostMapping("/changeUserStatus")
    @SatPermission(apiDesc = "切换用户状态")
    public CommonResponse<?> changeUserStatus(@Valid @RequestBody UserStatusDTO userDto) {
        SUser user = userService.getById(userDto.getUserId());
        if (ObjectUtil.isEmpty(user)) {
            return CommonResponse.error("ID错误");
        }
        boolean isUpdateSuccess = userService.lambdaUpdate().eq(SUser::getId, userDto.getUserId()).ne(SUser::getStatus, userDto.getStatus()).set(SUser::getStatus, userDto.getStatus()).update();
        if (isUpdateSuccess) {
            if (!UserStatusEnum.ENABLED.equals(userDto.getStatus())) {
                StpUtil.logout(userDto.getUserId());
            }
        }
        return CommonResponse.success();
    }

    /**
     * 校验用户唯一性。
     * <p>
     * 根据用户名或手机号检查用户是否存在。
     *
     * @param checkAccountDTO 用户账号，可以是用户名或手机号。
     * @return CommonResponse<?> 成功时返回布尔值，表示用户是否已存在。
     */
    @PostMapping(value = "/checkAccount")
    @SatPermission(apiDesc = "校验用户唯一")
    public CommonResponse<?> checkAccount(@RequestBody @Valid CheckAccountDTO checkAccountDTO) {
        return CommonResponse.success(userService.checkAccount(checkAccountDTO));
    }


    @GetMapping(value = "/getBasicInfo")
    @SatPermission(apiDesc = "获取用户基础信息", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> getBasicInfo() {
        return CommonResponse.success(userService.basicInfoMap(new ArrayList<>()));
    }

    @GetMapping(value = "/getBasicMobileInfo")
    @SatPermission(apiDesc = "获取用户基础信息(含手机号)", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> getBasicMobileInfo() {
        return CommonResponse.success(userService.basicInfoMap(new ArrayList<>(), true));
    }

    @GetMapping(value = "/getBasicInfoAll")
    @SatPermission(apiDesc = "获取用户基础信息(包含离职)", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> getBasicInfoAll() {
        return CommonResponse.success(userService.basicInfoMapAll(new ArrayList<>()));
    }


    /**
     * 同步用户的钉钉信息。
     * <p>
     * 根据提供的手机号，获取钉钉用户信息，并将相关信息同步更新到系统中的用户记录。
     *
     * @param mobile 用户的手机号，用于获取钉钉信息。
     * @return CommonResponse<?> 成功时返回通用响应对象，表示同步操作已完成。
     */
    @SatPermission(apiDesc = "同步用户钉钉信息")
    @GetMapping(value = "/syncDingInfo")
    public CommonResponse<?> syncDingInfo(@RequestParam(name = "mobile") String mobile) {
        UserDingInfoVo dingInfoVo = DingDingUtil.dingUtil.getDingUserInfo(mobile);
        if (ObjectUtil.isNotNull(dingInfoVo)) {
            userService.lambdaUpdate().eq(SUser::getMobile, mobile)
                    .eq(SUser::getDingId, dingInfoVo.getDingId())
                    .eq(SUser::getSource, dingInfoVo.getSource())
                    .eq(SUser::getNickname, dingInfoVo.getNickName())
                    .eq(SUser::getPosition, dingInfoVo.getPosition())
                    .eq(SUser::getDingId, dingInfoVo.getDeptId())
                    .update();
        }
        return CommonResponse.success();
    }

    /**
     * 获取角色列表。
     * <p>
     * 根据用户类型返回可用的角色列表，包括管理员、子管理员和普通用户角色，并返回成功响应。
     *
     * @return CommonResponse<List < VueSelectVO>> 返回包含角色信息的通用响应对象。
     */
    @SatPermission(apiDesc = "获取角色列表")
    @GetMapping(value = "/roleList")
    public CommonResponse<List<VueSelectVO>> roleList() {
        List<UserRoleEnum> roleEnums = new ArrayList<>();
        if (!SpaceFusionStpUtil.isCommonUser()) {
            roleEnums.add(UserRoleEnum.ADMIN);
        }
        roleEnums.add(UserRoleEnum.COMMON);
        return CommonResponse.success(roleEnums.stream().map(item -> new VueSelectVO(item.getDesc(), item.getType())).collect(Collectors.toList()));
    }

    @SatPermission(apiDesc = "组织架构同步")
    @GetMapping(value = "/syncUser")
    public CommonResponse<List<VueSelectVO>> syncUser() {
        VirtualThreadExecutorSingleton.getInstance().execute(new WorkUserSync());
        return CommonResponse.success();
    }

    @PostMapping(value = "/userListAll")
    @SatPermission(apiDesc = "获取用户基础信息列表(包含离职)")
    public CommonResponse<?> userListAll() {
        return CommonResponse.success(userService.userListAll());
    }

    /**
     * 批量改职位
     */
    @PostMapping(value = "/changePosition")
    @SatPermission(apiDesc = "批量改职位")
    public CommonResponse<?> changePosition(@RequestBody @Valid UserChangePositionDTO userChangePositionDTO) {
        return userService.batchChangePosition(userChangePositionDTO);
    }

    /**
     * 用户映射集合
     *
     * @return
     */
    @GetMapping("/nameMapping")
    public CommonResponse<Map<String, UserBasicInfoVo>> getNameMapping(@RequestParam(name = "officeStatus", required = false) OfficeStatusEnum officeStatus) {
        return CommonResponse.success(userService.getNameMapping(officeStatus));

    }

    /**
     * 刷新用户菜单权限
     */
    @PostMapping(value = "/refreshUserMenuPermission")
    @SatPermission(apiDesc = "刷新用户菜单权限", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> refreshUserMenuPermission(@RequestBody List<Long> userIdList) {
        if (CollectionUtil.isEmpty(userIdList)) {
            return CommonResponse.error("传入用户List为空！");
        }
        userIdList.forEach(userId -> {
            try {
                userService.refreshPermission(userId);
            } catch (Exception e) {
                log.error("刷新用户菜单权限失败,userId:" + userId, e);
            }
        });
        return CommonResponse.success();
    }


    /**
     * 推送socket消息
     */
    @PostMapping(value = "/pushSocketMsg")
    @SatPermission(apiDesc = "推送socket消息", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<String> pushSocketMsg(@RequestBody @Valid SendWebSocketMessage sendWebSocketMessage) {
        Set<String> userIds = new HashSet<>();
        userService.basicInfoMap().forEach((userName, userId) -> {
            if (StpUtil.isLogin(userId)) {
                userIds.add(String.valueOf(userId));
            }
        });
        sendWebSocketMessage.setUserIds(userIds);
        GlobalWebSocket.sendMessage(sendWebSocketMessage);
        return CommonResponse.success();
    }

    /**
     * 刷新在线用户权限
     */
    @PostMapping(value = "/refreshOnlineUserPermission")
    @SatPermission(apiDesc = "刷新在线用户权限", type = ApiTypeEnum.OPEN_API)
    public CommonResponse<?> refreshOnlineUserPermission() {
        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-"));
        String lastMonth = LocalDate.now().minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM-"));
        // 打印
        log.info("刷新在线用户权限开始,当前月:" + currentMonth + ",上个月:" + lastMonth);
        List<SUser> userList = userService.queryOnlineNearUser(currentMonth, lastMonth);
        // 要刷新的List
        List<SUser> userListToRefresh = new ArrayList<>();
        // 检查是否在线
        if(CollectionUtil.isNotEmpty(userList)) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                userList.forEach(user -> {
                    if (StpUtil.isLogin(user.getId())) {
                        userListToRefresh.add(user);
                    }
                });
                if(CollectionUtil.isNotEmpty(userListToRefresh)) {
                    userListToRefresh.forEach(user -> {
                        try {
                            userService.refreshPermission(user);
                        } catch (Exception e) {
                            // 打印谁刷新失败
                            log.error("刷新用户菜单权限失败,姓名:" + user.getNickname(), e);
                        }
                    });
                    log.info("刷新用户菜单权限成功,用户数:" + userListToRefresh.size());
                } else {
                    log.error("无在线用户");
                }
            });
        } else {
            log.error("近两个月无登录用户");
            return CommonResponse.error("近两个月无登录用户");
        }
        return CommonResponse.success();
    }

    /**
     * 查看用户权限（菜单+卫星），卫星权限仅运管(sat)环境返回
     */
    @PostMapping(value = "/getUserPermissions")
    @SatPermission(apiDesc = "查看用户权限")
    public CommonResponse<Map<String, Object>> getUserPermissions(@RequestParam("userId") Long userId) {
        return CommonResponse.success(userService.getUserPermissions(userId));
    }

}