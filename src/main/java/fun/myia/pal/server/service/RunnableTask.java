package fun.myia.pal.server.service;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;
import org.redisson.api.annotation.RInject;
import org.springframework.beans.factory.annotation.Autowired;

@Slf4j
public class RunnableTask implements Runnable {

    @RInject
    private RedissonClient redissonClient;
    @Autowired
    DifyLLM llm;

    private long param;

    public RunnableTask() {
    }

    public RunnableTask(long param) {
        this.param = param;
    }

    @Override
    public void run() {
        RAtomicLong atomic = redissonClient.getAtomicLong("myAtomic");
        atomic.addAndGet(param);
        log.info("执行分布式任务，参数: {}, 当前值: {}", param, atomic.get());
    }

}