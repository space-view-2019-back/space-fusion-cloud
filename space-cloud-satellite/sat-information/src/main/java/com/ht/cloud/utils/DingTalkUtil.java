package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.aliyun.dingtalkrobot_1_0.Client;
import com.aliyun.dingtalkrobot_1_0.models.BatchSendOTOHeaders;
import com.aliyun.dingtalkrobot_1_0.models.BatchSendOTORequest;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.OapiGettokenRequest;
import com.dingtalk.api.request.OapiUserListsimpleRequest;
import com.dingtalk.api.request.OapiV2DepartmentListsubRequest;
import com.dingtalk.api.response.OapiGettokenResponse;
import com.dingtalk.api.response.OapiUserListsimpleResponse;
import com.dingtalk.api.response.OapiUserListsimpleResponse.ListUserSimpleResponse;
import com.dingtalk.api.response.OapiUserListsimpleResponse.PageResult;
import com.dingtalk.api.response.OapiV2DepartmentListsubResponse;
import com.dingtalk.api.response.OapiV2DepartmentListsubResponse.DeptBaseResponse;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 发送钉钉消息工具类
 * 关联应用凭证为钉钉机器人应用
 */
@Slf4j
public class DingTalkUtil {

    // 正确响应CODE
    private static Long SUCCESS_CODE = 0L;

    // 获取token,每两小时失效
    private static String getToken(BDingTalkRobot robot) {
//	    String riedsKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_DING_TALK_ROBOT_ID_TOKEN, robot.getId());
//	    Object keyObj =  ServiceUtil.instance.getRedisService().get(riedsKey);
//	    if(ObjectUtil.isNotEmpty(keyObj)){
//	        return keyObj.toString();
//	    }
        try {
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/gettoken");
            OapiGettokenRequest req = new OapiGettokenRequest();
            req.setAppkey(robot.getSignKey());
            req.setAppsecret(robot.getWebhook());
            req.setHttpMethod("GET");
            OapiGettokenResponse rsp = client.execute(req);
            log.info("token:" + rsp.getBody());
            JSONObject json = JSON.parseObject(rsp.getBody());
            String token = json.getString("access_token");
            // 90 min
//			ServiceUtil.instance.getRedisService().set(riedsKey, token, 5400);
            return token;
        } catch (ApiException e) {
            e.printStackTrace();
        }
        return StringUtils.EMPTY;
    }

    /**
     * 使用 Token 初始化账号Client
     *
     * @return Client
     * @throws Exception
     */
    public static Client createClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new Client(config);
    }

    /**
     * 发送钉钉消息
     *
     * @param dingUserId 钉钉用户id
     * @param content    发送消息内容
     * @return void
     */
    public static void createDingNotify(BDingTalkRobot robot, String dingUserId, String content) {
        com.aliyun.dingtalkrobot_1_0.Client client;
        try {
            client = createClient();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return;
        }
        BatchSendOTOHeaders batchSendOTOHeaders = new BatchSendOTOHeaders();
        batchSendOTOHeaders.xAcsDingtalkAccessToken = getToken(robot);
        BatchSendOTORequest batchSendOTORequest = new BatchSendOTORequest()
                .setRobotCode(robot.getSignKey())// 机器人appkey
                .setUserIds(java.util.Arrays.asList(
                        dingUserId
                ))
                .setMsgKey("officialTextMsg")
                .setMsgParam("{ \"content\": \"" + content + "\" }");
        try {
            client.batchSendOTOWithOptions(batchSendOTORequest, batchSendOTOHeaders, new RuntimeOptions());
        } catch (TeaException err) {
            if (!com.aliyun.teautil.Common.empty(err.code) && !com.aliyun.teautil.Common.empty(err.message)) {
                System.err.println(err.code + ":" + err.message);
                // err 中含有 code 和 message 属性，可帮助开发定位问题
                // 企业凭证enterpriseToken不合法导致出错时获取新企业凭证并重试
                if (err.code.equals("InvalidAuthentication")) {
                    getToken(robot);
                    createDingNotify(robot, dingUserId, content);
                }
            }
        } catch (Exception _err) {
            TeaException err = new TeaException(_err.getMessage(), _err);
            if (!com.aliyun.teautil.Common.empty(err.code) && !com.aliyun.teautil.Common.empty(err.message)) {
                System.err.println(err.code + ":" + err.message);
            }

        }
    }

    private static Long getListsub(BDingTalkRobot robot, String depName) {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/listsub");
        OapiV2DepartmentListsubRequest req = new OapiV2DepartmentListsubRequest();
        req.setDeptId(1L);
        req.setLanguage("zh_CN");
        OapiV2DepartmentListsubResponse rsp;
        try {
            rsp = client.execute(req, getToken(robot));
            System.out.println(rsp.getBody());
            if (SUCCESS_CODE.equals(rsp.getErrcode())) {
                List<DeptBaseResponse> ret = rsp.getResult();
                if (CollectionUtil.isNotEmpty(ret)) {
                    List<DeptBaseResponse> filterList = ret.stream().filter(dep -> dep.getName().indexOf(depName) > -1).collect(Collectors.toList());
                    if (CollectionUtil.isNotEmpty(filterList)) {
                        return filterList.get(0).getDeptId();
                    }
                }
            }
        } catch (ApiException e) {
            e.printStackTrace();
        }
        return 0L;
    }


    private static String getUserList(BDingTalkRobot robot, Long deptId, Long cursor, String userName) {
        String url = "https://oapi.dingtalk.com/topapi/user/listsimple";
        DingTalkClient client = new DefaultDingTalkClient(url);
        OapiUserListsimpleRequest req = new OapiUserListsimpleRequest();
        req.setDeptId(deptId);
        req.setCursor(cursor);
        req.setSize(100L);
        req.setOrderField("modify_desc");
        req.setContainAccessLimit(false);
        req.setLanguage("zh_CN");
        try {
            OapiUserListsimpleResponse rsp = client.execute(req, getToken(robot));
            System.out.println(rsp.getBody());
            if (SUCCESS_CODE.equals(rsp.getErrcode())) {
                PageResult pageRet = rsp.getResult();
                List<ListUserSimpleResponse> retList = pageRet.getList();
                if (CollectionUtil.isNotEmpty(retList)) {
                    List<ListUserSimpleResponse> filterList = retList.stream().filter(item -> item.getName().indexOf(userName) > -1).collect(Collectors.toList());
                    if (CollectionUtil.isNotEmpty(filterList)) {
                        return filterList.get(0).getUserid();
                    }
                    if (pageRet.getHasMore()) {
                        return getUserList(robot, deptId, cursor + 1, userName);
                    }
                }
            }
        } catch (ApiException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static void test() {
        BDingTalkRobot robot = new BDingTalkRobot();
        robot.setSignKey("SEC735cd869fcc9f89de892beb55b5944614e934a10388e2af1fe9023ec6c908bf6");
        robot.setWebhook("https://oapi.dingtalk.com/robot/send?access_token=fbfe27795feb60d612a167825bef7e58372bd5fc2cb5413ee6706950c7c5d8d4");
//        getToken(robot);
//        createDingNotify(robot,"15918997464","姿态安全异常，请注意！！！");
        DingTalkMessage msg = new DingTalkMessage();
        msg.setTitle("姿态安全故障");
        msg.setContent("姿态安全异常，请注意！！！");
        msg.setMobileList(Arrays.asList("15918997464"));
        // RobotHelperUtil.sendMessageByMarkdown(msg, robot);
    }


    public static void main(String[] args_) throws Exception {
        test();
    }

}
