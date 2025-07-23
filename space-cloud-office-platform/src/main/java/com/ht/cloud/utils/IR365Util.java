package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.ht.cloud.enums.IndicatorTypeEnum;
import com.ht.cloud.enums.KpiScoreCalcTypeEnum;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoExtDTO;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.ThreadUtil;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@Slf4j
@Getter
@Component
public class IR365Util {

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private IBKpiIndicatorService kpiIndicatorService;

    @Autowired
    private IBKpiIndicatorTemplateService kpiIndicatorTemplateService;

    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;
    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightService kpiIndicatorTemplatesWeightService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightSnapshotService kpiIndicatorTemplatesWeightSnapshotService;

    @Autowired
    private IBKpiExaminePlanService examinePlanService;


    private Map<String, Long> dictMap;
    private Map<Long, Long> hrDeptMap;
    private Map<String, Long> kpiIndicatorVersionMap;
    private Map<String, Long> deptNameIdMaps;
    private Map<String, Long> userNameIdMaps;
    private Map<String, Long> examPlanTmepMap;
    private Map<String, Long> kpiIndicatorTmepVersionMap;

    @PostConstruct
    public void init() {
        dictMap = levelDictService.dictMap(LevelDictTypeEnum.PREF_TYPE, Boolean.TRUE);
        hrDeptMap = hrDeptMap();
        kpiIndicatorVersionMap = kpiIndicatorService.dataMap();
        deptNameIdMaps = deptNameMap();
        userNameIdMaps = userNameMap();
        examPlanTmepMap = kpiExaminePlanService.dataMap();
        kpiIndicatorTmepVersionMap = kpiIndicatorTemplateService.dataMap();
        try {
//              analysisKpiIndicatorGroupId();//OK


//        analysisKpiIndicator();
//            analysisKpiIndicatorTemp(Boolean.TRUE); //OK
//            analysisKpiIndicatorTemp(Boolean.FALSE); //OK

//            getExamPlanInfo(); //OK
//            analysisExamPlanProcess(); //OK
//            analysisExamPlanRange(); //OK
//            analysisExamPlanBasic(); //OK
//            analysisUserKpiInfo(); //OK

//            analysisContract(); //OK
//            analysisAward();
//            analysisCertificate();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }


    public JSONArray getUserList() {
        String path = "E:\\1\\I人事Json\\员工信息\\员工信息\\line_data.json";
        return JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("list");
    }

    public JSONArray getAllUserList() {
        String path = "E:\\1\\I人事Json\\员工信息\\员工信息\\all_data.json";
        return JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("list");
    }

    public void analysisUserInfo() {
        System.out.println("delete from s_user_ext;");
        JSONArray userJsonArray = getUserList();
        Map<String, Long> nameIdMaps = spaceFusionBasicFeignService.userBasicMap().getInfo().values().stream().collect(Collectors.toMap(UserBasicInfoVo::getNickname, UserBasicInfoVo::getId));
        for (int idx = 0; idx < userJsonArray.size(); idx++) {
            JSONObject userJsonObj = userJsonArray.getJSONObject(idx);
            /**
             * idCardNo (身份证号):
             */
            String idCardNo = userJsonObj.getString("idCardNo");
            String nickName = userJsonObj.getString("staffName");

            /**
             * enrollInDate (入职日期):
             */
            String enrollInDate = LocalDateTimeUtil.formatNormal(DateUtil.toLocalDateTime(userJsonObj.getLong("enrollInDate")));

            /**
             * staffType (员工类型):
             */
            String staffType = userJsonObj.getString("staffType");

            /**
             * id
             */
            String hrTempId = userJsonObj.getString("id");
            Long userId = nameIdMaps.get(nickName);

            System.out.printf("update s_user set hr_temp_id = %s where nickname = %s ;%n", hrTempId, nickName);


            System.out.printf("INSERT INTO s_user_ext (id, user_id, id_number, hire_date,employee_type) VALUES (%s, %s, %s, '%s', 1);%n"
                    , IdUtil.getSnowflakeNextId(), userId, idCardNo, enrollInDate);

        }
    }

    public void analysisContract() {
        String path = "E:\\1\\I人事Json\\员工信息\\合同管理\\data.json";
        File sqlFile = new File(new File(path).getParent() + "_init.sql");
        sqlFile.delete();
        List<String> sqlList = new ArrayList<>();
        sqlList.add("delete from s_user_contract;");
        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("list");
        Map<String, Integer> conTypeMap = new HashMap<>();
        conTypeMap.put("OTHER_CONTRACT", 4);
        conTypeMap.put("LABOR_CONTRACT", 1);
        conTypeMap.put("SERVICE_CONTRACT", 2);
        conTypeMap.put("TRAINING_CONTRACT", 3);
        System.out.println("delete from s_user_contract;");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);
            sqlList.add(getContractSql(jsonObject,conTypeMap));
            JSONArray historyJsonArray =   jsonObject.getJSONArray("contractHistoryRecordList");
            if(ObjectUtil.isNotNull(historyJsonArray)){
                for (int hIdx = 0; hIdx < historyJsonArray.size(); hIdx++) {
                    JSONObject hJsonObject = historyJsonArray.getJSONObject(hIdx);
                    sqlList.add(getContractSql(hJsonObject,conTypeMap));
                }
            }
        }
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
    }

    private String toTime(Long unixTIme){
        if(ObjectUtil.isNull(unixTIme)){
            return null;
        }
        return "'"+ LocalDateTimeUtil.formatNormal(DateUtil.toLocalDateTime(unixTIme)) + "'";
    }

    private String getContractSql(JSONObject jsonObject,Map<String, Integer> conTypeMap){
        String corporationName = jsonObject.getString("corporationName");
        String contractType = jsonObject.getString("contractType");

        String contractEndDate = toTime(jsonObject.getLong("contractEndDate"));
        String contractSignDate = toTime(jsonObject.getLong("contractSignDate"));
        String contractBeginDate = toTime(jsonObject.getLong("contractBeginDate"));
        String contractTermDate = toTime(jsonObject.getLong("contractTermDate"));

        String nickName = jsonObject.getString("staffName");
        Long userId = userNameIdMaps.get(nickName);
        return String.format("INSERT INTO s_user_contract (id, user_id, company_name, contract_type, start_date, end_date, sign_date, termination_date) " +
                        "VALUES (%s, %s, '%s', %s,%s,%s, %s,%s);"
                , IdUtil.getSnowflakeNextId()
                , userId,
                corporationName,
                conTypeMap.getOrDefault(contractType, 4),
                contractBeginDate,
                contractEndDate,
                contractSignDate,
                contractTermDate
        );
    }

    public void analysisAward() {
        String path = "E:\\1\\I人事Json\\员工信息\\荣誉奖励\\data.json";
        File sqlFile = new File(new File(path).getParent() + "_init.sql");
        sqlFile.delete();
        List<String> sqlList = new ArrayList<>();
        sqlList.add("delete from s_user_award;");
        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONArray("content");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);
            JSONObject flexAttributesObject = jsonObject.getJSONObject("flexAttributes");

            String issue_org = flexAttributesObject.getString("D_STRING_2");
            String award_name = flexAttributesObject.getString("D_STRING_0");
            String award_type = flexAttributesObject.getString("D_STRING_3");
            String award_date =  toTime(jsonObject.getLong("D_DATE_0"));

            String nickName = jsonObject.getString("staffName");
            Long userId = userNameIdMaps.get(nickName);

            sqlList.add( String.format("INSERT INTO s_user_award (id, user_id, award_name, award_type, award_date, issue_org)  " +
                            "VALUES (%s, %s, '%s', '%s',%s,'%s');"
                    , IdUtil.getSnowflakeNextId()
                    , userId,
                    award_name,
                    award_type,
                    award_date,
                    issue_org
            ));
        }
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
    }

    public void analysisCertificate() {
        String path = "E:\\1\\I人事Json\\员工信息\\员工证书\\data.json";
        File sqlFile = new File(new File(path).getParent() + "_init.sql");
        sqlFile.delete();
        List<String> sqlList = new ArrayList<>();
        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("list");
        sqlList.add("delete from s_user_certificate;");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);

            String nickName = jsonObject.getString("staffName");
            if (userNameIdMaps.containsKey(nickName)) {
                Long userId = userNameIdMaps.get(nickName);
                String certificateNumber = jsonObject.getString("tab_staff_certificate.certificateNumber");
                String certificateName = jsonObject.getString("tab_staff_certificate.certificateName");
                String dateOfIssue = jsonObject.getString("tab_staff_certificate.dateOfIssue");
                String remark = jsonObject.getString("tab_staff_certificate.remark");
                String dateOfDue = jsonObject.getString("tab_staff_certificate.dateOfDue");
                String certifyingAuthority = jsonObject.getString("tab_staff_certificate.certifyingAuthority");

                sqlList.add(String.format("INSERT INTO s_user_certificate (id, user_id, certificate_name, certificate_no, issue_org, issue_date, expire_date, description,type, delete_flag)  " +
                                "VALUES (%s, %s, '%s', '%s','%s','%s','%s','%s',20, 'f');"
                        , IdUtil.getSnowflakeNextId()
                        , userId,
                        certificateName,
                        certificateNumber,
                        certifyingAuthority,
                        dateOfDue,
                        dateOfIssue,
                        remark
                ))
                ;
            }
        }

        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
    }


    public void analysisUserUpLevel() {
        String path = "E:\\1\\I人事Json\\员工信息\\直属上级\\data";
        Map<String, Long> nameIdMaps = spaceFusionBasicFeignService.userBasicMap().getInfo().values().stream().collect(Collectors.toMap(UserBasicInfoVo::getDingUnionId, UserBasicInfoVo::getId));
        Arrays.stream(FileUtil.ls(path)).forEach(item -> {
            JSONObject jsonObject = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONArray("reportDirectEntities").getJSONObject(0);
            System.out.printf("update s_user set parent_id = %s where id = %s ;%n", nameIdMaps.get(jsonObject.getString("superiorId")), nameIdMaps.get(jsonObject.getString("staffId")));
        });
    }


    public void analysisProcess() {
        String path = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核流程\\data\\";
        Map<String, List<String>> set = new HashMap<>();
        Arrays.stream(FileUtil.ls(path)).forEach(item -> {
            JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data").getJSONArray("assessmentEvaluateList");
            for (int idx = 0; idx < jsonArray.size(); idx++) {
                JSONObject jsonObject = jsonArray.getJSONObject(idx);

                List<String> cache = set.getOrDefault(jsonObject.getString("evaluateRelation"), new ArrayList<>());
                cache.add(item.getName());

                set.put(jsonObject.getString("evaluateRelation"), cache);
            }
        });
        set.forEach((k, va) -> {
            System.out.println(k);
            System.out.println(va);
        });
    }

    public void getUserUpLevelInfo() {
        String outPath = "E:\\1\\I人事Json\\员工信息\\直属上级\\data\\";
        JSONArray userJsonArray = getAllUserList();
        for (int idx = 0; idx < userJsonArray.size(); idx++) {
            JSONObject userJsonObj = userJsonArray.getJSONObject(idx);
            String hrTempId = userJsonObj.getString("id");
            String nickName = userJsonObj.getString("staffName");
            String url = "https://v5.ihr360.com/gateway/roster/aggregate/staffRoster/v2/selectOneStaffTemp?id=" + hrTempId + "&type=reportDirectEntities&targetCompanyId=&r_id=db1sezt0t690m3hk";
            String sendReq = getReq(url);
            ThreadUtil.sleep(1500);
            String fileName = nickName + "_" + hrTempId + ".json";
            log.info("{} 爬取数据==>>>> {}", fileName, sendReq);
            FileUtil.writeUtf8String(sendReq, new File(outPath, fileName));
        }
    }


    public void getKpiIndicatorTemp() {
        String outPath = "E:\\1\\I人事Json\\绩效设置\\模板库\\data\\";
        String path = "E:\\1\\I人事Json\\绩效设置\\模板库\\data.json";
        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("content");

        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject tempJsonObj = jsonArray.getJSONObject(idx);
            String templateId = tempJsonObj.getString("templateId");
            String templateName = tempJsonObj.getString("templateName").replaceAll("/", "#");
            String url = "https://v5.ihr360.com/gateway/kpi/template/getTemplateInfo?templateId=" + templateId;
            String sendReq = getReq(url);
            ThreadUtil.sleep(1500);
            String fileName = templateName + "_" + templateId + ".json";
            log.info("{} 爬取数据==>>>> {}", fileName, sendReq);
            FileUtil.writeUtf8String(sendReq, new File(outPath, fileName));
        }
    }

    private String transLine(String data) {
        return data + "\n";
    }

    public void analysisKpiIndicatorTemp(boolean isFix) throws IOException {
        List<String> sqlList = new ArrayList<>();
        String path = "E:\\1\\I人事Json\\绩效设置\\模板库\\data";
        if (isFix) {
            path = "E:\\1\\I人事Json\\绩效设置\\考核计划\\模板缺失";
        } else {
            sqlList.add("delete from b_kpi_indicator_template ;");
            sqlList.add("delete from r_kpi_indicator_templates_weight ;");
        }

        File sqlFile = new File(path + "_init.sql");
        sqlFile.delete();


        System.out.println("-----------------");
        Map<String, Integer> conTypeMap = new HashMap<>();
        conTypeMap.put("SUM", KpiScoreCalcTypeEnum.PURE_SUM.getType());
        conTypeMap.put("N_WEIGHT", KpiScoreCalcTypeEnum.INDEX_WEIGHTED_SUM.getType());
        conTypeMap.put("NT_WEIGHT", KpiScoreCalcTypeEnum.FULL_WEIGHTED_SUM.getType());

        Arrays.stream(FileUtil.ls(path)).forEach(item -> {
            JSONObject jsonObject = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data");
            String templateId = jsonObject.getString("templateId");
            String templateName = jsonObject.getString("templateName");

            Boolean openNormWeight = jsonObject.getBoolean("openNormWeight"), //开启指标权重设置
                    normWeightHundredPercent = jsonObject.getBoolean("normWeightHundredPercent"), //指标权重之和为100
                    openNormCategoryWeight = jsonObject.getBoolean("openNormCategoryWeight"), //开启指标分类权重设置
                    categoryWeightHundredPercent = jsonObject.getBoolean("categoryWeightHundredPercent"), //所有分类权重之和为100%
                    categoryNormWeightHundredPercent = jsonObject.getBoolean("categoryNormWeightHundredPercent"), //每个分类下的指标权重之和为100%
                    openScoreScale = jsonObject.getBoolean("openScoreScale"); //使用换算系数

            Double convertRatio = jsonObject.getDouble("convertRatio"); // 系数比列

            String calculateType = jsonObject.getString("calculateType");

            Long tempId = IdUtil.getSnowflakeNextId();
            String sql = String.format("INSERT INTO b_kpi_indicator_template (id, name, scoring_method, indicator_weight,indicator_weight_must_be100,  category_weight, category_weight_must_be100, per_category_weight_must_be100," +
                            " conversion_factor,hr_id,version_type) " +
                            "VALUES (%s,'%s', %s,  %s, %s, %s, %s, %s, %s, '%s',%s);"
                    , tempId
                    , templateName,
                    conTypeMap.getOrDefault(calculateType, KpiScoreCalcTypeEnum.PURE_SUM.getType()),
                    openNormWeight,
                    normWeightHundredPercent,
                    openNormCategoryWeight,
                    categoryWeightHundredPercent,
                    categoryNormWeightHundredPercent,
                    convertRatio,
                    templateId,
                    isFix ? 1 : 0
            );
            sqlList.add(sql);
            JSONArray ntypesJsonArrays = jsonObject.getJSONArray("ntypes");
            for (int idx = 0; idx < ntypesJsonArrays.size(); idx++) {

                JSONObject dataJsonObject = ntypesJsonArrays.getJSONObject(idx);
                //分类名称
                Long tempKpiGroupId = IdUtil.getSnowflakeNextId(), category_id = dictMap.get(dataJsonObject.getString("normType"));
                Double normCategoryWeight = dataJsonObject.getDouble("normCategoryWeight")//分类权重
                        , containNormWeight = dataJsonObject.getDouble("containNormWeight");//包含的指标权重

                //分类
                String sql2 = String.format("INSERT INTO r_kpi_indicator_templates_weight (id, template_id, weight_type, weight_value, ref_id, sort, del_flag)  " +
                                "VALUES (%s,'%s', 0, %s, %s , %s ,0);%n"
                        , tempKpiGroupId
                        , tempId,
                        normCategoryWeight,
                        category_id,
                        idx + 1
                );

                sqlList.add(sql2);
                //具体指标
                JSONArray normsJsonArrays = dataJsonObject.getJSONArray("norms");
                for (int sidx = 0; sidx < normsJsonArrays.size(); sidx++) {
                    JSONObject kpiJsonObject = normsJsonArrays.getJSONObject(sidx);
                    //指标名称
                    String normId = kpiJsonObject.getString("normId");
                    Double weight = kpiJsonObject.getDouble("weight");//指标权重;
                    Long refId = kpiIndicatorVersionMap.get(normId);
                    if(Objects.isNull(refId)) {
                       refId = IdUtil.getSnowflakeNextId();
                       sqlList.add(analysisKpiIndicatorIng(kpiJsonObject,refId,Boolean.TRUE));
                    }
                    String sql3 = String.format("INSERT INTO r_kpi_indicator_templates_weight (id, template_id, weight_type, weight_value, ref_id, category_id,sort, del_flag)  " +
                                    "VALUES (%s,'%s', 1, %s, %s , %s ,%s ,0);%n"
                            , IdUtil.getSnowflakeNextId()
                            , tempId,
                            weight,
                            refId,
                            tempKpiGroupId,
                            sidx + 1
                    );
                    sqlList.add(sql3);
                }
            }
        });
       log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-----------------");
    }


    public void analysisKpiIndicatorGroup() {
        String path = "E:\\1\\I人事Json\\绩效设置\\指标库\\Category.json";
        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONArray("data");
        System.out.println("delete from b_level_dict where type = 2;");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);
            String normTypeName = jsonObject.getString("normTypeName");

            System.out.printf("INSERT INTO b_level_dict (id, dict_type, parent_id, name, sort, level,delete)  " +
                            "VALUES (%s, 2, 0, '%s',%s,1,false);%n"
                    , IdUtil.getSnowflakeNextId(),
                    normTypeName,
                    idx + 1
            );
        }
    }

    public void analysisKpiIndicatorGroupId() {
        String path = "E:\\1\\I人事Json\\绩效设置\\指标库\\CategoryID.json";
        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONArray("data");
        System.out.println("delete from b_level_dict where type = 2;");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);
            String normTypeName = jsonObject.getString("name");
            String code = jsonObject.getString("code");
            System.out.printf("INSERT INTO b_level_dict (id, dict_type, parent_id, name, sort, level,delete,description)  " +
                            "VALUES (%s, 2, 0, '%s',%s,1,false,'%s');%n"
                    , IdUtil.getSnowflakeNextId(),
                    normTypeName,
                    idx + 1, code
            );
        }
    }

    public void analysisKpiIndicator() {
        String path = "E:\\1\\I人事Json\\绩效设置\\指标库\\data.json";
        File sqlFile = new File(new File(path).getParent() + "_init2.sql");
        List<String> sqlList = new ArrayList<>();
        sqlFile.delete();
        sqlList.add("delete from b_kpi_indicator;");

        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("content");
        System.out.println("delete from b_kpi_indicator;");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);
            sqlList.add(analysisKpiIndicatorIng(jsonObject, IdUtil.getSnowflakeNextId(), false));

        }
       log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-----------------");
    }

    public String analysisKpiIndicatorIng(JSONObject jsonObject, Long refId, boolean isFix) {
        String id = jsonObject.getString("id");
        if (StrUtil.isBlank(id)) {
            id = jsonObject.getString("normId");
        }
        String normName = jsonObject.getString("normName");
        String normCode = jsonObject.getString("normCode");

        String normCategoryName = jsonObject.getString("normCategory");
        String normNatureName = jsonObject.getString("normNatureName");
        String normDesc = jsonObject.getString("normDesc");
        String normRange = jsonObject.getString("normRange");

        // 对于数字类型，可以使用 getDouble() 或 getBigDecimal()
        Integer normLowScore = jsonObject.getInteger("normLowScore");
        Integer normTopScore = jsonObject.getInteger("normTopScore");
        kpiIndicatorVersionMap.put(id,refId);
        return String.format("INSERT INTO b_kpi_indicator (id,hr_id, name, code, category_id, type, score_min, score_max, dept_ids, description,version_type)  " +
                        "VALUES (%s,'%s', '%s', '%s','%s','%s','%s','%s','%s','%s',%s);%n"
                , refId
                , id,
                normName,
                normCode,
                dictMap.get(normCategoryName),
                normNatureName.equals("定量") ? IndicatorTypeEnum.QUANTITY.getType() : IndicatorTypeEnum.QUALITATIVE.getType(),
                normLowScore,
                normTopScore,
                JacksonUtil.toJsonString(JacksonUtil.jsonToList(normRange, Long.class).stream().map(hrDeptMap::get).filter(ObjectUtil::isNotNull).toList()),
                normDesc, isFix ? 1 : 0
        );
    }

    public void getUserKpiInfo() {
        File outPathRange = new File("E:\\1\\I人事Json\\绩效设置\\考核计划\\考核结果\\data\\个人考核");
        Arrays.stream(FileUtil.ls(outPathRange.getParent())).filter(item -> "json".equals(FileUtil.getSuffix(item))).forEach(item -> {
            JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data").getJSONObject("details").getJSONArray("content");
            File outFile = new File(outPathRange + "\\" + FileUtil.getPrefix(item));
            if (!outFile.exists()) {
                outFile.mkdirs();
            }
            if (jsonArray.size() == 0) {
                log.info("空计划   ==>> {}", item.getName());
            }
            for (int idx = 0; idx < jsonArray.size(); idx++) {
                JSONObject jsonObject = jsonArray.getJSONObject(idx);
                String assoStaffId = jsonObject.getString("assoStaffId");
                String fileProcessName = assoStaffId + ".json";
                File jsonFile = new File(outPathRange + "\\" + FileUtil.getPrefix(item), fileProcessName);
                if (!jsonFile.exists()) {
                    String processUrl = "https://v5.ihr360.com/gateway/kpi/scoreManage/v1/scoreInfo?id=" + assoStaffId + "&colList=normCategory,normName,normScore,raterScore\n";
                    String sendProcessReq = getReq(processUrl);
                    log.info("{} 爬取数据==>>>> {}", fileProcessName, sendProcessReq);
                    FileUtil.writeUtf8String(sendProcessReq, jsonFile);
                } else {
                    log.info("文件已存在 {} ", fileProcessName);
                }
            }
        });
    }

    public void analysisUserKpiInfo() {
        String rootPath = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核结果\\data",
                userDetailPath = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核结果\\data\\个人考核";
        File sqlFile = new File(rootPath + "_init.sql");
        List<String> sqlList = new ArrayList<>();
        sqlFile.delete();
        sqlList.add("delete from b_user_kpi;");
        sqlList.add("delete from r_user_kpi_detail;");
        sqlList.add("delete from r_user_kpi_detail_indicator_comment;");
        Arrays.stream(FileUtil.ls(rootPath)).filter(item -> "json".equals(FileUtil.getSuffix(item)) && !item.getName().contains("552743e6-16bc-4d27-b165-537607b7bfc3")).forEach(item -> {

            JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data").getJSONObject("details").getJSONArray("content");
            String examName = item.getName().split("#结果#")[0];
            Long examId = examPlanTmepMap.get(examName);

            //根据计划ID找到模板分配信息
            List<BKpiExamineRange> examineRangeList = kpiExamineRangeService.lambdaQuery().eq(BKpiExamineRange::getExamPlanId, examId).list();
            //考核模板对应的映射
            Map<Long, Long> userTempIdMapping = new HashMap<>();
            examineRangeList.forEach(examineRange -> {
                // 反序列化
                List<KpiExamPlanRangeInfoExtDTO> kpiExamPlanRangeInfoDTOIn = JacksonUtil.jsonToList(examineRange.getAssignInfo(), KpiExamPlanRangeInfoExtDTO.class);
                kpiExamPlanRangeInfoDTOIn.forEach(rangeInfo -> {
                    if (!rangeInfo.isUser()) {
                        log.info("!rangeInfo.isUser()");
                        return;
                    }
                    rangeInfo.getDataIds().forEach(subItem -> {
                        userTempIdMapping.put(subItem, examineRange.getIndicatorTemplateId());
                    });
                });
            });

            for (int idx = 0; idx < jsonArray.size(); idx++) {
                JSONObject jsonObject = jsonArray.getJSONObject(idx);
                String staffName = jsonObject.getString("staffName");
                Long userKpiId = IdUtil.getSnowflakeNextId(), userId = userNameIdMaps.get(staffName);

                String assoStaffId = jsonObject.getString("assoStaffId");
                Integer personScore = jsonObject.getInteger("personScore");
                String scoreGrade = jsonObject.getString("scoreGrade");
                String sql1 = String.format("INSERT INTO b_user_kpi (id, kpi_plan_id, user_id, score, level)  " +
                                "VALUES (%s,'%s',%s, %s , '%s' );"
                        , userKpiId
                        , examId
                        , userNameIdMaps.get(staffName)
                        , personScore,
                        scoreGrade
                );
                sqlList.add(sql1);

                //根据计划ID找到模板分配流程信息
                List<BKpiExamineProcess> examineProcessList = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getExamPlanId, examId).list();
                if(CollectionUtil.isEmpty(examineProcessList)){
                    log.info("为适配的解析，后续人工处理 {} ",item.getName());
                    break;
                }
                //考核流程对应的映射
                Map<String, BKpiExamineProcess> processMap = examineProcessList.stream().collect(Collectors.toMap(BKpiExamineProcess::mappingType, Function.identity()));

                //当前用户使用的模板ID
                Long tempId = userTempIdMapping.get(userId);

                //找到具体某个人的考核信息
                String fileProcessName = assoStaffId + ".json";
                File jsonFile = new File(userDetailPath + "\\" + FileUtil.getPrefix(item), fileProcessName);
                JSONObject kpiJsonObj = JSONObject.parseObject(FileUtil.readUtf8String(jsonFile)).getJSONObject("data").getJSONObject("scoreTableVoByPerson");

                //先确定流程类型
                JSONArray kpiDetialJsonArray = kpiJsonObj.getJSONArray("detailList"), kpiTitleJsonArray = kpiJsonObj.getJSONArray("titleList"), kpiFootJsonArray = kpiJsonObj.getJSONArray("footList");

                JSONObject pfJsonObj = kpiDetialJsonArray.getJSONObject(kpiDetialJsonArray.size() - 1),
                        zpJsonObj = kpiTitleJsonArray.getJSONObject(3), sjJsonObj = kpiTitleJsonArray.getJSONObject(4);

                String zpUser = zpJsonObj.getJSONArray("children").getJSONObject(0).getString("title"),
                        sjUser = sjJsonObj.getJSONArray("children").getJSONObject(0).getString("title");

                String zpTitle = zpJsonObj.getString("title"), sjTitle = sjJsonObj.getString("title"),
                        zpComment = kpiFootJsonArray.getString(0), sjComment = kpiFootJsonArray.size() ==1 ?"":kpiFootJsonArray.getString(1);
                if( zpTitle.lastIndexOf("(") > 0){
                    zpTitle = zpTitle.substring(0, zpTitle.lastIndexOf("("));
                }
                if( sjTitle.lastIndexOf("(") > 0){
                    sjTitle = sjTitle.substring(0, sjTitle.lastIndexOf("("));
                }
                BKpiExamineProcess zpExamineProcess = processMap.get(zpTitle), sjExamineProcess = processMap.get(sjTitle);
                Long zpKpiDetailId = IdUtil.getSnowflakeNextId(), sjKpiDetailId = IdUtil.getSnowflakeNextId();
                if(ObjectUtil.isNull(zpExamineProcess )|| ObjectUtil.isNull(sjExamineProcess)){
                    log.error("{}",jsonFile.getName());
                }

                Integer zpScore = null, sjScore = null;
                String zpScores = pfJsonObj.getString("x4").replaceAll("[^0-9.]",""), sjScores = pfJsonObj.getString("x7").replaceAll("[^0-9.]","");
                if(StrUtil.isNotBlank(zpScores)){
                    zpScore = Integer.parseInt(zpScores);
                }
                if(StrUtil.isNotBlank(sjScores)){
                    sjScore = Integer.parseInt(sjScores);
                }
                //追加流程考核详情
                String sql2 = String.format("INSERT INTO r_user_kpi_detail (id, user_kpi_id, kpi_process_id, kpi_process_node_type, kpi_process_node_sort, exam_user_id, comment, score,  assignee_user_id, indicator_template_id, status)  " +
                                "VALUES (%s,'%s', '%s','%s','%s','%s','%s',%s,%s,'%s',2);"
                        , zpKpiDetailId
                        , userKpiId,
                        zpExamineProcess.getId(),
                        zpExamineProcess.getNodeType().getStatus(),
                        zpExamineProcess.getSort(),
                        userId,
                        zpComment.replaceAll("'","\""),
                        zpScore,
                        userId,
                        tempId
                );
                sqlList.add(sql2);

                String sql3 = String.format("INSERT INTO r_user_kpi_detail (id, user_kpi_id, kpi_process_id, kpi_process_node_type, kpi_process_node_sort, exam_user_id, comment, score,  assignee_user_id, indicator_template_id, status)  " +
                                "VALUES (%s,'%s', '%s','%s','%s','%s','%s',%s,%s,'%s',2);"
                        , sjKpiDetailId
                        , userKpiId,
                        sjExamineProcess.getId(),
                        sjExamineProcess.getNodeType().getStatus(),
                        sjExamineProcess.getSort(),
                        userId,
                        sjComment.replaceAll("'","\""),
                        sjScore,
                        userNameIdMaps.get(sjUser),
                        tempId
                );
                sqlList.add(sql3);

                //追加每个指标的得分情况，包括上下级的
                Map<Long, Long> refIdMap = kpiIndicatorTemplatesWeightService.lambdaQuery().eq(RKpiIndicatorTemplatesWeight::getTemplateId, tempId)
                        .eq(RKpiIndicatorTemplatesWeight::getWeightType, KpiWeightTypeEnum.INDICATOR_DETAIL).list().stream().collect(Collectors.toMap(RKpiIndicatorTemplatesWeight::getRefId, RKpiIndicatorTemplatesWeight::getId));

                Map<String, Long> kpiIndNameWeightMap = new HashMap<>();
                kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId,
                        refIdMap.keySet()
                ).list().forEach((kItem) -> {
                    kpiIndNameWeightMap.put(kItem.getName(), refIdMap.get(kItem.getId()));
                });

                //最后2行不要
                for (int dIdx = 0; dIdx < kpiDetialJsonArray.size() - 2; dIdx++) {
                    JSONObject tJObj = kpiDetialJsonArray.getJSONObject(dIdx);
                    String title = tJObj.getString("x2");

                    Integer zpScore2 = null, sjScore2 = null;
                    String zpScores2 = tJObj.getString("x4").replaceAll("[^0-9.]",""),
                            sjScores2 = tJObj.getString("x7").replaceAll("[^0-9.]","");

                    if(StrUtil.isNotBlank(zpScores2)){
                        zpScore2 = Integer.parseInt(zpScores2);
                    }
                    if(StrUtil.isNotBlank(sjScores2)){
                        sjScore2 = Integer.parseInt(sjScores2);
                    }
                    String zpTitle2 = tJObj.getString("x5"), sjTitle2 = tJObj.getString("x8");

                    Long templates_weight_id = kpiIndNameWeightMap.get(title);
                    if(ObjectUtil.isNull(templates_weight_id)){
                        for(String key:kpiIndNameWeightMap.keySet()){
                            if(title.contains(key)){
                                templates_weight_id = kpiIndNameWeightMap.get(key);
                            }
                        }
                        if(ObjectUtil.isNull(templates_weight_id)){
                            log.error("指标匹配异常===>>>> {}  #  {} ",kpiIndNameWeightMap.keySet(),title);
                        }
                    }
                    String sql4 = String.format("INSERT INTO r_user_kpi_detail_indicator_comment (id, template_id, templates_weight_id, score, complete_description,  user_kpi_detail_id,  user_kpi_id)   " +
                                    "VALUES (%s,'%s', %s,%s,'%s','%s','%s');"
                            , IdUtil.getSnowflakeNextId()
                            , tempId
                            , templates_weight_id
                            , zpScore2
                            ,StrUtil.isNotBlank(zpTitle2)? zpTitle2.replaceAll("'","\""):zpTitle2
                            , zpKpiDetailId
                            , userKpiId
                    );
                    sqlList.add(sql4);

                    String sql5 = String.format("INSERT INTO r_user_kpi_detail_indicator_comment (id, template_id, templates_weight_id, score, complete_description,  user_kpi_detail_id, user_kpi_id)   " +
                                    "VALUES (%s,'%s', %s,%s,'%s','%s','%s');"
                            , IdUtil.getSnowflakeNextId()
                            , tempId
                            , templates_weight_id
                            , sjScore2
                            , StrUtil.isNotBlank(sjTitle2)? sjTitle2.replaceAll("'","\""):sjTitle2
                            , sjKpiDetailId
                            , userKpiId
                    );
                    sqlList.add(sql5);
                }
            }
        });
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-------analysisUserKpiInfo----------");
    }

    public void getExamPlanInfo() {

        String path = "E:\\1\\I人事Json\\绩效设置\\考核计划\\data.json";
        System.out.println("-----------------");
        String outPathRange = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核范围\\data\\";
        String outPathProcess = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核流程\\data\\";
        String outPathResult = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核结果\\data\\";
        String outPathBasic = "E:\\1\\I人事Json\\绩效设置\\考核计划\\基础信息\\data\\";

        File sqlFile = new File(path + "_init.sql");
        List<String> sqlList = new ArrayList<>();
        sqlFile.delete();
        sqlList.add("delete from b_kpi_examine_plan;");
        sqlList.add("delete from b_kpi_examine_process;");
        sqlList.add("delete from b_kpi_examine_range;");

        JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(path)).getJSONObject("data").getJSONArray("content");

        Map<String, Long> nameIdMaps = userNameMap();

        Long defUser = nameIdMaps.get("肖三妹");
        for (int idx = 0; idx < jsonArray.size(); idx++) {
            JSONObject jsonObject = jsonArray.getJSONObject(idx);
            String id = jsonObject.getString("id");
            String apmName = jsonObject.getString("apmName");

            String apmCycle = jsonObject.getString("apmCycle");
            String[] planLeaderNames = jsonObject.getString("planLeaderNames").split(",");

            Set<Long> owner_ids = Arrays.stream(planLeaderNames)
                    .map(item -> nameIdMaps.get(item.substring(0, item.indexOf("(")))).filter(ObjectUtil::isNotNull).collect(Collectors.toSet());
            owner_ids.add(defUser);

            String[] planCycleStartEndDates = jsonObject.getString("planCycleStartEndDate").split("~");

            boolean canEdit = jsonObject.getBoolean("canEdit");
            String sql = String.format("INSERT INTO b_kpi_examine_plan (id,hr_id ,name, period, exam_start_date, exam_end_date, owner_ids,  push_time, push_status, status)   " +
                            "VALUES (%s,'%s', '%s','%s','%s', '%s','%s','%s',%s,0);"
                    , IdUtil.getSnowflakeNextId()
                    , id,
                    apmName,
                    apmCycle,
                    planCycleStartEndDates[0],
                    planCycleStartEndDates[1],
                    JacksonUtil.toJsonString(owner_ids),
                    planCycleStartEndDates[0] + " 08:30:00",
                    5
            );
            sqlList.add(sql);
            
//            String rangeUrl = "https://v5.ihr360.com/gateway/kpi/plan/viewTemplateInfo?planId="+id+"&page=1&pageSize=1000&searchWords=";
//            String sendRangeReq = getReq(rangeUrl);
//            ThreadUtil.sleep(1500);
//            String fileName = apmName + "#范围#" + id + ".json";
//            log.info("{} 爬取数据==>>>> {}", fileName, sendRangeReq);
//            FileUtil.writeUtf8String(sendRangeReq, new File(outPathRange, fileName));
//
//            String processUrl = "https://v5.ihr360.com/gateway/kpi/plan/viewEvaluateInfo?planId="+id+"&page=1&pageSize=10&searchWords=";
//            String sendProcessReq = getReq(processUrl);
//            ThreadUtil.sleep(1500);
//            String fileProcessName = apmName + "#流程#" + id + ".json";
//            log.info("{} 爬取数据==>>>> {}", fileProcessName, sendProcessReq);
//            FileUtil.writeUtf8String(sendProcessReq, new File(outPathProcess, fileProcessName));

//            String retUrl = "https://v5.ihr360.com/gateway/kpi/report/getAssessmentResult";
//            String sendRetReq = doPostJson(retUrl, Map.of("id", id, "page", 1, "pageSize", 100));
//            ThreadUtil.sleep(1500);
//            String fileRetName = apmName + "#结果#" + id + ".json";
//            log.info("{} 爬取数据==>>>> {}", fileRetName, sendRetReq);
//            FileUtil.writeUtf8String(sendRetReq, new File(outPathResult, fileRetName));
//
//            String basicUrl = "https://v5.ihr360.com/gateway/kpi/plan/getAssessmentPlanBasicInfo?planId=" + id;
//            String sendBasicReq = getReq(basicUrl);
//            String fileBasicName = apmName + "#基础#" + id + ".json";
//            log.info("{} 爬取数据==>>>> {}", fileBasicName, sendBasicReq);
//            FileUtil.writeUtf8String(sendBasicReq, new File(outPathBasic, fileBasicName));
        }
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-----------------");
    }

    public void analysisExamPlanProcess() throws IOException {
        String outPathRange = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核流程\\data";
        List<String> sqlList = new ArrayList<>();
        System.out.println("-----------------");
//        Map<String, Long> kpiIndicatorMap = kpiIndicatorService.dataMap();
        Map<String, Long> examPlanTmepMap = kpiExaminePlanService.dataMap();
        File sqlFile = new File(outPathRange + "_init.sql");
        Map<String, Integer> reaMap = Map.of("上级评价(行政)", 1, "上级评价(业务)", 2, "员工自评", 0);
        sqlFile.delete();

        sqlList.add("delete from b_kpi_examine_process;");
        Arrays.stream(FileUtil.ls(outPathRange)).forEach(item -> {
            String examName = item.getName().split("#流程#")[0];
            if(examName.contains("办公室党务主管2 2月份考核")){
                log.error("111111");
            }
            Long examId = examPlanTmepMap.get(examName);
            JSONObject rootObject = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data");
            JSONArray jsonArray = rootObject.getJSONArray("assessmentEvaluateList");
            for (int idx = 0; idx < jsonArray.size(); idx++) {
                JSONObject dataJSONObject = jsonArray.getJSONObject(idx);
                String evaluateRelation = dataJSONObject.getString("evaluateRelation");
                String weight = dataJSONObject.getString("weight").replaceAll("%", "");
                Integer type = reaMap.get(evaluateRelation);
                Long assess_user_id = null;
                if ("指定考评人".equals(evaluateRelation)) {
                    JSONObject asnJsonObj = rootObject.getJSONObject("details").getJSONArray("content").getJSONObject(0);
                    assess_user_id = userNameIdMaps.get(asnJsonObj.getString("relation1"));
                    type = 3;
                }

                if (ObjectUtil.isNull(type)) {
                    log.info("{} 未适配===>> {}", evaluateRelation, item.getName());
                    continue;
                }
                Integer node_config = null;
                switch (type) {
                    case 1, 2 -> {
                        node_config = 1;
                    }
                }
                String sql = String.format("INSERT INTO b_kpi_examine_process (id, exam_plan_id,  node_type, node_cfg, weight, assess_user_id,sort)  " +
                                "VALUES (%s,%s,%s,%s,%s,%s,%s);"
                        , IdUtil.getSnowflakeNextId()
                        , examId,
                        type,
                        node_config,
                        weight,
                        assess_user_id,
                        idx + 1
                );
                sqlList.add(sql);
            }
        });
       log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-----------------");
    }

    public void analysisExamPlanRange() throws IOException {
        String outPathRange = "E:\\1\\I人事Json\\绩效设置\\考核计划\\考核范围\\data";
        List<String> sqlList = new ArrayList<>();
        System.out.println("-----------------");
//        Map<String, Long> kpiIndicatorMap = kpiIndicatorService.dataMap();


        File sqlFile = new File(outPathRange + "_init.sql");
        sqlFile.delete();
        sqlList.add("delete from b_kpi_examine_range;");
        Arrays.stream(FileUtil.ls(outPathRange)).forEach(item -> {
            String examName = item.getName().split("#范围#")[0];
            Long examId = examPlanTmepMap.get(examName);

            JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data").getJSONArray("assessmentScopeList");
            for (int idx = 0; idx < jsonArray.size(); idx++) {
                JSONObject dataJSONObject = jsonArray.getJSONObject(idx);
                String templateId = dataJSONObject.getString("templateId");
                JSONArray sInfoJsonArray = dataJSONObject.getJSONArray("scopeInfo");

                List<KpiExamPlanRangeInfoDTO> assignInfo = new ArrayList<>();
                for (int subIdx = 0; subIdx < sInfoJsonArray.size(); subIdx++) {
                    JSONObject scoJSONObject = sInfoJsonArray.getJSONObject(subIdx);
                    String type = scoJSONObject.getString("type");
                    String value = scoJSONObject.getString("value");
                    value = value.substring(0, value.length() - 1);
                    if ("staff".equals(type)) {
                        //用户授权
                        List<Long> owner_ids = Arrays.stream(value.split("、"))
                                .map(userNameIdMaps::get).filter(ObjectUtil::isNotNull).toList();
                        assignInfo.add(new KpiExamPlanRangeInfoDTO(owner_ids, true));
                    } else {
                        //部门授权
                        List<Long> owner_ids = Arrays.stream(value.split("、"))
                                .map(deptNameIdMaps::get).filter(ObjectUtil::isNotNull).toList();
                        assignInfo.add(new KpiExamPlanRangeInfoDTO(owner_ids, false));
                    }
                }
                if (!kpiIndicatorTmepVersionMap.containsKey(templateId)) {
//                    String outPath = "E:\\1\\I人事Json\\绩效设置\\考核计划\\模板缺失";
//                    String processUrl = "https://v5.ihr360.com/gateway/kpi/plan/getTemplateNorms?templateId=" + templateId;
//                    String fileName = templateName + "_" + templateId + ".json";
//                    File jsonFile =new File(outPath, fileName);
//                    if(!jsonFile.exists()){
//                        String sendProcessReq = getReq(processUrl);
//                        FileUtil.writeUtf8String(sendProcessReq, new File(outPath, fileName));
//                    }
                    log.info("111111");
                } else {
                    String sql = String.format("INSERT INTO b_kpi_examine_range (id, exam_plan_id, assign_info, indicator_template_id, sort)   " +
                                    "VALUES (%s,'%s', '%s','%s','%s');"
                            , IdUtil.getSnowflakeNextId()
                            , examId,
                            JacksonUtil.toJsonString(assignInfo),
                            kpiIndicatorTmepVersionMap.get(templateId),
                            idx + 1
                    );
                    sqlList.add(sql);
                }
            }
        });
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-----------------");
    }


    public void analysisExamPlanBasic() {
        String outPathProcess = "E:\\1\\I人事Json\\绩效设置\\考核计划\\基础信息\\data";
        List<String> sqlList = new ArrayList<>();
        System.out.println("-----------------");
        File sqlFile = new File(outPathProcess + "_init.sql");
        sqlFile.delete();

        System.out.println("-----------------");
        Arrays.stream(FileUtil.ls(outPathProcess)).forEach(item -> {
            String examName = item.getName().split("#基础#")[0];
            Long examId = examPlanTmepMap.get(examName);
            JSONObject dataJSONObject = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONObject("data");
            String planCycleStartDate = dataJSONObject.getString("planCycleStartDate");
            String planCycleEndDate = dataJSONObject.getString("planCycleEndDate");

            String sql = String.format("update b_kpi_examine_plan set comment_start_date = '%s',  comment_end_date = '%s' " +
                            "where id =  %s;"
                    , planCycleStartDate
                    , planCycleEndDate
                    , examId
            );
            sqlList.add(sql);
        });
       log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
        System.out.println("-----------------");
    }

    public String getReq(String urlString) {
        return HttpRequest.get(urlString).headerMap(getReqHeader(), true).execute().body();
    }

    public Map<Long, Long> hrDeptMap() {
        String data = "{\"320\":\"112280202\",\"321\":\"118911638\",\"322\":\"405953119\",\"324\":\"111665797\",\"330\":\"399159013\",\"338\":\"724845692\",\"340\":\"813885853\",\"341\":\"708054058\",\"342\":\"707722854\",\"281\":\"94074516\",\"282\":\"94095677\",\"283\":\"370670698\",\"284\":\"94216611\",\"285\":\"93928684\",\"286\":\"93952613\",\"288\":\"368145429\",\"289\":\"93956579\",\"290\":\"94066526\",\"291\":\"94054603\",\"292\":\"94069480\",\"293\":\"94041518\",\"295\":\"439437043\",\"296\":\"93998580\",\"298\":\"367813521\",\"299\":\"94049587\",\"301\":\"94039673\",\"302\":\"94198559\",\"303\":\"94068565\",\"304\":\"93981524\",\"305\":\"93951571\",\"306\":\"94225541\",\"307\":\"94015628\",\"308\":\"94100564\",\"309\":\"93961573\",\"316\":\"112280204\",\"317\":\"112280200\",\"318\":\"112280201\"}";

        return JacksonUtil.jsonToMap(data, Long.class, Long.class);
    }

    public Map<String, Long> deptNameMap() {
        String data = "{\"党政工团\":\"112280204\",\"检验室\":\"94198559\",\"电气工程室\":\"94039673\",\"科研质量部\":\"94066526\",\"系统工程部\":\"370670698\",\"公司领导\":\"93998580\",\"工会委员会\":\"111665797\",\"第四党支部\":\"112280202\",\"北京科研保障中心\":\"93951571\",\"财务部\":\"94216611\",\"办公室\":\"94069480\",\"保密管理办公室\":\"439437043\",\"控制工程室\":\"94015628\",\"行政后勤办公室\":\"367813521\",\"项目管理办公室\":\"708054058\",\"总装工程室\":\"94095677\",\"机热工程室\":\"93961573\",\"人力资源办公室\":\"94041518\",\"综合测试室\":\"94054603\",\"第五党支部\":\"118911638\",\"信息中心\":\"93956579\",\"市场经营部\":\"93928684\",\"其他\":\"399159013\",\"第六党支部\":\"405953119\",\"总体专业设计部\":\"93952613\",\"AIT工程部\":\"94074516\",\"环境试验室\":\"94049587\",\"第一党支部\":\"112280200\",\"综合管理部\":\"368145429\",\"物资室\":\"724845692\",\"软件中心\":\"94100564\",\"科研计划室\":\"93981524\",\"第二党支部\":\"112280201\",\"总体研究室\":\"707722854\",\"党政办公室\":\"94225541\",\"质量室\":\"94068565\",\"千星大数据\":\"813885853\"}";

        return JacksonUtil.jsonToMap(data, String.class, Long.class);
    }

    public Map<String, Long> userNameMap() {
        String data = "{\"谢佳辉\":\"1909597719359467537\",\"石朝辉（机电）\":\"1909597719401410576\",\"莫之淼\":\"1942033459780321281\",\"陶俊\":\"1924638842449608706\",\"田建塔\":\"1909597719468519461\",\"王小猛\":\"1942490744599572571\",\"王刚毅\":\"1909597719468519439\",\"王红彦\":\"1909597719468519478\",\"罗肖\":\"1942490744603766800\",\"蒋徳海\":\"1942490744599572599\",\"于思源\":\"1909597719401410620\",\"王浩天\":\"1942490744586989628\",\"高远\":\"1896395931029467155\",\"陈沛华\":\"1899634017801170946\",\"王举\":\"1909597719468519467\",\"马鑫成\":\"1942490744595378193\",\"何波\":\"1909597719359467522\",\"伍军\":\"1909597719401410599\",\"郭志敏\":\"1942490744599572515\",\"许峰\":\"1909597719468519425\",\"刘玉玺\":\"1896395930769420310\",\"莫燕君\":\"1896395930966552588\",\"陈薇\":\"1909597719359467547\",\"潘常正\":\"1942490744586989587\",\"陈浩\":\"1896395930769420293\",\"蒙书锐\":\"1942490744586989650\",\"杨佐军\":\"1909597719468519455\",\"张博温\":\"1909597719468519448\",\"韦美兰\":\"1909597719401410588\",\"周泉乐\":\"1896395930769420297\",\"王平\":\"1896395930769420312\",\"林深城\":\"1909597719359467521\",\"郑志苓\":\"1909597719359467544\",\"欧云\":\"1942490744591183953\",\"庄志炜\":\"1942490744595378269\",\"王春芳\":\"1924638842449608705\",\"金熙正\":\"1942033459776126977\",\"张晓明\":\"1909597719401410621\",\"魏巍\":\"1942490744595378198\",\"廖瑛\":\"1896395930899443732\",\"李偲琦\":\"1896395930769420289\",\"唐朝杰\":\"1909597719401410594\",\"牛静\":\"1942490744603766815\",\"刘昌文\":\"1909597719401410605\",\"关振昆\":\"1909597719401410606\",\"张亚兵\":\"1909597719401410653\",\"高思\":\"1896395930769420292\",\"苏振忠\":\"1942490744595378250\",\"莫海华\":\"1940583924923170817\",\"杨国俊\":\"1909597719468519460\",\"洪潇涵\":\"1942490744591183951\",\"蒋昊璞\":\"1942490744586989671\",\"王从东\":\"1909597719359467539\",\"骆利利\":\"1896395930769420301\",\"王昆鹏\":\"1896395930899443739\",\"刘小彬\":\"1896395930710700042\",\"毕喜\":\"1909597719401410572\",\"杨柳娥\":\"1909597719401410578\",\"贾臻\":\"1942490744603766798\",\"闵家麒\":\"1942490744603766788\",\"刘雪雅\":\"1896395930899443754\",\"闫峰\":\"1942490744591183890\",\"董鑫\":\"1909597719468519444\",\"廖宇晨\":\"1896395931029467144\",\"邹帅\":\"1942490744586989667\",\"路子腾\":\"1913404811246641153\",\"彭鸿\":\"1924638842411859969\",\"朱瑞龙\":\"1909597719468519435\",\"李威\":\"1942490744599572523\",\"游宇龙\":\"1909597719401410600\",\"钟文庆\":\"1930935343954038786\",\"吴世臣\":\"1896395931029467176\",\"贾元妹\":\"1896395931029467153\",\"蒲卫华\":\"1909597719359467523\",\"赵杰\":\"1909597719401410652\",\"朱晓娟\":\"1909597719468519426\",\"林浩宏\":\"1909597719401410571\",\"杨期苗\":\"1896395931029467166\",\"庞锡菊\":\"1942490744599572617\",\"郭小强\":\"1909597719401410615\",\"张莹\":\"1896395930836529162\",\"曹元元\":\"1896395930899443716\",\"吕正一\":\"1942490744591183931\",\"李春\":\"1896395930836529174\",\"肖敬春\":\"1909597719401410589\",\"王秉政\":\"1942490744591183966\",\"许军强\":\"1896395930966552605\",\"刘志仁\":\"1942490744591183943\",\"周胜波\":\"1896395930710700035\",\"钢\":\"1909597719468519449\",\"张小波\":\"1896395931029467156\",\"颜慈香\":\"1942490744599572538\",\"张秋霞\":\"1909597719468519475\",\"刘少杰\":\"1896395930899443728\",\"苏建昆\":\"1942490744599572510\",\"齐明\":\"1909597719468519473\",\"张伟槟\":\"1896395930899443724\",\"余睿思\":\"1942490744595378295\",\"樊小毛\":\"1909597719401410654\",\"张昕昕\":\"1942490744586989661\",\"北京吾天张芳\":\"1909597719401410658\",\"郑靖\":\"1896395930836529173\",\"张翔\":\"1909597719468519463\",\"熊洁\":\"1942490744599572485\",\"邹世杰\":\"1935875555062759426\",\"荣训\":\"1896395931029467169\",\"萧菲\":\"1909597719401410623\",\"梅颖\":\"1896395930899443748\",\"方猷明\":\"1942490744599572501\",\"屈天龙\":\"1909597719468519452\",\"何章鹏\":\"1940946291892748289\",\"易桦\":\"1909597719468519482\",\"黄佳旭\":\"1896395930710700041\",\"李娜-北京晨晶电子有限公司(707厂)\":\"1909597719468519445\",\"吴广\":\"1896395931029467177\",\"孙家腾\":\"1896395931029467183\",\"米小龙\":\"1909597719401410569\",\"薛力军\":\"1909597719359467531\",\"徐红梅\":\"1909597719359467542\",\"张迪\":\"1909597719401410592\",\"陈娜\":\"1896395930966552594\",\"林如\":\"1942490744586989597\",\"孙合垚\":\"1909597719401410638\",\"刘晓慧\":\"1896395930966552596\",\"顾军\":\"1909597719401410622\",\"戴璐\":\"1909597719468519466\",\"陈程\":\"1942490744603766794\",\"潘尚洁\":\"1930935343975010306\",\"刘翰\":\"1896395931096576004\",\"胡荣辉\":\"1909597719401410636\",\"朱海峪\":\"1942490744599572503\",\"向文平\":\"1896395930966552582\",\"程超\":\"1909597719401410577\",\"苏涵\":\"1942490744595378240\",\"黄泽鹏\":\"1896395931029467160\",\"赖嘉诚\":\"1896395930899443729\",\"马国庆\":\"1896395930966552580\",\"宗薇\":\"1909597719359467548\",\"程长\":\"1909597719401410650\",\"郭尚\":\"1942490744599572582\",\"蒙利发\":\"1896395931029467187\",\"卜钰\":\"1896395930836529167\",\"李艺\":\"1942490744591183914\",\"郭碧波\":\"1896395930836529176\",\"邓俊楷\":\"1924638842445414402\",\"张文伟\":\"1942490744599572603\",\"闫甜甜\":\"1896395930899443749\",\"孟江\":\"1909597719401410566\",\"魏世隆\":\"1896395930836529175\",\"刘慧娟\":\"1942490744586989626\",\"张志博\":\"1937322408484585473\",\"王洪鑫\":\"1940946291896942593\",\"贾云涛\":\"1909597719468519485\",\"苏燕\":\"1942490744603766784\",\"刘伟峰\":\"1942490744595378286\",\"朱文霞\":\"1896395931029467178\",\"王欢\":\"1555462090354814970\",\"邓朝\":\"1909597719468519429\",\"李慧中\":\"1909597719468519440\",\"杨静\":\"1896395930836529153\",\"贾国梁\":\"1896395930966552578\",\"周建涛\":\"1909597719401410618\",\"杨菀仪\":\"1942490744586989686\",\"陶钊榕\":\"1942490744595378196\",\"张利剑\":\"1942490744586989621\",\"刘焕红\":\"1909597719468519443\",\"朱云清\":\"1942490744603766817\",\"武奕楠\":\"1909597719401410631\",\"朱志红\":\"1942490744586989643\",\"段敦勤\":\"1909597719468519483\",\"张羽楠\":\"1942490744599572601\",\"刘欢欣\":\"1896395931029467185\",\"李锴杰\":\"1896395931029467154\",\"张振力\":\"1896395930899443751\",\"陈乔\":\"1896395931029467179\",\"何海沙\":\"1942490744586989680\",\"杨小兵\":\"1909597719359467546\",\"陈广\":\"1909597719401410632\",\"雷晋伟\":\"1942490744595378263\",\"邓卫\":\"1942490744599572621\",\"赵春梅\":\"1909597719359467550\",\"罗涛\":\"1896395931029467168\",\"尹茂贤\":\"1896395931029467139\",\"古洁婷\":\"1896395930899443722\",\"李富强\":\"1909597719401410630\",\"郭红运\":\"1896395931029467189\",\"李勇\":\"1942490744595378229\",\"谢进堂\":\"1909597719401410595\",\"李靖浩\":\"1896395930836529168\",\"佘玲君\":\"1896395930769420305\",\"何延昭\":\"1909597719468519433\",\"张令龙\":\"1942490744595378223\",\"邓达强\":\"1942490744595378248\",\"王翠林\":\"1896395931029467140\",\"邓辉\":\"1942490744599572619\",\"廖祥\":\"1909597719468519431\",\"任文胜\":\"1909597719359467524\",\"于小龙\":\"1896395931029467148\",\"王莉\":\"1942490744586989585\",\"胡戈锋\":\"1896395930681339906\",\"叶李木\":\"1942490744595378293\",\"刘聪\":\"1909597719401410651\",\"周云春\":\"1909597719468519462\",\"杨莹\":\"1942490744586989641\",\"董敏\":\"1896395931029467188\",\"肖志良\":\"1942490744582795265\",\"张伟（外）\":\"1909597719401410608\",\"吴霞\":\"1909597719359467540\",\"田武刚\":\"1909597719468519446\",\"刘昕睿\":\"1942490744586989648\",\"邱家发\":\"1896395930836529159\",\"陈俊涛\":\"1909597719401410580\",\"李峥嵘\":\"1942490744599572588\",\"郭磊\":\"1942490744595378265\",\"高尔远\":\"1942490744591183905\",\"闫旭\":\"1909597719401410619\",\"叶政伟\":\"1942490744586989573\",\"王循\":\"1909597719401410609\",\"尹剑鹏\":\"1909597719401410574\",\"付奔\":\"1896395930899443743\",\"王实\":\"1942490744599572512\",\"杨太源\":\"1896395930899443731\",\"彭修维\":\"1896395930899443747\",\"张建福\":\"1909597719468519469\",\"王国立\":\"1942490744603766790\",\"冯成站\":\"1909597719401410582\",\"宋玮\":\"1896395930769420291\",\"王玲\":\"1942490744586989654\",\"涂慧玲\":\"1942490744595378207\",\"魏月\":\"1942490744599572578\",\"陈小军\":\"1896395931029467184\",\"刘玉伟\":\"1909597719401410585\",\"廖喜\":\"1942490744586989663\",\"周洁\":\"1942490744582795270\",\"王云翔\":\"1896395930966552604\",\"艾聃\":\"1909597719468519453\",\"杨晓云\":\"1942490744591183925\",\"罗成\":\"1942490744586989639\",\"王媛媛\":\"1909597719401410629\",\"荣璋\":\"1909597719401410637\",\"万昰岑\":\"1896395930836529170\",\"陈少敏\":\"1896395930769420311\",\"黎玥辰\":\"1896395930899443750\",\"李伟\":\"1942490744599572521\",\"王天罡\":\"1896395930966552599\",\"程素娜\":\"1896395931096576002\",\"马麟\":\"1942490744599572623\",\"萧泳梅\":\"1915710692788764672\",\"赵钊\":\"1942490744599572615\",\"国锋\":\"1909597719468519470\",\"郑圳城\":\"1896395931029467164\",\"李荣杰\":\"1909597719401410586\",\"陈建武\":\"1909597719468519472\",\"廖宇航\":\"1896395930966552586\",\"温保健\":\"1942490744599572593\",\"何平\":\"1896395930836529172\",\"李传辉\":\"1909597719401410634\",\"刘云飞\":\"1942490744599572562\",\"谢斌\":\"1896395931029467170\",\"罗玉贤\":\"1942490744586989592\",\"张亿鑫\":\"1907606546353283073\",\"徐安宏\":\"1909597719468519430\",\"刘万万\":\"1942490744595378180\",\"阳春龙\":\"1942490744586989599\",\"李青\":\"1909597719359467543\",\"毕辰宇\":\"1896395930966552597\",\"高国星\":\"1909597719401410604\",\"杨伟娜\":\"1896395930899443742\",\"王语\":\"1909597719468519438\",\"朱小松\":\"1942490744595378205\",\"张述玉\":\"1909597719468519480\",\"高军\":\"1909597719401410613\",\"彭佳文\":\"1942490744591183982\",\"胡琼琼\":\"1942490744591183884\",\"王芷欣\":\"1942490744599572488\",\"李轩\":\"1942490744599572526\",\"谢佳政\":\"1942490744586989659\",\"肖红杰\":\"1896395931029467180\",\"史姣红\":\"1909597719401410628\",\"周志伟\":\"1942490744586989656\",\"林玉烜\":\"1896395930769420304\",\"毛鹏\":\"1909597719401410583\",\"毕明阳\":\"1909597719468519427\",\"谢一鸣\":\"1909597719401410564\",\"李进锡\":\"1930935343958233089\",\"高婷婷\":\"1896395930769420295\",\"中转专用号\":\"1896395930769420299\",\"张朝飞\":\"1942490744599572580\",\"潘乐\":\"1896395930899443736\",\"石玉\":\"1896395931029467143\",\"涂卫祥\":\"1896395930836529171\",\"唐攀\":\"1909597719401410570\",\"张若辰\":\"1942490744591183886\",\"徐国瑜\":\"1924638842453803009\",\"韩飞\":\"1896395930899443714\",\"赵伟伟\":\"1942490744586989616\",\"石常富\":\"1942490744599572576\",\"梁晓华\":\"1896395931029467152\",\"肖三妹\":\"1896395930710700040\",\"龚艳\":\"1909597719359467528\",\"郝英杰\":\"1896395930899443746\",\"陈彦\":\"1909597719401410596\",\"杨豪\":\"1896395930899443725\",\"陈聪伶\":\"1909597719468519458\",\"张欢欢\":\"1935875555054370817\",\"季艳波\":\"1896395930899443734\",\"刘雪峰\":\"1896395930966552600\",\"朱阳豪\":\"1896395930769420309\",\"申洁\":\"1909597719401410647\",\"天银王海军\":\"1909597719468519451\",\"程楚雄\":\"1909597719401410602\",\"曹光伟\":\"1909597719468519441\",\"陈松\":\"1942490744603766809\",\"张元\":\"1896395931029467181\",\"李小娇\":\"1896395930836529179\",\"胡丹丹\":\"1909597719468519454\",\"魏东辉\":\"1909597719468519481\",\"侯凯强\":\"1909597719468519432\",\"龚明宇\":\"1942490744595378255\",\"魏双霞\":\"1909597719401410640\",\"刘奔\":\"1942490744586989576\",\"吕广强\":\"1555462090354814979\",\"魏垚\":\"1909597719401410642\",\"某普通人\":\"1848913787398598658\",\"黄正涛\":\"1896395931029467157\",\"李达\":\"1909597719359467538\",\"李猛龙\":\"1942490744599572555\",\"杨金星\":\"1896395931029467182\",\"刘昱竹\":\"1942490744599572528\",\"张迎春\":\"1942490744599572553\",\"邹迪\":\"1942490744595378237\",\"王永健\":\"1942490744595378178\",\"丁雪静\":\"1896395930899443723\",\"曹鸣\":\"1942490744603766802\",\"王晓伟\":\"1909597719401410614\",\"何宁泊\":\"1896395930966552601\",\"白少鹏\":\"1942490744599572591\",\"王贤杰\":\"1896395931029467163\",\"张祐齐\":\"1909597719468519447\",\"夏柳青\":\"1909597719401410626\",\"lgq\":\"1850801408404021249\",\"吴杰楚\":\"1896395931029467172\",\"黎静\":\"1909597719359467530\",\"赵柏阳\":\"1942490744603766807\",\"殷章波\":\"1909597719401410568\",\"何志鹏\":\"1896395930836529157\",\"刘浩\":\"1942490744603766792\",\"龙志远\":\"1896395930966552602\",\"郭泉良\":\"1942490744591183975\",\"李攀攀\":\"1909597719468519442\",\"王蒙\":\"1909597719401410612\",\"张泽敏\":\"1909597719401410624\",\"蔡朝国\":\"1909597719468519477\",\"高鹏\":\"1896395930769420302\",\"李振海\":\"1896395930836529161\",\"刘超\":\"1896395930769420303\",\"张斌\":\"1896395930899443744\",\"郑凯宾\":\"1896395931029467158\",\"黄诚若\":\"1896395930836529158\",\"胡伦\":\"1909597719401410598\",\"曾庆中\":\"1896395930899443717\",\"邹子缘\":\"1896395930966552593\",\"王涵东\":\"1942490744586989613\",\"李亚辉\":\"1909597719401410581\",\"苏青\":\"1909597719468519428\",\"张安虎\":\"1942490744599572605\",\"杨波\":\"1896395930836529154\",\"高鸽\":\"1896395931029467141\",\"周启北\":\"1909597719401410648\",\"吴琦\":\"1942490744591183923\",\"赵伟杰\":\"1942490744591183949\",\"王云彬\":\"1909597719468519479\",\"尹倩倩\":\"1942490744599572495\",\"孟丽娜\":\"1942490744586989683\",\"赵钟泥\":\"1909597719401410644\",\"尚华\":\"1942490744595378233\",\"李晓强\":\"1942490744603766805\",\"成峙龙\":\"1942490744586989689\",\"王磊\":\"1909597719359467549\",\"王珏瑶\":\"1896395930966552577\",\"孙日思\":\"1896395930899443735\",\"周粤军\":\"1896395930769420307\",\"廖亮\":\"1896395930899443740\",\"袁勤\":\"1896395930836529178\",\"刘建华\":\"1909597719359467536\",\"宋磊\":\"1896395930899443753\",\"廖冬苑\":\"1896395930836529160\",\"黄磊\":\"1896395930966552585\",\"张少康\":\"1896395930899443720\",\"曾庆赟\":\"1942490744586989581\",\"董思栾\":\"1896395930769420296\",\"唐心春\":\"1896395930836529180\",\"张文兵\":\"1935875555062759425\",\"邵钢\":\"1909597719359467527\",\"胡自博\":\"1909597719401410565\",\"罗 清华\":\"1909597719401410633\",\"陈恒亮\":\"1909597719401410563\",\"兰星\":\"1909597719468519437\",\"赵斌\":\"1909597719401410627\",\"陈柱良\":\"1942490744582795276\",\"龚金来\":\"1896395930966552598\",\"刘孝强\":\"1909597719401410590\",\"卓林\":\"1942490744599572558\",\"冯强涛\":\"1909597719468519474\",\"钟志钢\":\"1909597719401410591\",\"陈泽嘉\":\"1942490744591183895\",\"张汉城\":\"1909597719468519434\",\"贲喜明\":\"1909597719401410593\",\"李桃\":\"1942490744586989605\",\"姜金岭\":\"1909597719468519465\",\"朱利光\":\"1942490744582795267\",\"刘燎\":\"1896395930966552581\",\"郑蔓纯\":\"1942490744591183916\",\"郭苗苗\":\"1942490744591183979\",\"杨洵\":\"1896395931029467165\",\"王小飞\":\"1913042421573296129\",\"黄三玻\":\"1909597719401410635\",\"陈琦\":\"1896395930836529177\",\"王森\":\"1555462090354814978\",\"刘川\":\"1935510473145368577\",\"王红岩\":\"1942490744599572517\",\"王荣敏\":\"1909597719401410587\",\"杨富琼\":\"1930935343962427394\",\"黄金芬\":\"1896395930836529166\",\"刘艳龙\":\"1909597719401410617\",\"吴昊天\":\"1896395931029467142\",\"王义达\":\"1909597719359467533\",\"姜焱\":\"1896395930710700038\",\"于德\":\"1942490744586989630\",\"戚留举\":\"1942490744586989594\",\"何宝\":\"1896395930836529165\",\"易国典\":\"1909597719468519459\",\"于慧敏\":\"1942490744599572498\",\"唐会晶\":\"1909597719401410607\",\"吕红强\":\"1942490744591183973\",\"邓湘桉\":\"1942490744595378291\",\"谭超\":\"1932248982359150594\",\"赵巍\":\"1896395931096576003\",\"刘启明\":\"1930935343882735618\",\"罗永红\":\"1896395930836529156\",\"张昀\":\"1935148086999433217\",\"梁潇\":\"1896395931029467150\",\"张鹏波\":\"1909597719468519471\",\"刘晓莉\":\"1942490744599572545\",\"孙铭科\":\"1909597719359467541\",\"张帝\":\"1942490744603766786\",\"孙吉浩\":\"1930935343983398914\",\"刘宽俊\":\"1942490744591183956\",\"潘华\":\"1896395931096576006\",\"吴荣东\":\"1942490744599572568\",\"孙华苗\":\"1942490744591183960\",\"伍妍乐\":\"1896395931029467159\",\"尹谦\":\"1909597719401410649\",\"何林飞\":\"1909597719401410646\",\"戴建烽\":\"1942490744586989601\",\"王田田\":\"1896395930836529164\",\"屈鹏\":\"1909597719401410575\",\"王一迪\":\"1942490744595378298\",\"巫心媚\":\"1942490744595378282\",\"李靖华\":\"1942490744599572595\",\"田洪福\":\"1942490744599572597\",\"尹中锋\":\"1909597719401410603\",\"史宗林\":\"1942490744595378300\",\"窦玉民\":\"1896395930966552591\",\"刘胜林\":\"1942490744586989669\",\"薛国涛\":\"1909597719468519436\",\"黄海\":\"1896395930899443738\",\"陈晓锋\":\"1909597719401410573\",\"赵福顺\":\"1896395930710700034\",\"汤浩彦\":\"1896395931029467162\",\"梁辉\":\"1896395930966552590\",\"伊铭\":\"1942490744599572584\",\"薛兵\":\"1909597719468519484\",\"高风瞩\":\"1942490744599572540\",\"王浩\":\"1909597719359467529\",\"廖发康\":\"1942490744595378252\",\"陶盖\":\"1942490744599572607\",\"刘剑\":\"1942490744591183947\",\"涂礼静\":\"1909597719468519457\",\"于金花\":\"1909597719401410643\",\"张晓\":\"1896395930769420290\",\"陈智聪\":\"1896395931029467146\",\"郭云翔\":\"1942490744591183939\",\"刘鹏\":\"1942490744599572574\",\"杨守发\":\"1930935343979204610\",\"程远\":\"1909597719401410645\",\"陈岚\":\"1896395930836529155\",\"向礼\":\"1942490744586989607\",\"邓远旺\":\"1896395930966552595\",\"李建康\":\"1896395930966552589\",\"张站立\":\"1942490744595378216\",\"王兴\":\"1912680036270415874\",\"邓斌\":\"1896395931029467175\",\"朱金宝\":\"1909597719401410597\",\"赵国灿\":\"1942490744595378221\",\"张振豪\":\"1942490744599572625\",\"宋昊阳\":\"1942490744591183933\",\"吴志远\":\"1896395930899443745\",\"姜文志\":\"1896395930899443718\",\"王超\":\"1909597719401410611\",\"刘婷\":\"1896395931029467173\",\"何民\":\"1896395930899443721\",\"崔玉梅\":\"1909597719359467525\",\"庄春阳\":\"1896395930899443727\",\"刘建一\":\"1909597719401410601\",\"田贤樟\":\"1930935343987593217\",\"石家山\":\"1896395930769420298\",\"程坤鹏\":\"1896395931029467147\",\"王妍\":\"1942490744591183977\",\"黄维达\":\"1942490744591183912\",\"蒋岱余\":\"1909597719359467535\",\"王斌\":\"1909597719401410641\",\"朱振镝\":\"1942490744603766811\",\"罗念\":\"1942490744599572507\",\"胡家英\":\"1942490744591183935\",\"白雪天\":\"1909597719401410562\",\"时亮\":\"1942490744595378184\",\"马郑桥\":\"1942490744586989637\",\"余飞鹏\":\"1896395930769420300\",\"刘召颜\":\"1930935343966621697\",\"王盼慧\":\"1909597719401410579\",\"吴叶琼\":\"1896395930836529163\",\"叶益先\":\"1942490744586989646\",\"保玲\":\"1909597719401410616\",\"周建辉\":\"1909597719401410561\",\"陈学思\":\"1942490744591183921\",\"祝亚宏\":\"1930935343970816001\",\"许永生\":\"1896395930899443719\",\"罗胜中\":\"1896395930710700037\",\"李振林\":\"1942490744591183984\",\"何胜帅\":\"1932611372535861250\",\"李非凡\":\"1896395930899443752\",\"杨旭\":\"1942490744595378245\",\"刘媛\":\"1896395931096576005\",\"魏江苏\":\"1896395930769420308\",\"陶国兵（机电）\":\"1909597719359467534\",\"谢成清\":\"1942490744595378200\",\"王妮\":\"1896395930966552584\",\"柴银\":\"1909597719468519450\",\"张倩雨\":\"1942490744599572490\",\"冯武辉\":\"1942490744586989609\",\"谭超超\":\"1896395931029467171\",\"魏峰\":\"1896395931029467138\",\"陆俊杰\":\"1909597719468519464\",\"蒋德海\":\"1909597719359467532\",\"刘文武\":\"1942490744586989611\",\"卢振椿\":\"1896395930966552592\",\"文格\":\"1942490744599572482\",\"王文一\":\"1909597719468519476\",\"薛凯\":\"1896395930899443737\",\"胡瑶\":\"1942490744586989569\",\"刘勇\":\"1917391082725888001\",\"王琦洁\":\"1917753463775744001\",\"邢通\":\"1942490744591183937\",\"高庆雨\":\"1942490744586989583\",\"陈文鹏\":\"1942490744603766813\",\"冯宇\":\"1930935343970816002\",\"李大芳\":\"1909597719401410567\",\"孙艺哲\":\"1942490744586989635\",\"柳祎\":\"1909597719359467526\",\"马非易\":\"1896395930966552587\",\"陈哲\":\"1935148086965878786\",\"黄旭\":\"1896395930899443741\",\"郑楚伟\":\"1942490744603766796\",\"王川\":\"1909597719401410655\",\"孔庆乐\":\"1909597719401410656\",\"郭盼\":\"1909597719468519468\",\"阳睿\":\"1942490744595378186\",\"宾怀晨\":\"1939859147933679617\",\"姚镕臻\":\"1896395930899443730\",\"王许旭\":\"1909597719401410639\",\"方丹凤\":\"1896395931029467174\",\"李振志\":\"1909597719468519456\",\"王庆杰\":\"1909597719401410610\",\"安万庆\":\"1930935343983398913\",\"季月明\":\"1896395930710700036\",\"王旭\":\"1909597719401410625\",\"汪茅\":\"1896395930899443715\",\"林艳瑾\":\"1942490744599572533\",\"唐爱军\":\"1896395931029467190\",\"张浩翔\":\"1942490744599572609\",\"曹玮\":\"1896395930836529169\",\"秦存一\":\"1942490744586989694\",\"李建鸿\":\"1942490744595378242\",\"徐慧\":\"1896395930899443733\",\"李潞东\":\"1896395930710700039\",\"马书珍\":\"1942490744582795274\",\"王刚\":\"1942490744591183989\",\"周欢欢\":\"1896395931029467145\",\"郭树明\":\"1942490744586989603\",\"杨子鹏\":\"1942490744595378271\",\"董泽迎\":\"1896395930966552583\",\"陈宇琳\":\"1924638842445414401\",\"王贤威\":\"1896395931029467161\",\"朱志豪\":\"1909597719401410657\",\"赖乐扬\":\"1914243576856911874\",\"高翔\":\"1942490744591183964\",\"张伟\":\"1896395930769420306\",\"韩亮\":\"1896395930769420294\",\"梁自立\":\"1909597719359467545\",\"关越鹏\":\"1896395930966552579\",\"黄晓珊\":\"1942490744599572611\",\"何胜昌\":\"1909597719401410584\",\"王创\":\"1896395931029467186\"}";

        return JacksonUtil.jsonToMap(data, String.class, Long.class);
    }


    public String doPostJson(String urlString, Map<String, Object> paramMap) {
        HttpRequest httpRequest = HttpUtil.createRequest(Method.POST, urlString);
        String body = JacksonUtil.toJsonString(paramMap);
        httpRequest.body(body, "application/json");
        httpRequest.headerMap(getReqHeader(), true);
        httpRequest.setConnectionTimeout(2000);
        return httpRequest.execute().body();
    }

    public Map<String, String> getReqHeader() {
        Map<String, String> headerInfo = new HashMap<>();
        headerInfo.put("Cookie", "LiveWSDDT44187988=309f19a3b5624ac2b219b19d0e7e8b20; NDDT44187988fistvisitetime=1750040037700; NDDT44187988lastvisitetime=1750040037701; NDDT44187988visitecounts=1; NDDT44187988visitepages=1; NDDT44187988IP=%7C120.229.69.222%7C; Hm_lvt_a9027d92293e38f62f307d531161c2a9=1750040038; NDDT44187988XSTRFID=mWd7wW9afYDYPRn1f1TdfWbkPH97fWuDwDuAnYRdrDD1wf715HDzP1fkrjnzPjRdP1RYn1T3PHDYg1czPNts0gTqpijcztoa0gDqpTWQz_cKIHYzrjT4rjfsns7Y5HDLPH0sPj0sn1RKUgDqn0cs0BYKmv6quhPxTAnKUZRqn07WUWYvrj0krjbsnNtkP-qsus7zIjYs0HDYP1DkPWf4rHm; NDDT44187988BDXSTRFID=; NDDT44187988XSTLT=1750041719; NDDT44187988XSTLRT=1750040339; acw_tc=0a5cc91217514490551941083eadb3ab2443005368bee541cf08f23e008716; Hm_lvt_ca5e783254859aa5a4e90e88f655d70d=1750040046,1751449086; Hm_lpvt_ca5e783254859aa5a4e90e88f655d70d=1751449086; HMACCOUNT=0C44787B4420A013; SESSION=MWI3M2ZlZmYtYjg2My00NTU2LTg4ZWYtZDc3MzJlM2RlNDkx; XSRF-TOKEN=d071a817-1b43-4e27-ba12-361bd5ef4846; brand_gray=prod; region_gray=master; gray_version_gray=0; irenshilocale=zh_CN; IHR_TOKEN_KEY=ihr360.jwt.token.smartapp.key; oa_type=SYSTEM; gr_user_id=d161f8b8-3884-43d5-a28b-6180a3b65e76; ae8197bb4474d747_gr_session_id=f1dc06b2-2623-4d4b-bb06-e9c262e0a636; ae8197bb4474d747_gr_session_id_sent_vst=f1dc06b2-2623-4d4b-bb06-e9c262e0a636; TK_CM=ihr360.jwt.token.common.key; TV_CM=eyJhbGciOiJIUzI1NiJ9.eyJjcmVhdGVkQXQiOjE3NTE0NDkwODk3MzQsImNvbXBhbnlJZCI6ImZkZTY4YmIzMTkxYjQxZjZiMGJmYWVjOTYyMzlhMDg0IiwiaXNIciI6dHJ1ZSwiaXNTdGFmZiI6dHJ1ZSwibW9iaWxlTm8iOiJ0Y2Vwb0g1VHVtMjZYSzRReXZ5MnZBPT0iLCJzdGF0ZSI6MiwiaXNBZG1pbiI6dHJ1ZSwidXNlck5hbWUiOiJpZ2QrM3Ivc29rcFhUYzFsdWlIWUJ3PT0iLCJleHAiOjE3NTE1Nzg2ODksInVzZXJJZCI6ImRhMWFiMTdlYTg3ZDQyOTI5NjMyYTU2OWM2YjJjMDkxIiwiYnJhbmQiOiJwcm9kIiwic3RhZmZJZCI6IjI0MmVkZDM1LTA5YjEtNDc2Yi04YzU2LTFjYWEzMmE1ZTBlYyJ9.tVTbTSwIBj2BQdsOVJTrrp97AUeASSpWq30BRL5FXiM; loginurl=https://account.ihr360.com/ac/view/login#/login?color=5ACEB7&companyCategory=IHR; IHR_TOKEN_V1=eyJhbGciOiJIUzI1NiJ9.eyJncmF5X3ZlcnNpb25fZ3JheSI6MCwiaXNIciI6dHJ1ZSwicmVnaW9uX2dyYXkiOiJtYXN0ZXIiLCJkZXBhcnRtZW50SWQiOiIyOTIiLCJtb2JpbGVObyI6IjEzNTA5NjAxMzI5IiwiaXNBZG1pbiI6dHJ1ZSwibG9jYWxlIjoiemhfQ04iLCJ1c2VySWQiOiJkYTFhYjE3ZWE4N2Q0MjkyOTYzMmE1NjljNmIyYzA5MSIsInBvc2l0aW9uR3JhZGVJZCI6bnVsbCwiY29tcGFueUlkIjoiZmRlNjhiYjMxOTFiNDFmNmIwYmZhZWM5NjIzOWEwODQiLCJwb3NpdGlvbklkIjoiZjhiMmY1ZTctYjNjYy00M2I5LTkwYzEtM2RmYTI1YTJkMDg0Iiwic3RhZmZOYW1lIjoi6IKW5LiJ5aa5IiwiZXhwIjoxNzUxNTM1NDkwLCJicmFuZF9ncmF5IjoicHJvZCIsImNvbXBhbnlIYXNTbWFydGFwcCI6ZmFsc2UsInN0YWZmSWQiOiIyNDJlZGQzNS0wOWIxLTQ3NmItOGM1Ni0xY2FhMzJhNWUwZWMifQ.2RC4NKks37U7am3QJJ16BbeZFjl_gaf3asatQM7vjnk; ae8197bb4474d747_gr_last_sent_sid_with_cs1=f1dc06b2-2623-4d4b-bb06-e9c262e0a636; ae8197bb4474d747_gr_last_sent_cs1=da1ab17ea87d42929632a569c6b2c091; hostUrl=\"https://v5.ihr360.com/web/page/single/?v=1751449088948#/roster/roster-list?menu=103&subMenu=10301&thirdMenu=\"; ae8197bb4474d747_gr_cs1=da1ab17ea87d42929632a569c6b2c091");
        headerInfo.put("Origin", "https://v5.ihr360.com");
        headerInfo.put("Referer", "https://v5.ihr360.com/web/page/single/?v=1751019507396");
        headerInfo.put("Referer-href", "https://v5.ihr360.com/web/page/single/?v=1751019507396#/roster/contract-list?menu=103&subMenu=1030301&thirdMenu=103030101");
        headerInfo.put("x-xsrf-token", "d071a817-1b43-4e27-ba12-361bd5ef4846");
        return headerInfo;
    }

    public static void main(String[] args) {
        IR365Util ir365Util = new IR365Util();
        System.out.println("1'22".replaceAll("'","\""));
//        ir365Util.getUserKpiInfo();
    }

}
