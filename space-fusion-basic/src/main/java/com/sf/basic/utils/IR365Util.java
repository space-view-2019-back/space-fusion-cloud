package com.sf.basic.utils;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.ISUserService;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;


@Slf4j
@Getter
@Component
@Order(999)
public class IR365Util {

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private IRedisService redisService;


    @PostConstruct
    public void init() {
//        analysisUserInfo();
//        analysisUserUpLevel();
//        System.out.println( JacksonUtil.toJsonString(userService.basicInfoMap()));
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
        String path = "E:\\1\\I人事Json\\员工信息\\员工信息\\all_data.json";
        File sqlFile = new File(new File(path).getParent() + "_init.sql");
        List<String> sqlList = new ArrayList<>();

        JSONArray userJsonArray = getAllUserList();
        List<SUser> addList = new ArrayList<>();
        Map<String, Long> nameIdMaps = userService.basicInfoMap();
        Map<Long, Long> deptIdMaps = deptService.hrDeptMap();
        sqlList.add("delete from s_user_ext;");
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
            String enrollInDate = LocalDateTimeUtil.formatNormal(DateUtil.toLocalDateTime(userJsonObj.getLong("enrollInDate")).toLocalDate());
            /**
             * id
             */
            String hrTempId = userJsonObj.getString("id");
            Long userId = nameIdMaps.get(nickName);
            if(ObjectUtil.isEmpty(userId)) {
                SUser user = new SUser();
                user.setId(IdUtil.getSnowflakeNextId());
                user.setNickname(nickName);
                user.setSource("爱人事人员导入");
                user.setMobile(userJsonObj.getString("mobileNo"));
                user.setDeptId(deptIdMaps.getOrDefault(userJsonObj.getLong("departmentId"),0L));
                user.setPosition(userJsonObj.getString("positionName"));
                user.setRole(UserRoleEnum.COMMON);
                user.setOfficeStatus(OfficeStatusEnum.LEAVE_OFFICE);
                userId = user.getId();
                addList.add(user);
                if(idx % 100 == 0) {
                    System.out.println("-------------------------------");
                }
            }
            sqlList.add( String.format("update s_user set hr_id ='%s' where nickname = '%s' ;", hrTempId, nickName));
            sqlList.add( String.format("INSERT INTO s_user_ext (id, user_id, id_number, hire_date,employee_type) VALUES (%s, '%s','%s', '%s', 1);"
                    , IdUtil.getSnowflakeNextId(), userId, idCardNo, enrollInDate));
        }
        userService.saveBatch(addList);
        log.info("====================");
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
    }


    public void analysisUserUpLevel() {
        String path = "E:\\1\\I人事Json\\员工信息\\直属上级\\data";
        File sqlFile = new File(new File(path).getParent() + "_init.sql");
        List<String> sqlList = new ArrayList<>();

        Map<String, Long> nameIdMaps = userService.basicHrInfoMap();
        System.out.println("-------------------------------");
        AtomicInteger atomicInteger = new AtomicInteger();
        Arrays.stream(FileUtil.ls(path)).forEach(item -> {
            JSONArray jsonArray = JSONObject.parseObject(FileUtil.readUtf8String(item)).getJSONArray("reportDirectEntities");
            for (int idx = 0; idx < jsonArray.size(); idx++) {
                JSONObject jsonObject = jsonArray.getJSONObject(idx);
                String type = jsonObject.getString("reportToType");
                if("Enum.Business".equals(type)) {
                    sqlList.add( String.format("update s_user set bu_parent_id = %s where id = %s ;", nameIdMaps.get(jsonObject.getString("superiorId")), nameIdMaps.get(jsonObject.getString("staffId"))));
                }else {
                    sqlList.add( String.format("update s_user set parent_id = %s where id = %s ;", nameIdMaps.get(jsonObject.getString("superiorId")), nameIdMaps.get(jsonObject.getString("staffId"))));
                }
            }
            if(atomicInteger.incrementAndGet() ==100) {
                atomicInteger.set(0);
                System.out.println("-------------------------------");
            }
        });
        System.out.println("-------------------------------");
        log.info("{} ============共计生成SQL数量 {}   ==============",sqlFile.getPath(),sqlList.size());
        FileUtil.writeUtf8Lines(sqlList, sqlFile);
    }

    public String getReq(String urlString) {
        return HttpRequest.get(urlString).headerMap(getReqHeader(), true).execute().body();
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

    public static void main(String[] args) {
        IR365Util ir365Util = new IR365Util();
    }

}
