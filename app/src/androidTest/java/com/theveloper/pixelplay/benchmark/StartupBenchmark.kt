package com.theveloper.pixelplay.benchmark

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Placeholder kept in `:app` androidTest so macrobenchmark compilation does not block unrelated verification.
 * Real macrobenchmark and baseline profile coverage lives in `:baselineprofile`
 * (`StartupBenchmarks` and `BaselineProfileGenerator`).
 */
@Ignore("Real macrobenchmarks live in :baselineprofile (StartupBenchmarks).")
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @Test
    fun placeholder() = Unit
}

@Ignore("Real baseline profile generation lives in :baselineprofile (BaselineProfileGenerator).")
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @Test
    fun placeholder() = Unit
}
