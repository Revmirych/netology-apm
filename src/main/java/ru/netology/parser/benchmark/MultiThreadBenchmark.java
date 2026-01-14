package ru.netology.parser.benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

/**
 * JMH бенчмарк для сравнения производительности многопоточных решений
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class MultiThreadBenchmark {

    private List<Integer> data;
    private ExecutorService executorService;

    @Setup
    public void setup() {
        // Генерируем тестовые данные
        data = new ArrayList<>();
        Random random = new Random(42); // Фиксированный seed для воспроизводимости
        for (int i = 0; i < 100000; i++) {
            data.add(random.nextInt(1000));
        }

        // Инициализируем пул потоков
        executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    }

    @TearDown
    public void tearDown() {
        executorService.shutdown();
    }

    /**
     * Бенчмарк для последовательной обработки данных
     */
    @Benchmark
    public long benchmarkSequentialProcessing() {
        return data.stream()
                .filter(value -> value % 2 == 0)
                .mapToLong(Integer::longValue)
                .sum();
    }

    /**
     * Бенчмарк для параллельной обработки данных с помощью parallelStream
     */
    @Benchmark
    public long benchmarkParallelStream() {
        return data.parallelStream()
                .filter(value -> value % 2 == 0)
                .mapToLong(Integer::longValue)
                .sum();
    }

    /**
     * Бенчмарк для обработки с использованием ForkJoinPool
     */
    @Benchmark
    public long benchmarkForkJoinPool() {
        ForkJoinPool forkJoinPool = new ForkJoinPool(Runtime.getRuntime().availableProcessors());
        try {
            return forkJoinPool.submit(() ->
                data.parallelStream()
                    .filter(value -> value % 2 == 0)
                    .mapToLong(Integer::longValue)
                    .sum()
            ).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        } finally {
            forkJoinPool.shutdown();
        }
    }

    /**
     * Бенчмарк для обработки с использованием ExecutorService
     */
    @Benchmark
    public long benchmarkExecutorService() throws InterruptedException, ExecutionException {
        int processors = Runtime.getRuntime().availableProcessors();
        int chunkSize = data.size() / processors;
        List<Future<Long>> futures = new ArrayList<>();

        for (int i = 0; i < processors; i++) {
            int startIndex = i * chunkSize;
            int endIndex = (i == processors - 1) ? data.size() : (startIndex + chunkSize);
            List<Integer> subList = data.subList(startIndex, endIndex);

            Future<Long> future = executorService.submit(() ->
                subList.stream()
                    .filter(value -> value % 2 == 0)
                    .mapToLong(Integer::longValue)
                    .sum()
            );
            futures.add(future);
        }

        long totalSum = 0;
        for (Future<Long> future : futures) {
            totalSum += future.get();
        }

        return totalSum;
    }

    /**
     * Бенчмарк для обработки с использованием CompletableFuture
     */
    @Benchmark
    public long benchmarkCompletableFuture() throws ExecutionException, InterruptedException {
        int processors = Runtime.getRuntime().availableProcessors();
        int chunkSize = data.size() / processors;
        List<CompletableFuture<Long>> completableFutures = new ArrayList<>();

        for (int i = 0; i < processors; i++) {
            int startIndex = i * chunkSize;
            int endIndex = (i == processors - 1) ? data.size() : (startIndex + chunkSize);
            List<Integer> subList = data.subList(startIndex, endIndex);

            CompletableFuture<Long> future = CompletableFuture.supplyAsync(() ->
                subList.stream()
                    .filter(value -> value % 2 == 0)
                    .mapToLong(Integer::longValue)
                    .sum()
            , executorService);
            completableFutures.add(future);
        }

        return CompletableFuture.allOf(completableFutures.toArray(new CompletableFuture[0]))
                .thenApply(v -> completableFutures.stream()
                        .mapToLong(f -> {
                            try {
                                return f.get();
                            } catch (InterruptedException | ExecutionException e) {
                                throw new RuntimeException(e);
                            }
                        })
                        .sum())
                .get();
    }

    /**
     * Бенчмарк для обработки с использованием CountDownLatch
     */
    @Benchmark
    public long benchmarkCountDownLatch() throws InterruptedException {
        int processors = Runtime.getRuntime().availableProcessors();
        int chunkSize = data.size() / processors;
        AtomicLong totalSum = new AtomicLong(0);
        CountDownLatch latch = new CountDownLatch(processors);

        for (int i = 0; i < processors; i++) {
            int startIndex = i * chunkSize;
            int endIndex = (i == processors - 1) ? data.size() : (startIndex + chunkSize);
            List<Integer> subList = data.subList(startIndex, endIndex);

            executorService.submit(() -> {
                long partialSum = subList.stream()
                        .filter(value -> value % 2 == 0)
                        .mapToLong(Integer::longValue)
                        .sum();
                totalSum.addAndGet(partialSum);
                latch.countDown();
            });
        }

        latch.await();
        return totalSum.get();
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(MultiThreadBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
