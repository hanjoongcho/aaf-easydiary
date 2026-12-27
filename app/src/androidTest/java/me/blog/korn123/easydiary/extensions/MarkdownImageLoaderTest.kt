package me.blog.korn123.easydiary.extensions

import android.app.Instrumentation
import android.content.Context
import android.util.Base64
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import me.blog.korn123.easydiary.activities.PostcardActivity
import me.blog.korn123.easydiary.helper.SETTING_ENABLE_MARKDOWN
import me.blog.korn123.easydiary.testutil.PrefGuard
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.Closeable
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Markdown rendering with images (TC-SMOKE-05, TC-EDIT-06), the regression guard for PR #563.
 *
 * `applyMarkDownPolicy` is the real entry point that builds Markwon with the Glide image plugin
 * (`createMarkdownImagesPlugin` is private in `Context.kt`). The plugin loads images through
 * `Glide.with(applicationContext)`, so a failed request or a screen that closes while a request is in flight
 * has to end without an exception (issue #532: "You cannot start a load for a destroyed activity").
 *
 * The tests stay on the loopback interface or a local file; no external network is needed. Cleartext HTTP is
 * blocked for the app, so a 404 is reproduced with an unreachable loopback port and an unsupported scheme
 * instead of a local plain HTTP server. The markdown preference is put back to its previous value in [tearDown].
 */
@RunWith(AndroidJUnit4::class)
class MarkdownImageLoaderTest {
    private lateinit var instrumentation: Instrumentation
    private lateinit var context: Context
    private lateinit var markdownPref: PrefGuard
    private val cacheFiles = mutableListOf<File>()
    private val servers = mutableListOf<SilentTlsServer>()

    @Before
    fun setUp() {
        instrumentation = InstrumentationRegistry.getInstrumentation()
        context = instrumentation.targetContext
        markdownPref = PrefGuard(context.getSharedPrefs(), SETTING_ENABLE_MARKDOWN)
    }

    @After
    fun tearDown() {
        servers.forEach { server -> server.close() }
        cacheFiles.forEach { file -> file.delete() }
        markdownPref.restore()
    }

    @Test
    fun applyMarkDownPolicy_withMarkdownOff_showsPlainText() {
        context.config.enableMarkdown = false
        val textView = render(context, "**plain** body")
        assertEquals("**plain** body", textOf(textView))
    }

    @Test
    fun applyMarkDownPolicy_parsesTextLinkAndLocalImage() {
        context.config.enableMarkdown = true
        val imageFile = tinyPngFile()
        val markdown =
            """
            **bold** [link](https://example.com/page)

            ![tiny](file://${imageFile.absolutePath})
            """.trimIndent()

        val textView = render(context, markdown)
        settle()

        val text = textOf(textView)
        assertTrue("The rendered text must not be empty", text.isNotEmpty())
        assertTrue("The link label must be rendered: $text", text.contains("link"))
        assertFalse("Markdown emphasis must be parsed away: $text", text.contains("**"))
        assertFalse("Markdown link and image syntax must be parsed away: $text", text.contains("]("))
        assertFalse("Image markdown must be parsed away: $text", text.contains("!["))
    }

    @Test
    fun applyMarkDownPolicy_withFailedImageRequests_doesNotThrow() {
        context.config.enableMarkdown = true
        val markdown =
            """
            ![refused](https://127.0.0.1:1/missing.png)
            ![unsupported scheme](ftp://127.0.0.1/missing.png)
            ![refused again](https://127.0.0.1:1/missing.png)
            """.trimIndent()

        val textView = render(context, markdown)
        settle()

        val text = textOf(textView)
        assertTrue("The rendered text must not be empty", text.isNotEmpty())
        assertFalse("Image markdown must be consumed by Markwon: $text", text.contains("]("))
    }

    @Test
    fun applyMarkDownPolicy_withRequestInFlight_whenActivityIsDestroyed_doesNotCrash() {
        context.config.enableMarkdown = true
        val server = SilentTlsServer().also { created -> servers += created }
        val slowImageUrl = "https://127.0.0.1:${server.port}/slow.png"

        val scenario = ActivityScenario.launch(PostcardActivity::class.java)
        try {
            scenario.onActivity { activity ->
                val textView = TextView(activity)
                activity.applyMarkDownPolicy(textView, "![slow]($slowImageUrl)")
            }
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            // Let Glide pick the request up and connect, then destroy the screen while the request is in flight.
            Thread.sleep(300)
        } finally {
            scenario.close()
        }

        // A request started with the application RequestManager must not throw when the screen that showed the
        // markdown is already gone; an exception on the main thread below would fail the instrumentation run.
        Thread.sleep(500)
        server.close()
        Thread.sleep(500)
        instrumentation.runOnMainSync { }
    }

    /** Creates a TextView on the main thread and renders [markdown] into it with the app's markdown policy. */
    private fun render(receiver: Context, markdown: String): TextView {
        var rendered: TextView? = null
        instrumentation.runOnMainSync {
            val textView = TextView(receiver)
            receiver.applyMarkDownPolicy(textView, markdown)
            rendered = textView
        }
        return rendered ?: throw AssertionError("The TextView was not created on the main thread")
    }

    private fun textOf(textView: TextView): String {
        var text = ""
        instrumentation.runOnMainSync { text = textView.text.toString() }
        return text
    }

    /** Lets Glide's background work and the callbacks it posts to the main thread run to completion. */
    private fun settle() {
        repeat(10) {
            Thread.sleep(100)
            instrumentation.runOnMainSync { }
        }
    }

    private fun tinyPngFile(): File {
        val file = File(context.cacheDir, "markdown-image-${System.nanoTime()}.png")
        file.writeBytes(Base64.decode(ONE_PIXEL_PNG_BASE64, Base64.DEFAULT))
        cacheFiles += file
        return file
    }

    /**
     * A TCP server on the loopback interface that accepts one connection and answers nothing, so the TLS
     * handshake of Glide's request stays pending until [close] releases and closes it.
     */
    private class SilentTlsServer : Closeable {
        private val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        private val release = CountDownLatch(1)
        val port: Int = server.localPort
        private val worker =
            Thread {
                try {
                    server.accept().use { socket ->
                        val buffer = ByteArray(1024)
                        try {
                            socket.soTimeout = 300
                            socket.inputStream.read(buffer)
                        } catch (_: Exception) {
                            // No ClientHello within the timeout: hold the connection open anyway.
                        }
                        release.await(5, TimeUnit.SECONDS)
                    }
                } catch (_: Exception) {
                    // The server was closed before a connection arrived.
                }
            }.apply {
                isDaemon = true
                start()
            }

        override fun close() {
            release.countDown()
            try {
                server.close()
            } catch (_: Exception) {
                // Already closed.
            }
            worker.join(2_000)
        }
    }

    private companion object {
        /** A valid 1x1 PNG, decoded offline so the local-file image path needs no network. */
        const val ONE_PIXEL_PNG_BASE64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
    }
}
