package com.example.newsapp.presentation.news_feed

import app.cash.turbine.test
import com.example.newsapp.MainDispatcherRule
import com.example.newsapp.domain.model.Article
import com.example.newsapp.domain.use_case.GetNewsUseCase
import com.example.newsapp.domain.use_case.ToggleBookmarkUseCase
import com.example.newsapp.utils.Resource
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsFeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getNewsUseCase: GetNewsUseCase = mockk()
    private val toggleBookmarkUseCase: ToggleBookmarkUseCase = mockk(relaxed = true)

    private val sampleArticles = listOf(
        Article(
            title = "Kotlin 2.0 Released",
            description = "K2 compiler is now stable",
            url = "https://example.com/kotlin",
            imageUrl = "",
            publishedAt = "2026-12-01",
            isBookmarked = false
        )
    )

    @Test
    fun `when getNewsUseCase returns Success, state updates with articles and stops loading`() = runTest {
        // Given
        every { getNewsUseCase(forceFetchFromRemote = false) } returns flowOf(
            Resource.Loading(isLoading = true),
            Resource.Success(data = sampleArticles)
        )

        // When
        val viewModel = NewsFeedViewModel(getNewsUseCase, toggleBookmarkUseCase)
        advanceUntilIdle() // Executes pending coroutines on StandardTestDispatcher

        // Then
        viewModel.state.test {
            val currentState = awaitItem()
            assertFalse(currentState.isLoading)
            assertEquals(1, currentState.articles.size)
            assertEquals("Kotlin 2.0 Released", currentState.articles.first().title)
            assertNull(currentState.errorMessage)
        }
    }

    @Test
    fun `when getNewsUseCase returns Error with cached data, state holds fallback articles and error message`() = runTest {
        // Given
        every { getNewsUseCase(forceFetchFromRemote = false) } returns flowOf(
            Resource.Error(message = "No internet", data = sampleArticles)
        )

        // When
        val viewModel = NewsFeedViewModel(getNewsUseCase, toggleBookmarkUseCase)
        advanceUntilIdle()

        // Then
        viewModel.state.test {
            val currentState = awaitItem()
            assertFalse(currentState.isLoading)
            assertEquals("No internet", currentState.errorMessage)
            assertEquals(1, currentState.articles.size)
        }
    }

    @Test
    fun `onBookmarkClick event triggers toggleBookmarkUseCase with inverted status`() = runTest {
        // Given
        every { getNewsUseCase(any()) } returns flowOf(Resource.Success(sampleArticles))
        val viewModel = NewsFeedViewModel(getNewsUseCase, toggleBookmarkUseCase)
        advanceUntilIdle()

        // When
        val article = sampleArticles.first()
        viewModel.onEvent(NewsFeedEvent.OnBookmarkClick(article))
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) {
            toggleBookmarkUseCase(url = article.url, isBookmarked = true)
        }
    }
}