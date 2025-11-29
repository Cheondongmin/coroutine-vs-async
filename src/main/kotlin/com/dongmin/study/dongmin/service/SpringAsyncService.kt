package com.dongmin.study.dongmin.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.concurrent.CompletableFuture

/**
 * Spring @Async를 사용한 비동기 처리 서비스
 *
 * 특징:
 * - ThreadPool 기반의 비동기 처리
 * - CompletableFuture를 통한 결과 반환
 * - 각 작업마다 별도의 스레드 점유
 */
@Service
class SpringAsyncService(
    private val asyncWorker: AsyncWorker
) {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 단일 비동기 작업 실행
     */
    fun fetchData(id: Long): CompletableFuture<String> {
        return asyncWorker.doWork(id)
    }

    /**
     * 여러 비동기 작업을 동시에 실행
     */
    fun fetchMultipleData(ids: List<Long>): List<String> {
        val startTime = System.currentTimeMillis()
        log.info("[@Async] 다중 작업 시작 - 총 ${ids.size}개")

        // 모든 작업을 비동기로 시작 (Worker를 통해 프록시 호출)
        val futures = ids.map { asyncWorker.doWork(it) }

        // 모든 결과 대기
        val results = futures.map { it.get() }

        val elapsed = System.currentTimeMillis() - startTime
        log.info("[@Async] 다중 작업 완료 - 소요시간: ${elapsed}ms")

        return results
    }

    /**
     * 에러 처리가 포함된 비동기 작업
     */
    fun fetchDataWithError(id: Long, shouldFail: Boolean): CompletableFuture<String> {
        return asyncWorker.doWorkWithError(id, shouldFail)
    }
}