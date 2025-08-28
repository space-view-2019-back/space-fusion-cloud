package com.ht.cloud.service.feign;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月26日
 */
@FeignClient("sat-customized-23")
public interface SatCustomized23FeignService {

    @PostMapping("/ftpFile/scan")
    public void ftpFileScan();
}
