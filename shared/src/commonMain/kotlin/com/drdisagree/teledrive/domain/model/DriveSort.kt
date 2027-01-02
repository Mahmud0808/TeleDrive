package com.drdisagree.teledrive.domain.model

data class DriveSort(
    val fileField: FileSortField = FileSortField.NAME,
    val fileDirection: SortDirection = SortDirection.ASCENDING,
    val folderField: FileSortField = FileSortField.NAME,
    val folderDirection: SortDirection = SortDirection.ASCENDING
)
