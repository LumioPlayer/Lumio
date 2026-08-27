package org.lumio.core.coroutine

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AppDispatchersTest {

    @Test
    fun appDispatchers_containsAllStandardDispatchers() {
        val dispatchers = AppDispatchers.values()
        assertThat(dispatchers).asList().containsExactly(
            AppDispatchers.Default,
            AppDispatchers.IO,
            AppDispatchers.Main,
        )
    }
}
