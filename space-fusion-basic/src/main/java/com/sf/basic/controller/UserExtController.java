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
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserExt;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.basic.model.vo.resource.ResourceVo;
import com.sf.basic.model.vo.user.UserBuExtVO;
import com.sf.basic.model.vo.user.UserDingInfoVo;
import com.sf.basic.service.IBDeptService;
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
import com.sf.core.service.IRedisService;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
            SUserExt userExt = userExtService.lambdaQuery().eq(SUserExt::getId, userExtDTO.getId()).one();
            if(Objects.isNull(userExt)){
                throw new InvalidParamException("编辑的扩展数据不存在");
            }
        }
        if(isCreate){
            // 保存
            SUserExt userExt = userExtDTO.transEty();
            boolean saved = userExtService.save(userExt);
            if(!saved){
                throw new InvalidParamException("保存用户扩展数据失败");
            }
        } else {
            // 更新
            SUserExt userExt = userExtDTO.transUpdateEty();
            boolean updated = userExtService.updateById(userExt);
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
}