package com.panamamatrix.benchmark;

import com.panamamatrix.config.PanamaProperties;
import com.panamamatrix.memory.OffHeapMemoryGuard;
import com.panamamatrix.pricing.BatchPricingOutput;
import com.panamamatrix.pricing.ExecutionMode;
import com.panamamatrix.pricing.HeapBlackScholesEngine;
import com.panamamatrix.pricing.OffHeapBlackScholesEngine;
import com.panamamatrix.pricing.OptionContract;
import com.panamamatrix.pricing.OptionType;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * JMH benchmark comparing JVM heap ({@link HeapBlackScholesEngine}) against
 * Java 21 FFM off-heap ({@link OffHeapBlackScholesEngine}) across batch sizes.
 *
 * <p>Run from PowerShell:
 * <pre>{@code
 * mvn dependency:build-classpath "-Dmdep.outputFile=target/jmh-cp.txt" "-DincludeScope=test"
 * $cp = "target/classes;target/test-classes;" + (Get-Content "target/jmh-cp.txt" -Raw).Trim()
 * & "$env:JAVA_HOME\bin\java.exe" --enable-preview --enable-native-access=ALL-UNNAMED -cp $cp com.panamamatrix.benchmark.PricingEngineBenchmark
 * }</pre>
 */
@State(Scope.Benchmark)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1, jvmArgsAppend = {"--enable-preview", "--enable-native-access=ALL-UNNAMED"})
public class PricingEngineBenchmark {

    @Param({"100", "1000", "10000", "50000"})
    public int batchSize;

    private List<OptionContract> contracts;
    private HeapBlackScholesEngine heapEngine;
    private OffHeapBlackScholesEngine offHeapEngine;

    @Setup(Level.Trial)
    public void setUp() {
        PanamaProperties properties = new PanamaProperties(
                250_000,
                10_000,
                256L * 1024L * 1024L,
                false,
                ""
        );
        OffHeapMemoryGuard guard = new OffHeapMemoryGuard(properties);
        this.heapEngine = new HeapBlackScholesEngine();
        this.offHeapEngine = new OffHeapBlackScholesEngine(properties, guard);
        this.contracts = generateContracts(batchSize, 42L);
    }

    @Benchmark
    public void heapBatch(Blackhole bh) {
        BatchPricingOutput output = heapEngine.priceBatch(contracts, ExecutionMode.CONFINED);
        bh.consume(output);
    }

    @Benchmark
    public void offHeapConfinedBatch(Blackhole bh) {
        BatchPricingOutput output = offHeapEngine.priceBatch(contracts, ExecutionMode.CONFINED);
        bh.consume(output);
    }

    @Benchmark
    public void offHeapSharedParallelBatch(Blackhole bh) {
        BatchPricingOutput output = offHeapEngine.priceBatch(contracts, ExecutionMode.SHARED_PARALLEL);
        bh.consume(output);
    }

    private static List<OptionContract> generateContracts(int count, long seed) {
        Random random = new Random(seed);
        List<OptionContract> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            OptionType type = random.nextBoolean() ? OptionType.CALL : OptionType.PUT;
            double spot = 50.0 + random.nextDouble() * 150.0;
            double strike = 50.0 + random.nextDouble() * 150.0;
            double maturity = 0.05 + random.nextDouble() * 2.95;
            double rate = 0.01 + random.nextDouble() * 0.09;
            double volatility = 0.10 + random.nextDouble() * 0.50;
            double dividend = random.nextDouble() * 0.03;
            list.add(new OptionContract(type, spot, strike, maturity, rate, volatility, dividend));
        }
        return list;
    }

    public static void main(String[] args) throws RunnerException {
        printEnvironmentInfo();

        Options options = new OptionsBuilder()
                .include(PricingEngineBenchmark.class.getSimpleName())
                .addProfiler(GCProfiler.class)
                .resultFormat(ResultFormatType.JSON)
                .result("docs/jmh-results.json")
                .build();

        new Runner(options).run();
    }

    private static void printEnvironmentInfo() {
        Runtime rt = Runtime.getRuntime();
        System.out.println("=== PanamaMatrix Benchmark Environment ===");
        System.out.println("OS:                 " + System.getProperty("os.name")
                + " " + System.getProperty("os.version")
                + " (" + System.getProperty("os.arch") + ")");
        System.out.println("Logical CPU Cores:  " + rt.availableProcessors());
        System.out.println("Java Version:       " + System.getProperty("java.version"));
        System.out.println("JVM Name/Version:   " + System.getProperty("java.vm.name")
                + " " + System.getProperty("java.vm.version"));
        System.out.println("JVM Max Heap (MB):  " + (rt.maxMemory() / (1024 * 1024)));
        System.out.println("==========================================");
    }
}
