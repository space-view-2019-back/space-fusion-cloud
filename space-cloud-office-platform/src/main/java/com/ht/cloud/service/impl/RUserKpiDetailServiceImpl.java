package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.dao.mapper.RUserKpiDetailMapper;
import com.ht.cloud.model.vo.kpi.KpiCommentExaminePlanVo;
import com.ht.cloud.model.vo.kpi.KpiCommentUserDetailVo;
import com.ht.cloud.model.vo.kpi.KpiCommentUserKpiDetailVo;
import com.ht.cloud.model.vo.kpi.KpiCommentVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 用户绩效考核详情 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class RUserKpiDetailServiceImpl extends ServiceImpl<RUserKpiDetailMapper, RUserKpiDetail> implements IRUserKpiDetailService {

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;

    @Autowired
    private RUserKpiDetailMapper userKpiDetailMapper;

    @Override
    public Page<KpiUserKpiDetailPageVo> listPage(QueryKpiUserKpiDetailDTO queryDto) {
        return userKpiDetailMapper.listPage(queryDto);
    }

    @Override
    public CommonResponse<KpiCommentVo> detail(Long id) {
        // 查询是否存在
        RUserKpiDetail userKpiDetail = this.lambdaQuery().eq(RUserKpiDetail::getId, id).one();
        if(userKpiDetail == null){
            throw new InvalidParamException("用户绩效考核详情不存在，请联系管理员！");
        }
        KpiCommentVo kpiCommentVo = new KpiCommentVo();
        KpiCommentUserKpiDetailVo userKpiDetailVo = new KpiCommentUserKpiDetailVo();
        BeanUtil.copyProperties(userKpiDetail, userKpiDetailVo);
        kpiCommentVo.setUserKpiDetailVo(userKpiDetailVo);

        // 历史评价
        List<RUserKpiDetail> userKpiDetailHistoryList = this.lambdaQuery().eq(RUserKpiDetail::getUserKpiId, userKpiDetail.getUserKpiId()).list();
        // 去掉当前评价数据和序号往后的数据
        userKpiDetailHistoryList.removeIf(detail -> detail.getId().equals(id));
        userKpiDetailHistoryList = userKpiDetailHistoryList.stream().filter(userKpiDetailHistory -> userKpiDetailHistory.getKpiProcessNodeSort() < userKpiDetail.getKpiProcessNodeSort()).toList();
        if(CollectionUtil.isNotEmpty(userKpiDetailHistoryList)){
            List<KpiCommentUserKpiDetailVo> userKpiDetailHistoryVoList = userKpiDetailHistoryList.stream().map(userKpiDetailHistory -> {
                KpiCommentUserKpiDetailVo userKpiDetailHistoryVo = new KpiCommentUserKpiDetailVo();
                BeanUtil.copyProperties(userKpiDetailHistory, userKpiDetailHistoryVo);
                return userKpiDetailHistoryVo;
            }).toList();
            kpiCommentVo.setUserKpiDetailHistoryVoList(userKpiDetailHistoryVoList);
        } else{
            kpiCommentVo.setUserKpiDetailHistoryVoList(Collections.emptyList());
        }

        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        Long examUserId = userKpiDetail.getExamUserId();
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(examUserId);
        if(userBasicInfoVo != null){
            KpiCommentUserDetailVo userDetailVo = new KpiCommentUserDetailVo();
            userDetailVo.setNickname(userBasicInfoVo.getNickname());
            userDetailVo.setDepartment(userBasicInfoVo.getDepartment());
            userDetailVo.setPosition(userBasicInfoVo.getPosition());
            kpiCommentVo.setUserDetailVo(userDetailVo);
        }
        // 获取计划流程信息
        BKpiExamineProcess kpiExamineProcess = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getId, userKpiDetail.getKpiProcessId())
                .eq(BKpiExamineProcess::getNodeType, userKpiDetail.getKpiProcessNodeType())
                .eq(BKpiExamineProcess::getSort, userKpiDetail.getKpiProcessNodeSort()).one();
        // 是否存在
        if(Objects.isNull(kpiExamineProcess)){
            return CommonResponse.error("计划流程不存在，请联系管理员！");
        }
        // 获取计划信息
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, kpiExamineProcess.getExamPlanId()).one();
        // 是否存在
        if(Objects.isNull(kpiExaminePlan)){
            return CommonResponse.error("计划不存在，请联系管理员！");
        }
        KpiCommentExaminePlanVo examinePlanVo = new KpiCommentExaminePlanVo();
        BeanUtil.copyProperties(kpiExaminePlan, examinePlanVo);
        kpiCommentVo.setExaminePlanVo(examinePlanVo);
        return CommonResponse.success(kpiCommentVo);
    }
}
