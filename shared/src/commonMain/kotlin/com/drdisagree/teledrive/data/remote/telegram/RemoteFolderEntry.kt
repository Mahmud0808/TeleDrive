package com.drdisagree.teledrive.data.remote.telegram

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonElement

@Serializable
data class RemoteFolderEntry(
    @SerialName("id") val id: String,
    @SerialName("p") val parentId: String? = null,
    @SerialName("n") val name: String,
    @SerialName("hd") val hidden: Boolean = false,
    @SerialName("ar") val archived: Boolean = false,
    @SerialName("fv") val favorite: Boolean = false,
    @SerialName("ic") val icon: String? = null,
    @SerialName("tr") val trashedAt: Long? = null,
    @SerialName("pt") val preTrashParentId: String? = null,
    @SerialName("ct") val createdAt: Long,
    @SerialName("mt") val modifiedAt: Long,
    @SerialName("ca") val changedAt: Long? = null,
    @Transient val extra: Map<String, JsonElement> = emptyMap()
) {
    val clock: Long get() = changedAt ?: modifiedAt
}
