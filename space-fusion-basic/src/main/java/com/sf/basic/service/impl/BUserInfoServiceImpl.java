package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.basic.model.dto.user.UserInfoDTO;
import com.sf.basic.model.dto.user.UserInfoEduDTO;
import com.sf.basic.model.entity.BUserInfo;
import com.sf.basic.dao.mapper.BUserInfoMapper;
import com.sf.basic.model.entity.BUserInfoEdu;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.IBUserInfoEduService;
import com.sf.basic.service.ISUserService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.user.UserInfoVO;
import com.sf.basic.service.IBUserInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 员工信息表，记录岗位、学历、职称、籍贯等信息 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-08-12
 */
@Service
public class BUserInfoServiceImpl extends ServiceImpl<BUserInfoMapper, BUserInfo> implements IBUserInfoService {

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBUserInfoEduService userInfoEduService;

    @Override
    public CommonResponse<Map<Long, UserInfoVO>> getUserInfoMap(List<Long> userIds) {
        List<BUserInfo> userInfoList = this.lambdaQuery().in(CollectionUtil.isNotEmpty(userIds), BUserInfo::getUserId, userIds).list();
        if(CollectionUtil.isEmpty(userInfoList)){
            return CommonResponse.success(new HashMap<>());
        }
        // 转成key=userId value=UserInfoVO map
        Map<Long, UserInfoVO> extUserInfoMap = userInfoList.stream().map(bUserInfo -> {
            UserInfoVO userInfoVO = new UserInfoVO();
            BeanUtils.copyProperties(bUserInfo, userInfoVO);
            return userInfoVO;
        }).collect(HashMap::new, (k, v) -> k.put(v.getUserId(), v), HashMap::putAll);
        return CommonResponse.success(extUserInfoMap);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Object> saveOrUpdateData(UserInfoDTO userExtDTO) {

        userExtDTO.makeData();

        // 校验用户是否存在
        Long userId = userExtDTO.getUserId();
        SUser user = this.userService.lambdaQuery().eq(SUser::getId, userId).one();
        if(Objects.isNull(user)){
            throw new InvalidParamException("用户不存在");
        }
        boolean isCreate = Objects.isNull(userExtDTO.getId());
        if(!isCreate){
            // 查询是否存在
            BUserInfo userInfo = this.lambdaQuery().eq(BUserInfo::getId, userExtDTO.getId()).one();
            if(Objects.isNull(userInfo)){
                throw new InvalidParamException("编辑的扩展数据不存在");
            }
            if(!userId.equals(userInfo.getUserId())){
                throw new InvalidParamException("用户id不一致");
            }
        }

        List<UserInfoEduDTO> userInfoEduDTOList = userExtDTO.getUserInfoEduList();
        List<BUserInfoEdu> userInfoEduList = new ArrayList<>();
        List<Long> deleteIds = null;
        if(CollectionUtil.isNotEmpty(userInfoEduDTOList)){
            // 校验和组装数据
            boolean anyMatchNotMatchUserId = userInfoEduDTOList.stream().anyMatch(userInfoEduIn -> !userInfoEduIn.getUserId().equals(userId));
            if(anyMatchNotMatchUserId){
                throw new InvalidParamException("学历信息中的用户id不一致");
            }
            userInfoEduDTOList.forEach(userInfoEduDTO -> {
                BUserInfoEdu userInfoEduNew = new BUserInfoEdu();
                BeanUtils.copyProperties(userInfoEduDTO, userInfoEduNew);
                userInfoEduList.add(userInfoEduNew);
            });
            // 获取删除ids
            List<BUserInfoEdu> userInfoEduOriginList = this.userInfoEduService.lambdaQuery().eq(BUserInfoEdu::getUserId, userId).list();
            if(CollectionUtil.isNotEmpty(userInfoEduOriginList)){
                // 获取UserInfoEduDTO id不为空，并且userInfoEduOriginList有，userInfoEduDTOList没有的数据
                List<Long> userInfoEduDTOIdNotEmpty = userInfoEduDTOList.stream().filter(userInfoEduDTO -> Objects.nonNull(userInfoEduDTO.getId())).map(UserInfoEduDTO::getId).toList();
                List<Long> userInfoEduOriginListIdNotEmpty = userInfoEduOriginList.stream().filter(userInfoEduOrigin -> Objects.nonNull(userInfoEduOrigin.getId())).map(BUserInfoEdu::getId).toList();
                deleteIds = userInfoEduOriginListIdNotEmpty.stream().filter(id -> !userInfoEduDTOIdNotEmpty.contains(id)).toList();
            }
        }

        // 保存
        BUserInfo userInfo = new BUserInfo();
        BeanUtils.copyProperties(userExtDTO, userInfo);
        boolean saved = this.saveOrUpdate(userInfo);
        if(!saved){
            throw new InvalidParamException("保存用户扩展数据失败");
        }

        if(CollectionUtil.isNotEmpty(deleteIds)){
            boolean remove = userInfoEduService.lambdaUpdate().eq(BUserInfoEdu::getUserId, userId).in(BUserInfoEdu::getId, deleteIds).set(BUserInfoEdu::getDeleteFlag, true).update();
            if(!remove){
                throw new InvalidParamException("删除用户学历信息失败");
            }
        }

        if(CollectionUtil.isNotEmpty(userInfoEduList)) {
            boolean saveOrUpdateBatch = userInfoEduService.saveOrUpdateBatch(userInfoEduList);
            if (!saveOrUpdateBatch) {
                throw new InvalidParamException("保存用户学历信息失败");
            }
        }

        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse importExcelData(List<BUserInfo> validList, List<BUserInfoEdu> validEduList) {
        // 批量保存或更新
        boolean result = this.saveOrUpdateBatch(validList);
        if(!result){
            throw new InvalidParamException("批量保存失败");
        }
        if(CollectionUtil.isNotEmpty(validEduList)){
            // 按用户id删除教育信息
            List<Long> eduUserIdList = validEduList.stream().map(BUserInfoEdu::getUserId).distinct().toList();
            userInfoEduService.lambdaUpdate().in(BUserInfoEdu::getUserId, eduUserIdList).set(BUserInfoEdu::getDeleteFlag, true).update();
            boolean saveOrUpdateBatch = userInfoEduService.saveOrUpdateBatch(validEduList);
            if(!saveOrUpdateBatch){
                throw new InvalidParamException("批量保存教育信息失败2");
            }
        }
        return CommonResponse.success();
    }
}
