package com.ht.cloud.controller;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiAllReportDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserProcessProgressDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.model.vo.kpi.KpiAllReportPlanPageVo;
import com.ht.cloud.model.vo.kpi.KpiReportPlanExaminePlanProcessProgressVo;
import com.ht.cloud.model.vo.kpi.KpiReportPlanExaminePlanVo;
import com.ht.cloud.model.vo.kpi.KpiReportPlanPageVo;
import com.ht.cloud.model.vo.kpi.KpiReportPlanProcessProgressPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiAllReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiProcessProgressReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiReportPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IBUserKpiService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * KPI绩效统计控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "KPI绩效统计控制器")
@RequestMapping("/kpiReport")
public class KpiReportController {


    @Autowired
    private IBUserKpiService userKpiService;

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;

    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;


    /**
     * 统计计划绩效
     */
    @SatPermission(apiDesc = "统计计划绩效")
    @PostMapping("/reportPlan")
    public CommonResponse<KpiReportPlanPageVo> reportPlan(@RequestBody QueryKpiUserDTO dto) {
        // 查询计划数据
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, dto.getKpiPlanId()).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 复制
        KpiReportPlanExaminePlanVo examinePlanVo = new KpiReportPlanExaminePlanVo();
        BeanUtil.copyProperties(kpiExaminePlan, examinePlanVo);
        // 查询process数据
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getExamPlanId, kpiExaminePlan.getId()).list();
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("计划无流程");
        }
        // 按sort从小到大排序
        kpiExamineProcessList.sort((o1, o2) -> o1.getSort().compareTo(o2.getSort()));

        Page<KpiUserKpiReportPageVo> kpiUserKpiPageVoPage = userKpiService.listPageReport(dto);
        List<KpiUserKpiReportPageVo> records = kpiUserKpiPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)) {
            KpiReportPlanPageVo kpiReportPlanPageVo = new KpiReportPlanPageVo();
            kpiReportPlanPageVo.setExaminePlanVo(examinePlanVo);
            kpiReportPlanPageVo.setTitleList(new ArrayList<>());
            kpiReportPlanPageVo.setDetailList(new ArrayList<>());
            kpiReportPlanPageVo.setSize(kpiUserKpiPageVoPage.getSize());
            kpiReportPlanPageVo.setCurrent(kpiUserKpiPageVoPage.getCurrent());
            kpiReportPlanPageVo.setTotal(kpiUserKpiPageVoPage.getTotal());
            return CommonResponse.success(kpiReportPlanPageVo);
        }
        List<Long> userKpiIdList = records.stream().map(KpiUserKpiReportPageVo::getId).toList();
        // 查询所有评分数据
        List<RUserKpiDetail> userKpiDetailList = userKpiDetailService.lambdaQuery().in(RUserKpiDetail::getUserKpiId, userKpiIdList).list();
        // 按userKpiId分组
        Map<Long, List<RUserKpiDetail>> userKpiDetailMap = userKpiDetailList.stream().collect(Collectors.groupingBy(RUserKpiDetail::getUserKpiId));

        CommonResponse<Map<Long, UserBasicInfoVo>> basicInfoAll = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> basicInfoMap = basicInfoAll.getInfo();

        // 组装标题
        List<Map<String, Object>> titleList = new ArrayList<>();
        // 固定列 - 三列结构：指标分类、指标名称、指标权重
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "成绩排名");
            m.put("dataIndex", "rankNo");
            m.put("width", 150);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "员工姓名");
            m.put("dataIndex", "nickname");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "职位");
            m.put("dataIndex", "position");
            m.put("width", 100);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "部门id");
            m.put("dataIndex", "deptId");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);
            titleList.add(m);
        }

        // <---动态列


        kpiExamineProcessList.forEach(kpiExamineProcess -> {
            {
                Map<String, Object> m = new HashMap<>();
                m.put("title", kpiExamineProcess.getNodeType().getDesc());
                m.put("dataIndex", kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort());
                m.put("width", 200);
                m.put("notExist", false);
                m.put("sorterEnable", false);
                m.put("sorter", false);
                m.put("children", null);
                m.put("attachment", false);
                m.put("hidden", false);
                titleList.add(m);
            }
        });


        // 动态列--->

        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "绩效得分");
            m.put("dataIndex", "userKpiScore");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "绩效等级");
            m.put("dataIndex", "userKpiLevel");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "总评id");
            m.put("dataIndex", "userKpiId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "明细id");
            m.put("dataIndex", "userKpiDetailLastId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }

        List<Map<String, Object>> detailList = new ArrayList<>();
        // 原子自增
        AtomicInteger index = new AtomicInteger(0);
        records.forEach(record -> {
            Map<String, Object> row = new HashMap<>();
            row.put("rankNo", index.incrementAndGet());
            row.put("nickname", basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getNickname() : "");
            row.put("position", basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getPosition() : "");
            row.put("deptId",  basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getDeptId() : "");
            // 动态列
            List<RUserKpiDetail> userKpiDetailListIn = userKpiDetailMap.get(record.getId());
            kpiExamineProcessList.forEach(kpiExamineProcess -> {
                // 获取同顺序
                List<RUserKpiDetail> userKpiDetailInInList = userKpiDetailListIn.stream().filter(detail -> detail.getKpiProcessNodeType().equals(kpiExamineProcess.getNodeType()) && detail.getKpiProcessNodeSort().equals(kpiExamineProcess.getSort())).collect(Collectors.toList());
                // 只会有一个
                RUserKpiDetail userKpiDetailInIn = userKpiDetailInInList.get(0);
                KpiUserKpiDetailStatusEnum userKpiDetailInInStatus = userKpiDetailInIn.getStatus();
                if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(userKpiDetailInInStatus) || KpiUserKpiDetailStatusEnum.ARCHIVE.equals(userKpiDetailInInStatus)){
                    row.put(kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort(), Objects.nonNull(userKpiDetailInIn) ? userKpiDetailInIn.getScore() : "");
                } else {
                    row.put(kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort(), "");
                }

            });
            // 动态列结束
            row.put("userKpiScore", record.getScore());
            row.put("userKpiLevel", record.getLevel());
            row.put("userKpiId", record.getId());
            // userKpiDetailListIn sort最大的那个id
            Optional<RUserKpiDetail> maxDetail = userKpiDetailListIn.stream().max(Comparator.comparing(RUserKpiDetail::getKpiProcessNodeSort));
            row.put("userKpiDetailLastId", maxDetail.isPresent() ? maxDetail.get().getId() : "");
            detailList.add(row);
        });

        // 组装返回数据
        KpiReportPlanPageVo kpiReportPlanPageVo = new KpiReportPlanPageVo();
        kpiReportPlanPageVo.setTitleList(titleList);
        kpiReportPlanPageVo.setDetailList(detailList);
        kpiReportPlanPageVo.setExaminePlanVo(examinePlanVo);
        kpiReportPlanPageVo.setSize(kpiUserKpiPageVoPage.getSize());
        kpiReportPlanPageVo.setCurrent(kpiUserKpiPageVoPage.getCurrent());
        kpiReportPlanPageVo.setTotal(kpiUserKpiPageVoPage.getTotal());
        return CommonResponse.success(kpiReportPlanPageVo);
    }




    /**
     * 统计计划绩效（所有计划）
     */
    @SatPermission(apiDesc = "统计计划绩效（所有计划）")
    @PostMapping("/reportPlanAll")
    public CommonResponse<KpiAllReportPlanPageVo> reportPlanAll(@RequestBody QueryKpiUserKpiAllReportDTO dto) {

        CommonResponse<Map<Long, UserBasicInfoVo>> basicInfoAll = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> basicInfoMap = basicInfoAll.getInfo();
        // basicInfoMap转换成姓名对应vo
        Map<String, UserBasicInfoVo> nicknameMap = basicInfoMap.values().stream().collect(Collectors.toMap(UserBasicInfoVo::getNickname, v -> v));

        // 名称模糊查询
        if(StrUtil.isNotBlank(dto.getNickname())){
            // 从nicknameMap中模糊搜索
            List<UserBasicInfoVo> userBasicInfoVoList = nicknameMap.values().stream().filter(userBasicInfoVo -> userBasicInfoVo.getNickname().contains(dto.getNickname())).collect(Collectors.toList());
            // 如果不为空获取userIdList
            if(CollectionUtil.isNotEmpty(userBasicInfoVoList)){
                List<Long> userIdList = userBasicInfoVoList.stream().map(UserBasicInfoVo::getId).toList();
                List<Long> userIdListParam = Optional.ofNullable(dto.getUserIdList()).orElse(new ArrayList<>());
                userIdListParam.addAll(userIdList);
                dto.setUserIdList(userIdListParam);
            } else {
                KpiAllReportPlanPageVo kpiAllReportPlanPageVo = emptyPageResult(dto.getSize(), dto.getCurrent(), dto.getTotal());
                return CommonResponse.success(kpiAllReportPlanPageVo);
            }
        }

        // 指定部门查询
        List<Long> deptIdList = dto.getDeptIdList();
        if(CollectionUtil.isNotEmpty(deptIdList)) {
            CommonResponse<Map<Long, List<UserBasicInfoVo>>> deptIdEmployeesInfoResponse = spaceFusionBasicFeignService.getDeptIdEmployeesInfo(deptIdList);
            Map<Long, List<UserBasicInfoVo>> employeesInfoMap = deptIdEmployeesInfoResponse.getInfo();
            // 获取map中所有用户id
            List<Long> userIdList = employeesInfoMap.values().stream().flatMap(List::stream).map(UserBasicInfoVo::getId).distinct().toList();
            // 如果不为空获取userIdList
            if(CollectionUtil.isNotEmpty(userIdList)){
                List<Long> userIdListParam = Optional.ofNullable(dto.getUserIdList()).orElse(new ArrayList<>());
                userIdListParam.addAll(userIdList);
                dto.setUserIdList(userIdListParam);
            } else {
                KpiAllReportPlanPageVo kpiAllReportPlanPageVo = emptyPageResult(dto.getSize(), dto.getCurrent(), dto.getTotal());
                return CommonResponse.success(kpiAllReportPlanPageVo);
            }
        }

        // 按sort从小到大排序
//        kpiExamineProcessList.sort((o1, o2) -> o1.getSort().compareTo(o2.getSort()));

        Page<KpiUserKpiAllReportPageVo> kpiUserKpiPageVoPage = userKpiService.listPageAllReport(dto);
        List<KpiUserKpiAllReportPageVo> records = kpiUserKpiPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)) {
            KpiAllReportPlanPageVo kpiAllReportPlanPageVo = emptyPageResult(kpiUserKpiPageVoPage.getSize(), kpiUserKpiPageVoPage.getCurrent(), kpiUserKpiPageVoPage.getTotal());
            return CommonResponse.success(kpiAllReportPlanPageVo);
        }

        List<Long> planIdList = records.stream().map(KpiUserKpiAllReportPageVo::getPlanId).distinct().toList();
        // 查询process数据
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().in(BKpiExamineProcess::getExamPlanId, planIdList).list();
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("计划无流程");
        }
        // 按计划分组并为每个计划的流程按 sort 升序
        Map<Long, List<BKpiExamineProcess>> planIdToProcesses = kpiExamineProcessList.stream()
                .collect(Collectors.groupingBy(BKpiExamineProcess::getExamPlanId));
        planIdToProcesses.values().forEach(list -> list.sort(Comparator.comparing(BKpiExamineProcess::getSort)));
        // 全量流程按 sort、nodeType 排序，用于生成去重后的动态列定义
        List<BKpiExamineProcess> allSortedProcess = kpiExamineProcessList.stream()
                .sorted(Comparator.comparing(BKpiExamineProcess::getSort)
                        .thenComparing(p -> p.getNodeType().toString()))
                .toList();

        List<Long> userKpiIdList = records.stream().map(KpiUserKpiAllReportPageVo::getId).toList();
        // 查询所有评分数据
        List<RUserKpiDetail> userKpiDetailList = userKpiDetailService.lambdaQuery().in(RUserKpiDetail::getUserKpiId, userKpiIdList).list();
        // 按userKpiId分组
        Map<Long, List<RUserKpiDetail>> userKpiDetailMap = userKpiDetailList.stream().collect(Collectors.groupingBy(RUserKpiDetail::getUserKpiId));


        // 组装标题
        List<Map<String, Object>> titleList = new ArrayList<>();
        // 固定列 - 三列结构：指标分类、指标名称、指标权重
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "成绩排名");
            m.put("dataIndex", "rankNo");
            m.put("width", 150);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "计划名称");
            m.put("dataIndex", "planName");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "员工姓名");
            m.put("dataIndex", "nickname");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "职位");
            m.put("dataIndex", "position");
            m.put("width", 100);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "部门id");
            m.put("dataIndex", "deptId");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "考核期");
            m.put("dataIndex", "period");
            m.put("width", 100);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }

        // <---动态列

        // 生成去重且按顺序的动态列（按 sort 升序，其次按 nodeType 名称）
        Set<String> seenDynamicIdx = new HashSet<>();
        for (BKpiExamineProcess kpiExamineProcess : allSortedProcess) {
            String dataIndex = kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort();
            if (seenDynamicIdx.add(dataIndex)) {
                Map<String, Object> m = new HashMap<>();
                m.put("title", kpiExamineProcess.getNodeType().getDesc());
                m.put("dataIndex", dataIndex);
                m.put("width", 200);
                m.put("notExist", false);
                m.put("sorterEnable", false);
                m.put("sorter", false);
                m.put("children", null);
                m.put("attachment", false);
                m.put("hidden", false);
                titleList.add(m);
            }
        }

        // 动态列--->

        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "绩效得分");
            m.put("dataIndex", "userKpiScore");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "绩效等级");
            m.put("dataIndex", "userKpiLevel");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "总评id");
            m.put("dataIndex", "userKpiId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "明细id");
            m.put("dataIndex", "userKpiDetailLastId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }

        List<Map<String, Object>> detailList = new ArrayList<>();
        // 原子自增
        AtomicInteger index = new AtomicInteger(0);
        records.forEach(record -> {
            Map<String, Object> row = new HashMap<>();
            row.put("rankNo", index.incrementAndGet());
            row.put("planName", record.getPlanName());
            row.put("nickname", basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getNickname() : "");
            row.put("position", basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getPosition() : "");
            row.put("deptId",  basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getDeptId() : "");
            row.put("period", record.getPlanPeriod());
            // 动态列（仅遍历该记录所属计划的流程）
            List<RUserKpiDetail> userKpiDetailListIn = userKpiDetailMap.get(record.getId());
            if (userKpiDetailListIn == null) {
                userKpiDetailListIn = new ArrayList<>();
            }
            List<BKpiExamineProcess> processOfPlan = planIdToProcesses.get(record.getPlanId());
            if (CollectionUtil.isNotEmpty(processOfPlan)) {
                for (BKpiExamineProcess kpiExamineProcess : processOfPlan) {
                    String dataIndex = kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort();
                    List<RUserKpiDetail> matches = userKpiDetailListIn.stream()
                            .filter(detail -> detail.getKpiProcessNodeType().equals(kpiExamineProcess.getNodeType())
                                    && detail.getKpiProcessNodeSort().equals(kpiExamineProcess.getSort()))
                            .collect(Collectors.toList());
                    if (CollectionUtil.isNotEmpty(matches)) {
                        RUserKpiDetail detail = matches.get(0);
                        KpiUserKpiDetailStatusEnum status = detail.getStatus();
                        if (KpiUserKpiDetailStatusEnum.EVALUATED.equals(status) || KpiUserKpiDetailStatusEnum.ARCHIVE.equals(status)) {
                            row.put(dataIndex, Objects.nonNull(detail) ? detail.getScore() : "");
                        } else {
                            row.put(dataIndex, "");
                        }
                    } else {
                        row.put(dataIndex, "");
                    }
                }
            }
            // 动态列结束
            row.put("userKpiScore", record.getScore());
            row.put("userKpiLevel", record.getLevel());
            row.put("userKpiId", record.getId());
            // userKpiDetailListIn sort最大的那个id
            Optional<RUserKpiDetail> maxDetail = userKpiDetailListIn.stream().max(Comparator.comparing(RUserKpiDetail::getKpiProcessNodeSort));
            row.put("userKpiDetailLastId", maxDetail.isPresent() ? maxDetail.get().getId() : "");
            detailList.add(row);
        });

        // 组装返回数据
        KpiAllReportPlanPageVo kpiAllReportPlanPageVo = new KpiAllReportPlanPageVo();
        kpiAllReportPlanPageVo.setTitleList(titleList);
        kpiAllReportPlanPageVo.setDetailList(detailList);
        kpiAllReportPlanPageVo.setSize(kpiUserKpiPageVoPage.getSize());
        kpiAllReportPlanPageVo.setCurrent(kpiUserKpiPageVoPage.getCurrent());
        kpiAllReportPlanPageVo.setTotal(kpiUserKpiPageVoPage.getTotal());
        return CommonResponse.success(kpiAllReportPlanPageVo);
    }

    private KpiAllReportPlanPageVo emptyPageResult(long size, long current, long total) {
        KpiAllReportPlanPageVo kpiAllReportPlanPageVo = new KpiAllReportPlanPageVo();
        kpiAllReportPlanPageVo.setTitleList(new ArrayList<>());
        kpiAllReportPlanPageVo.setDetailList(new ArrayList<>());
        kpiAllReportPlanPageVo.setSize(size);
        kpiAllReportPlanPageVo.setCurrent(current);
        kpiAllReportPlanPageVo.setTotal(total);
        return kpiAllReportPlanPageVo;
    }


    /**
     * 统计计划绩效填写进度
     */
    @SatPermission(apiDesc = "统计计划绩效填写进度")
    @PostMapping("/reportPlanProcessProgress")
    public CommonResponse<KpiReportPlanProcessProgressPageVo> reportPlanProcessProgress(@RequestBody QueryKpiUserProcessProgressDTO dto) {
        // 查询计划数据
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, dto.getKpiPlanId()).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 复制
        KpiReportPlanExaminePlanProcessProgressVo examinePlanVo = new KpiReportPlanExaminePlanProcessProgressVo();
        BeanUtil.copyProperties(kpiExaminePlan, examinePlanVo);
        // 查询process数据
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getExamPlanId, kpiExaminePlan.getId()).list();
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("计划无流程");
        }
        // 按sort从小到大排序
        kpiExamineProcessList.sort((o1, o2) -> o1.getSort().compareTo(o2.getSort()));

        Page<KpiUserKpiProcessProgressReportPageVo> kpiUserKpiPageVoPage = userKpiService.listPageProcessProgressReport(dto);
        List<KpiUserKpiProcessProgressReportPageVo> records = kpiUserKpiPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)) {
            KpiReportPlanProcessProgressPageVo kpiReportPlanPageVo = new KpiReportPlanProcessProgressPageVo();
            kpiReportPlanPageVo.setExaminePlanVo(examinePlanVo);
            kpiReportPlanPageVo.setTitleList(new ArrayList<>());
            kpiReportPlanPageVo.setDetailList(new ArrayList<>());
            kpiReportPlanPageVo.setSize(kpiUserKpiPageVoPage.getSize());
            kpiReportPlanPageVo.setCurrent(kpiUserKpiPageVoPage.getCurrent());
            kpiReportPlanPageVo.setTotal(kpiUserKpiPageVoPage.getTotal());
            return CommonResponse.success(kpiReportPlanPageVo);
        }
        List<Long> userKpiIdList = records.stream().map(KpiUserKpiProcessProgressReportPageVo::getId).toList();
        // 查询所有评分数据
        List<RUserKpiDetail> userKpiDetailList = userKpiDetailService.lambdaQuery().in(RUserKpiDetail::getUserKpiId, userKpiIdList).list();
        // 按userKpiId分组
        Map<Long, List<RUserKpiDetail>> userKpiDetailMap = userKpiDetailList.stream().collect(Collectors.groupingBy(RUserKpiDetail::getUserKpiId));

        CommonResponse<Map<Long, UserBasicInfoVo>> basicInfoAll = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> basicInfoMap = basicInfoAll.getInfo();

        // 组装标题
        List<Map<String, Object>> titleList = new ArrayList<>();
        // 固定列 - 三列结构：指标分类、指标名称、指标权重
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "员工姓名");
            m.put("dataIndex", "nickname");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "职位");
            m.put("dataIndex", "position");
            m.put("width", 100);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "部门id");
            m.put("dataIndex", "deptId");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);
            titleList.add(m);
        }

        // <---动态列


        kpiExamineProcessList.forEach(kpiExamineProcess -> {
            {
                Map<String, Object> m = new HashMap<>();
                m.put("title", kpiExamineProcess.getNodeType().getDesc());
                m.put("dataIndex", kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort());
                m.put("width", 200);
                m.put("notExist", false);
                m.put("sorterEnable", false);
                m.put("sorter", false);
                m.put("children", null);
                m.put("attachment", false);
                m.put("hidden", false);
                titleList.add(m);
            }
        });


        // 动态列--->

        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "绩效得分");
            m.put("dataIndex", "userKpiScore");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "绩效等级");
            m.put("dataIndex", "userKpiLevel");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "总评id");
            m.put("dataIndex", "userKpiId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "明细id");
            m.put("dataIndex", "userKpiDetailLastId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }

        List<Map<String, Object>> detailList = new ArrayList<>();
        records.forEach(record -> {
            Map<String, Object> row = new HashMap<>();
            row.put("nickname", basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getNickname() : "");
            row.put("position", basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getPosition() : "");
            row.put("deptId",  basicInfoMap.get(record.getUserId()) != null ? basicInfoMap.get(record.getUserId()).getDeptId() : "");
            // 动态列
            List<RUserKpiDetail> userKpiDetailListIn = userKpiDetailMap.get(record.getId());
            kpiExamineProcessList.forEach(kpiExamineProcess -> {
                // 获取同顺序
                List<RUserKpiDetail> userKpiDetailInInList = userKpiDetailListIn.stream().filter(detail -> detail.getKpiProcessNodeType().equals(kpiExamineProcess.getNodeType()) && detail.getKpiProcessNodeSort().equals(kpiExamineProcess.getSort())).collect(Collectors.toList());
                // 只会有一个
                RUserKpiDetail userKpiDetailInIn = userKpiDetailInInList.get(0);
                KpiUserKpiDetailStatusEnum userKpiDetailInInStatus = userKpiDetailInIn.getStatus();
                row.put(kpiExamineProcess.getNodeType().toString() + "_" + kpiExamineProcess.getSort(), KpiUserKpiDetailStatusEnum.convertProgressDesc(userKpiDetailInInStatus));
            });
            // 动态列结束
            row.put("userKpiScore", record.getScore());
            row.put("userKpiLevel", record.getLevel());
            row.put("userKpiId", record.getId());
            // userKpiDetailListIn sort最大的那个id
            Optional<RUserKpiDetail> maxDetail = userKpiDetailListIn.stream().max(Comparator.comparing(RUserKpiDetail::getKpiProcessNodeSort));
            row.put("userKpiDetailLastId", maxDetail.isPresent() ? maxDetail.get().getId() : "");
            detailList.add(row);
        });

        // 组装返回数据
        KpiReportPlanProcessProgressPageVo kpiReportPlanPageVo = new KpiReportPlanProcessProgressPageVo();
        kpiReportPlanPageVo.setTitleList(titleList);
        kpiReportPlanPageVo.setDetailList(detailList);
        kpiReportPlanPageVo.setExaminePlanVo(examinePlanVo);
        kpiReportPlanPageVo.setSize(kpiUserKpiPageVoPage.getSize());
        kpiReportPlanPageVo.setCurrent(kpiUserKpiPageVoPage.getCurrent());
        kpiReportPlanPageVo.setTotal(kpiUserKpiPageVoPage.getTotal());
        return CommonResponse.success(kpiReportPlanPageVo);
    }


}
