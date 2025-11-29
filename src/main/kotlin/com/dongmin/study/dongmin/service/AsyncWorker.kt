package com.dongmin.study.dongmin.service

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.util.concurrent.CompletableFuture

/**
 * @Async 작업 실행용 Worker
 * 별도 클래스로 분리해야 프록시가 제대로 동작함
 */
@Component
class AsyncWorker {

    private val log = LoggerFactory.getLogger(javaClass)

    @Async("asyncExecutor")
    fun doWork(id: Long): CompletableFuture<String> {
        val threadName = Thread.currentThread().name
        log.info("[@Async] 작업 시작 - id: $id, thread: $threadName")

        Thread.sleep(1000)

        log.info("[@Async] 작업 완료 - id: $id, thread: $threadName")
        return CompletableFuture.completedFuture("Async Result for $id")
    }

    @Async("asyncExecutor")
    fun doWorkWithError(id: Long, shouldFail: Boolean): CompletableFuture<String> {
        val threadName = Thread.currentThread().name
        log.info("[@Async] 에러 테스트 작업 시작 - id: $id, thread: $threadName")

        Thread.sleep(500)

        if (shouldFail) {
            return CompletableFuture.failedFuture(
                RuntimeException("Async 작업 실패 - id: $id")
            )
        }

        return CompletableFuture.completedFuture("Success for $id")
    }
}