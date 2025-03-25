package com.sf.basic.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.aliyun.dingtalkcontact_1_0.models.GetUserResponseBody;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.basic.model.vo.user.UserDingInfoVo;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.DingDingUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyVO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.view.RedirectView;


/**
 * 钉钉接口
 */
@Slf4j
@RestController
@RequestMapping("/ding")
@SatPermission(apiDesc = "钉钉接口")
public class DingController {

    @Autowired
    private ISUserService userService;

    @Autowired
    private UserController userController;

    /**
     * 通过手机号获取钉钉信息。
     * <p>
     * 根据提供的手机号，返回对应的钉钉用户信息。
     *
     * @param mobile 用户的手机号，用于获取钉钉信息。
     * @return CommonResponse<UserDingInfoVo> 成功时返回包含钉钉用户信息的通用响应对象。
     */
    @SatPermission(apiDesc = "通过手机号获取钉钉信息", satellite = false)
    @PostMapping(value = "/getDingInfo")
    public CommonResponse<UserDingInfoVo> getUserDepartmentInfo(@RequestParam(name = "mobile") String mobile) {
        UserDingInfoVo userDingInfoVo = DingDingUtil.dingUtil.getDingUserInfo(mobile);
        if (ObjectUtil.isNotNull(userDingInfoVo)) {
            userDingInfoVo.setDeptPathList(ServiceUtil.instance.getDeptKeyMap().get(userDingInfoVo.getDeptId()));
        }
        return CommonResponse.success(userDingInfoVo);
    }


    /**
     * 获取钉钉登录地址。
     * <p>
     * 返回钉钉的登录URL，用于用户通过钉钉进行认证登录。
     *
     * @return CommonResponse<String> 成功时返回钉钉登录URL。
     */
    @SatPermission(apiDesc = "获取钉钉登录地址", satellite = false, type = ApiTypeEnum.WHITE_API)
    @GetMapping(value = "/getDingLoginUrl")
    public CommonResponse<String> getDingLoginUrl() {
        return CommonResponse.success(DingDingUtil.dingUtil.getDingLoginUrl());
    }


    /**
     * 钉钉回调处理。
     * <p>
     * 接收钉钉回调的授权码（authCode）和状态（state），并根据授权码获取用户信息。验证用户身份后，将用户信息存储在会话中，并重定向至指定的URL。
     *
     * @param authCode 钉钉回调返回的授权码，用于获取用户信息。
     * @param state    钉钉回调时的状态信息，通常用于保持请求状态。
     * @param request  HTTP请求对象，处理钉钉回调时的用户请求。
     * @return RedirectView 重定向到指定的URL。
     * @throws Exception 如果在处理过程中发生错误，将抛出异常。
     */
    @SatPermission(apiDesc = "钉钉回调", satellite = false, type = ApiTypeEnum.WHITE_API)
    @GetMapping(value = "/auth")
    public RedirectView getAccessToken(@RequestParam(value = "authCode") String authCode
            , @RequestParam(value = "state", required = false) String state, HttpServletRequest request) throws Exception {
        log.info("authCode==>>> {}", authCode);
        // 接口地址：注意/auth与钉钉登录与分享的回调域名地址一致
        GetUserResponseBody userResponseBody = DingDingUtil.dingUtil.getUserInfo(authCode);
        UserDingInfoVo dingInfoVo = DingDingUtil.dingUtil.getDingUserInfo(userResponseBody.getMobile());
        /* 获取用户列表 */
        SUser user = userService
                .lambdaQuery()
                .eq(SUser::getDingId, dingInfoVo.getDingId())
                .isNotNull(SUser::getDingId)
                .eq(SUser::getStatus, UserStatusEnum.ENABLED)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        userController.validLoginUser(user, "钉钉登录", request);
        state += StpUtil.getTokenInfo().getTokenValue();
        RedirectView redirectView = new RedirectView();
        redirectView.setUrl(state);
        return redirectView;
    }

    /**
     * 免密登录授权码认证
     *
     * @param authCode sns认证码
     * @return
     * @throws Exception
     */
    @SatPermission(apiDesc = "免密登录授权码认证", satellite = false, type = ApiTypeEnum.WHITE_API)
    @GetMapping(value = "/snsAuth")
    public CommonResponse<String> getAccessToken(@RequestParam(value = "authCode") String authCode) {
        log.info("snsAuth ==>>> {}", authCode);
        String dingId = DingDingUtil.dingUtil.snsCodeAuth(authCode);
        if (StrUtil.isEmpty(dingId)) {
            return CommonResponse.error("授权码错误");
        }
        SUser user = this.userService.lambdaQuery().eq(SUser::getDingId, dingId).one();
        String token = StpUtil.getTokenValueByLoginId(user.getId());
        if (StrUtil.isNotBlank(token)) {
            return CommonResponse.success(token);
        }
        StpUtil.login(user.getId());
        /* 获取用户权限 */
        userService.refreshPermission(user);
        return CommonResponse.success(StpUtil.getTokenInfo().getTokenValue());
    }

}