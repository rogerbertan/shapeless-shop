package dev.rogerbertan.shapeless_shop

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

fun concurrently(requests: Int, request: (Int) -> Int): List<Int> {
    val executor = Executors.newFixedThreadPool(requests)
    val start = CountDownLatch(1)
    try {
        val futures = List(requests) { index ->
            executor.submit<Int> {
                start.await()
                request(index)
            }
        }
        start.countDown()
        return futures.map { it.get(30, TimeUnit.SECONDS) }
    } finally {
        executor.shutdownNow()
    }
}
