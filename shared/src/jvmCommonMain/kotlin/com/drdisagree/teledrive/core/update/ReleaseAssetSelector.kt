package com.drdisagree.teledrive.core.update

class ReleaseAssetSelector {

    fun select(release: AppRelease, target: InstallTarget): SelectedAsset? {
        val validVersion = release.version.removePrefix("v").trim().takeIf(SAFE_VERSION::matches)
        val match = validVersion?.let { matchAsset(release.assets, it, target) }
        val normalizedHash = match?.first?.sha256?.let(UpdateValidation::normalizeSha256)
        return if (validVersion != null && match != null && isValidAsset(match.first, normalizedHash)) {
            SelectedAsset(
                asset = match.first.copy(sha256 = normalizedHash),
                localFileName = "teledrive-update-$validVersion.${match.second}"
            )
        } else {
            null
        }
    }

    private fun matchAsset(
        assets: List<ReleaseAsset>,
        version: String,
        target: InstallTarget
    ): Pair<ReleaseAsset, String>? = when (target) {
        is InstallTarget.Android -> matchAndroid(assets, version, target.abis)?.to("apk")
        InstallTarget.WindowsMsi -> findByName(assets, "TeleDrive-$version.msi")?.to("msi")
        InstallTarget.MacDmg -> findByName(assets, "TeleDrive-$version.dmg")?.to("dmg")
        InstallTarget.LinuxDeb -> findByName(assets, "teledrive_${version}_amd64.deb")?.to("deb")
        InstallTarget.LinuxRpm -> findByName(assets, "teledrive-$version.x86_64.rpm")?.to("rpm")
        is InstallTarget.LinuxAppImage ->
            findByName(assets, "TeleDrive-$version-x86_64.AppImage")?.to("AppImage")
        InstallTarget.Unsupported -> null
    }

    private fun matchAndroid(
        assets: List<ReleaseAsset>,
        version: String,
        abis: List<String>
    ): ReleaseAsset? {
        val preferred = abis.firstNotNullOfOrNull { abi ->
            if (SAFE_ABI.matches(abi)) {
                findByName(assets, "TeleDrive-$version-$abi-release.apk")
            } else {
                null
            }
        }
        return preferred ?: findByName(assets, "TeleDrive-$version-universal-release.apk")
    }

    private fun findByName(assets: List<ReleaseAsset>, name: String): ReleaseAsset? =
        assets.firstOrNull { it.name == name }

    private fun isValidAsset(asset: ReleaseAsset, normalizedHash: String?): Boolean =
        asset.sizeBytes > 0 &&
            normalizedHash != null &&
            UpdateValidation.isAllowedDownloadUrl(asset.downloadUrl, initial = true)

    companion object {
        private val SAFE_VERSION = Regex("^[0-9]+(?:\\.[0-9]+){1,3}$")
        private val SAFE_ABI = Regex("^[a-zA-Z0-9_-]+$")
    }
}
