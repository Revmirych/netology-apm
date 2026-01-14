package ru.netology.parser.benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

/**
 * JMH бенчмарк для различных алгоритмов обработки данных
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class AlgorithmBenchmark {

    private int[] array;
    private List<Integer> list;
    private Set<Integer> set;
    private Map<Integer, String> map;

    @Setup
    public void setup() {
        // Инициализация массива для сортировки
        array = new int[10000];
        Random random = new Random(42);
        for (int i = 0; i < array.length; i++) {
            array[i] = random.nextInt(10000);
        }

        // Инициализация коллекций
        list = new ArrayList<>();
        set = new HashSet<>();
        map = new HashMap<>();
        for (int i = 0; i < 10000; i++) {
            int value = random.nextInt(10000);
            list.add(value);
            set.add(value);
            map.put(value, "Value_" + value);
        }
    }

    /**
     * Бенчмарк для пузырьковой сортировки
     */
    @Benchmark
    public int[] benchmarkBubbleSort() {
        int[] arr = Arrays.copyOf(array, array.length);
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                if (arr[j] > arr[j + 1]) {
                    // swap arr[j+1] and arr[j]
                    int temp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = temp;
                }
            }
        }
        return arr;
    }

    /**
     * Бенчмарк для быстрой сортировки (Arrays.sort)
     */
    @Benchmark
    public int[] benchmarkQuickSort() {
        int[] arr = Arrays.copyOf(array, array.length);
        Arrays.sort(arr);
        return arr;
    }

    /**
     * Бенчмарк для сортировки слиянием (Collections.sort для List)
     */
    @Benchmark
    public List<Integer> benchmarkMergeSort() {
        List<Integer> sortedList = new ArrayList<>(list);
        Collections.sort(sortedList);
        return sortedList;
    }

    /**
     * Бенчмарк для линейного поиска в массиве
     */
    @Benchmark
    public boolean benchmarkLinearSearch() {
        int target = 5000;
        for (int value : array) {
            if (value == target) {
                return true;
            }
        }
        return false;
    }

    /**
     * Бенчмарк для бинарного поиска (после сортировки)
     */
    @Benchmark
    public int benchmarkBinarySearch() {
        int[] sortedArray = Arrays.copyOf(array, array.length);
        Arrays.sort(sortedArray);
        return Arrays.binarySearch(sortedArray, 5000);
    }

    /**
     * Бенчмарк для поиска в HashSet
     */
    @Benchmark
    public boolean benchmarkHashSetSearch() {
        return set.contains(5000);
    }

    /**
     * Бенчмарк для поиска в HashMap
     */
    @Benchmark
    public String benchmarkHashMapSearch() {
        return map.get(5000);
    }

    /**
     * Бенчмарк для поиска в списке с использованием стримов
     */
    @Benchmark
    public Optional<Integer> benchmarkStreamSearch() {
        return list.stream()
                .filter(x -> x.equals(5000))
                .findFirst();
    }

    /**
     * Бенчмарк для фильтрации с использованием стримов
     */
    @Benchmark
    public List<Integer> benchmarkStreamFilter() {
        return list.stream()
                .filter(x -> x > 5000)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Бенчмарк для фильтрации с использованием цикла for
     */
    @Benchmark
    public List<Integer> benchmarkForLoopFilter() {
        List<Integer> result = new ArrayList<>();
        for (Integer value : list) {
            if (value > 5000) {
                result.add(value);
            }
        }
        return result;
    }

    /**
     * Бенчмарк для поиска максимального элемента в массиве
     */
    @Benchmark
    public int benchmarkFindMaxInArray() {
        int max = array[0];
        for (int i = 1; i < array.length; i++) {
            if (array[i] > max) {
                max = array[i];
            }
        }
        return max;
    }

    /**
     * Бенчмарк для поиска максимального элемента с использованием стримов
     */
    @Benchmark
    public OptionalInt benchmarkFindMaxWithStream() {
        return Arrays.stream(array).max();
    }

    /**
     * Бенчмарк для вычисления суммы элементов массива
     */
    @Benchmark
    public long benchmarkSumArray() {
        long sum = 0;
        for (int value : array) {
            sum += value;
        }
        return sum;
    }

    /**
     * Бенчмарк для вычисления суммы элементов с использованием стримов
     */
    @Benchmark
    public long benchmarkSumWithStream() {
        return Arrays.stream(array).mapToLong(x -> x).sum();
    }

    /**
     * Бенчмарк для генерации случайных чисел с использованием ThreadLocalRandom
     */
    @Benchmark
    public int[] benchmarkRandomGenerationThreadLocalRandom() {
        int[] randomNumbers = new int[1000];
        for (int i = 0; i < randomNumbers.length; i++) {
            randomNumbers[i] = ThreadLocalRandom.current().nextInt(100);
        }
        return randomNumbers;
    }

    /**
     * Бенчмарк для генерации случайных чисел с использованием Random
     */
    @Benchmark
    public int[] benchmarkRandomGenerationRandom() {
        int[] randomNumbers = new int[1000];
        Random random = new Random();
        for (int i = 0; i < randomNumbers.length; i++) {
            randomNumbers[i] = random.nextInt(10000);
        }
        return randomNumbers;
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(AlgorithmBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
