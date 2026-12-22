package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IRContractsSubjectService;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 导入场景「项目 + 合同 + 合同标的」匹配器
 * <p>
 * 合同节点导入、合同节点收付款实绩导入共用：按「项目名称 / 项目代号」「合同名称 / 合同编号」
 * 「合同标的名称」三级反查库中已有的合同标的，并返回匹配到的合同与错误原因。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Component
@RequiredArgsConstructor
public class ContractSubjectMatcher {

    private final IBProjectsService projectsService;

    private final IBContractsService contractsService;

    private final IRContractsSubjectService contractsSubjectService;

    /**
     * 匹配键：项目 + 合同 + 合同标的
     *
     * @param projectKey     项目名称或项目代号
     * @param contractKey    合同名称或合同编号
     * @param subjectContent 合同标的名称
     */
    public record SubjectKey(String projectKey, String contractKey, String subjectContent) {
    }

    /**
     * 匹配结果
     *
     * @param subject 匹配到的合同标的（失败为 null）
     * @param contract 匹配到的合同（失败为 null）
     * @param error 失败原因（成功为 null）
     */
    public record SubjectMatch(RContractsSubject subject, BContracts contract, String error) {

        public static SubjectMatch success(RContractsSubject subject, BContracts contract) {
            return new SubjectMatch(subject, contract, null);
        }

        public static SubjectMatch fail(String error) {
            return new SubjectMatch(null, null, error);
        }
    }

    /**
     * 按「项目 + 合同 + 合同标的」批量反查合同标的
     *
     * @param keys 待匹配键集合
     * @return 键 -> 匹配结果（匹配失败时 subject 为 null，error 为原因）
     */
    public Map<SubjectKey, SubjectMatch> match(Collection<SubjectKey> keys) {
        Map<SubjectKey, SubjectMatch> resultMap = new HashMap<>();
        if (keys == null || keys.isEmpty()) {
            return resultMap;
        }
        Set<String> projectKeys = keys.stream().map(SubjectKey::projectKey)
                .filter(StrUtil::isNotBlank).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> contractKeys = keys.stream().map(SubjectKey::contractKey)
                .filter(StrUtil::isNotBlank).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> subjectContents = keys.stream().map(SubjectKey::subjectContent)
                .filter(StrUtil::isNotBlank).collect(Collectors.toCollection(LinkedHashSet::new));

        // 项目：名称或代号命中
        Map<String, List<BProjects>> projectMap = new HashMap<>();
        if (!projectKeys.isEmpty()) {
            List<BProjects> projects = projectsService.lambdaQuery()
                    .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                    .and(wrapper -> wrapper.in(BProjects::getProjectName, projectKeys)
                            .or().in(BProjects::getProjectNumber, projectKeys))
                    .list();
            for (BProjects project : projects) {
                projectMap.computeIfAbsent(project.getProjectName(), k -> new ArrayList<>()).add(project);
                if (StrUtil.isNotBlank(project.getProjectNumber())) {
                    projectMap.computeIfAbsent(project.getProjectNumber(), k -> new ArrayList<>()).add(project);
                }
            }
        }

        // 合同：名称或编号命中
        Map<String, List<BContracts>> contractMap = new HashMap<>();
        if (!contractKeys.isEmpty()) {
            List<BContracts> contracts = contractsService.lambdaQuery()
                    .eq(BContracts::getDelFlag, DeleteFlagEnum.NORMAL)
                    .and(wrapper -> wrapper.in(BContracts::getContractName, contractKeys)
                            .or().in(BContracts::getContractNumber, contractKeys))
                    .list();
            for (BContracts contract : contracts) {
                contractMap.computeIfAbsent(contract.getContractName(), k -> new ArrayList<>()).add(contract);
                if (StrUtil.isNotBlank(contract.getContractNumber())) {
                    contractMap.computeIfAbsent(contract.getContractNumber(), k -> new ArrayList<>()).add(contract);
                }
            }
        }

        // 合同：ID -> 合同，便于回带命中的合同
        Map<Long, BContracts> contractById = new HashMap<>();
        contractMap.values().stream().flatMap(List::stream)
                .forEach(contract -> contractById.putIfAbsent(contract.getId(), contract));

        // 合同标的：按合同ID + 标的内容初筛，再按项目ID精确定位
        Map<Long, List<RContractsSubject>> subjectMap = new HashMap<>();
        Set<Long> contractIds = contractMap.values().stream().flatMap(List::stream)
                .map(BContracts::getId).collect(Collectors.toCollection(LinkedHashSet::new));
        if (!contractIds.isEmpty() && !subjectContents.isEmpty()) {
            List<RContractsSubject> subjects = contractsSubjectService.lambdaQuery()
                    .eq(RContractsSubject::getDelFlag, DeleteFlagEnum.NORMAL)
                    .in(RContractsSubject::getContractId, contractIds)
                    .in(RContractsSubject::getSubjectContent, subjectContents)
                    .list();
            for (RContractsSubject subject : subjects) {
                subjectMap.computeIfAbsent(subject.getContractId(), k -> new ArrayList<>()).add(subject);
            }
        }

        for (SubjectKey key : keys) {
            resultMap.put(key, resolveSubject(key, projectMap, contractMap, subjectMap, contractById));
        }
        return resultMap;
    }

    /**
     * 单个键的匹配
     */
    private SubjectMatch resolveSubject(SubjectKey key,
                                        Map<String, List<BProjects>> projectMap,
                                        Map<String, List<BContracts>> contractMap,
                                        Map<Long, List<RContractsSubject>> subjectMap,
                                        Map<Long, BContracts> contractById) {
        if (StrUtil.isBlank(key.projectKey())) {
            return SubjectMatch.fail("项目名称不能为空");
        }
        List<BProjects> projects = projectMap.get(key.projectKey());
        if (projects == null || projects.isEmpty()) {
            return SubjectMatch.fail("项目【" + key.projectKey() + "】不存在");
        }
        List<BProjects> distinctProjects = projects.stream()
                .collect(Collectors.collectingAndThen(Collectors.toMap(BProjects::getId, Function.identity(), (a, b) -> a),
                        map -> new ArrayList<>(map.values())));
        if (distinctProjects.size() > 1) {
            return SubjectMatch.fail("项目【" + key.projectKey() + "】匹配到多个项目，请填写唯一的项目名称或项目代号");
        }
        Long projectId = distinctProjects.get(0).getId();

        if (StrUtil.isBlank(key.contractKey())) {
            return SubjectMatch.fail("所属合同不能为空");
        }
        List<BContracts> contracts = contractMap.get(key.contractKey());
        if (contracts == null || contracts.isEmpty()) {
            return SubjectMatch.fail("合同【" + key.contractKey() + "】不存在");
        }
        if (StrUtil.isBlank(key.subjectContent())) {
            return SubjectMatch.fail("合同标的不能为空");
        }
        List<RContractsSubject> subjects = contracts.stream()
                .flatMap(contract -> subjectMap.getOrDefault(contract.getId(), List.of()).stream())
                .filter(subject -> Objects.equals(subject.getProjectId(), projectId))
                .filter(subject -> StrUtil.trim(subject.getSubjectContent()).equals(StrUtil.trim(key.subjectContent())))
                .collect(Collectors.toList());
        if (subjects.isEmpty()) {
            return SubjectMatch.fail("项目【" + key.projectKey() + "】的合同【" + key.contractKey()
                    + "】下不存在合同标的【" + key.subjectContent() + "】");
        }
        if (subjects.size() > 1) {
            return SubjectMatch.fail("合同标的【" + key.subjectContent() + "】匹配到多条数据，请先在系统中确认合同标的");
        }
        RContractsSubject subject = subjects.get(0);
        return SubjectMatch.success(subject, contractById.get(subject.getContractId()));
    }

}
