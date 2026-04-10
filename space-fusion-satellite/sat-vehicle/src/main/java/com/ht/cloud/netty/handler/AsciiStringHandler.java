package com.ht.cloud.netty.handler;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorDataVO;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.StrUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;
import com.sf.core.utils.JacksonUtil;

import java.time.LocalDateTime;

@Slf4j
public class AsciiStringHandler extends SimpleChannelInboundHandler<String> {

    @Override
    public void channelActive(ChannelHandlerContext ctx) {

    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) {
        log.info("msg {} ",msg);
        String jsonData = msg.trim();
        String[] parts = jsonData.split("(?=\\{\"id\":)");
        for (String part : parts) {
            // split 可能会在开头产生一个空字符串（如果字符串正好以分隔符开头），需要过滤掉
            if(!StrUtil.isBlank(part)) {
                VehicleSensorDataVO vehicleSensorDataVO = JacksonUtil.parseObject(part, VehicleSensorDataVO.class);
                if(ObjectUtil.isNotNull(vehicleSensorDataVO)){
                    BVehicleSensorData vehicleSensorData = null;
                    try{
                        vehicleSensorData =  vehicleSensorDataVO.transData();
                    } catch (Exception e) {
                        return;
                    }
                    BVehicle vehicle =  ServiceUtil.instance.getVehicleDataMap().get(vehicleSensorData.getCarName());
                    if(ObjectUtil.isNull(vehicle)){
                        log.error("未知车辆信息 {}",vehicleSensorData.getCarName());
                        return;
                    }
                    vehicleSensorData.setCarId(vehicle.getId());
                    vehicleSensorData.setVehicleTrainId(vehicle.getVehicleTrainId());

                    ServiceUtil.instance.getVehicleSensorDataService().save(vehicleSensorData);
                    ServiceUtil.instance.getVehicleService().lambdaUpdate()
                            .eq(BVehicle::getId,vehicle.getId())
                            .set(BVehicle::getLastSensorDataId,vehicleSensorData.getId())
                            .set(BVehicle::getLastUpdatedAt, LocalDateTime.now())
                            .update();
                }
            }
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        System.err.println("Exception: " + cause.getMessage());
        ctx.close();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        System.out.println("Client disconnected: " + ctx.channel().remoteAddress());
    }


}
