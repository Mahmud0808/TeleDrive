package com.drdisagree.teledrive.data.mapper

import com.drdisagree.teledrive.data.local.entity.IgnoredFileEntity
import com.drdisagree.teledrive.domain.model.IgnoredFile

fun IgnoredFileEntity.toDomain(): IgnoredFile = IgnoredFile(
    id = id,
    chatId = chatId,
    path = path,
    name = name,
    sizeBytes = sizeBytes,
    contentHash = contentHash,
    createdAt = createdAt,
    relativePath = relativePath
)
