package com.wfms.controller;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.dto.DateCycle;
import com.wfms.dto.WageDate;
import com.wfms.entity.BDate;
import com.wfms.enums.HolidayType;
import com.wfms.service.IBDateService;
import com.sf.core.service.IRedisService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/date")
@Api(tags = "日期计算接口")
@SatPermission(apiDesc = "日期计算接口", satellite = false)
public class DateController {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBDateService dateService;

    /**
     * 周期计算
     */
    @PostMapping("/calcCycle")
    @ApiOperation(value = "周期计算")
    @SatPermission(apiDesc = "周期计算", satellite = false)
    public CommonResponse<LocalDateTime> calcCycle(@Valid @RequestBody DateCycle dateCycle) {
//        LocalDateTime endDate =  dateCycle.getStartDate().plusHours(dateCycle.getAddHour()),startDate = dateCycle.getStartDate();
//        int betweenDay =  endDate.getDayOfYear() - startDate.getDayOfYear();
//        List<Object> cacheTimeList = new ArrayList<>();
//        //相差多天，取多天+14天的数据（避免长假期）
//        for (int index = 1; index < betweenDay+15; index++) {
//            cacheTimeList.add(LocalDateTimeUtil.format(startDate.plusDays(index), DatePattern.NORM_DATE_PATTERN));
//        }
//        List<Object> cacheObjectList = redisService.hGetBatch(RedisGlobalConstant.HASH_WFMS_VACATION_DATE ,cacheTimeList);
//        //先判断是否有跨天的情况,没有跨天的情况，直接返回
//        if(betweenDay < 1){
//             return CommonResponse.success(endDate);
//        }
//        LocalDateTime retDate = endDate;
//        //遍历取值时间，节假日及假期+1
//        AtomicInteger endDay = new AtomicInteger(betweenDay),startIndex = new AtomicInteger(0);
//        while(endDay.get() > 0){
//            int index = startIndex.getAndIncrement();
//            BDate bDate = JacksonUtil.parseObject(cacheObjectList.get(index).toString(),BDate.class) ;
//            if(!bDate.getDayCode()){
//                retDate = retDate.plusDays(1);
//            }else{
//                endDay.decrementAndGet();
//            }
//        }
        return CommonResponse.success();
    }


    @PostMapping("/getUnWageList")
    @ApiOperation(value = "根据时间断的节假日信息")
    @SatPermission(apiDesc = "根据时间断的节假日信息", satellite = false)
    public CommonResponse<Map<String, HolidayType>> calcCycle(@Valid @RequestBody WageDate wageDate) {
        return CommonResponse.success(dateService.lambdaQuery().between(BDate::getDate, wageDate.getStartDate(), wageDate.getEndDate())
                .in(BDate::getDayCode, Arrays.asList(HolidayType.HOLIDAY, HolidayType.WEEK_END)).orderByAsc(BDate::getDate).list().stream().collect(Collectors.toMap(e -> LocalDateTimeUtil.format(e.getDate(), DatePattern.NORM_DATE_PATTERN), e -> e.getDayCode())));
    }

}
