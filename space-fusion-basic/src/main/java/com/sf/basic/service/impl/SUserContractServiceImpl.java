package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.dict.SelectOptionDTO;
import com.sf.basic.model.dto.user.QueryUserContractDTO;
import com.sf.basic.model.dto.user.UserContractDTO;
import com.sf.basic.model.entity.DSysDict;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserContract;
import com.sf.basic.dao.mapper.SUserContractMapper;
import com.sf.basic.model.vo.user.UserContractPageVo;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.service.ISUserContractService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.service.ISUserService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 合同档案 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class SUserContractServiceImpl extends ServiceImpl<SUserContractMapper, SUserContract> implements ISUserContractService {

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private IDSysDictService dictService;

    @Autowired
    private SUserContractMapper userContractMapper;

    @Override
    public Page<UserContractPageVo> listPage(QueryUserContractDTO dto) {
        List<Long> deptIdList = dto.getDeptIdList();
        if(CollectionUtil.isNotEmpty(deptIdList)){
            Map<Long, List<UserBasicInfoVo>> deptIdEmployeesInfo = deptService.getDeptIdEmployeesInfo(deptIdList);
            if(CollectionUtil.isEmpty(deptIdEmployeesInfo)){
                return Page.of(dto.getCurrent(), dto.getSize());
            }
            // 根据deptIdEmployeesInfo Map获取所有用户id
            List<Long> userIdList = deptIdEmployeesInfo.values().stream().flatMap(List::stream).map(UserBasicInfoVo::getId).distinct().toList();
            dto.setUserIdList(userIdList);
        }
        return userContractMapper.listPage(dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveData(UserContractDTO dto) {
        // 查询用户
        SUser sUser = userService.getById(dto.getUserId());
        if (sUser == null) {
            return CommonResponse.error("用户不存在");
        }

        String contractCompanys = dictService.getValue("CONTRACT_COMPANY_LIST");
        List<SelectOptionDTO> selectOptionDTOS = JacksonUtil.jsonToList(contractCompanys, SelectOptionDTO.class);
        // 查看是否存在同label的数据，如果不存在则添加并且保存，用stream
        boolean exists = selectOptionDTOS.stream().anyMatch(selectOptionDTO -> selectOptionDTO.getLabel().equals(dto.getCompanyName()));
        if (!exists) {
            SelectOptionDTO selectOptionDTO = new SelectOptionDTO();
            selectOptionDTO.setLabel(dto.getCompanyName());
            selectOptionDTO.setValue(dto.getCompanyName());
            selectOptionDTOS.add(selectOptionDTO);
            String json = JacksonUtil.toJsonString(selectOptionDTOS);
            boolean update = dictService.lambdaUpdate().eq(DSysDict::getLabel, "CONTRACT_COMPANY_LIST").set(DSysDict::getValue, json).update();
            if (!update) {
                throw new InvalidParamException("保存失败1");
            }
        }

        SUserContract userContract = new SUserContract();
        BeanUtils.copyProperties(dto, userContract);

        // 设置审计字段
        LocalDateTime now = LocalDateTime.now();
        if (userContract.getId() == null) {
            userContract.setCreateTime(now);
            userContract.setDeleteFlag(false);
            userContract.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        }
        userContract.setUpdateTime(now);
        userContract.setUpdateUserId(SpaceFusionStpUtil.getLoginId());

        boolean result = this.saveOrUpdate(userContract);
        if(!result){
            throw new InvalidParamException("保存失败2");
        }
        return CommonResponse.success();
    }
}
