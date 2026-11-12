package com.sf.biz.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.receivable.FinancialReportBO;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.budget.SchemeCreateDTO;
import com.sf.biz.model.dto.budget.SchemeQueryDTO;
import com.sf.biz.model.dto.budget.SchemeUpdateDTO;
import com.sf.biz.model.entity.BBudgetScheme;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.vo.budget.SchemeQueryVO;
import com.sf.biz.service.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * 预算计划
 */
@Hidden
@Slf4j
@RestController
@RequestMapping("/budget-scheme")
@SatPermission(apiDesc = "预算计划")
@RequiredArgsConstructor
@Validated
public class BudgetSchemeController {

    @Autowired
    private IBBudgetSchemeService budgetSchemeService;

    /**
     * 创建预算计划
     *
     * @param createDTO 预算计划DTO
     * @return 预算计划ID
     */
    @SatPermission(apiDesc = "创建合同")
    @PostMapping("/create")
    public CommonResponse<Long> create(@Valid @RequestBody SchemeCreateDTO createDTO) {
        log.info("创建预算计划，名称：{}", createDTO.getSchemeName());
        // 设置创建人
        Long contractId = budgetSchemeService.create(createDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(contractId);
    }

    /**
     * 编辑预算计划
     *
     * @param createDTO 编辑预算计划
     * @return 编辑预算计划
     */
    @SatPermission(apiDesc = "编辑预算计划")
    @PostMapping("/update")
    public CommonResponse<Long> update(@Valid @RequestBody SchemeUpdateDTO createDTO) {
        log.info("编辑预算计划，名称：{}", createDTO.getSchemeName());
        // 设置创建人
        Long contractId = budgetSchemeService.updateScheme(createDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(contractId);
    }

    /**
     * 删除预算计划
     *
     * @param removeProcessDTO 删除预算计划
     */
    @SatPermission(apiDesc = "删除预算计划")
    @PostMapping("/remove")
    public CommonResponse<Long> remove(@RequestBody @Valid RemoveProcessDTO removeProcessDTO) {
        // 设置创建人
        budgetSchemeService.removeScheme(removeProcessDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }

    /**
     * 预算计划查询
     *
     * @param queryDTO 预算计划查询
     */
    @SatPermission(apiDesc = "预算计划查询")
    @PostMapping("/listPage")
    public CommonResponse<Page<SchemeQueryVO>> listPage(@RequestBody @Valid SchemeQueryDTO queryDTO) {
        return CommonResponse.success(budgetSchemeService.listPage(queryDTO));
    }


    /**
     * 预算科目下拉列表
     */
    @SatPermission(apiDesc = "预算科目下拉列表")
    @PostMapping("/selectList")
    public CommonResponse<List<VueSelectVO>> selectList() {
        return CommonResponse.success(budgetSchemeService.lambdaQuery()
                .select(BBudgetScheme::getSchemeName, BBudgetScheme::getSchemeJson, BBudgetScheme::getId)
                .eq(BBudgetScheme::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BBudgetScheme::getSchemeName)
                .list()
                .stream()
                .map(item -> {
                            VueSelectVO vueSelectVO = VueSelectVO.makeDtl(item.getSchemeName(), item.getSchemeJson());
                            vueSelectVO.setChildren(buildSelectOptions(item.getSchemeJson()));
                            return vueSelectVO;
                        }
                ).toList());
    }


    public static void main(String[] args) {
        // 这里的 jsonStr 就是你那一整段 JSON 串
        String jsonStr = "{\"tableData\":[{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"差旅\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600387056500738\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619606104055809\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"310404456394\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"会议\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600412503343106\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619626538704898\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"421753725035\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"咨询\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600439564992514\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619640136638465\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"001339296186\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"试验（含加班餐、实验耗材、市内交通）\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600467679412226\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619651247349762\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"638591245525\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"评审\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600502789931009\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619661670195201\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"299728238415\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"不可预见\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600538663813122\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619674836115458\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"942834589968\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"发运运杂\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600811318738946\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619686873767937\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"426382099816\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"组织协调（型号类专有）\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600842197204993\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619701604163585\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"617914442327\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"日常可控\",\"col_2_configType\":0,\"col_2_rowId\":\"1990599702038577154\",\"col_3\":\"小计\",\"col_3_configType\":1,\"col_3_rowId\":\"1990600873545433089\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990619751952588801\",\"col_5\":\"0.000000\",\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":\"0.000000\",\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"326661816302\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"间接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600915178094594\",\"col_3\":\"制造费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990600998158204930\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1991407686880849921\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"014819952293\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"间接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600915178094594\",\"col_3\":\"人工费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601048246583297\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1991407659978584065\",\"col_5\":0,\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":0,\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"907098535751\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"间接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600915178094594\",\"col_3\":\"小计\",\"col_3_configType\":1,\"col_3_rowId\":\"1990601079313793026\",\"col_4\":\"--\",\"col_4_configType\":0,\"col_4_rowId\":\"1990620032329228289\",\"col_5\":\"0.000000\",\"col_5_configType\":3,\"col_6\":\"\",\"col_6_configType\":3,\"col_7\":\"0.000000\",\"col_7_configType\":3,\"col_8\":\"\",\"col_8_configType\":3,\"_uniqueId\":\"348305914320\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"材料费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601205683978242\",\"col_4\":\"操作人员自主添加/填写\",\"col_4_configType\":5,\"col_4_rowId\":\"1990601346264465409\",\"col_5\":null,\"col_5_configType\":0,\"col_6\":\"--\",\"col_6_configType\":0,\"col_7\":null,\"col_7_configType\":0,\"col_8\":\"--\",\"col_8_configType\":0,\"_uniqueId\":\"534217252723\"},{\"_uniqueId\":\"198999009059\",\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"材料费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601205683978242\",\"col_4_isNew\":true,\"col_4_configType\":3,\"col_4\":\"测试WW\",\"col_4_rowId\":\"11\",\"col_5_isNew\":true,\"col_5\":4,\"col_5_configType\":3,\"col_5_rowId\":\"\",\"col_6_isNew\":true,\"col_6\":\"测试WW\",\"col_6_configType\":3,\"col_6_rowId\":\"\",\"col_7_isNew\":true,\"col_7\":3,\"col_7_configType\":3,\"col_7_rowId\":\"\",\"col_8_isNew\":true,\"col_8\":\"测试WW\",\"col_8_configType\":3,\"col_8_rowId\":\"\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"材料费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601205683978242\",\"col_4\":\"小计\",\"col_4_configType\":1,\"col_4_rowId\":\"1990601490737266690\",\"col_5\":\"4.000000\",\"col_5_configType\":0,\"col_6\":\"\",\"col_6_configType\":0,\"col_7\":\"3.000000\",\"col_7_configType\":0,\"col_8\":\"\",\"col_8_configType\":0,\"_uniqueId\":\"795670967490\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"外协费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601232330391554\",\"col_4\":\"操作人员自主添加/填写\",\"col_4_configType\":5,\"col_4_rowId\":\"1990601600867106817\",\"col_5\":null,\"col_5_configType\":0,\"col_6\":\"--\",\"col_6_configType\":0,\"col_7\":null,\"col_7_configType\":0,\"col_8\":\"--\",\"col_8_configType\":0,\"_uniqueId\":\"491817656080\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"外协费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601232330391554\",\"col_4\":\"小计\",\"col_4_configType\":1,\"col_4_rowId\":\"1990619388528730113\",\"col_5\":0,\"col_5_configType\":0,\"col_6\":\"\",\"col_6_configType\":0,\"col_7\":0,\"col_7_configType\":0,\"col_8\":\"\",\"col_8_configType\":0,\"_uniqueId\":\"130344502803\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"专用费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601252525965314\",\"col_4\":\"操作人员自主添加/填写\",\"col_4_configType\":5,\"col_4_rowId\":\"1990601981600858113\",\"col_5\":null,\"col_5_configType\":0,\"col_6\":\"--\",\"col_6_configType\":0,\"col_7\":null,\"col_7_configType\":0,\"col_8\":\"--\",\"col_8_configType\":0,\"_uniqueId\":\"912886520682\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"专用费\",\"col_3_configType\":0,\"col_3_rowId\":\"1990601252525965314\",\"col_4\":\"小计\",\"col_4_configType\":1,\"col_4_rowId\":\"1990602051876421633\",\"col_5\":0,\"col_5_configType\":0,\"col_6\":\"\",\"col_6_configType\":0,\"col_7\":0,\"col_7_configType\":0,\"col_8\":\"\",\"col_8_configType\":0,\"_uniqueId\":\"156319407870\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"直接费用\",\"col_2_configType\":0,\"col_2_rowId\":\"1990600934811631618\",\"col_3\":\"小计\",\"col_3_configType\":1,\"col_3_rowId\":\"1990601273786892290\",\"_uniqueId\":\"764493426456\",\"col_4\":\"\",\"col_4_configType\":0,\"col_4_rowId\":\"\",\"col_5\":\"4.000000\",\"col_5_configType\":0,\"col_5_rowId\":\"\",\"col_6\":\"\",\"col_6_configType\":0,\"col_6_rowId\":\"\",\"col_7\":\"3.000000\",\"col_7_configType\":0,\"col_7_rowId\":\"\",\"col_8\":\"\",\"col_8_configType\":0,\"col_8_rowId\":\"\"},{\"col_1\":\"经营性支出\",\"col_1_configType\":0,\"col_1_rowId\":\"1990598821205377026\",\"col_2\":\"合计\",\"col_2_configType\":2,\"col_2_rowId\":\"1990619608834547714\",\"_uniqueId\":\"870780525872\",\"col_3\":\"\",\"col_3_configType\":0,\"col_3_rowId\":\"\",\"col_4\":\"\",\"col_4_configType\":0,\"col_4_rowId\":\"\",\"col_5\":\"4.000000\",\"col_5_configType\":0,\"col_5_rowId\":\"\",\"col_6\":\"\",\"col_6_configType\":0,\"col_6_rowId\":\"\",\"col_7\":\"3.000000\",\"col_7_configType\":0,\"col_7_rowId\":\"\",\"col_8\":\"\",\"col_8_configType\":0,\"col_8_rowId\":\"\"}],\"titleList\":[{\"columnId\":\"1\",\"name\":\"1级预算科目\",\"configType\":0,\"operationType\":0,\"children\":[]},{\"columnId\":\"2\",\"name\":\"2级预算科目\",\"configType\":0,\"operationType\":0,\"children\":[]},{\"columnId\":\"3\",\"name\":\"3级预算科目\",\"configType\":0,\"operationType\":0,\"children\":[]},{\"columnId\":\"4\",\"name\":\"4级预算科目\",\"configType\":0,\"operationType\":0,\"children\":[]},{\"columnId\":\"5\",\"name\":\"立项周期预算\",\"configType\":4,\"operationType\":0,\"dataType\":0,\"children\":[]},{\"columnId\":\"6\",\"name\":\"立项周期测算过程\",\"configType\":0,\"operationType\":0,\"dataType\":1,\"children\":[]},{\"columnId\":\"7\",\"name\":\"2025年度初始预算\",\"configType\":4,\"operationType\":0,\"dataType\":0,\"children\":[]},{\"columnId\":\"8\",\"name\":\"年度测算过程\",\"configType\":0,\"operationType\":0,\"dataType\":1,\"children\":[]}]}";
        List<VueSelectVO> selectOptions = buildSelectOptions(jsonStr);
        System.out.println(JacksonUtil.toJsonString(selectOptions));
    }

    /**
     * 把原始 JSON 转成 Vue select 用的 [{label, value}, ...]
     */
    public static List<VueSelectVO> buildSelectOptions(String jsonStr) {
        JSONObject root = JSON.parseObject(jsonStr);
        JSONArray tableData = root.getJSONArray("tableData");
        JSONArray titleList = root.getJSONArray("titleList");

        //先确定有几列
        AtomicInteger columnIndex = new AtomicInteger(0);
        for (int i = 0; i < titleList.size(); i++) {
            JSONObject column = titleList.getJSONObject(i);
            String name = column.getString("name");
            if (!name.contains("预算科目")) {
                columnIndex.set(column.getInteger("columnId") - 1);
                break;
            }
        }

        int startColumn = 1, lastColumn = columnIndex.get();
        // 使用 LinkedHashMap 保持原顺序
        Map<String, VueSelectVO> levelMap = new LinkedHashMap<>();
        List<Integer> continueType = List.of(BudgetConfigTypeEnum.NORMAL.getType(), BudgetConfigTypeEnum.INPUT.getType());

        for (int rowIdx = 0; rowIdx < tableData.size(); rowIdx++) {
            JSONObject row = tableData.getJSONObject(rowIdx);
            VueSelectVO preVo = null;
            for (int colIdx = startColumn; colIdx <= lastColumn; colIdx++) {
                String colName = row.getString(String.format("col_%s", colIdx)), colId = row.getString(String.format("col_%s_rowId", colIdx));
                if (colIdx == startColumn) {
                    preVo = levelMap.computeIfAbsent(colName, k -> VueSelectVO.makeUniqueLabel(colName, colId));
                } else if (!continueType.contains(row.getInteger(String.format("col_%s_configType", colIdx)))) {
                    //##暂不需要额外处理
                } else if (!StrUtil.equals(colName, "--") && StrUtil.isNotBlank(colName)) {
                    VueSelectVO nextVo = VueSelectVO.makeUniqueLabel(colName, colId);
                    preVo = preVo.appendUniqueChildren(nextVo);
                } else {
                    // 遇到   -- 直接跳过
                    break;
                }
            }
            log.info("================{}===================", rowIdx);
        }
        return levelMap.values().stream().toList();
    }

}
