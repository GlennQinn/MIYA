package fun.myia.pal.server.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.CronSchedule;
import org.redisson.api.RScheduledExecutorService;
import org.redisson.api.RScheduledFuture;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


@Slf4j
@Service
public class ScheduledService {

    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private DifyLLM llm;
    @Autowired


    @Value("${custom.llm.dify.rate.apiKey:app-zBpimZQ8vtVVkWdPFUtmMn8s}")
    private String difyApiKey;

    private static final String EXECUTOR_NAME = "distributed-executor";
    private static final String TASK_NAME = "daily-task";

    @PostConstruct
    public void init() {
        RScheduledExecutorService executor = redissonClient.getExecutorService(EXECUTOR_NAME);

        // 凌晨2点
        DailyTask task = new DailyTask();
        task.setDifyApiKey(difyApiKey);
//        executor.schedule(new Runnable() {
//            @Override
//            public void run() {
//                log.info("执行分布式定时任务...");
//            }
//        }, CronSchedule.dailyAtHourAndMinute(2, 0));


//        executor.schedule(new RunnableTask(), CronSchedule.dailyAtHourAndMinute(2, 0));
        executor.schedule(new RunnableTask(), CronSchedule.of("0/10 * * * * ?"));
    }

}
