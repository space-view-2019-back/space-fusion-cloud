package com.sf.basic.lifecycle;


import com.sf.basic.thread.WorkUserSync;
import com.sf.basic.thread.DingRoleSync;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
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
//        dingRoleSync();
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
//        VirtualThreadExecutorSingleton.getInstance().execute(new WorkUserSync());
    }

    /**
     * 钉钉角色组同步
     */
    @Scheduled(cron = "0 0 09 * * ?")
    public void dingRoleSync() {
//        VirtualThreadExecutorSingleton.getInstance().execute(new DingRoleSync());
    }

}
