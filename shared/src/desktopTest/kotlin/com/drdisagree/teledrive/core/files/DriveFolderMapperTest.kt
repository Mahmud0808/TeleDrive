package com.drdisagree.teledrive.core.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveFolderMapperTest {

    @Test
    fun androidPrimaryStorageIsStripped() {
        assertEquals(
            "DCIM/Camera",
            DriveFolderMapper.relativeFolder("/storage/emulated/0/DCIM/Camera", "/storage/emulated/0")
        )
        assertEquals("", DriveFolderMapper.relativeFolder("/storage/emulated/0", "/storage/emulated/0"))
    }

    @Test
    fun androidSdCardDropsTheVolume() {
        assertEquals("DCIM", DriveFolderMapper.relativeFolder("/storage/1A2B-3C4D/DCIM", "/storage/emulated/0"))
    }

    @Test
    fun windowsHomeIsStripped() {
        assertEquals(
            "Pictures/Trip",
            DriveFolderMapper.relativeFolder("C:\\Users\\you\\Pictures\\Trip", "C:\\Users\\you")
        )
        assertEquals(
            "Pictures",
            DriveFolderMapper.relativeFolder("c:\\users\\YOU\\Pictures", "C:\\Users\\you")
        )
    }

    @Test
    fun windowsFoldersOutsideHomeKeepTheDrive() {
        assertEquals(
            "Drive C/Projects/Docs",
            DriveFolderMapper.relativeFolder("C:\\Projects\\Docs", "C:\\Users\\you")
        )
        assertEquals(
            "Drive D/Photos/2024",
            DriveFolderMapper.relativeFolder("d:\\Photos\\2024", "C:\\Users\\you")
        )
        assertEquals("Drive E", DriveFolderMapper.relativeFolder("E:\\", "C:\\Users\\you"))
    }

    @Test
    fun networkSharesKeepTheShare() {
        assertEquals(
            "media/Photos",
            DriveFolderMapper.relativeFolder("\\\\nas\\media\\Photos", "C:\\Users\\you")
        )
    }

    @Test
    fun macAndLinuxVolumesKeepTheVolumeName() {
        assertEquals("Pictures", DriveFolderMapper.relativeFolder("/Users/you/Pictures", "/Users/you"))
        assertEquals("USB/Photos", DriveFolderMapper.relativeFolder("/Volumes/USB/Photos", "/Users/you"))
        assertEquals("USB/Photos", DriveFolderMapper.relativeFolder("/media/you/USB/Photos", "/home/you"))
        assertEquals(
            "USB/Photos",
            DriveFolderMapper.relativeFolder("/run/media/you/USB/Photos", "/home/you")
        )
        assertEquals("data/Photos", DriveFolderMapper.relativeFolder("/mnt/data/Photos", "/home/you"))
        assertEquals("opt/stuff", DriveFolderMapper.relativeFolder("/opt/stuff", "/home/you"))
    }

    @Test
    fun insideFolderHandlesSeparatorsAndCase() {
        assertTrue(DriveFolderMapper.isInside("C:\\Users\\you\\Pictures\\a.jpg", "c:\\users\\you\\Pictures"))
        assertTrue(DriveFolderMapper.isInside("/storage/emulated/0/DCIM/a.jpg", "/storage/emulated/0/DCIM/"))
        assertFalse(DriveFolderMapper.isInside("/storage/emulated/0/DCIM2/a.jpg", "/storage/emulated/0/DCIM"))
        assertFalse(DriveFolderMapper.isInside("/home/you/Pictures/a.jpg", "/home/YOU/Pictures"))
    }
}
