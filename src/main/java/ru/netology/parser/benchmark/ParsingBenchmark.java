package ru.netology.parser.benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

/**
 * JMH бенчмарк для сравнения производительности различных методов обработки данных
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class ParsingBenchmark {

    private List<Integer> data;

    @Setup
    public void setup() {
        // Генерируем тестовые данные
        data = new ArrayList<>();
        Random random = new Random(42); // Фиксированный seed для воспроизводимости
        for (int i = 0; i < 10000; i++) {
            data.add(random.nextInt(1000));
        }
    }

    /**
     * Бенчмарк для традиционного цикла for
     */
    @Benchmark
    public long benchmarkForLoop() {
        long sum = 0;
        for (int i = 0; i < data.size(); i++) {
            int value = data.get(i);
            if (value % 2 == 0) {
                sum += value;
            }
        }
        return sum;
    }

    /**
     * Бенчмарк для Stream API
     */
    @Benchmark
    public long benchmarkStream() {
        return data.stream()
                .filter(value -> value % 2 == 0)
                .mapToLong(Integer::longValue)
                .sum();
    }

    /**
     * Бенчмарк для parallelStream
     */
    @Benchmark
    public long benchmarkParallelStream() {
        return data.parallelStream()
                .filter(value -> value % 2 == 0)
                .mapToLong(Integer::longValue)
                .sum();
    }

    /**
     * Бенчмарк для for-each цикла
     */
    @Benchmark
    public long benchmarkForEach() {
        long sum = 0;
        for (Integer value : data) {
            if (value % 2 == 0) {
                sum += value;
            }
        }
        return sum;
    }

    /**
     * Бенчмарк для IntStream
     */
    @Benchmark
    public long benchmarkIntStream() {
        return IntStream.range(0, data.size())
                .map(i -> data.get(i))
                .filter(value -> value % 2 == 0)
                .sum();
    }

    /**
     * Бенчмарк для многопоточного выполнения с использованием ForkJoinPool
     */
    @Benchmark
    public long benchmarkCustomThreadPool() {
        int processors = Runtime.getRuntime().availableProcessors();
        ForkJoinPool forkJoinPool = new ForkJoinPool(processors);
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

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(ParsingBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
