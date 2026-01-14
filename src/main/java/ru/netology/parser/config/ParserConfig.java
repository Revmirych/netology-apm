package ru.netology.parser.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.concurrent.*;

@Configuration
@EnableScheduling
public class ParserConfig {

    @Bean(name = "parserExecutorService")
    public ExecutorService parserExecutorService() {
        int corePoolSize = Runtime.getRuntime().availableProcessors();
        int maxPoolSize = corePoolSize * 2;
        
        return new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(1000),
                new ThreadFactory() {
                    private int threadNumber = 1;
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread thread = new Thread(r, "parser-thread-" + threadNumber++);
                        thread.setDaemon(false);
                        return thread;
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    @Bean(name = "scheduledExecutorService")
    public ScheduledExecutorService scheduledExecutorService() {
        return Executors.newScheduledThreadPool(2, r -> {
            Thread thread = new Thread(r, "scheduled-parser-thread");
            thread.setDaemon(false);
            return thread;
        });
    }
}

