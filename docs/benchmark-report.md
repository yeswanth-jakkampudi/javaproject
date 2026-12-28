# PanamaMatrix Performance Benchmark Report

> **Actual Measured Results:** All numbers below were captured on the user's machine using **JMH 1.37** with `GCProfiler` on **Java 21.0.8**. Raw JSON output is saved at [jmh-results.json](jmh-results.json).

## 1. Benchmark Scope
Compares three Black-Scholes-Merton batch pricing implementations in PanamaMatrix:

1. **`heapBatch`** — `HeapBlackScholesEngine` (standard JVM heap objects, sequential loop).
2. **`offHeapConfinedBatch`** — `OffHeapBlackScholesEngine` with `ExecutionMode.CONFINED` (`Arena.ofConfined()`, sequential SoA off-heap segments).
3. **`offHeapSharedParallelBatch`** — `OffHeapBlackScholesEngine` with `ExecutionMode.SHARED_PARALLEL` (`Arena.ofShared()`, parallel stream across disjoint indices).

- **Batch sizes (`@Param`):** `100`, `1,000`, `10,000`, `50,000`
- **Deterministic input:** Seeded `Random(42L)` generating synthetic Call/Put contracts with realistic `S`, `K`, `T`, `r`, `sigma`, and `q`.
- **JMH Settings:**
  - Modes: `AverageTime` (`ms/op`) and `Throughput` (`ops/ms`)
  - Warm-up: `3` iterations × `1 s`
  - Measurement: `5` iterations × `1 s`
  - Forks: `1` with `--enable-preview --enable-native-access=ALL-UNNAMED`
  - Profiler: `GCProfiler` (measures JVM heap allocation rate `gc.alloc.rate.norm` in bytes/op)
  - Total benchmark run time: `00:03:50`

## 2. How to Reproduce
```powershell
mvn dependency:build-classpath "-Dmdep.outputFile=target/jmh-cp.txt" "-DincludeScope=test"
$cp = "target/classes;target/test-classes;" + (Get-Content "target/jmh-cp.txt" -Raw).Trim()
& "$env:JAVA_HOME\bin\java.exe" --enable-preview --enable-native-access=ALL-UNNAMED -cp $cp com.panamamatrix.benchmark.PricingEngineBenchmark
```

## 3. Hardware & JVM Configuration
| Field | Value |
| :--- | :--- |
| Logical CPU Cores | `8` |
| OS Name & Version | `Windows 11 10.0 (amd64)` |
| Java Version | `21.0.8` |
| JVM Name / Version | `OpenJDK 64-Bit Server VM 21.0.8+1-b1038.68` |
| JVM Max Heap (MB) | `4032` |
| JVM Flags | `--enable-preview --enable-native-access=ALL-UNNAMED` |
| Blackhole Mode | `compiler` (auto-detected) |

## 4. Measured Results

### 4.1 Average Execution Time (`avgt`, `ms/op` — lower is better)
| Batch Size | `heapBatch` (ms/op) | `offHeapConfinedBatch` (ms/op) | `offHeapSharedParallelBatch` (ms/op) |
| ---: | ---: | ---: | ---: |
| 100 | **0.038 ± 0.012** | 0.062 ± 0.032 | 0.205 ± 0.118 |
| 1,000 | **0.374 ± 0.168** | 0.959 ± 0.782 | 0.557 ± 0.226 |
| 10,000 | **4.491 ± 1.070** | 9.391 ± 4.609 | 5.494 ± 3.341 |
| 50,000 | 33.148 ± 10.476 | 66.911 ± 39.260 | **33.100 ± 27.338** |

### 4.2 Throughput (`thrpt`, `ops/ms` — higher is better)
| Batch Size | `heapBatch` (ops/ms) | `offHeapConfinedBatch` (ops/ms) | `offHeapSharedParallelBatch` (ops/ms) |
| ---: | ---: | ---: | ---: |
| 100 | **28.805 ± 5.416** | 18.998 ± 7.681 | 7.147 ± 2.865 |
| 1,000 | 2.348 ± 0.852 | 1.685 ± 0.703 | **2.603 ± 1.051** |
| 10,000 | 0.200 ± 0.064 | 0.159 ± 0.079 | **0.513 ± 0.158** |
| 50,000 | 0.044 ± 0.010 | 0.029 ± 0.010 | **0.057 ± 0.009** |

### 4.3 Normalized JVM Heap Allocation (`gc.alloc.rate.norm`, `B/op` — lower is better)
Measured during `avgt` mode:

| Batch Size | `heapBatch` (B/op) | `offHeapConfinedBatch` (B/op) | `offHeapSharedParallelBatch` (B/op) | Off-Heap Reserved (B/op) |
| ---: | ---: | ---: | ---: | ---: |
| 100 | **5,336** | 12,240 | 18,985 | 8,000 |
| 1,000 | **52,139** | 109,623 | 112,079 | 80,000 |
| 10,000 | **520,167** | 1,082,267 | 1,084,593 | 800,000 |
| 50,000 | **2,600,359** | 7,402,785 | 5,405,028 | 4,000,000 |

### 4.4 GC Count & Time (Sum Across 5 Measurement Iterations)
Measured during `thrpt` mode:

| Batch Size | `heapBatch` (count / ms) | `offHeapConfinedBatch` (count / ms) | `offHeapSharedParallelBatch` (count / ms) |
| ---: | ---: | ---: | ---: |
| 100 | 5 / 4 ms | 8 / 8 ms | 4 / 5 ms |
| 1,000 | 4 / 4 ms | 6 / 5 ms | 10 / 10 ms |
| 10,000 | 3 / 3 ms | 5 / 5 ms | 25 / 19 ms |
| 50,000 | 4 / 9 ms | 7 / 12 ms | 10 / 21 ms |

## 5. Analysis: Why Did These Differences Happen?
1. **`heapBatch` beat `offHeapConfinedBatch` at every batch size (~1.6×–2.6× faster, ~2.1×–2.8× less heap allocation).**
   - Even though inputs/outputs were stored in off-heap `MemorySegment`s, `OffHeapBlackScholesEngine` currently pays **three extra costs on every single batch call**:
     1. Allocates a fresh `Arena` and 10 `MemorySegment` wrappers per call.
     2. Copies every `OptionContract` field into off-heap memory, reads it back per element through `OffHeapMemoryManager`'s safety guards (`ensureOpen()`, `scope().isAlive()`, bounds check), and copies results back out into a `List<PricingOutput>`.
     3. Still allocates a `PricingOutput` object inside `BlackScholesMath.price(...)` for every contract (plus `List.copyOf(...)` in `BatchPricingOutput`).
   - Those extra allocations and wrapper calls explain why `offHeapConfinedBatch` allocated **~108 B/contract** on the heap vs **~52 B/contract** for `heapBatch` (and ~148 B/contract at 50k).
2. **`offHeapSharedParallelBatch` achieved the highest throughput for batches ≥ 1,000 contracts.**
   - At `batchSize = 100`, thread coordination overhead made it **4× slower** than `heapBatch` (`7.147` vs `28.805 ops/ms`).
   - At `batchSize = 1,000`, it edged ahead (`2.603` vs `2.348 ops/ms`).
   - At `batchSize = 10,000`, it reached **2.57× higher throughput** than `heapBatch` (`0.513` vs `0.200 ops/ms`).
   - At `batchSize = 50,000`, it remained **1.30× higher throughput** (`0.057` vs `0.044 ops/ms`).
   - Note that the speed gain here comes from **multi-core parallelism** across the 8 logical cores, **not** from off-heap storage itself.
3. **High variance in `avgt` on Windows 11:** Confidence intervals (e.g., `±39.260 ms/op` at 50k) are relatively wide because only `1` fork ran on a desktop OS with background tasks. More forks (`-f 3`) would tighten the confidence intervals.

## 6. Conclusion: Is Off-Heap Memory Beneficial for This Workload?
- **For the current single-shot API flow (`List<OptionContract>` → copy off-heap → compute → copy back to `List<PricingOutput>`):**
  - **No** — sequential `offHeapConfinedBatch` is **slower and allocates more JVM heap** than plain `heapBatch`.
  - **Use `HEAP`** for single options and small batches (< 1,000 contracts).
  - **Use parallel execution** (on 8 cores) for large batches (≥ 10,000 contracts) where CPU-bound transcendental math dominates.
- **When off-heap memory *would* provide a real measurable benefit:**
  1. **Reusing long-lived off-heap SoA buffers** across many market-data ticks instead of allocating/destroying an `Arena` per batch.
  2. **Avoiding per-element wrapper checks and `PricingOutput` object allocation** in the inner loop (reading directly from primitive arrays/segments).
  3. **Passing contiguous off-heap `MemorySegment` pointers directly to a native C/SIMD library** via Java 21 FFM `Linker` (zero-copy native interop).

