package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.factory.netty.NettyClientFactory;
import com.ht.cloud.factory.netty.NettyHandlerFactory;
import com.ht.cloud.factory.netty.NettyServerFactory;
import com.ht.cloud.factory.netty.WebSocketFactory;
import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.model.bo.InstructionTcpSendMessage;
import com.ht.cloud.model.bo.TelemetryReceiveBO;
import com.ht.cloud.model.bo.TempSatelliteFrameData;
import com.ht.cloud.model.dto.tcp.OperateTcpStatusDTO;
import com.ht.cloud.model.dto.tcp.ProviderTcpDTO;
import com.ht.cloud.model.dto.tcp.QueryTcpListDTO;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.RTcpConfig;
import com.ht.cloud.model.enums.InformationTypeEnum;
import com.ht.cloud.model.enums.NettyOperEnum;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.netty.client.NettyClient;
import com.ht.cloud.netty.handler.receive.TelemetryReceiveHandler;
import com.ht.cloud.netty.server.NettyServer;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.vo.tcp.ProviderTcpVo;
import com.ht.cloud.vo.TmFrameVo;
import com.ht.cloud.vo.tcp.TcpConfigVo;
import com.ht.cloud.websocket.WebSocketServer;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.Sm4Util;
import com.sf.core.utils.StrUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;

/**
 * TCP服务接口
 */
@RestController
@Slf4j
@RequestMapping("/tcpService")
public class TcpServiceController {

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBProviderTcpService providerTcpService;

    @Autowired
    private IRTcpConfigService tcpConfigService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IRedisService redisService;

    /**
     * 获取TCP服务列表。
     * <p>
     * 该方法根据传入的查询条件（如卫星ID、是否禁用等）从数据库中查询符合条件的TCP服务列表，并附加相关的卫星信息、服务类型描述、接收状态、连接状态等信息。
     * </p>
     *
     * @param queryTcpListDTO 查询条件，包括卫星ID、是否禁用等
     * @return 返回符合查询条件的TCP服务列表及相关信息
     */

    @PostMapping(value = "/list")
    public CommonResponse<List<ProviderTcpVo>> list(@RequestBody QueryTcpListDTO queryTcpListDTO) {
        queryTcpListDTO.setTest(ServiceUtil.instance.isTest());
        List<ProviderTcpVo> providerTcpVoList = providerTcpService.queryTcpSatellite(queryTcpListDTO);
        if (CollectionUtil.isNotEmpty(providerTcpVoList)) {
            providerTcpVoList.forEach(tcpInfo -> {
                if (CollectionUtil.isNotEmpty(tcpInfo.getTcpConfigs())) {

                    List<String> redisKeys = tcpInfo.getTcpConfigs().stream().map(item -> {
                        item.setSatelliteName(ServiceUtil.instance.getSatelliteMap().get(item.getSatelliteId()).getCnName());
                        return String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_RECEIVE_DATA, tcpInfo.getId(), item.getSatelliteId());
                    }).toList();

                    if (tcpInfo.getType().isReceiveData()
                            && CollectionUtil.isNotEmpty(redisKeys)) {
                        List<Object> objectList = redisService.getBatch(redisKeys);
                        for (int idx = 0; idx < tcpInfo.getTcpConfigs().size(); idx++) {
                            Object object = objectList.get(idx);
                            if (ObjectUtil.isNotNull(object)) {
                                tcpInfo.getTcpConfigs().get(idx).setReceive(Boolean.TRUE);
                            }
                        }
                    }
                }
                tcpInfo.setProviderName(ServiceUtil.instance.getProviderMap().get(tcpInfo.getProviderId()).getName());
                // 数据接收标识
                String linkKey = String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_TCP_LINK_STATUS, tcpInfo.getId());
                tcpInfo.setConnect(redisService.hasKey(linkKey));

                tcpInfo.getTcpConfigs().sort(Comparator.comparing(TcpConfigVo::isReceive).thenComparing(TcpConfigVo::getSatelliteName));
            });
            providerTcpVoList.sort(Comparator.comparing(ProviderTcpVo::isConnect).thenComparing(ProviderTcpVo::isEnable));
        }
        return CommonResponse.success(providerTcpVoList);
    }

    /**
     * 保存TCP配置
     *
     * @param data
     * @return
     */
    @RequestMapping(value = "/save", method = RequestMethod.POST)
    public CommonResponse<?> saveOrUpdate(@RequestBody ProviderTcpDTO data) {
        boolean isTestMode = ServiceUtil.instance.isTest();
        if (data.isServer()) {
            // 检查端口冲突
            long dbCount = providerTcpService.lambdaQuery()
                    .eq(BProviderTcp::getProviderId, data.getProviderId())
                    .eq(BProviderTcp::getHost, data.getHost())
                    .eq(BProviderTcp::getPort, data.getPort())
                    .eq(BProviderTcp::isTest, isTestMode)
                    .ne(ObjectUtil.isNotEmpty(data.getId()), BProviderTcp::getId, data.getId()).count();
            if (dbCount > 0) {
                return CommonResponse.error("服务端口冲突");
            }
        } else {
            // 检查IP+端口冲突
            long dbCount = providerTcpService.lambdaQuery()
                    .eq(BProviderTcp::getProviderId, data.getProviderId())
                    .eq(BProviderTcp::getHost, data.getHost())
                    .eq(BProviderTcp::getPort, data.getPort())
                    .eq(BProviderTcp::isTest, isTestMode)
                    .ne(ObjectUtil.isNotEmpty(data.getId()), BProviderTcp::getId, data.getId()).count();
            if (dbCount > 0) {
                return CommonResponse.error("客户端口冲突");
            }
        }
        EntityValidateUtil.valid(data.getTcpConfigs());

        BProviderTcp providerTcp = data.tranEty();
        providerTcp.setTest(isTestMode);

        boolean isAdd = ObjectUtil.isEmpty(data.getId());

        tcpConfigService.lambdaUpdate().eq(RTcpConfig::getTcpId, providerTcp.getId()).remove();
        List<RTcpConfig> tcpConfigs = data.tranCfgEty(providerTcp.getId());
        tcpConfigService.saveBatch(tcpConfigs);

        if (isAdd) {
            providerTcpService.save(providerTcp);
            // 如果是新增，直接启动服务
            operation(data.getId(), NettyOperEnum.START);
        } else {
            providerTcpService.updateById(providerTcp);
            // 修改直接渲染过滤卫星白名单
            operation(data.getId(), NettyOperEnum.RETSART);
        }
        return CommonResponse.success();
    }

    /**
     * TCP状态变更接口，用于切换指定TCP的启用状态。
     *
     * @param operateTcpStatusDTO TCP状态变更请求数据传输对象，包含需要变更的TCP信息
     * @return CommonResponse<Object> 返回操作结果的通用响应对象
     */
    @RequestMapping(value = "/operateStatus", method = RequestMethod.POST)
    public CommonResponse<Object> operateStatus(@RequestBody @Valid OperateTcpStatusDTO operateTcpStatusDTO) {
        // 根据请求中的TCP ID查询数据库中的TCP信息
        BProviderTcp dbData = providerTcpService.getById(operateTcpStatusDTO.getTcpId());
        if (ObjectUtil.isNull(dbData)) {
            // 如果数据库中没有找到对应记录，返回错误响应
            return CommonResponse.error("ID错误：" + operateTcpStatusDTO.getTcpId());
        }
        // 记录日志，打印TCP状态切换前后的信息
        log.info("【{}】TCP状态切换 {}==>>{}", operateTcpStatusDTO.getTcpId(), dbData.isEnable(), operateTcpStatusDTO.isEnable());
        // 判断状态是否需要变更
        if (operateTcpStatusDTO.isEnable() != dbData.isEnable()) {
            if (operateTcpStatusDTO.isEnable()) {
                // 如果启用状态变更为启用，启用服务
                operation(dbData.getId(), NettyOperEnum.START);
            } else {
                // 如果状态变更为禁用，停止服务
                operation(dbData.getId(), NettyOperEnum.STOP);
            }
            // 更新数据库中的TCP信息
            providerTcpService.lambdaUpdate().set(BProviderTcp::isEnable, operateTcpStatusDTO.isEnable())
                    .eq(BProviderTcp::getId, operateTcpStatusDTO.getTcpId()).update();
        }
        // 返回成功响应
        return CommonResponse.success();
    }


    /**
     * 删除TCP
     *
     * @param tcpId
     * @return
     */
    @PostMapping(value = "/remove")
    public CommonResponse<Object> remove(@RequestParam Long tcpId) {
        BProviderTcp dbData = providerTcpService.getById(tcpId);
        if (ObjectUtil.isEmpty(dbData)) {
            return CommonResponse.errorID();
        }
        operation(tcpId, NettyOperEnum.STOP);
        providerTcpService.removeById(tcpId);
        return CommonResponse.success();
    }


    private CommonResponse<Object> operation(Long serviceId, NettyOperEnum operEnum) {
        boolean isTestMode = ServiceUtil.instance.isTest();
        BProviderTcp tcpInfo = providerTcpService.lambdaQuery().eq(BProviderTcp::isTest, isTestMode)
                .eq(BProviderTcp::getId, serviceId)
                .eq(BProviderTcp::isEnable, true).one();
        if (ObjectUtil.isNull(tcpInfo)) {
            return CommonResponse.error("服务不存在");
        }
        ProviderTcpTypeEnum typeEnum = tcpInfo.getType();
        switch (typeEnum) {
            case WEBSOCKET:
                WebSocketServer sockServer = WebSocketFactory.getServer(tcpInfo.getId());
                if (NettyOperEnum.START.equals(operEnum)) {
                    if (null == sockServer) {
                        new WebSocketServer(tcpInfo).start();
                    }
                    return CommonResponse.success();
                }
                if (NettyOperEnum.STOP.equals(operEnum)) {
                    if (null != sockServer) {
                        sockServer.close();
                    }
                    return CommonResponse.success();
                }
                if (NettyOperEnum.RETSART.equals(operEnum)) {
                    if (null != sockServer) {
                        sockServer.close();
                    }
                    new WebSocketServer(tcpInfo).start();
                    return CommonResponse.success();
                }
                break;
            case SEND_INSTRUCTION:
                // 先暂停队列
                ServiceUtil.instance.getTelemetryThreadCache().forEach((satelliteInfo, threadInfo) -> {
                    TelemetryReceiveBO receiveBO = threadInfo.getReceiveInfo();
                    if (receiveBO.getProviderTcp().getId().equals(tcpInfo.getId())) {
                        ServiceUtil.instance.getTelemetryPlanService().suspendSendInstructions(receiveBO.getCurrentPlan().getId(), receiveBO.getProvider().getId(), receiveBO.getSatellite());
                    }
                });
                if (tcpInfo.isServer()) {
                    return operationNettyServer(tcpInfo, operEnum);
                } else {
                    return operationNettyClient(tcpInfo, operEnum);
                }
            case RECEIVE_TELEMETRY:
            case RECEIVE_DATA_TRANS:
                if (tcpInfo.isServer()) {
                    return operationNettyServer(tcpInfo, operEnum);
                } else {
                    return operationNettyClient(tcpInfo, operEnum);
                }
        }
        return CommonResponse.success();
    }

    private CommonResponse<Object> operationNettyClient(BProviderTcp tcpInfo, NettyOperEnum operEnum) {
        NettyClient recInfo = NettyClientFactory.getClient(tcpInfo);
        if (NettyOperEnum.START.equals(operEnum)) {
            if (null == recInfo) {
                new NettyClient(tcpInfo).connect();
            }
            return CommonResponse.success();
        }
        if (NettyOperEnum.STOP.equals(operEnum)) {
            if (null != recInfo) {
                recInfo.close();
            }
            return CommonResponse.success();
        }
        if (NettyOperEnum.RETSART.equals(operEnum)) {
            if (null != recInfo) {
                recInfo.close();
            }
            new NettyClient(tcpInfo).connect();
            return CommonResponse.success();
        }
        return CommonResponse.success();
    }


    private CommonResponse<Object> operationNettyServer(BProviderTcp tcpInfo, NettyOperEnum operEnum) {
        NettyServer server = NettyServerFactory.getServer(tcpInfo.getId());
        if (NettyOperEnum.START.equals(operEnum)) {
            if (null == server) {
                start(tcpInfo);
            }
            return CommonResponse.success();
        }
        if (NettyOperEnum.STOP.equals(operEnum)) {
            if (null != server) {
                stop(server);
            }
            return CommonResponse.success();
        }
        if (NettyOperEnum.RETSART.equals(operEnum)) {
            if (null != server) {
                stop(server);
            }
            start(tcpInfo);
            return CommonResponse.success();
        }
        return CommonResponse.success();
    }

    private void start(BProviderTcp tcpInfo) {
        tcpInfo.setTcpConfigs(
                tcpConfigService.lambdaQuery().eq(RTcpConfig::getTcpId, tcpInfo.getId()).list()
        );
        new NettyServer(tcpInfo).start();
    }

    private void stop(NettyServer server) {
        server.close();
    }

    @PostMapping(value = "/sendInstruction")
    public CommonResponse<Boolean> sendInstruction(@RequestBody InstructionTcpSendMessage tcpSendMessage) {
        log.info("sendInstruction===>> {}", tcpSendMessage);
        BProviderTcp tcpInfo = providerTcpService.getProviderTcp(tcpSendMessage.getProviderId(), tcpSendMessage.getSatelliteId(), ProviderTcpTypeEnum.SEND_INSTRUCTION);
        if (ObjectUtil.isEmpty(tcpInfo)) {
            return CommonResponse.errorMsg(tcpSendMessage.errorMsg());
        }
        // 匹配对应的卫星指令发送服务
        NettyClient clientInfo = NettyClientFactory.getClient(tcpInfo);
        // 匹配失败，
        if (ObjectUtil.isEmpty(clientInfo)) {
            return CommonResponse.errorMsg(tcpSendMessage.errorMsg());
        }
        BSatellite satellite = ServiceUtil.instance.getSatelliteService().getEntityBySatelliteId(tcpSendMessage.getSatelliteId());
        return clientInfo.sendInstructions(tcpSendMessage, satellite) ? CommonResponse.success()
                : CommonResponse.error("指令发送失败！");
    }


    @PostMapping(value = "/reconnectServer")
    public CommonResponse<Boolean> reconnectServer(@RequestBody InstructionQueueMessage data) {
        String msgInfo = String.format("指令服务重连 卫星【%s】,供应商【%s】,", data.getSatelliteId(), data.getProviderId());

        BProviderTcp tcpInfo = providerTcpService.getProviderTcp(data.getProviderId(), data.getSatelliteId(), ProviderTcpTypeEnum.SEND_INSTRUCTION);
        // 匹配失败，
        if (null == tcpInfo) {
            log.error("未找到TCP配置 {}", msgInfo);
            return CommonResponse.error("未找到TCP配置");
        }
        // 匹配对应的卫星指令发送服务
        NettyClient clientInfo = NettyClientFactory.getClient(tcpInfo);

        // 匹配失败，
        if (null == clientInfo) {
            log.error("未找到TCP服务{}", msgInfo);
            return CommonResponse.error("未找到TCP服务");
        }
        // 断线重连
        clientInfo.reconnect();
        return CommonResponse.success();
    }

    @PostMapping(value = "/receiveFrame")
    public CommonResponse<Boolean> receiveFrame(@RequestParam("data") String aesData) {
        String data = Sm4Util.decrypt(aesData);
        if (StrUtil.isEmpty(data)) {
            return CommonResponse.error("数据错误");
        }
        TmFrameVo frameVo = JacksonUtil.parseObject(data, TmFrameVo.class);
        BSatellite satellite = satelliteService.getById(frameVo.getSatelliteId());
        if (ObjectUtils.isEmpty(satellite)) {
            return CommonResponse.error("卫星ID错误");
        }
        log.info("收到供应商【{}】 遥测#{}", frameVo.getProviderId(), frameVo.getFrame());
        TelemetryReceiveHandler receiveHandler = NettyHandlerFactory.getClient(frameVo.getProviderId(), frameVo.getSatelliteId(), ProviderTcpTypeEnum.RECEIVE_TELEMETRY);
        if (ObjectUtil.isNull(receiveHandler)) {
            log.error("遥测未匹配到解析器");
            return CommonResponse.error("遥测未匹配到解析器");
        }

        receiveHandler.channelRead0(null, new NettyMessage(InformationTypeEnum.TELEMETRY, frameVo.getSrcMark(), frameVo.getFrame(), satellite));
        return CommonResponse.success();
    }


    @PostMapping(value = "/receiveTempFrame")
    public CommonResponse<Boolean> receiveTempFrame(@RequestBody @Valid TempSatelliteFrameData satelliteFrameData) {
        log.info("接收到临时测试数据 {} ", satelliteFrameData);

        BSatellite satellite = satelliteService.getById(satelliteFrameData.getSatelliteId());
        if (ObjectUtils.isEmpty(satellite)) {
            return CommonResponse.error("卫星ID错误");
        }
        try{
            TelemetryReceiveHandler receiveHandler = NettyHandlerFactory.getClient(SatSystemGlobalConstant.TEMP_FRAME_PRO_ID, satelliteFrameData.getSatelliteId(), ProviderTcpTypeEnum.RECEIVE_TELEMETRY);
            if (ObjectUtil.isNull(receiveHandler)) {
                BProviderTcp providerTcp = providerTcpService.lambdaQuery().eq(BProviderTcp::getType, ProviderTcpTypeEnum.RECEIVE_TELEMETRY)
                        .eq(BProviderTcp::getProviderId, SatSystemGlobalConstant.TEMP_FRAME_PRO_ID)
                        .eq(BProviderTcp::isServer, Boolean.TRUE)
                        .one();
                providerTcp.setTcpConfigs(
                        tcpConfigService.lambdaQuery().eq(RTcpConfig::getTcpId, providerTcp.getId()).list()
                );
                providerTcp.setProvider(providerService.getById(providerTcp.getProviderId()));
                receiveHandler = new TelemetryReceiveHandler(providerTcp);
                NettyHandlerFactory.putClient(providerTcp, ProviderTcpTypeEnum.RECEIVE_TELEMETRY,receiveHandler);
            }
            receiveHandler.channelRead0(null, new NettyMessage(InformationTypeEnum.TELEMETRY, "00", satelliteFrameData.getFrameData(), satellite));
        }catch (Exception e){
            log.error("11111111111",e);
        }
        return CommonResponse.success();
    }

}
