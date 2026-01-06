package com.ht.cloud.netty.handler;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorDataVO;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.JacksonUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AsciiStringHandler extends SimpleChannelInboundHandler<String> {

    @Override
    public void channelActive(ChannelHandlerContext ctx) {

    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) {
        log.info("msg {} ",msg);
        String jsonData = msg.trim();
        VehicleSensorDataVO vehicleSensorDataVO = JacksonUtil.parseObject(jsonData, VehicleSensorDataVO.class);
        if(ObjectUtil.isNotNull(vehicleSensorDataVO)){
            BVehicleSensorData vehicleSensorData =  vehicleSensorDataVO.transData();
            BVehicle vehicle =  ServiceUtil.instance.getVehicleDataMap().get(vehicleSensorData.getCarName());
            if(ObjectUtil.isNull(vehicle)){
                log.error("未知车辆信息 {}",vehicleSensorData.getCarName());
                return;
            }
            vehicleSensorData.setCarId(vehicle.getId());
            vehicleSensorData.setVehicleTrainId(vehicle.getVehicleTrainId());
            vehicle.setLastUpdatedAt(vehicleSensorData.getCreatedAt());
            vehicle.setLastSensorDataId(vehicleSensorData.getId());

            vehicle.setPaused(vehicleSensorData.getLatitude().equals(vehicle.getLastVehicleSensorData().getLatitude()) && vehicleSensorData.getLongitude().equals(vehicle.getLastVehicleSensorData().getLongitude()));
            vehicle.setLastVehicleSensorData(vehicleSensorData);
            ServiceUtil.instance.getVehicleService().updateVehicleTrain(vehicle);
            ServiceUtil.instance.getVehicleSensorDataService().save(vehicleSensorData);
            ServiceUtil.instance.getVehicleService().updateById(vehicle);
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
