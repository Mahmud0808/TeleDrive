package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.media.StreamedFrameSource
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.ThumbnailEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopThumbnailStoreTest {

    private val dir = Files.createTempDirectory("thumbnail-store").toFile()

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun apkIconKeepsItsTransparentCorners() = runBlocking {
        val icon = read(store(apk(iconSize = 192)).thumbnailBytes(FILE_ID)!!)

        assertEquals(192, icon.width)
        assertEquals(0, Color(icon.getRGB(0, 0), true).alpha)
        assertEquals(Color.RED, Color(icon.getRGB(96, 96), true))
    }

    @Test
    fun largeApkIconIsScaledDownAndStaysTransparent() = runBlocking {
        val icon = read(store(apk(iconSize = 1024)).thumbnailBytes(FILE_ID)!!)

        assertEquals(512, icon.width)
        assertEquals(0, Color(icon.getRGB(0, 0), true).alpha)
        assertEquals(Color.RED, Color(icon.getRGB(256, 256), true))
    }

    @Test
    fun telegramThumbnailOfAnApkIsOnWhite() = runBlocking {
        val file = store(apk(iconSize = 1024)).telegramThumbnailFile(FILE_ID)!!
        val image = ImageIO.read(file)

        assertEquals(320, image.width)
        assertFalse(image.colorModel.hasAlpha())
        assertTrue(Color(image.getRGB(0, 0)).let { minOf(it.red, it.green, it.blue) } > 240)
    }

    @Test
    fun transparentPictureIsStillAJpegOnWhite() = runBlocking {
        val picture = dir.resolve("picture.png").apply { writeBytes(circle(1024)) }
        val image = read(store(entity(picture, "image/png")).thumbnailBytes(FILE_ID)!!)

        assertEquals(512, image.width)
        assertFalse(image.colorModel.hasAlpha())
        assertTrue(Color(image.getRGB(0, 0)).let { minOf(it.red, it.green, it.blue) } > 240)
    }

    @Test
    fun photoTakenUprightHasAnUprightThumbnail() = runBlocking {
        val quarters = listOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE)
        val photo = dir.resolve("photo.jpg").apply {
            writeBytes(ExifJpeg.of(quarters, 1024, 768, orientation = 6))
        }
        val store = store(entity(photo, "image/jpeg"))
        val image = read(store.thumbnailBytes(FILE_ID)!!)
        val sent = ImageIO.read(store.telegramThumbnailFile(FILE_ID)!!)

        assertEquals(384 to 512, image.width to image.height)
        assertEquals(240 to 320, sent.width to sent.height)

        val corner = Color(image.getRGB(20, 20))
        assertTrue(corner.blue > 200 && corner.red < 60)
    }

    @Test
    fun thumbnailsStayInTheCacheWhateverTheIdSays() = runBlocking {
        val outside = dir.resolve("outside").apply { mkdirs() }
        val id = "../outside/evil"
        val store = store(apk(iconSize = 192).copy(id = id))

        store.thumbnailBytes(id)
        store.uploadThumbnailFile(id)
        store.telegramThumbnailFile(id)

        assertEquals(emptyList<String>(), outside.list()!!.toList())
        assertEquals(1, dir.resolve("thumbnails").list()!!.size)
        assertEquals(2, dir.resolve("upload-thumbs").list()!!.size)
    }

    private fun read(bytes: ByteArray): BufferedImage = ImageIO.read(ByteArrayInputStream(bytes))

    private fun apk(iconSize: Int): FileEntity {
        val file = dir.resolve("app.apk")

        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("res/mipmap/ic_launcher.png"))
            zip.write(circle(iconSize))
            zip.closeEntry()
        }

        return entity(file, "application/vnd.android.package-archive")
    }

    private fun circle(size: Int): ByteArray {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val graphics = image.createGraphics()

        graphics.color = Color.RED
        graphics.fillOval(0, 0, size, size)
        graphics.dispose()

        return ByteArrayOutputStream().use { output ->
            ImageIO.write(image, "png", output)
            output.toByteArray()
        }
    }

    private fun entity(file: File, mimeType: String) = FileEntity(
        id = FILE_ID,
        folderId = null,
        name = file.name,
        sizeBytes = file.length(),
        mimeType = mimeType,
        category = FileCategory.OTHER,
        localPath = file.absolutePath,
        contentHash = null,
        chatId = null,
        messageId = null,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.NONE,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

    private fun store(entity: FileEntity): DesktopThumbnailStore {
        val files = object : FileDao by unused() {
            override suspend fun byId(id: String): FileEntity? = entity
        }

        val thumbnails = object : ThumbnailDao by unused() {
            private var saved: ThumbnailEntity? = null

            override suspend fun byFileId(fileId: String): ThumbnailEntity? = saved

            override suspend fun upsert(thumbnail: ThumbnailEntity) {
                saved = thumbnail
            }

            override suspend fun touch(fileId: String, accessedAt: Long) = Unit
        }

        val settings = object : SettingsRepository by unused() {
            override val preferences: Flow<UserPreferences> =
                flowOf(UserPreferences(encryptThumbnails = false))
        }

        val paths = object : AppStoragePaths {
            override val filesDir: File = dir
            override val cacheDir: File = dir
            override val externalCacheDir: File? = null
            override val externalStorageRoot: File? = null
        }

        val crypto = StreamCrypto()
        val driveKeys = DriveKeys(unused(), unused(), settings)

        return DesktopThumbnailStore(
            storagePaths = paths,
            fileDao = files,
            thumbnailDao = thumbnails,
            telegramClient = unused(),
            streamCrypto = crypto,
            wrappedKeyRepository = unused(),
            driveKeys = driveKeys,
            settingsRepository = settings,
            streamedFrameSource = StreamedFrameSource(
                unused(),
                crypto,
                driveKeys,
                unused(),
                unused(),
                settings
            )
        )
    }

    private inline fun <reified T : Any> unused(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java)
    ) { _, method, _ -> throw UnsupportedOperationException(method.name) } as T

    private companion object {
        const val FILE_ID = "file"
    }
}
