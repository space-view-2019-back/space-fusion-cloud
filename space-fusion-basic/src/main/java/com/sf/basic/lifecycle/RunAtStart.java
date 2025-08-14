package com.sf.basic.lifecycle;


import com.sf.basic.thread.WorkUserMonitor;
import com.sf.basic.thread.WorkUserSync;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.ResourceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {


    @Override
    public void run(ApplicationArguments args) {
//         workUserSync();
    }

    /**
     * 离职人员监测
     */
    @Scheduled(cron = "0 30 08 * * ?")
    public void validDepartUser() {
        // VirtualThreadExecutorSingleton.getInstance().execute(new DepartureMonitor());
    }

    @Scheduled(cron = "0 30 09 * * ?")
    public void workUserSync() {
        VirtualThreadExecutorSingleton.getInstance().execute(new WorkUserSync());
    }

}
