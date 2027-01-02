package com.drdisagree.teledrive.domain.model

data class DriveMember(
    val userId: Long,
    val name: String,
    val username: String?,
    val photoPath: String?,
    val access: DriveAccess
)
