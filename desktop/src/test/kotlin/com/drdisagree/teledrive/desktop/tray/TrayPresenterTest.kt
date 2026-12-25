package com.drdisagree.teledrive.desktop.tray

import java.awt.AWTException
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage
import kotlin.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class TrayPresenterTest {

    private val presenter = TrayPresenter(retryDelay = Duration.ZERO)
    private var attempts = 0

    @Test
    fun aTrayThatRejectsTheIconDoesNotCrash() = runBlocking {
        presenter.show { reject(AWTException("TrayIcon couldn't be displayed.")) }

        assertEquals(5, attempts)
        assertFalse(presenter.canReopenWindow)

        presenter.notify("title", "message")
        presenter.hide()
    }

    @Test
    fun aMissingTrayDoesNotCrash() = runBlocking {
        presenter.show { reject(UnsupportedOperationException()) }

        assertFalse(presenter.canReopenWindow)
    }

    @Test
    fun aTrayThatAppearsLateIsUsed() = runBlocking {
        assumeTrue(SystemTray.isSupported())

        presenter.show {
            if (attempts < 2) reject(AWTException("not yet"))
            TrayIcon(BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB))
        }

        assertEquals(2, attempts)
        assertTrue(presenter.canReopenWindow)

        presenter.hide()
        assertFalse(presenter.canReopenWindow)
    }

    private fun reject(error: Exception): Nothing {
        attempts++
        throw error
    }
}
