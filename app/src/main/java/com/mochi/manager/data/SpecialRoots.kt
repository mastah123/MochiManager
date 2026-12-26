package com.mochi.manager.data

/** Tab roots that are not real folders. */
object SpecialRoots {
    const val RECYCLE = "special:recyclebin"
    const val ANALYZE = "special:analyze"
    const val NOTES = "special:notes"
    const val SETTINGS = "special:settings"
    const val CLEANER = "special:cleaner"
    const val PC = "special:pc"
    const val LOGGER = "special:logger"
    const val THEME = "special:theme"
    const val FTP = "special:ftp"
    const val NETINFO = "special:netinfo"
    const val HTTP = "special:http"
    const val WEBDAV = "special:webdav"
    const val FTPCLIENT = "special:ftpclient"
    const val NETTOOLS = "special:nettools"
    const val SENDER = "special:sender"
    const val STITCH = "special:stitch"
    const val IMGCONVERT = "special:imgconvert"
    const val PDFTOOL = "special:pdftool"
    const val IMGEDIT = "special:imgedit"
    const val EXIFTOOL = "special:exiftool"
    const val BATCHRENAME = "special:batchrename"
    const val CHECKSUM = "special:checksum"
    const val SHREDDER = "special:shredder"
    const val FOLDERSYNC = "special:foldersync"
    const val QR = "special:qr"
    const val VAULT = "special:vault"
    const val TEXTTOOLS = "special:texttools"
    const val SIMILAR = "special:similar"
    const val APPS = "special:apps"
    const val BIGFILES = "special:bigfiles"
    const val DUPFILES = "special:dupfiles"
    const val TREEMAP = "special:treemap"
    const val PRIVATE = "special:private"
    const val ORGANIZE = "special:organize"
    const val TOOLS = "special:tools"

    /** A zip being looked at: the path of the zip follows this prefix. */
    const val ZIP_PREFIX = "special:zip:"

    /** True for category tabs and other tabs that have no folder behind them. */
    fun isVirtual(rootPath: String): Boolean =
        rootPath.startsWith(MediaKind.ROOT_PREFIX) || rootPath.startsWith("special:")
}
