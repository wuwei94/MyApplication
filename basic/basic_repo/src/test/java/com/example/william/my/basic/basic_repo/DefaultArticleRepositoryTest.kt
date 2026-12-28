package com.example.william.my.basic.basic_repo

import com.example.william.my.basic.basic_database.ArticleLocalDataSource
import com.example.william.my.basic.basic_network.datasource.ArticleRemoteDataSource
import com.example.william.my.basic.basic_network.result.NetworkResult
import com.example.william.my.basic.basic_repo.bean.ArticleData
import com.example.william.my.basic.basic_repo.bean.ArticleDetailData
import com.example.william.my.basic.basic_repo.data.repository.DefaultArticleRepository
import com.example.william.my.basic.basic_repo.sync.TestSynchronizer
import com.example.william.my.basic.basic_repo.sync.model.NetworkChangeList
import com.example.william.my.core.retrofit.response.RetrofitResponse
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException

/**
 * [DefaultArticleRepository] 增量同步删除、分页缓存保留与协程取消传播单元测试。
 *
 * 遵循测试规范：全部使用手写 Fake 数据源，通过预置脚本与调用记录断言行为，不引入 Mock 框架。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultArticleRepositoryTest {

    @Test
    fun syncWith_mixedUpsertAndDelete_removesDeletedKeepsOthersAndAdvancesCursor() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource(
            listOf(
                article(id = "1", title = "待删除旧数据", page = 0),
                article(id = "2", title = "待更新旧标题", page = 0),
                article(id = "4", title = "删除且携带旧负载", page = 1),
                article(id = "99", title = "其他页未变更缓存", page = 2),
            ),
        )
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            changeListResult = listOf(
                NetworkChangeList(
                    id = "2",
                    changeListVersion = 6,
                    isDelete = false,
                    article = article(id = "2", title = "更新后标题", page = 0),
                ),
                NetworkChangeList(
                    id = "1",
                    changeListVersion = 7,
                    isDelete = true,
                    article = null,
                ),
                NetworkChangeList(
                    id = "4",
                    changeListVersion = 8,
                    isDelete = true,
                    article = article(id = "4", title = "删除项不应写入的负载", page = 1),
                ),
                NetworkChangeList(
                    id = "5",
                    changeListVersion = 9,
                    isDelete = false,
                    article = article(id = "5", title = "新增文章", page = 0),
                ),
            )
        }
        val synchronizer = TestSynchronizer()
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val success = repository.syncWith(synchronizer)

        assertTrue(success)
        assertEquals(setOf("1", "4"), fakeLocalDataSource.deletedIdBatches.flatten().toSet())
        assertEquals(
            setOf("2", "5", "99"),
            fakeLocalDataSource.getArticles().map { it.id }.toSet(),
        )
        assertEquals("更新后标题", fakeLocalDataSource.getArticles().first { it.id == "2" }.title)
        assertEquals(9, synchronizer.getChangeListVersions().articleVersion)
    }

    @Test
    fun syncWith_remoteChangeListCancellation_throwsCancellationException() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource(listOf(article(id = "1", page = 0)))
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            onGetArticleChangeList = { throw CancellationException("changeList cancelled") }
        }
        val synchronizer = TestSynchronizer()
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val thrown = captureException { repository.syncWith(synchronizer) }

        assertTrue("syncWith 必须传播 CancellationException，实际异常=$thrown", thrown is CancellationException)
        assertEquals(0, synchronizer.getChangeListVersions().articleVersion)
        assertEquals(listOf("1"), fakeLocalDataSource.getArticles().map { it.id })
    }

    @Test
    fun syncArticles_remoteResultCancellation_throwsCancellationException() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource()
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            onGetArticleResult = { NetworkResult.Error(CancellationException("result cancelled")) }
        }
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val thrown = captureException { repository.syncArticles(0) }

        assertTrue("syncArticles 必须传播 CancellationException，实际异常=$thrown", thrown is CancellationException)
    }

    @Test
    fun getArticleResult_forceUpdateWrappedCancellation_throwsCancellationException() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource()
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            // 真实 ArticleRemoteDataSourceImpl 的 catch (Exception) 会把取消异常包装进 NetworkResult.Error
            onGetArticleResult = { NetworkResult.Error(CancellationException("force refresh cancelled")) }
        }
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val thrown = captureException { repository.getArticleResult(0, forceUpdate = true) }

        assertTrue("getArticleResult 强刷分支必须重抛 CancellationException，实际异常=$thrown", thrown is CancellationException)
    }

    @Test
    fun getArticleResult_fallbackDirectCancellation_throwsCancellationException() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource()
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            onGetArticleResult = { throw CancellationException("fallback refresh cancelled") }
        }
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val thrown = captureException { repository.getArticleResult(0, forceUpdate = false) }

        assertTrue("getArticleResult 回退分支必须重抛 CancellationException，实际异常=$thrown", thrown is CancellationException)
    }

    @Test
    fun getArticleFlow_remoteSuspendCancellation_rethrowsWithoutEmittingError() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource()
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            onGetArticleSuspend = { throw CancellationException("flow cancelled") }
        }
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)
        val emissions = mutableListOf<RetrofitResponse<ArticleData>>()

        val thrown = captureException {
            repository.getArticleFlow(0).toList(emissions)
        }

        assertTrue("getArticleFlow 必须重抛 CancellationException，实际异常=$thrown", thrown is CancellationException)
        assertFalse("Flow.catch 不应把取消异常转换为 error 响应发射给下游", emissions.any { it.code == RetrofitResponse.ERROR })
        assertTrue(emissions.any { it.code == RetrofitResponse.LOADING })
    }

    @Test
    fun getArticleResult_pageZeroRefresh_keepsOtherPageCache() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource(
            listOf(
                article(id = "old0", title = "旧首页", page = 0),
                article(id = "p1", title = "第二页离线缓存", page = 1),
            ),
        )
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            onGetArticleResult = { page ->
                NetworkResult.Success(listOf(article(id = "new0", title = "新首页", page = page)))
            }
        }
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val result = repository.getArticleResult(page = 0, forceUpdate = true)

        assertTrue(result is NetworkResult.Success)
        assertEquals(listOf("new0"), (result as NetworkResult.Success).data.map { it.id })
        assertEquals(setOf("new0", "p1"), fakeLocalDataSource.getArticles().map { it.id }.toSet())
        assertEquals(listOf(0), fakeLocalDataSource.deletedPages)
        assertEquals(0, fakeLocalDataSource.deleteAllCallCount)
    }

    @Test
    fun syncArticles_pageZeroRefresh_keepsOtherPageCache() = runTest {
        val fakeLocalDataSource = FakeArticleLocalDataSource(
            listOf(
                article(id = "old0", page = 0),
                article(id = "p1", page = 1),
                article(id = "p2", page = 2),
            ),
        )
        val fakeRemoteDataSource = FakeArticleRemoteDataSource().apply {
            onGetArticleResult = { page ->
                NetworkResult.Success(listOf(article(id = "new0", page = page)))
            }
        }
        val repository = createRepository(fakeRemoteDataSource, fakeLocalDataSource)

        val result = repository.syncArticles(page = 0)

        assertTrue(result.isSuccess)
        assertEquals(setOf("new0", "p1", "p2"), fakeLocalDataSource.getArticles().map { it.id }.toSet())
        assertEquals(listOf(0), fakeLocalDataSource.deletedPages)
        assertEquals(0, fakeLocalDataSource.deleteAllCallCount)
        assertNull(fakeLocalDataSource.getArticles().firstOrNull { it.id == "old0" })
    }

    private fun createRepository(
        remoteDataSource: ArticleRemoteDataSource,
        localDataSource: ArticleLocalDataSource,
    ): DefaultArticleRepository = DefaultArticleRepository(
        articlesRemoteDataSource = remoteDataSource,
        articlesLocalDataSource = localDataSource,
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    private fun article(
        id: String,
        title: String = "文章$id",
        page: Int = 0,
    ): ArticleDetailData = ArticleDetailData(id = id, title = title, link = "", page = page)

    private suspend fun captureException(block: suspend () -> Unit): Throwable? = try {
        block()
        null
    } catch (e: CancellationException) {
        e
    }

    private class FakeArticleLocalDataSource(
        initialArticles: List<ArticleDetailData> = emptyList(),
    ) : ArticleLocalDataSource {

        private val articles = LinkedHashMap<String, ArticleDetailData>()
        private val articlesFlow = MutableStateFlow<List<ArticleDetailData>>(emptyList())
        val deletedIdBatches = mutableListOf<List<String>>()
        val deletedPages = mutableListOf<Int>()
        var deleteAllCallCount = 0

        init {
            initialArticles.forEach { articles[it.id] = it }
            articlesFlow.value = articles.values.toList()
        }

        override fun getArticlesStream(): Flow<List<ArticleDetailData>> = articlesFlow

        override fun getArticleCountStream(): Flow<Int> = articlesFlow.map { it.size }

        override suspend fun getArticlesByPage(page: Int): List<ArticleDetailData> = articles.values.filter { it.page == page }

        override suspend fun getArticles(): List<ArticleDetailData> = articles.values.toList()

        override suspend fun saveArticle(article: ArticleDetailData) {
            articles[article.id] = article
            articlesFlow.value = articles.values.toList()
        }

        override suspend fun saveArticles(articles: List<ArticleDetailData>) {
            articles.forEach { this.articles[it.id] = it }
            articlesFlow.value = this.articles.values.toList()
        }

        override suspend fun deleteArticlesByIds(ids: List<String>) {
            deletedIdBatches.add(ids)
            ids.forEach { articles.remove(it) }
            articlesFlow.value = articles.values.toList()
        }

        override suspend fun deleteArticlesByPage(page: Int) {
            deletedPages.add(page)
            articles.values.removeAll { it.page == page }
            articlesFlow.value = articles.values.toList()
        }

        override suspend fun deleteAllArticles() {
            deleteAllCallCount++
            articles.clear()
            articlesFlow.value = emptyList()
        }
    }

    private class FakeArticleRemoteDataSource : ArticleRemoteDataSource {
        var changeListResult: List<NetworkChangeList> = emptyList()
        var onGetArticleChangeList: (suspend (Int) -> List<NetworkChangeList>)? = null
        var onGetArticleResult: (suspend (Int) -> NetworkResult<List<ArticleDetailData>>)? = null
        var onGetArticleSuspend: (suspend (Int) -> RetrofitResponse<ArticleData>)? = null

        override suspend fun getArticleChangeList(afterVersion: Int): List<NetworkChangeList> {
            onGetArticleChangeList?.let { return it(afterVersion) }
            return changeListResult.filter { it.changeListVersion > afterVersion }
        }

        override suspend fun getArticleResult(page: Int): NetworkResult<List<ArticleDetailData>> {
            onGetArticleResult?.let { return it(page) }
            return NetworkResult.Success(emptyList())
        }

        override suspend fun getArticleSuspend(page: Int): RetrofitResponse<ArticleData> {
            onGetArticleSuspend?.let { return it(page) }
            return RetrofitResponse.success()
        }

        override fun simulateRemoteNewVersion(title: String): NetworkChangeList = throw UnsupportedOperationException()

        override fun getArticleCallback(page: Int, callback: ArticleRemoteDataSource.LoadArticleCallback) = Unit

        override fun getArticleSingle(page: Int): Single<RetrofitResponse<ArticleData>> = throw UnsupportedOperationException()
    }
}
