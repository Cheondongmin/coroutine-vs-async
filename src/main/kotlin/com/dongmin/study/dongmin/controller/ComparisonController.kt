package com.dongmin.study.dongmin.controller

import com.dongmin.study.dongmin.service.CoroutineService
import com.dongmin.study.dongmin.service.SpringAsyncService
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.*

/**
 * Spring @Async vs Kotlin Coroutine 비교 API
 *
 * 동일한 작업을 두 가지 방식으로 수행하여 비교
 */
@RestController
@RequestMapping("/api/compare")
class ComparisonController(
    private val asyncService: SpringAsyncService,
    private val coroutineService: CoroutineService
) {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 단일 작업 비교
     * GET /api/compare/single?id=1
     */
    @GetMapping("/single")
    fun compareSingle(@RequestParam id: Long): ComparisonResult {
        log.info("===== 단일 작업 비교 시작 =====")

        // 1. Spring @Async 실행
        val asyncStart = System.currentTimeMillis()
        val asyncResult = asyncService.fetchData(id).get()
        val asyncTime = System.currentTimeMillis() - asyncStart

        // 2. Kotlin Coroutine 실행
        val coroutineStart = System.currentTimeMillis()
        val coroutineResult = runBlocking {
            coroutineService.fetchData(id)
        }
        val coroutineTime = System.currentTimeMillis() - coroutineStart

        log.info("===== 단일 작업 비교 완료 =====")

        return ComparisonResult(
            asyncResult = asyncResult,
            asyncTimeMs = asyncTime,
            coroutineResult = coroutineResult,
            coroutineTimeMs = coroutineTime
        )
    }

    /**
     * 다중 동시 작업 비교 (핵심 비교 포인트!)
     * GET /api/compare/multiple?count=10
     */
    @GetMapping("/multiple")
    fun compareMultiple(@RequestParam(defaultValue = "10") count: Int): ComparisonResult {
        val ids = (1L..count).toList()
        log.info("===== 다중 작업 비교 시작 (${count}개) =====")

        // 1. Spring @Async 실행
        val asyncStart = System.currentTimeMillis()
        val asyncResults = asyncService.fetchMultipleData(ids)
        val asyncTime = System.currentTimeMillis() - asyncStart

        // 2. Kotlin Coroutine 실행
        val coroutineStart = System.currentTimeMillis()
        val coroutineResults = runBlocking {
            coroutineService.fetchMultipleData(ids)
        }
        val coroutineTime = System.currentTimeMillis() - coroutineStart

        log.info("===== 다중 작업 비교 완료 =====")
        log.info("@Async: ${asyncTime}ms, Coroutine: ${coroutineTime}ms")

        return ComparisonResult(
            asyncResult = "Completed ${asyncResults.size} tasks",
            asyncTimeMs = asyncTime,
            coroutineResult = "Completed ${coroutineResults.size} tasks",
            coroutineTimeMs = coroutineTime
        )
    }

    /**
     * 에러 처리 비교
     * GET /api/compare/error
     */
    @GetMapping("/error")
    fun compareErrorHandling(): Map<String, Any> {
        log.info("===== 에러 처리 비교 =====")

        // 1. Spring @Async 에러 처리
        val asyncError = try {
            asyncService.fetchDataWithError(1, shouldFail = true).get()
        } catch (e: Exception) {
            "[@Async 에러] ${e.cause?.message ?: e.message}"
        }

        // 2. Kotlin Coroutine 에러 처리
        val coroutineError = runBlocking {
            try {
                coroutineService.fetchDataWithError(1, shouldFail = true)
            } catch (e: Exception) {
                "[Coroutine 에러] ${e.message}"
            }
        }

        return mapOf(
            "asyncError" to asyncError,
            "coroutineError" to coroutineError,
            "description" to "코루틴은 try-catch로 직관적인 에러 처리, @Async는 Future.get()에서 예외 처리"
        )
    }

    /**
     * 타임아웃 처리 비교 (코루틴만 지원하는 기능)
     * GET /api/compare/timeout
     */
    @GetMapping("/timeout")
    fun compareTimeout(): Map<String, Any> {
        log.info("===== 타임아웃 처리 비교 =====")

        val result = runBlocking {
            try {
                coroutineService.fetchDataWithTimeout(1, timeoutMs = 200)
            } catch (e: Exception) {
                "[타임아웃 발생] ${e.message}"
            }
        }

        return mapOf(
            "result" to result,
            "description" to "코루틴은 withTimeout으로 쉽게 타임아웃 설정 가능, @Async는 Future.get(timeout)으로 처리"
        )
    }
}

data class ComparisonResult(
    val asyncResult: String,
    val asyncTimeMs: Long,
    val coroutineResult: String,
    val coroutineTimeMs: Long,
    val winner: String = if (asyncTimeMs < coroutineTimeMs) "@Async" else "Coroutine"
)