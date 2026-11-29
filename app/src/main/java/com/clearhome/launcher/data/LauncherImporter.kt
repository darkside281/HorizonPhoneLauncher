package com.clearhome.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Xml
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.DockItem
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.model.LauncherConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream

data class DetectedLauncher(
    val packageName: String,
    val label: String,
)

data class ImportedLayout(
    val homeItems: List<HomeItem>,
    val dockItems: List<DockItem>,
    val pageCount: Int,
    val suggestedColumns: Int,
    val suggestedRows: Int,
    val suggestedDockColumns: Int,
    val importedAppsCount: Int,
    val importedFoldersCount: Int,
    val importedDockCount: Int,
    val sourceLabel: String,
    val fullConfig: LauncherConfig? = null,
)

object LauncherImporter {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private const val CONTAINER_DESKTOP = -100
    private const val CONTAINER_HOTSEAT = -101
    private const val ITEM_TYPE_APPLICATION = 0
    private const val ITEM_TYPE_SHORTCUT = 1
    private const val ITEM_TYPE_FOLDER = 2

    private data class RawFavoriteRow(
        val id: Long,
        val title: String?,
        val intent: String?,
        val packageName: String?,
        val className: String?,
        val container: Int,
        val screen: Int,
        val cellX: Int,
        val cellY: Int,
        val itemType: Int,
    )

    fun detectInstalledLaunchers(context: Context): List<DetectedLauncher> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val activities = runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList())

        return activities
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName || pkg == "android") return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                DetectedLauncher(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun tryDirectImport(
        context: Context,
        launcher: DetectedLauncher,
        installedApps: List<AppEntry>,
    ): Result<ImportedLayout> {
        val authorities = listOf(
            "${launcher.packageName}.settings",
            "${launcher.packageName}.launcher.settings",
            "${launcher.packageName}.provider",
        )
        var lastSecurityError = false
        for (authority in authorities) {
            val uri = Uri.parse("content://$authority/favorites")
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val rows = readRowsFromCursor(cursor)
                    if (rows.isNotEmpty()) {
                        val layout = buildImportedLayout(
                            rows = rows,
                            installedApps = installedApps,
                            sourceLabel = launcher.label,
                        )
                        if (layout.importedAppsCount + layout.importedFoldersCount + layout.importedDockCount > 0) {
                            return Result.success(layout)
                        }
                    }
                }
            } catch (_: SecurityException) {
                lastSecurityError = true
            } catch (_: Throwable) {
                // Authority does not exist or unsupported schema; try next
            }
        }
        val reason = if (lastSecurityError) {
            "Android restricts direct access to ${launcher.label}'s private layout database. Export a backup file from ${launcher.label} and use 'Import Backup File' below."
        } else {
            "${launcher.label} does not expose a readable layout provider. Export a backup file from ${launcher.label} and use 'Import Backup File' below."
        }
        return Result.failure(IllegalStateException(reason))
    }

    private const val MAX_BACKUP_BYTES = 25 * 1024 * 1024 // 25 MB safety cap against OOM

    fun importFromBackupUri(
        context: Context,
        uri: Uri,
        installedApps: List<AppEntry>,
    ): Result<ImportedLayout> {
        // Check reported file size first so huge non-backup files (e.g. videos) never cause OOM
        val reportedSize = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
        if (reportedSize > MAX_BACKUP_BYTES) {
            return Result.failure(IllegalArgumentException("Selected file is too large (max 25 MB for launcher backups)."))
        }

        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { readBytesBounded(it, MAX_BACKUP_BYTES) }
        }.getOrElse { err ->
            return Result.failure(err)
        } ?: return Result.failure(IllegalArgumentException("Could not read selected file."))

        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selected backup file is empty."))
        }

        // 1. Direct SQLite database
        if (isSqliteBytes(bytes)) {
            return parseSqliteBytes(context, bytes, installedApps, "Backup Database")
        }

        // 2. ZIP archive (used by most third-party Android launcher backup formats)
        if (isZipBytes(bytes)) {
            return parseZipBytes(context, bytes, installedApps)
        }

        // 3. Text-based XML or JSON backup
        val text = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        if (text.startsWith("<")) {
            return parseXmlText(text, installedApps, "XML Backup")
        }
        if (text.startsWith("{") || text.startsWith("[")) {
            return parseJsonText(text, installedApps)
        }

        return Result.failure(
            IllegalArgumentException("Unsupported backup format. Choose a launcher backup archive (.zip / backup file), SQLite database (.db), XML, or JSON file.")
        )
    }

    private fun readBytesBounded(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Backup file exceeds the 25 MB size limit.")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun isSqliteBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        val header = String(bytes, 0, 15, Charsets.US_ASCII)
        return header == "SQLite format 3"
    }

    private fun isZipBytes(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    private fun parseZipBytes(
        context: Context,
        zipBytes: ByteArray,
        installedApps: List<AppEntry>,
    ): Result<ImportedLayout> {
        var xmlCandidate: String? = null
        var jsonCandidate: String? = null

        runCatching {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val entryName = entry.name.lowercase()
                    val entryBytes = runCatching { readBytesBounded(zis, MAX_BACKUP_BYTES) }.getOrNull()
                    zis.closeEntry()
                    if (entryBytes == null) continue

                    if (isSqliteBytes(entryBytes)) {
                        val dbResult = parseSqliteBytes(context, entryBytes, installedApps, "Launcher Backup")
                        if (dbResult.isSuccess) return dbResult
                    } else if (xmlCandidate == null && entryName.endsWith(".xml")) {
                        val txt = entryBytes.toString(Charsets.UTF_8)
                        if (txt.contains("favorite", ignoreCase = true) || txt.contains("packageName", ignoreCase = true)) {
                            xmlCandidate = txt
                        }
                    } else if (jsonCandidate == null && entryName.endsWith(".json")) {
                        jsonCandidate = entryBytes.toString(Charsets.UTF_8)
                    }
                }
            }
        }

        xmlCandidate?.let { xml ->
            val res = parseXmlText(xml, installedApps, "Launcher Backup")
            if (res.isSuccess) return res
        }
        jsonCandidate?.let { j ->
            val res = parseJsonText(j, installedApps)
            if (res.isSuccess) return res
        }

        return Result.failure(
            IllegalArgumentException("No supported home screen layout was found inside this backup archive.")
        )
    }

    private fun parseSqliteBytes(
        context: Context,
        dbBytes: ByteArray,
        installedApps: List<AppEntry>,
        sourceLabel: String,
    ): Result<ImportedLayout> {
        val tempFile = File(context.cacheDir, "import_launcher_${System.currentTimeMillis()}.db")
        return try {
            tempFile.writeBytes(dbBytes)
            val db = SQLiteDatabase.openDatabase(tempFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { database ->
                val candidateTables = mutableListOf<String>()
                database.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%'",
                    null,
                ).use { c ->
                    while (c.moveToNext()) {
                        candidateTables.add(c.getString(0))
                    }
                }

                // Prefer standard Launcher3 'favorites' table first
                val orderedTables = candidateTables.sortedBy { name ->
                    when {
                        name.equals("favorites", ignoreCase = true) -> 0
                        name.contains("favorite", ignoreCase = true) -> 1
                        name.contains("desktop", ignoreCase = true) -> 2
                        name.contains("home", ignoreCase = true) -> 3
                        else -> 4
                    }
                }

                for (table in orderedTables) {
                    val rows = runCatching {
                        database.rawQuery("SELECT * FROM \"$table\"", null).use { cursor ->
                            readRowsFromCursor(cursor)
                        }
                    }.getOrDefault(emptyList())

                    if (rows.isNotEmpty()) {
                        val layout = buildImportedLayout(rows, installedApps, sourceLabel)
                        if (layout.importedAppsCount + layout.importedFoldersCount + layout.importedDockCount > 0) {
                            return Result.success(layout)
                        }
                    }
                }
            }
            Result.failure(IllegalArgumentException("No matching installed apps were found in this launcher database."))
        } catch (e: Throwable) {
            Result.failure(IllegalArgumentException("Could not read launcher database: ${e.message}"))
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun readRowsFromCursor(cursor: Cursor): List<RawFavoriteRow> {
        val colNames = cursor.columnNames.map { it.lowercase() }
        fun colIndex(vararg names: String): Int {
            for (n in names) {
                val idx = colNames.indexOf(n.lowercase())
                if (idx >= 0) return idx
            }
            return -1
        }

        val idIdx = colIndex("_id", "id")
        val titleIdx = colIndex("title", "label", "name")
        val intentIdx = colIndex("intent", "uri")
        val pkgIdx = colIndex("packagename", "package", "pkg")
        val clsIdx = colIndex("classname", "class", "activity")
        val containerIdx = colIndex("container")
        val screenIdx = colIndex("screen", "page", "screenid")
        val xIdx = colIndex("cellx", "x")
        val yIdx = colIndex("celly", "y")
        val typeIdx = colIndex("itemtype", "type")

        // Must have at least intent or packageName to be a favorites table
        if (intentIdx < 0 && pkgIdx < 0) return emptyList()

        val result = mutableListOf<RawFavoriteRow>()
        while (cursor.moveToNext()) {
            val id = if (idIdx >= 0 && !cursor.isNull(idIdx)) cursor.getLong(idIdx) else (result.size + 1L)
            val title = if (titleIdx >= 0 && !cursor.isNull(titleIdx)) cursor.getString(titleIdx) else null
            val intent = if (intentIdx >= 0 && !cursor.isNull(intentIdx)) cursor.getString(intentIdx) else null
            val pkg = if (pkgIdx >= 0 && !cursor.isNull(pkgIdx)) cursor.getString(pkgIdx) else null
            val cls = if (clsIdx >= 0 && !cursor.isNull(clsIdx)) cursor.getString(clsIdx) else null
            val container = if (containerIdx >= 0 && !cursor.isNull(containerIdx)) cursor.getInt(containerIdx) else CONTAINER_DESKTOP
            val screen = if (screenIdx >= 0 && !cursor.isNull(screenIdx)) cursor.getInt(screenIdx) else 0
            val cellX = if (xIdx >= 0 && !cursor.isNull(xIdx)) cursor.getInt(xIdx) else 0
            val cellY = if (yIdx >= 0 && !cursor.isNull(yIdx)) cursor.getInt(yIdx) else 0
            val itemType = if (typeIdx >= 0 && !cursor.isNull(typeIdx)) cursor.getInt(typeIdx) else ITEM_TYPE_APPLICATION

            result.add(
                RawFavoriteRow(
                    id = id,
                    title = title,
                    intent = intent,
                    packageName = pkg,
                    className = cls,
                    container = container,
                    screen = screen,
                    cellX = cellX,
                    cellY = cellY,
                    itemType = itemType,
                )
            )
        }
        return result
    }

    private fun parseXmlText(
        xmlText: String,
        installedApps: List<AppEntry>,
        sourceLabel: String,
    ): Result<ImportedLayout> {
        val rows = mutableListOf<RawFavoriteRow>()
        var nextId = 1L
        var activeFolderId: Long? = null
        var inHotseat = false

        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(xmlText.reader())
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase()
                        fun attr(vararg names: String): String? {
                            for (i in 0 until parser.attributeCount) {
                                val aName = parser.getAttributeName(i).lowercase()
                                if (names.any { aName == it || aName.endsWith(":$it") }) {
                                    return parser.getAttributeValue(i)
                                }
                            }
                            return null
                        }

                        when (tag) {
                            "hotseat", "dock" -> inHotseat = true
                            "folder" -> {
                                val folderId = nextId++
                                activeFolderId = folderId
                                rows.add(
                                    RawFavoriteRow(
                                        id = folderId,
                                        title = attr("title", "name", "label") ?: "Folder",
                                        intent = null,
                                        packageName = null,
                                        className = null,
                                        container = if (inHotseat) CONTAINER_HOTSEAT else CONTAINER_DESKTOP,
                                        screen = attr("screen", "page")?.toIntOrNull() ?: 0,
                                        cellX = attr("x", "cellx")?.toIntOrNull() ?: 0,
                                        cellY = attr("y", "celly")?.toIntOrNull() ?: 0,
                                        itemType = ITEM_TYPE_FOLDER,
                                    )
                                )
                            }
                            "favorite", "shortcut", "app" -> {
                                val containerAttr = attr("container")?.toIntOrNull()
                                val folderId = activeFolderId
                                val container = when {
                                    folderId != null -> folderId.toInt()
                                    containerAttr != null -> containerAttr
                                    inHotseat -> CONTAINER_HOTSEAT
                                    else -> CONTAINER_DESKTOP
                                }
                                rows.add(
                                    RawFavoriteRow(
                                        id = nextId++,
                                        title = attr("title", "label", "name"),
                                        intent = attr("intent", "uri"),
                                        packageName = attr("packagename", "package", "pkg"),
                                        className = attr("classname", "class", "activity"),
                                        container = container,
                                        screen = attr("screen", "page")?.toIntOrNull() ?: 0,
                                        cellX = attr("x", "cellx")?.toIntOrNull() ?: 0,
                                        cellY = attr("y", "celly")?.toIntOrNull() ?: 0,
                                        itemType = ITEM_TYPE_APPLICATION,
                                    )
                                )
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name.lowercase()) {
                            "folder" -> activeFolderId = null
                            "hotseat", "dock" -> inHotseat = false
                        }
                    }
                }
                eventType = parser.next()
            }
        }

        if (rows.isEmpty()) {
            return Result.failure(IllegalArgumentException("No app shortcuts found in this XML file."))
        }
        val layout = buildImportedLayout(rows, installedApps, sourceLabel)
        if (layout.importedAppsCount + layout.importedFoldersCount + layout.importedDockCount == 0) {
            return Result.failure(IllegalArgumentException("No matching installed apps were found in this XML file."))
        }
        return Result.success(layout)
    }

    private fun parseJsonText(
        jsonText: String,
        installedApps: List<AppEntry>,
    ): Result<ImportedLayout> {
        // First check if it's a native Horizon JSON backup
        val nativeConfig = runCatching { json.decodeFromString<LauncherConfig>(jsonText) }.getOrNull()
        if (nativeConfig != null && (nativeConfig.homeItems.isNotEmpty() || nativeConfig.dockItems.isNotEmpty())) {
            val appCount = nativeConfig.homeItems.count { it is HomeItem.AppShortcut }
            val folderCount = nativeConfig.homeItems.count { it is HomeItem.FolderItem }
            return Result.success(
                ImportedLayout(
                    homeItems = nativeConfig.homeItems,
                    dockItems = nativeConfig.dockItems,
                    pageCount = nativeConfig.pageCount,
                    suggestedColumns = nativeConfig.homeColumns,
                    suggestedRows = nativeConfig.homeRows,
                    suggestedDockColumns = nativeConfig.dockColumns,
                    importedAppsCount = appCount,
                    importedFoldersCount = folderCount,
                    importedDockCount = nativeConfig.dockItems.size,
                    sourceLabel = "Horizon Backup",
                    fullConfig = nativeConfig,
                )
            )
        }

        // Otherwise try generic JSON layout extraction
        val rows = mutableListOf<RawFavoriteRow>()
        var nextId = 1L
        fun walk(el: JsonElement, defaultContainer: Int) {
            when (el) {
                is JsonArray -> el.forEach { walk(it, defaultContainer) }
                is JsonObject -> {
                    val pkg = el["packageName"]?.jsonPrimitive?.contentOrNull
                        ?: el["package"]?.jsonPrimitive?.contentOrNull
                    val intent = el["intent"]?.jsonPrimitive?.contentOrNull
                    if (pkg != null || intent != null) {
                        rows.add(
                            RawFavoriteRow(
                                id = nextId++,
                                title = el["title"]?.jsonPrimitive?.contentOrNull
                                    ?: el["label"]?.jsonPrimitive?.contentOrNull,
                                intent = intent,
                                packageName = pkg,
                                className = el["className"]?.jsonPrimitive?.contentOrNull
                                    ?: el["activity"]?.jsonPrimitive?.contentOrNull,
                                container = el["container"]?.jsonPrimitive?.intOrNull ?: defaultContainer,
                                screen = el["screen"]?.jsonPrimitive?.intOrNull
                                    ?: el["page"]?.jsonPrimitive?.intOrNull ?: 0,
                                cellX = el["cellX"]?.jsonPrimitive?.intOrNull
                                    ?: el["col"]?.jsonPrimitive?.intOrNull
                                    ?: el["x"]?.jsonPrimitive?.intOrNull ?: 0,
                                cellY = el["cellY"]?.jsonPrimitive?.intOrNull
                                    ?: el["row"]?.jsonPrimitive?.intOrNull
                                    ?: el["y"]?.jsonPrimitive?.intOrNull ?: 0,
                                itemType = ITEM_TYPE_APPLICATION,
                            )
                        )
                    } else {
                        for ((key, value) in el) {
                            val nextContainer = if (key.contains("dock", ignoreCase = true) || key.contains("hotseat", ignoreCase = true)) {
                                CONTAINER_HOTSEAT
                            } else defaultContainer
                            walk(value, nextContainer)
                        }
                    }
                }
                else -> Unit
            }
        }

        runCatching { walk(json.parseToJsonElement(jsonText), CONTAINER_DESKTOP) }
        if (rows.isEmpty()) {
            return Result.failure(IllegalArgumentException("No supported launcher layout found in this JSON file."))
        }
        val layout = buildImportedLayout(rows, installedApps, "JSON Backup")
        if (layout.importedAppsCount + layout.importedFoldersCount + layout.importedDockCount == 0) {
            return Result.failure(IllegalArgumentException("No matching installed apps were found in this JSON file."))
        }
        return Result.success(layout)
    }

    private fun buildImportedLayout(
        rows: List<RawFavoriteRow>,
        installedApps: List<AppEntry>,
        sourceLabel: String,
    ): ImportedLayout {
        val personalByComponent = installedApps.filter { !it.isWorkProfile }
            .associateBy { "${it.packageName}/${it.className}" }
        val personalByPkg = installedApps.filter { !it.isWorkProfile }
            .groupBy { it.packageName }
            .mapValues { it.value.first() }
        val anyByPkg = installedApps
            .groupBy { it.packageName }
            .mapValues { it.value.first() }

        fun matchApp(row: RawFavoriteRow): AppEntry? {
            var pkg = row.packageName
            var cls = row.className
            if (pkg.isNullOrBlank() && !row.intent.isNullOrBlank()) {
                val parsed = runCatching { Intent.parseUri(row.intent, 0) }.getOrNull()
                pkg = parsed?.component?.packageName ?: parsed?.`package`
                cls = parsed?.component?.className
                if (pkg.isNullOrBlank()) {
                    val match = Regex("component=([^/;\"]+)/(?:([^;\"]+))?").find(row.intent)
                    if (match != null) {
                        pkg = match.groupValues[1]
                        val rawCls = match.groupValues.getOrNull(2).orEmpty()
                        cls = if (rawCls.startsWith(".")) "$pkg$rawCls" else rawCls
                    }
                }
            }
            if (pkg.isNullOrBlank()) return null
            if (!cls.isNullOrBlank()) {
                personalByComponent["$pkg/$cls"]?.let { return it }
            }
            return personalByPkg[pkg] ?: anyByPkg[pkg]
        }

        // Group folder child items by parent folder _id
        val folderChildrenById = mutableMapOf<Long, MutableList<AppEntry>>()
        for (row in rows) {
            if (row.container > 0 && row.itemType != ITEM_TYPE_FOLDER) {
                val app = matchApp(row) ?: continue
                folderChildrenById.getOrPut(row.container.toLong()) { mutableListOf() }.add(app)
            }
        }

        // Desktop items (container == -100)
        val desktopRows = rows.filter { it.container == CONTAINER_DESKTOP }
        val uniqueScreens = desktopRows.map { it.screen }.distinct().sorted()
        val screenIndexMap = uniqueScreens.withIndex().associate { (idx, scr) -> scr to idx }

        val maxX = desktopRows.maxOfOrNull { it.cellX.coerceAtLeast(0) } ?: 4
        val maxY = desktopRows.maxOfOrNull { it.cellY.coerceAtLeast(0) } ?: 4
        val cols = (maxX + 1).coerceIn(4, 6)
        val rowsCount = (maxY + 1).coerceIn(4, 7)
        val pageCount = uniqueScreens.size.coerceIn(1, 7)

        val occupied = mutableSetOf<Triple<Int, Int, Int>>()
        fun findSlot(preferredPage: Int, preferredX: Int, preferredY: Int): Triple<Int, Int, Int>? {
            val p = preferredPage.coerceIn(0, pageCount - 1)
            val x = preferredX.coerceIn(0, cols - 1)
            val y = preferredY.coerceIn(0, rowsCount - 1)
            val first = Triple(p, x, y)
            if (first !in occupied) {
                occupied.add(first)
                return first
            }
            for (pageTry in 0 until pageCount) {
                val pageIdx = (p + pageTry) % pageCount
                for (r in 0 until rowsCount) {
                    for (c in 0 until cols) {
                        val candidate = Triple(pageIdx, c, r)
                        if (candidate !in occupied) {
                            occupied.add(candidate)
                            return candidate
                        }
                    }
                }
            }
            return null
        }

        val homeItems = mutableListOf<HomeItem>()
        var appsCount = 0
        var foldersCount = 0

        for (row in desktopRows) {
            val page = screenIndexMap[row.screen] ?: 0
            if (row.itemType == ITEM_TYPE_FOLDER) {
                val children = folderChildrenById[row.id].orEmpty().map { it.key }.distinct()
                if (children.isNotEmpty()) {
                    val slot = findSlot(page, row.cellX, row.cellY) ?: continue
                    homeItems.add(
                        HomeItem.FolderItem(
                            id = UUID.randomUUID().toString(),
                            page = slot.first,
                            col = slot.second,
                            row = slot.third,
                            name = row.title?.takeIf { it.isNotBlank() } ?: "Folder",
                            appKeys = children,
                        )
                    )
                    foldersCount++
                }
            } else if (row.itemType == ITEM_TYPE_APPLICATION || row.itemType == ITEM_TYPE_SHORTCUT) {
                val app = matchApp(row) ?: continue
                val slot = findSlot(page, row.cellX, row.cellY) ?: continue
                homeItems.add(
                    HomeItem.AppShortcut(
                        id = UUID.randomUUID().toString(),
                        page = slot.first,
                        col = slot.second,
                        row = slot.third,
                        appKey = app.key,
                    )
                )
                appsCount++
            }
        }

        // Hotseat / Dock items (container == -101)
        val dockRows = rows
            .filter { it.container == CONTAINER_HOTSEAT }
            .sortedWith(compareBy({ it.screen }, { it.cellX }))

        val dockItems = mutableListOf<DockItem>()
        var dockPos = 0
        val maxDockSlots = 6
        for (row in dockRows) {
            if (dockPos >= maxDockSlots) break
            if (row.itemType == ITEM_TYPE_FOLDER) {
                val children = folderChildrenById[row.id].orEmpty().map { it.key }.distinct()
                if (children.isNotEmpty()) {
                    dockItems.add(
                        DockItem.DockFolder(
                            id = UUID.randomUUID().toString(),
                            position = dockPos++,
                            name = row.title?.takeIf { it.isNotBlank() } ?: "Folder",
                            appKeys = children,
                        )
                    )
                }
            } else if (row.itemType == ITEM_TYPE_APPLICATION || row.itemType == ITEM_TYPE_SHORTCUT) {
                val app = matchApp(row) ?: continue
                dockItems.add(
                    DockItem.DockApp(
                        id = UUID.randomUUID().toString(),
                        position = dockPos++,
                        appKey = app.key,
                    )
                )
            }
        }

        val suggestedDockCols = dockItems.size.coerceIn(4, 6)

        return ImportedLayout(
            homeItems = homeItems,
            dockItems = dockItems,
            pageCount = pageCount.coerceAtLeast(2),
            suggestedColumns = cols,
            suggestedRows = rowsCount,
            suggestedDockColumns = suggestedDockCols,
            importedAppsCount = appsCount,
            importedFoldersCount = foldersCount,
            importedDockCount = dockItems.size,
            sourceLabel = sourceLabel,
        )
    }
}
