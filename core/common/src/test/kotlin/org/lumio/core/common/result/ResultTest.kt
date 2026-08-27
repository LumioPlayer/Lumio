package org.lumio.core.common.result

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ResultTest {

    @Test
    fun asResult_success_emitsLoadingAndSuccess() = runTest {
        val results = flowOf("media-1").asResult().toList()

        assertThat(results).hasSize(2)
        assertThat(results[0]).isEqualTo(Result.Loading)
        assertThat(results[1]).isEqualTo(Result.Success("media-1"))
    }

    @Test
    fun asResult_error_emitsLoadingAndError() = runTest {
        val exception = IllegalStateException("Failed to load")
        val results = flow<String> { throw exception }.asResult().toList()

        assertThat(results).hasSize(2)
        assertThat(results[0]).isEqualTo(Result.Loading)
        assertThat(results[1]).isInstanceOf(Result.Error::class.java)
        assertThat((results[1] as Result.Error).exception).isEqualTo(exception)
    }
}
