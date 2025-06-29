package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BUserKpi;
import com.ht.cloud.dao.mapper.BUserKpiMapper;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IBKpiExamineRangeService;
import com.ht.cloud.service.IBUserKpiService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 用户绩效考核 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class BUserKpiServiceImpl extends ServiceImpl<BUserKpiMapper, BUserKpi> implements IBUserKpiService {

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;

    @Transactional(rollbackFor = Exception.class)
    public void makeUserData(BKpiExaminePlan kpiExaminePlan, Map<Long, List<BKpiExamineRange>> kpiExamineRangeMap, Map<Long, List<BKpiExamineProcess>> kpiExamineProcessMap, Map<Long, List<UserBasicInfoVo>> deptUserMap) {
        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeMap.get(kpiExaminePlan.getId());
        if(CollectionUtil.isEmpty(kpiExamineRangeList)){
            throw new InvalidParamException("无考核计划范围,处理发布失败！");
        }
        List<String> assignInfoList = kpiExamineRangeList.stream().map(BKpiExamineRange::getAssignInfo).filter(StrUtil::isNotBlank).toList();
        if(CollectionUtil.isEmpty(assignInfoList)){
            throw new InvalidParamException("考核计划范围assignInfo数据都为空,处理发布失败！");
        }
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessMap.get(kpiExaminePlan.getId());
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("无考核计划流程,处理发布失败！");
        }
        // 查询
        List<KpiExamPlanRangeInfoDTO> kpiExamPlanRangeInfoDTOList = assignInfoList.stream().map(assignInfo -> {
            // 反序列化
            KpiExamPlanRangeInfoDTO kpiExamPlanRangeInfoDTO = JacksonUtil.parseObject(assignInfo, KpiExamPlanRangeInfoDTO.class);
            return kpiExamPlanRangeInfoDTO;
        }).toList();
        // 处理kpiExamPlanRangeInfoDTOList，用户的话获取用户id，部门的话获取部门id
        List<Long> userIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).flatMap(List::stream).toList();
        List<Long> deptIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> !kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).flatMap(List::stream).toList();
        // 根据部门获取所有用户
        List<UserBasicInfoVo> userBasicInfoVoDeptList = deptIds.stream().map(deptId -> deptUserMap.get(deptId)).flatMap(List::stream).filter(Objects::nonNull).toList();
        List<Long> allDeptUserIds = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(userBasicInfoVoDeptList)){
            allDeptUserIds = userBasicInfoVoDeptList.stream().map(UserBasicInfoVo::getId).toList();
        }
        List<Long> allUserIds = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(userIds)){
            allUserIds.addAll(userIds);
        }
        allUserIds.addAll(allDeptUserIds);
        if(CollectionUtil.isEmpty(allUserIds)){
            throw new InvalidParamException("无考核计划范围用户,处理发布失败！");
        }
        List<BUserKpi> userKpiList = new ArrayList<>();
        List<RUserKpiDetail> userKpiDetailList = new ArrayList<>();
        allUserIds.forEach(userId -> {
            BUserKpi userKpi = new BUserKpi();
            userKpi.setId(IdUtil.getSnowflakeNextId());
            userKpi.setKpiPlanId(kpiExaminePlan.getId());
            userKpi.setUserId(userId);
            userKpiList.add(userKpi);
            kpiExamineProcessList.forEach(kpiExamineProcess -> {
                RUserKpiDetail userKpiDetail = new RUserKpiDetail();
                userKpiDetail.setId(IdUtil.getSnowflakeNextId());
                userKpiDetail.setUserKpiId(userKpi.getId());
                userKpiDetail.setKpiProcessId(kpiExamineProcess.getId());
                userKpiDetail.setKpiProcessNodeType(kpiExamineProcess.getNodeType());
                userKpiDetail.setKpiProcessNodeSort(kpiExamineProcess.getSort());
                userKpiDetail.setExamUserId(userId);
                if(Integer.valueOf(1).equals(kpiExamineProcess.getSort())){
                    // 先指定给自己
                    userKpiDetail.setAssigneeUserId(userId);
                }
                userKpiDetail.setStatus(KpiUserKpiDetailStatusEnum.INIT);
                userKpiDetailList.add(userKpiDetail);
            });
        });
        boolean saveUserKpi = this.saveBatch(userKpiList);
        if (!saveUserKpi) {
            throw new InvalidParamException("userKpiList处理发布失败！");
        }
        boolean saveUserKpiDetail = userKpiDetailService.saveBatch(userKpiDetailList);
        if (!saveUserKpiDetail) {
            throw new InvalidParamException("userKpiDetailList处理发布失败！");
        }
    }
}
