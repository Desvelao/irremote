package app.ir_remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class GreetingTest {
    @Test
    fun blankNameGreetsEveryone() = assertEquals("Hello", Greeting.forName("  "))

    @Test
    fun nameIsTrimmed() = assertEquals("Hello, Ana", Greeting.forName(" Ana "))
}
