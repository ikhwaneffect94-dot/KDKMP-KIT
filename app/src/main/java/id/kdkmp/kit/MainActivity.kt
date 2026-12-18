package id.kdkmp.kit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.GZIPInputStream
import android.util.Base64
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font

private val Forest = Color(0xFF17483E)
private val ForestDark = Color(0xFF10382F)
private val Mint = Color(0xFFE8F2ED)
private val Canvas = Color(0xFFF6F8F6)
private val Ink = Color(0xFF172B27)
private val Muted = Color(0xFF71817B)
private val Line = Color(0xFFE5EBE7)
private val GsonInstance = Gson()

private data class KitModule(
    val id: String,
    val path: String,
    val name: String,
    val title: String,
    val category: String,
    val extension: String,
    val mode: String,
    val schema: JsonObject
)

private data class InputField(
    val key: String,
    val label: String,
    val type: String = "text",
    val options: List<String> = emptyList(),
    val maxLength: Int? = null
)

private data class ReaderContent(
    val path: String,
    val title: String,
    val format: String,
    val content: String?,
    val scanned: Boolean,
    val pageImages: List<String> = emptyList()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        TemplateBootstrap.install(applicationContext)
        LibraryBootstrap.install(applicationContext)
        setContent { KdkmpKitApp() }
    }
}

private object TemplateBootstrap {
    private val supportedExtensions = setOf("xlsx", "docx", "pdf")

    private fun countTemplates(root: File): Int =
        if (!root.exists()) 0 else root.walkTopDown().count {
            it.isFile && it.extension.lowercase(Locale.ROOT) in supportedExtensions
        }

    fun install(context: Context): Boolean {
        val destination = File(context.filesDir, "kdkmp_templates")
        val existingCount = countTemplates(destination)
        if (File(destination, ".installed").exists() && existingCount >= 40) return true

        val assetNames = context.assets.list("")?.toSet().orEmpty()
        val assetName = when {
            "source_templates.zip" in assetNames -> "source_templates.zip"
            "source_templates.zip.gz" in assetNames -> "source_templates.zip.gz"
            else -> null
        }
        if (assetName == null) return existingCount >= 40

        val staging = File(context.filesDir, "kdkmp_templates_staging")
        staging.deleteRecursively()
        staging.mkdirs()
        try {
            context.assets.open(assetName).use { source ->
                // Android's asset packager may transparently expand a .gz asset
                // and expose it as source_templates.zip. Detect the stream header
                // instead of relying on the original filename.
                val buffered = java.io.BufferedInputStream(source)
                buffered.mark(2)
                val magic = ByteArray(2)
                val magicCount = buffered.read(magic)
                buffered.reset()
                val archiveStream = if (
                    magicCount == 2 &&
                    magic[0] == 0x1f.toByte() &&
                    magic[1] == 0x8b.toByte()
                ) GZIPInputStream(buffered) else buffered

                ZipInputStream(archiveStream).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val clean = entry.name.replace('\\', '/').trimStart('/')
                        if (clean.isNotBlank() && !clean.split('/').contains("..")) {
                            val target = File(staging, clean)
                            val root = staging.canonicalFile
                            val canonical = target.canonicalFile
                            if (canonical.path.startsWith(root.path + File.separator) || canonical == root) {
                                if (entry.isDirectory) target.mkdirs() else {
                                    target.parentFile?.mkdirs()
                                    FileOutputStream(target).use { output -> zip.copyTo(output) }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            val extractedCount = countTemplates(staging)
            if (extractedCount < 40) {
                throw IOException("Paket template hanya berisi $extractedCount dokumen; minimal 40 file dibutuhkan.")
            }
            File(staging, ".installed").writeText("1")
            destination.deleteRecursively()
            if (!staging.renameTo(destination)) throw IOException("Paket template tidak dapat dipasang.")
            return true
        } catch (_: Exception) {
            staging.deleteRecursively()
            return false
        }
    }

    fun source(context: Context, relativePath: String): File {
        val normalized = relativePath.replace('\\', '/').trimStart('/')
        val root = File(context.filesDir, "kdkmp_templates").canonicalFile
        val direct = File(root, normalized).canonicalFile
        if (!direct.path.startsWith(root.path + File.separator)) {
            throw IOException("Lokasi template tidak valid.")
        }
        if (direct.isFile) return direct

        // Some prepared archives contain an extra top-level folder. Resolve only
        // an unambiguous suffix match so duplicate filenames are never mixed up.
        val suffixMatches = if (root.exists()) root.walkTopDown().filter { file ->
            if (!file.isFile) false else {
                val rel = file.relativeTo(root).invariantSeparatorsPath
                rel == normalized || rel.endsWith("/$normalized")
            }
        }.toList() else emptyList()

        if (suffixMatches.size == 1) return suffixMatches.single()
        if (suffixMatches.size > 1) {
            throw IOException("Template ditemukan lebih dari satu kali untuk path: $relativePath")
        }

        val baseName = normalized.substringAfterLast('/')
        val nameMatches = if (root.exists()) root.walkTopDown()
            .filter { it.isFile && it.name.equals(baseName, ignoreCase = true) }
            .toList() else emptyList()
        if (nameMatches.size == 1) return nameMatches.single()

        val found = countTemplates(root)
        throw IOException(
            "Template asli tidak ditemukan: $relativePath. " +
                "Paket template terpasang berisi $found dokumen. Periksa kembali paket aset APK."
        )
    }

    fun available(context: Context): Boolean {
        val root = File(context.filesDir, "kdkmp_templates")
        return File(root, ".installed").exists() && countTemplates(root) >= 40
    }
}


private object LibraryBootstrap {
    fun install(context: Context): Boolean {
        val destination = File(context.filesDir, "kdkmp_library")
        if (File(destination, "library_content.json").exists()) return true
        if (context.assets.list("")?.contains("library_assets.zip") != true) return false
        val staging = File(context.filesDir, "kdkmp_library_staging")
        staging.deleteRecursively()
        staging.mkdirs()
        try {
            context.assets.open("library_assets.zip").use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val normalized = entry.name.replace('\\', '/').trimStart('/')
                        if (normalized.isNotBlank() && !normalized.split('/').contains("..")) {
                            val target = File(staging, normalized)
                            val root = staging.canonicalFile
                            val canonical = target.canonicalFile
                            if (canonical.path.startsWith(root.path + File.separator) || canonical == root) {
                                if (entry.isDirectory) target.mkdirs() else {
                                    target.parentFile?.mkdirs()
                                    FileOutputStream(target).use { out -> zip.copyTo(out) }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            if (!File(staging, "library_content.json").exists()) throw IOException("Indeks pustaka tidak ditemukan.")
            destination.deleteRecursively()
            if (!staging.renameTo(destination)) throw IOException("Paket pustaka tidak dapat dipasang.")
            return true
        } catch (_: Exception) {
            staging.deleteRecursively()
            return false
        }
    }
}

private object FormStore : SQLiteOpenHelperHolder() {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS saved_forms (form_key TEXT PRIMARY KEY, payload TEXT NOT NULL, updated_at INTEGER NOT NULL)")
    }

    fun read(context: Context, key: String): String? {
        val db = getDb(context)
        db.rawQuery("SELECT payload FROM saved_forms WHERE form_key=?", arrayOf(key)).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    fun write(context: Context, key: String, payload: String) {
        val db = getDb(context)
        db.execSQL(
            "INSERT OR REPLACE INTO saved_forms(form_key,payload,updated_at) VALUES(?,?,?)",
            arrayOf(key, payload, System.currentTimeMillis())
        )
    }
}

private abstract class SQLiteOpenHelperHolder {
    private val helpers = mutableMapOf<String, SQLiteOpenHelper>()
    protected abstract fun onCreate(db: SQLiteDatabase)

    @Synchronized
    fun getDb(context: Context): SQLiteDatabase {
        val name = "kdkmp-kit-data.db"
        val helper = helpers.getOrPut(context.applicationContext.packageName) {
            object : SQLiteOpenHelper(context.applicationContext, name, null, 1) {
                override fun onCreate(db: SQLiteDatabase) = this@SQLiteOpenHelperHolder.onCreate(db)
                override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        }
        return helper.writableDatabase
    }
}

private object CatalogRepository {
    private fun compressedAsset(context: Context, name: String): String {
        val encoded = context.assets.open(name).bufferedReader().use { it.readText() }
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        return GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader().use { it.readText() }
    }

    fun modules(context: Context): List<KitModule> {
        val raw = compressedAsset(context, "catalog.json.gz.b64")
        val array = JsonParser.parseString(raw).asJsonArray
        return array.map { el ->
            val o = el.asJsonObject
            KitModule(
                id = o.get("id").asString,
                path = o.get("path").asString,
                name = o.get("name").asString,
                title = o.get("title").asString,
                category = o.get("category").asString.trim(),
                extension = o.get("extension").asString,
                mode = o.get("mode").asString,
                schema = o.getAsJsonObject("schema") ?: JsonObject()
            )
        }
    }

    fun readers(context: Context): Map<String, ReaderContent> {
        val raw = try {
            File(context.filesDir, "kdkmp_library/library_content.json").readText()
        } catch (_: Exception) { return emptyMap() }
        val array = JsonParser.parseString(raw).asJsonArray
        return array.associate { el ->
            val o = el.asJsonObject
            val path = o.get("path").asString
            path to ReaderContent(
                path,
                o.get("title")?.asString ?: path,
                o.get("format")?.asString ?: "docx",
                o.get("content")?.takeUnless { it.isJsonNull }?.asString,
                o.get("scannedOrImageBased")?.asBoolean ?: false,
                run {
                    val group = o.get("pageGroup")?.takeUnless { it.isJsonNull }?.asString
                    val count = o.get("pageCount")?.asInt ?: 0
                    if (group.isNullOrBlank() || count <= 0) emptyList()
                    else (1..count).map { group + "/" + String.format(Locale.US, "%03d.webp", it) }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KdkmpKitApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val modules = remember { CatalogRepository.modules(context) }
    val readers = remember { CatalogRepository.readers(context) }
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedModule by remember { mutableStateOf<KitModule?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val inputModules = remember(modules) { modules.filter { it.mode == "input" } }
    val libraryModules = remember(modules) { modules.filter { it.mode == "library" } }
    val categories = remember(modules, activeTab) {
        (if (activeTab == 0) inputModules else libraryModules)
            .groupBy { it.category }
            .map { it.key to it.value.size }
            .sortedBy { it.first.lowercase(Locale.ROOT) }
    }
    val visibleModules = remember(modules, activeTab, selectedCategory, search) {
        (if (activeTab == 0) inputModules else libraryModules).filter {
            (selectedCategory == null || it.category == selectedCategory) &&
                (search.isBlank() || it.name.contains(search, true) || it.title.contains(search, true) || it.category.contains(search, true))
        }.sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    BackHandler(enabled = selectedModule != null || selectedCategory != null || showSettings) {
        when {
            showSettings -> showSettings = false
            selectedModule != null -> selectedModule = null
            selectedCategory != null -> selectedCategory = null
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Forest, onPrimary = Color.White, secondary = Color(0xFF6F9B87),
            background = Canvas, surface = Color.White, onSurface = Ink, outline = Line
        )
    ) {
        Scaffold(
            containerColor = Canvas,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                selectedModule?.title ?: selectedCategory?.let(::prettyCategory) ?: "KDKMP KIT",
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink
                            )
                            Text(
                                when {
                                    selectedModule != null -> selectedModule!!.name
                                    selectedCategory != null -> visibleModules.size.toString() + " dokumen"
                                    activeTab == 0 -> "Panel input dan pengelolaan"
                                    else -> "Pustaka materi dan panduan"
                                },
                                fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        if (selectedModule != null || selectedCategory != null || showSettings) {
                            IconButton(onClick = {
                                when {
                                    showSettings -> showSettings = false
                                    selectedModule != null -> selectedModule = null
                                    else -> selectedCategory = null
                                }
                            }) {
                                Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali", tint = Ink)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan", tint = Muted)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
                )
            },
            bottomBar = {
                if (selectedModule == null && !showSettings) {
                    NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0; selectedCategory = null; search = "" },
                            icon = { Icon(Icons.Outlined.Work, null) },
                            label = { Text("Input") }
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1; selectedCategory = null; search = "" },
                            icon = { Icon(Icons.Outlined.LibraryBooks, null) },
                            label = { Text("Pustaka") }
                        )
                        NavigationBarItem(
                            selected = showSettings,
                            onClick = { showSettings = true },
                            icon = { Icon(Icons.Outlined.Settings, null) },
                            label = { Text("Pengaturan") }
                        )
                    }
                }
            }
        ) { padding ->
            when {
                showSettings -> SettingsScreen(
                    Modifier.fillMaxSize().padding(padding),
                    inputCount = inputModules.size,
                    libraryCount = libraryModules.size,
                    templatesReady = TemplateBootstrap.available(context)
                )
                selectedModule != null -> {
                    val module = selectedModule!!
                    if (module.mode == "input") {
                        FormEditorScreen(
                            module = module,
                            modifier = Modifier.fillMaxSize().padding(padding),
                            onMessage = { message -> scope.launch { snackbar.showSnackbar(message) } }
                        )
                    } else {
                        ReaderScreen(
                            module = module,
                            reader = readers[module.path],
                            modifier = Modifier.fillMaxSize().padding(padding)
                        )
                    }
                }
                else -> Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                    if (selectedCategory == null) {
                        DashboardHeader(
                            inputCount = inputModules.size,
                            libraryCount = libraryModules.size,
                            activeTab = activeTab
                        )
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Text(prettyCategory(selectedCategory!!), fontSize = 16.sp, color = Ink, fontWeight = FontWeight.Bold)
                        Text("Pilih dokumen yang ingin " + if (activeTab == 0) "diisi." else "dibaca.", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Cari modul atau dokumen...", fontSize = 13.sp, color = Muted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    if (search.isNotBlank() || selectedCategory != null) {
                        if (visibleModules.isEmpty()) {
                            EmptyMessage("Dokumen tidak ditemukan", "Coba kata kunci atau kategori lain.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                                items(visibleModules, key = { it.id }) { item ->
                                    ModuleCard(item) { selectedModule = item }
                                }
                            }
                        }
                    } else {
                        Text(if (activeTab == 0) "Kelompok input" else "Kategori pustaka", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            gridItems(categories) { item ->
                                CategoryCard(item.first, item.second, categoryIcon(item.first)) {
                                    selectedCategory = item.first
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(inputCount: Int, libraryCount: Int, activeTab: Int) {
    Surface(Modifier.fillMaxWidth().padding(top = 6.dp), color = ForestDark, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(0xFF2B5D50), shape = RoundedCornerShape(13.dp), modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Work, null, tint = Color.White, modifier = Modifier.size(23.dp)) }
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text("KDKMP DOCUMENT KIT", fontSize = 10.sp, color = Color(0xFFBFD7CC), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Kerja dan belajar dalam satu aplikasi.", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Metric(inputCount.toString(), "Dokumen input")
                Metric(libraryCount.toString(), "Bahan pustaka")
                Metric("Offline", "Penyimpanan")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (activeTab == 0) "Isi melalui formulir sederhana. Hasil disusun ke template sumber."
                else "Baca pedoman, buku saku, SOP, dan materi pembelajaran di dalam aplikasi.",
                fontSize = 11.sp, color = Color(0xFFD0E4DA), lineHeight = 16.sp
            )
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Metric(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = Color(0xFFBFD7CC), fontSize = 10.sp)
    }
}

@Composable
private fun CategoryCard(name: String, count: Int, icon: ImageVector, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 126.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line),
        shape = RoundedCornerShape(17.dp),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Surface(color = Mint, shape = RoundedCornerShape(11.dp), modifier = Modifier.size(39.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = Forest, modifier = Modifier.size(21.dp)) }
            }
            Spacer(Modifier.height(11.dp))
            Text(prettyCategory(name), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(count.toString() + " dokumen", fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ArrowForward, null, tint = Forest, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun ModuleCard(module: KitModule, onClick: () -> Unit) {
    val icon = when (module.extension) {
        "xlsx" -> Icons.Outlined.TableChart
        "pdf" -> Icons.Outlined.PictureAsPdf
        else -> Icons.Outlined.Description
    }
    Surface(
        Modifier.fillMaxWidth().clickable { onClick() },
        color = Color.White, shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Mint, shape = RoundedCornerShape(11.dp), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = Forest, modifier = Modifier.size(21.dp)) }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(module.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(module.name + " • " + module.extension.uppercase(Locale.ROOT), fontSize = 10.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Outlined.ArrowForward, null, tint = Forest, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier, inputCount: Int, libraryCount: Int, templatesReady: Boolean) {
    Column(modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pengaturan aplikasi", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Surface(color = Color.White, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Isi paket", fontWeight = FontWeight.Bold, color = Ink)
                Text("$inputCount dokumen input dan $libraryCount bahan pustaka terdaftar.", fontSize = 12.sp, color = Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (templatesReady) Icons.Outlined.CheckCircle else Icons.Outlined.Folder, null, tint = if (templatesReady) Forest else Color(0xFFC58A36))
                    Spacer(Modifier.width(8.dp))
                    Text(if (templatesReady) "Template asli tersedia di penyimpanan aplikasi." else "Paket template asli belum tersedia di build ini.", fontSize = 12.sp, color = Ink)
                }
            }
        }
        Surface(color = Mint, shape = RoundedCornerShape(15.dp)) {
            Text(
                "Data formulir disimpan lokal di perangkat. Ekspor memakai salinan dokumen sumber; file contoh di dalam aplikasi tidak ditimpa.",
                Modifier.padding(14.dp), fontSize = 12.sp, color = ForestDark, lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun FormEditorScreen(module: KitModule, modifier: Modifier, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val templatesReady = remember { TemplateBootstrap.available(context) }
    val schema = module.schema
    val isXlsx = schema.get("type")?.asString == "xlsx"
    val sheets = remember(module.id) {
        if (isXlsx) schema.getAsJsonArray("sheets")?.toList()?.map { it.asJsonObject } ?: emptyList()
        else emptyList()
    }
    var selectedSheetName by remember(module.id) {
        mutableStateOf(sheets.firstOrNull()?.get("name")?.asString ?: "")
    }
    val selectedSheet = remember(sheets, selectedSheetName) {
        sheets.firstOrNull { it.get("name")?.asString == selectedSheetName }
    }
    val formKey = module.id + if (isXlsx) "::" + selectedSheetName else ""
    val fields = remember(module.id, selectedSheetName) { buildFields(schema, selectedSheet, isXlsx).map(::smartInputField) }
    val docxRowIndexes = remember(fields, isXlsx) {
        if (isXlsx) emptyList()
        else fields.mapNotNull {
            Regex("^t\\d+r(\\d+)c\\d+$").find(it.key)?.groupValues?.get(1)?.toIntOrNull()
        }.distinct().sorted()
    }
    val availableDocxRows = docxRowIndexes.size
    var visibleDocxRows by remember(formKey) { mutableIntStateOf(1) }
    val visibleFields = remember(fields, isXlsx, visibleDocxRows) {
        if (isXlsx) fields else fields.filter { field ->
            val row = Regex("^t\\d+r(\\d+)c\\d+$").find(field.key)?.groupValues?.get(1)?.toIntOrNull()
            row == null || docxRowIndexes.indexOf(row) < visibleDocxRows
        }
    }

    val values = remember(formKey) { mutableStateMapOf<String, String>() }
    val records = remember(formKey) { mutableStateListOf<Map<String, String>>() }
    var editingRecordIndex by remember(formKey) { mutableIntStateOf(-1) }
    var loaded by remember(formKey) { mutableStateOf(false) }
    var saving by remember(formKey) { mutableStateOf(false) }
    var masterRevision by remember(module.id) { mutableIntStateOf(0) }
    val masterFile = remember(module.id) { MasterDocumentStore.file(context, module) }
    val masterReady = masterRevision >= 0 && masterFile.isFile
    var masterFolderLabel by remember(module.id) { mutableStateOf(MasterDocumentStore.folderName(context)) }
    val formListState = remember(formKey) { androidx.compose.foundation.lazy.LazyListState() }

    LaunchedEffect(formKey) {
        loaded = false
        values.clear()
        records.clear()
        editingRecordIndex = -1
        val stored = withContextIO { decodeStoredRows(FormStore.read(context, formKey)) }
        records.addAll(stored)
        if (!isXlsx && stored.isNotEmpty()) values.putAll(stored.first())
        loaded = true
    }

    // Rebuild the one internal master file from SQLite when this document opens.
    LaunchedEffect(module.id) {
        try {
            val exists = withContextIO { MasterDocumentStore.hasSavedData(context, module, schema) }
            if (exists) {
                val rebuilt = withContextIO { MasterDocumentStore.rebuild(context, module, schema) }
                withContextIO { MasterDocumentStore.syncToFolder(context, module, rebuilt) }
                masterRevision += 1
            }
        } catch (e: Exception) {
            onMessage("Data tersimpan, tetapi file utama belum dapat diperbarui: " + (e.localizedMessage ?: "kesalahan file"))
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            scope.launch {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                    MasterDocumentStore.setFolder(context, treeUri)
                    masterFolderLabel = MasterDocumentStore.folderName(context)
                    val synced = withContextIO {
                        if (MasterDocumentStore.hasSavedData(context, module, schema)) {
                            val rebuilt = MasterDocumentStore.rebuild(context, module, schema)
                            MasterDocumentStore.syncToFolder(context, module, rebuilt)
                        } else {
                            true
                        }
                    }
                    masterRevision += 1
                    onMessage(
                        if (synced) "Folder utama disiapkan. File akan diperbarui di folder yang sama setiap kali data disimpan."
                        else "Folder dipilih, tetapi file utama belum berhasil disalin. Periksa izin folder lalu pilih ulang."
                    )
                } catch (e: Exception) {
                    onMessage("Folder utama gagal disiapkan: " + (e.localizedMessage ?: "izin tidak tersedia"))
                }
            }
        }
    }

    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(mimeFor(module.extension))
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = withContextIO {
                        if (!masterFile.isFile) throw IOException("Belum ada file utama. Simpan data terlebih dahulu.")
                        masterFile.readBytes()
                    }
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                        ?: throw IOException("Tidak dapat menulis file hasil.")
                    onMessage("Salinan terbaru file utama berhasil diekspor.")
                } catch (e: Exception) {
                    onMessage(e.localizedMessage ?: "Ekspor gagal.")
                }
            }
        }
    }

    fun makePayload(rows: List<Map<String, String>>): String {
        val array = JsonArray()
        rows.forEach { row ->
            val item = JsonObject()
            row.forEach { (key, value) -> item.addProperty(key, value) }
            array.add(item)
        }
        return array.toString()
    }

    fun saveCurrentData() {
        if (!templatesReady) {
            onMessage("Template asli belum tersedia. Data belum dapat disusun ke file utama.")
            return
        }
        val current = if (isXlsx) values.toMap() else {
            fields.associate { field -> field.key to values[field.key].orEmpty() }
        }
        if (current.values.none { it.isNotBlank() }) {
            onMessage("Isi setidaknya satu kolom sebelum menyimpan.")
            return
        }

        val nextRows = if (isXlsx) {
            records.map { it.toMap() }.toMutableList().apply {
                if (editingRecordIndex in indices) this[editingRecordIndex] = current
                else add(current)
            }
        } else {
            // A DOCX/PDF template is one working document. Saving edits the
            // same master document instead of making one file per submission.
            listOf(current)
        }

        if (isXlsx) {
            val maxRecords = selectedSheet?.get("maxRecords")?.asInt ?: Int.MAX_VALUE
            if (nextRows.size > maxRecords) {
                onMessage("Maksimal " + maxRecords + " baris pada template ini.")
                return
            }
        }

        val wasEditing = isXlsx && editingRecordIndex in records.indices
        saving = true
        scope.launch {
            try {
                val folderSynced = withContextIO {
                    FormStore.write(context, formKey, makePayload(nextRows))
                    val rebuilt = MasterDocumentStore.rebuild(context, module, schema)
                    MasterDocumentStore.syncToFolder(context, module, rebuilt)
                }
                records.clear()
                records.addAll(nextRows)
                values.clear()
                editingRecordIndex = -1
                masterRevision += 1
                onMessage(
                    when {
                        MasterDocumentStore.hasFolder(context) && folderSynced ->
                            "Data tersimpan. File utama di folder pilihan sudah diperbarui."
                        MasterDocumentStore.hasFolder(context) ->
                            "Data tersimpan di aplikasi, tetapi file di folder pilihan gagal diperbarui. Pilih ulang folder utama."
                        isXlsx && wasEditing -> "Perubahan data tersimpan. Pilih folder utama agar satu file Excel ikut diperbarui."
                        isXlsx -> "Data baru tersimpan. Pilih folder utama agar satu file Excel ikut diperbarui."
                        else -> "Dokumen tersimpan. Pilih folder utama agar satu file dokumen ikut diperbarui."
                    }
                )
            } catch (e: Exception) {
                onMessage("Data belum berhasil disimpan: " + (e.localizedMessage ?: "kesalahan penyimpanan"))
            } finally {
                saving = false
            }
        }
    }

    fun deleteRecord(index: Int) {
        if (index !in records.indices) return
        val nextRows = records.map { it.toMap() }.toMutableList().apply { removeAt(index) }
        saving = true
        scope.launch {
            try {
                val folderSynced = withContextIO {
                    FormStore.write(context, formKey, makePayload(nextRows))
                    val rebuilt = MasterDocumentStore.rebuild(context, module, schema)
                    MasterDocumentStore.syncToFolder(context, module, rebuilt)
                }
                records.clear()
                records.addAll(nextRows)
                if (!isXlsx || editingRecordIndex == index) {
                    values.clear()
                    editingRecordIndex = -1
                } else if (editingRecordIndex > index) {
                    editingRecordIndex -= 1
                }
                masterRevision += 1
                onMessage(
                    if (MasterDocumentStore.hasFolder(context) && folderSynced) "Data dihapus. File utama di folder pilihan ikut diperbarui."
                    else "Data dihapus dari penyimpanan aplikasi. File utama lokal sudah diperbarui."
                )
            } catch (e: Exception) {
                onMessage("Data gagal dihapus: " + (e.localizedMessage ?: "kesalahan penyimpanan"))
            } finally {
                saving = false
            }
        }
    }

    Column(modifier.padding(horizontal = 17.dp)) {
        Spacer(Modifier.height(8.dp))
        Surface(color = Mint, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Forest, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Data dikelola di aplikasi. File utama diperbarui saat kamu menyimpan.", fontSize = 11.sp, color = ForestDark)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Folder utama: " + (masterFolderLabel ?: "belum dipilih"),
                        fontSize = 10.sp,
                        color = ForestDark,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { folderPicker.launch(null) }) {
                        Text(if (masterFolderLabel == null) "Pilih folder" else "Ubah folder", fontSize = 10.sp)
                    }
                }
                Text(
                    "Satu file per template akan diperbarui otomatis. Ekspor salinan hanya untuk backup/berbagi.",
                    fontSize = 10.sp,
                    color = ForestDark
                )
            }
        }

        if (module.extension == "pdf") {
            Spacer(Modifier.height(8.dp))
            Surface(color = Color(0xFFFFF4DF), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Pemetaan PDF saat ini baru mencakup 8 kolom identitas di halaman 1. Checklist dan bagian halaman 2–11 belum tersedia.",
                    Modifier.padding(11.dp), color = Color(0xFF805515), fontSize = 11.sp, lineHeight = 16.sp
                )
            }
        }

        if (isXlsx && sheets.size > 1) {
            Spacer(Modifier.height(10.dp))
            SheetSelector(sheets.mapNotNull { it.get("name")?.asString }, selectedSheetName) {
                selectedSheetName = it
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(if (isXlsx) "Formulir data" else "Formulir dokumen", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Ink)
        Text(
            if (isXlsx) "Isi satu data, simpan ke tabel utama, lalu edit atau hapus baris yang sudah tersimpan."
            else "Isi atau ubah dokumen yang sama. Setiap penyimpanan memperbarui file utama.",
            fontSize = 11.sp,
            color = Muted
        )
        Spacer(Modifier.height(10.dp))

        if (!loaded) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Forest)
            }
        } else if (fields.isEmpty()) {
            EmptyMessage("Form belum tersedia", "Dokumen ini memerlukan pemetaan kolom khusus sebelum dapat diisi melalui aplikasi.")
        } else {
            LazyColumn(
                state = formListState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(visibleFields, key = { it.key }) { field ->
                    SimpleField(field, values[field.key].orEmpty()) { values[field.key] = it }
                }

                if (!isXlsx && availableDocxRows > visibleDocxRows) {
                    item {
                        OutlinedButton(
                            onClick = { visibleDocxRows = (visibleDocxRows + 1).coerceAtMost(availableDocxRows) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("＋ Tambah baris", fontSize = 12.sp)
                        }
                    }
                }

                item {
                    Text(
                        if (isXlsx) "DATA TERSIMPAN (" + records.size + ")"
                        else if (records.isNotEmpty()) "DOKUMEN UTAMA TERSIMPAN"
                        else "BELUM ADA DOKUMEN TERSIMPAN",
                        fontSize = 11.sp,
                        color = Muted,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isXlsx) {
                    items(records.size, key = { index -> "record-" + index }) { index ->
                        val record = records[index]
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, if (editingRecordIndex == index) Forest else Line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Data #" + (index + 1), fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                                    if (editingRecordIndex == index) {
                                        Text("Sedang diedit", fontSize = 10.sp, color = Forest, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                fields.take(4).filter { !record[it.key].isNullOrBlank() }.forEach { field ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text(field.label, color = Muted, fontSize = 10.sp, modifier = Modifier.weight(0.9f))
                                        Text(record[field.key].orEmpty(), color = Ink, fontSize = 11.sp, modifier = Modifier.weight(1.1f))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            values.clear()
                                            values.putAll(record)
                                            editingRecordIndex = index
                                            scope.launch { formListState.animateScrollToItem(0) }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        enabled = !saving
                                    ) { Text("Edit data", fontSize = 11.sp) }
                                    TextButton(
                                        onClick = { deleteRecord(index) },
                                        enabled = !saving
                                    ) { Text("Hapus", color = Color(0xFFB54747), fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                } else if (records.isNotEmpty()) {
                    item {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, Line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Satu dokumen utama tersimpan untuk template ini.", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("Form di atas memuat isi terakhir. Ubah kolomnya lalu tekan Simpan perubahan untuk memperbarui dokumen yang sama.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
                                TextButton(
                                    onClick = { deleteRecord(0) },
                                    enabled = !saving
                                ) { Text("Hapus isi dokumen", color = Color(0xFFB54747), fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }

        if (loaded && fields.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp, top = 8.dp)
            ) {
                Button(
                    onClick = { saveCurrentData() },
                    modifier = Modifier.weight(1.15f),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !saving
                ) {
                    if (saving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text(
                            when {
                                isXlsx && editingRecordIndex >= 0 -> "Simpan perubahan"
                                isXlsx -> "Tambah ke tabel"
                                records.isNotEmpty() -> "Simpan perubahan"
                                else -> "Simpan dokumen"
                            },
                            fontSize = 11.sp
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (!masterReady) onMessage("Belum ada file utama. Simpan data terlebih dahulu.")
                        else createDocument.launch(suggestedName(module))
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !saving && masterReady
                ) {
                    Text("Ekspor salinan", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SheetSelector(names: List<String>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text(selected, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Start)
            Text("Pilih sheet")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            names.forEach { name ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(name); expanded = false })
            }
        }
    }
}

@Composable
private fun SimpleField(field: InputField, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var expanded by remember(field.key) { mutableStateOf(false) }

    fun openDatePicker() {
        val calendar = Calendar.getInstance()
        Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(value.trim())?.let { match ->
            runCatching {
                calendar.set(
                    match.groupValues[1].toInt(),
                    match.groupValues[2].toInt() - 1,
                    match.groupValues[3].toInt()
                )
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onChange(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openTimePicker() {
        val pieces = value.split(":")
        val hour = pieces.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = pieces.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        TimePickerDialog(
            context,
            { _, selectedHour, selectedMinute ->
                onChange(String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute))
            },
            hour,
            minute,
            true
        ).show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(field.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink)

        when {
            field.type == "select" && field.options.isNotEmpty() -> {
                Box {
                    OutlinedTextField(
                        value = value,
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                        readOnly = true,
                        placeholder = { Text("Pilih " + field.label.lowercase(Locale.ROOT), color = Muted, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = { TextButton(onClick = { expanded = true }) { Text("Pilih") } }
                    )
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        field.options.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { onChange(option); expanded = false }
                            )
                        }
                    }
                }
            }
            field.type == "date" -> {
                OutlinedTextField(
                    value = value,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().clickable { openDatePicker() },
                    placeholder = { Text("Pilih tanggal", fontSize = 12.sp, color = Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { TextButton(onClick = { openDatePicker() }) { Text("Kalender") } }
                )
            }
            field.type == "time" -> {
                OutlinedTextField(
                    value = value,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().clickable { openTimePicker() },
                    placeholder = { Text("Pilih waktu", fontSize = 12.sp, color = Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { TextButton(onClick = { openTimePicker() }) { Text("Jam") } }
                )
            }
            else -> {
                val keyboard = when (field.type) {
                    "number" -> KeyboardType.Number
                    "decimal" -> KeyboardType.Decimal
                    "phone" -> KeyboardType.Phone
                    "email" -> KeyboardType.Email
                    else -> KeyboardType.Text
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { proposed ->
                        val filtered = when (field.type) {
                            "number" -> proposed.filter(Char::isDigit)
                            "decimal" -> proposed.filter { it.isDigit() || it == '.' || it == ',' }
                            "phone" -> proposed.filter { it.isDigit() || it == '+' }
                            else -> proposed
                        }
                        onChange(if (field.maxLength != null) filtered.take(field.maxLength) else filtered)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            when (field.type) {
                                "number" -> "Masukkan angka"
                                "decimal" -> "Masukkan angka"
                                "phone" -> "Masukkan nomor telepon"
                                "email" -> "nama@email.com"
                                "multiline" -> "Masukkan " + field.label.lowercase(Locale.ROOT)
                                else -> "Masukkan " + field.label.lowercase(Locale.ROOT)
                            },
                            fontSize = 12.sp,
                            color = Muted
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                    singleLine = field.type != "multiline",
                    minLines = if (field.type == "multiline") 3 else 1,
                    shape = RoundedCornerShape(12.dp),
                    supportingText = if (field.maxLength != null) {
                        { Text(value.length.toString() + "/" + field.maxLength + " digit", fontSize = 10.sp) }
                    } else null
                )
            }
        }
    }
}

private fun smartInputField(field: InputField): InputField {
    val label = field.label.lowercase(Locale.ROOT).trim()
    val key = field.key.lowercase(Locale.ROOT)
    val combined = "$label $key"
    if (field.options.isNotEmpty()) return field.copy(type = "select")

    val options = when {
        "jenis kelamin" in combined || Regex("\\bgender\\b").containsMatchIn(combined) ->
            listOf("Laki-laki", "Perempuan")
        "status kepegawaian" in combined || "status pegawai" in combined ->
            listOf("PNS", "PPPK", "Pegawai Tetap", "Pegawai Kontrak", "Honorer", "Tenaga Pendukung", "Lainnya")
        "status aktif" in combined || "keaktifan" in combined ->
            listOf("Aktif", "Tidak Aktif")
        "pendidikan terakhir" in combined || "tingkat pendidikan" in combined ->
            listOf("SD", "SMP", "SMA", "SMK", "D1", "D2", "D3", "D4", "S1", "S2", "S3")
        Regex("\\bagama\\b").containsMatchIn(combined) ->
            listOf("Islam", "Kristen", "Katolik", "Hindu", "Buddha", "Konghucu", "Lainnya")
        "status perkawinan" in combined || "status pernikahan" in combined ->
            listOf("Belum Kawin", "Kawin", "Cerai Hidup", "Cerai Mati")
        "golongan darah" in combined ->
            listOf("A", "B", "AB", "O")
        else -> emptyList()
    }
    if (options.isNotEmpty()) return field.copy(type = "select", options = options)

    val maxLength = when {
        Regex("\\bnik\\b").containsMatchIn(label) || "nomor induk kependudukan" in label -> 16
        Regex("\\bnip\\b").containsMatchIn(label) -> 18
        Regex("\\bnpwp\\b").containsMatchIn(label) -> 16
        "kode pos" in label || "kodepos" in label -> 5
        Regex("\\b(no|nomor) ?(hp|handphone|telepon)\\b").containsMatchIn(label) -> 15
        else -> field.maxLength
    }
    val inferredType = when {
        "tanggal" in combined || Regex("\\btgl\\b").containsMatchIn(combined) || field.type == "date" -> "date"
        "waktu" in combined || Regex("\\bjam\\b").containsMatchIn(combined) || field.type == "time" -> "time"
        maxLength != null || Regex("\\b(nik|nip|npwp|kode pos|kodepos)\\b").containsMatchIn(label) -> "number"
        Regex("\\b(no|nomor) ?(hp|handphone|telepon)\\b").containsMatchIn(label) || "nomor telepon" in label -> "phone"
        "email" in combined -> "email"
        listOf("alamat", "keterangan", "catatan", "uraian", "deskripsi", "keperluan", "alasan").any { it in label } -> "multiline"
        listOf("jumlah", "qty", "kuantitas", "nominal", "harga", "gaji", "total", "volume", "berat", "tinggi").any { it in label } -> "decimal"
        else -> field.type
    }
    return field.copy(type = inferredType, maxLength = maxLength)
}

private fun normalizeReaderText(source: String): String {
    return source
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .lines()
        .map { rawLine ->
            val line = rawLine
                .replace('\u00A0', ' ')
                .replace(Regex("[ \t]+"), " ")
                .trim()
            if (line.isBlank()) {
                ""
            } else {
                val tokens = line.split(' ').filter { it.isNotEmpty() }
                val singleLetterTokens = tokens.count {
                    it.length == 1 && it[0].isLetterOrDigit()
                }
                // Repair PDF/OCR text that inserted spaces between nearly every glyph.
                if (tokens.size >= 5 && singleLetterTokens >= tokens.size * 0.65) {
                    tokens.joinToString("")
                } else {
                    line
                }
            }
        }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

@Composable
private fun ReaderScreen(module: KitModule, reader: ReaderContent?, modifier: Modifier) {
    val context = LocalContext.current
    Column(modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Surface(color = Color.White, shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Line)) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Book, null, tint = Forest)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(module.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                        Text(module.extension.uppercase(Locale.ROOT) + " • Bahan bacaan", color = Muted, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Divider(color = Line)
                Spacer(Modifier.height(8.dp))
                when {
                    reader == null -> Text("Isi materi belum tersedia di dalam pustaka aplikasi.", fontSize = 12.sp, color = Muted)
                    reader.pageImages.isNotEmpty() -> {
                        Text(reader.pageImages.size.toString() + " halaman • tampil di dalam aplikasi", fontSize = 10.sp, color = Muted)
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(reader.pageImages) { relative ->
                                val bitmap = remember(relative) {
                                    BitmapFactory.decodeFile(File(context.filesDir, "kdkmp_library/" + relative).absolutePath)
                                }
                                if (bitmap != null) {
                                    Image(
                                        bitmap.asImageBitmap(),
                                        contentDescription = module.title,
                                        modifier = Modifier.fillMaxWidth(),
                                        contentScale = ContentScale.FillWidth
                                    )
                                }
                            }
                        }
                    }
                    reader.content.isNullOrBlank() -> Text("Isi materi belum tersedia dalam indeks bacaan aplikasi.", fontSize = 12.sp, color = Muted)
                    else -> {
                        val readableText = remember(reader.content) {
                            normalizeReaderText(reader.content.orEmpty())
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 18.dp)
                        ) {
                            item {
                                Text(
                                    readableText,
                                    modifier = Modifier.fillMaxWidth(),
                                    fontSize = 13.sp,
                                    color = Ink,
                                    lineHeight = 18.sp,
                                    letterSpacing = 0.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Start
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMessage(title: String, message: String) {
    Surface(color = Color.White, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Folder, null, tint = Muted, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Text(message, color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}

private fun buildFields(schema: JsonObject, selectedSheet: JsonObject?, isXlsx: Boolean): List<InputField> {
    if (isXlsx) {
        val fields = selectedSheet?.getAsJsonArray("fields") ?: JsonArray()
        return fields.map { el ->
            val o = el.asJsonObject
            InputField(
                o.get("column").asString,
                o.get("label").asString,
                o.get("type")?.asString ?: "text",
                o.getAsJsonArray("options")?.map { it.asString } ?: emptyList()
            )
        }
    }
    val result = mutableListOf<InputField>()
    when (schema.get("type")?.asString) {
        "docx" -> {
            val tables = schema.getAsJsonArray("tables") ?: JsonArray()
            tables.forEach { tEl ->
                val t = tEl.asJsonObject
                val tableNo = t.get("table").asInt
                val simpleFields = t.getAsJsonArray("fields") ?: JsonArray()
                simpleFields.forEach { fEl ->
                    val f = fEl.asJsonObject
                    if (f.has("key")) {
                        val options = f.getAsJsonArray("options")?.map { it.asString } ?: emptyList()
                        result.add(InputField(f.get("key").asString, f.get("label").asString, f.get("type")?.asString ?: "text", options))
                    }
                }
                val header = t.getAsJsonArray("header")
                val blankRows = t.getAsJsonArray("blankRows")
                if (header != null && blankRows != null) {
                    val columns = t.getAsJsonArray("fields") ?: JsonArray()
                    blankRows.forEachIndexed { rowIndex, rowEl ->
                        val actualRow = rowEl.asInt
                        columns.forEach { colEl ->
                            val col = colEl.asJsonObject
                            val column = col.get("column").asInt
                            val label = col.get("label").asString
                            val key = "t" + tableNo + "r" + actualRow + "c" + column
                            result.add(InputField(key, label, col.get("type")?.asString ?: "text"))
                        }
                    }
                }
            }
        }
        "pdf" -> {
            schema.getAsJsonArray("fields")?.forEach { fEl ->
                val f = fEl.asJsonObject
                result.add(InputField(f.get("key").asString, f.get("label").asString, f.get("type")?.asString ?: "text"))
            }
        }
    }
    return result.distinctBy { it.key }
}

private fun directChildElements(parent: Element, namespace: String, localName: String): List<Element> {
    val result = mutableListOf<Element>()
    val children = parent.childNodes
    for (index in 0 until children.length) {
        val child = children.item(index)
        if (child.nodeType == Node.ELEMENT_NODE &&
            child.namespaceURI == namespace &&
            (child.localName ?: child.nodeName.substringAfter(':')) == localName
        ) {
            result.add(child as Element)
        }
    }
    return result
}

private fun spreadsheetColumnNumber(reference: String): Int {
    val letters = Regex("^([A-Z]+)").find(reference)?.groupValues?.get(1)
        ?: throw IOException("Kolom spreadsheet tidak valid: $reference")
    return letters.fold(0) { value, character ->
        value * 26 + (character - 'A' + 1)
    }
}

private object TemplateExporter {
    fun export(context: Context, module: KitModule, schema: JsonObject, recordsBySheet: Map<String, List<Map<String, String>>>): ByteArray {
        val template = TemplateBootstrap.source(context, module.path)
        return when (module.extension) {
            "xlsx" -> exportXlsx(template, schema, recordsBySheet)
            "docx" -> exportDocx(template, recordsBySheet[""].orEmpty().firstOrNull().orEmpty(), schema)
            "pdf" -> exportPdf(template, recordsBySheet[""].orEmpty().firstOrNull().orEmpty())
            else -> throw IOException("Format ini belum didukung untuk ekspor.")
        }
    }

    private fun exportXlsx(template: File, schema: JsonObject, recordsBySheet: Map<String, List<Map<String, String>>>): ByteArray {
        val sheetSchemas = schema.getAsJsonArray("sheets") ?: JsonArray()
        val sheetsByPath = sheetSchemas.associate { s ->
            val o = s.asJsonObject
            o.get("sheetPath").asString to o
        }
        val out = ByteArrayOutputStream()
        ZipInputStream(FileInputStream(template)).use { input ->
            ZipOutputStream(out).use { zipOut ->
                var entry = input.nextEntry
                while (entry != null) {
                    val data = input.readBytes()
                    val sheet = sheetsByPath[entry.name]
                    val updated = if (sheet != null) {
                        val sheetName = sheet.get("name").asString
                        val rows = recordsBySheet[sheetName].orEmpty()
                        patchWorksheet(data, sheet, rows)
                    } else data
                    val newEntry = ZipEntry(entry.name)
                    newEntry.time = entry.time
                    zipOut.putNextEntry(newEntry)
                    zipOut.write(updated)
                    zipOut.closeEntry()
                    input.closeEntry()
                    entry = input.nextEntry
                }
                zipOut.finish()
            }
        }
        return out.toByteArray()
    }

    private fun patchWorksheet(bytes: ByteArray, schema: JsonObject, records: List<Map<String, String>>): ByteArray {
        val doc = parseXml(bytes)
        val headerRow = schema.get("headerRow")?.asInt ?: 0
        val configuredStartRow = schema.get("startRow")?.asInt ?: (headerRow + 1)

        // Excel rows are 1-based. Never let bad catalog metadata target the
        // document title, notes, or the header row itself.
        val firstDataRow = maxOf(configuredStartRow, headerRow + 1)
        if (firstDataRow <= 0) throw IOException("Baris awal data spreadsheet tidak valid.")

        val fields = schema.getAsJsonArray("fields") ?: JsonArray()
        val configuredMax = schema.get("maxRecords")?.asInt ?: maxOf(records.size, 1)
        val rowsToClear = maxOf(configuredMax, records.size).coerceAtMost(1000)

        // Remove sample/demo text from the entire mapped data area first.
        // Existing formulas, formatting and all rows outside the table remain intact.
        for (offset in 0 until rowsToClear) {
            val rowNo = firstDataRow + offset
            if (rowNo <= headerRow) {
                throw IOException("Pemetaan data mengarah ke atas tabel pada baris $rowNo.")
            }
            fields.forEach fieldLoop@{ fEl ->
                val field = fEl.asJsonObject
                val column = field.get("column")?.asString?.trim().orEmpty()
                if (column.isBlank()) return@fieldLoop
                writeCell(doc, column + rowNo, "", field.get("type")?.asString ?: "text")
            }
        }

        // Then write every saved record into consecutive table rows.
        records.forEachIndexed { index, record ->
            val rowNo = firstDataRow + index
            fields.forEach fieldLoop@{ fEl ->
                val field = fEl.asJsonObject
                val column = field.get("column")?.asString?.trim().orEmpty()
                if (column.isBlank()) return@fieldLoop
                val value = record[column].orEmpty()
                writeCell(doc, column + rowNo, value, field.get("type")?.asString ?: "text")
            }
        }
        return serializeXml(doc)
    }

    private fun writeCell(doc: Document, ref: String, value: String, type: String) {
        val ns = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
        val match = Regex("^([A-Z]+)([0-9]+)$").find(ref)
            ?: throw IOException("Alamat sel spreadsheet tidak valid: $ref")
        val targetColumn = spreadsheetColumnNumber(ref)
        val targetRowNumber = match.groupValues[2].toInt()

        val cells = doc.getElementsByTagNameNS(ns, "c")
        var cell: Element? = null
        for (i in 0 until cells.length) {
            val candidate = cells.item(i) as Element
            if (candidate.getAttribute("r") == ref) {
                cell = candidate
                break
            }
        }

        // A blank value in a cell that does not yet exist needs no new XML node.
        if (cell == null && value.isBlank()) return

        if (cell == null) {
            val sheetData = doc.getElementsByTagNameNS(ns, "sheetData").item(0) as? Element
                ?: throw IOException("Bagian data sheet tidak ditemukan.")
            val row = directChildElements(sheetData, ns, "row")
                .firstOrNull { it.getAttribute("r").toIntOrNull() == targetRowNumber }
                ?: doc.createElementNS(ns, "row").also { newRow ->
                    newRow.setAttribute("r", targetRowNumber.toString())
                    val nextRow = directChildElements(sheetData, ns, "row")
                        .firstOrNull { (it.getAttribute("r").toIntOrNull() ?: Int.MAX_VALUE) > targetRowNumber }
                    if (nextRow == null) sheetData.appendChild(newRow)
                    else sheetData.insertBefore(newRow, nextRow)
                }

            cell = doc.createElementNS(ns, "c")
            cell.setAttribute("r", ref)
            val nextCell = directChildElements(row, ns, "c").firstOrNull {
                runCatching { spreadsheetColumnNumber(it.getAttribute("r")) > targetColumn }.getOrDefault(false)
            }
            if (nextCell == null) row.appendChild(cell) else row.insertBefore(cell, nextCell)
        }

        // Keep calculated cells such as age/tenure intact.
        if (cell.getElementsByTagNameNS(ns, "f").length > 0) return
        while (cell.hasChildNodes()) cell.removeChild(cell.firstChild)
        if (value.isBlank()) {
            cell.removeAttribute("t")
            return
        }

        when (type) {
            "number" -> {
                cell.removeAttribute("t")
                val v = doc.createElementNS(ns, "v")
                v.textContent = value.trim().replace(",", ".")
                cell.appendChild(v)
            }
            "date" -> {
                val serial = excelDateSerial(value)
                cell.removeAttribute("t")
                val v = doc.createElementNS(ns, "v")
                v.textContent = serial ?: value
                cell.appendChild(v)
            }
            "time" -> {
                val fraction = excelTimeFraction(value)
                cell.removeAttribute("t")
                val v = doc.createElementNS(ns, "v")
                v.textContent = fraction ?: value
                cell.appendChild(v)
            }
            else -> {
                cell.setAttribute("t", "inlineStr")
                val inline = doc.createElementNS(ns, "is")
                val t = doc.createElementNS(ns, "t")
                t.setAttributeNS("http://www.w3.org/XML/1998/namespace", "xml:space", "preserve")
                t.textContent = value
                inline.appendChild(t)
                cell.appendChild(inline)
            }
        }
    }

    private fun excelDateSerial(value: String): String? = try {
        val formats = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy")
        val date = formats.asSequence().mapNotNull { fmt -> try { SimpleDateFormat(fmt, Locale.US).apply { isLenient = false }.parse(value) } catch (_: Exception) { null } }.first()
        val base = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("1899-12-30")!!
        ((date.time - base.time) / 86400000.0).toString()
    } catch (_: Exception) { null }

    private fun excelTimeFraction(value: String): String? = try {
        val parts = value.split(":")
        (parts[0].toDouble() / 24.0 + parts[1].toDouble() / 1440.0).toString()
    } catch (_: Exception) { null }

    private fun exportDocx(template: File, values: Map<String, String>, schema: JsonObject): ByteArray {
        val tablesSchema = schema.getAsJsonArray("tables") ?: JsonArray()
        val mappings = mutableListOf<Triple<Int, Int, Int>>()
        values.forEach { (key, value) ->
            if (value.isBlank()) return@forEach
            val m = Regex("^t(\\d+)r(\\d+)c(\\d+)$").find(key) ?: return@forEach
            mappings.add(Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()))
        }
        val targets = values.entries.mapNotNull { (key, value) ->
            val m = Regex("^t(\\d+)r(\\d+)c(\\d+)$").find(key) ?: return@mapNotNull null
            Quad(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(), value)
        }
        val out = ByteArrayOutputStream()
        ZipInputStream(FileInputStream(template)).use { input ->
            ZipOutputStream(out).use { zipOut ->
                var entry = input.nextEntry
                while (entry != null) {
                    var data = input.readBytes()
                    if (entry.name == "word/document.xml" && targets.isNotEmpty()) {
                        val doc = parseXml(data)
                        val wordNs = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
                        val body = doc.getElementsByTagNameNS(wordNs, "body").item(0) as? Element
                            ?: throw IOException("Bagian isi dokumen Word tidak ditemukan.")
                        // Catalog table numbers are based on document-level tables.
                        // Descendant searches can count nested tables and shift every
                        // subsequent target, so only direct body/table/row/cell children
                        // are used for the actual destination.
                        val tableNodes = directChildElements(body, wordNs, "tbl")
                        targets.forEach { target ->
                            val table = tableNodes.getOrNull(target.a)
                                ?: throw IOException("Tabel Word ${target.a + 1} tidak ditemukan.")
                            val rows = directChildElements(table, wordNs, "tr")
                            val row = rows.getOrNull(target.b)
                                ?: throw IOException("Baris ${target.b + 1} pada tabel ${target.a + 1} tidak ditemukan.")
                            val cells = directChildElements(row, wordNs, "tc")
                            val cell = cells.getOrNull(target.c)
                                ?: throw IOException("Kolom ${target.c + 1} pada tabel ${target.a + 1} tidak ditemukan.")
                            replaceWordCellText(doc, cell, target.value)
                        }
                        data = serializeXml(doc)
                    }
                    val newEntry = ZipEntry(entry.name)
                    newEntry.time = entry.time
                    zipOut.putNextEntry(newEntry)
                    zipOut.write(data)
                    zipOut.closeEntry()
                    input.closeEntry()
                    entry = input.nextEntry
                }
                zipOut.finish()
            }
        }
        return out.toByteArray()
    }

    private data class Quad(val a: Int, val b: Int, val c: Int, val value: String)

    private fun replaceWordCellText(doc: Document, cell: Element, value: String) {
        val ns = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
        val texts = cell.getElementsByTagNameNS(ns, "t")
        if (texts.length > 0) {
            texts.item(0).textContent = value
            for (i in 1 until texts.length) texts.item(i).textContent = ""
        } else {
            val paragraph = cell.getElementsByTagNameNS(ns, "p").item(0) as? Element ?: return
            val run = doc.createElementNS(ns, "w:r")
            val text = doc.createElementNS(ns, "w:t")
            text.textContent = value
            run.appendChild(text)
            paragraph.appendChild(run)
        }
    }

    private fun exportPdf(template: File, values: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        PDDocument.load(template).use { pdf ->
            if (pdf.numberOfPages > 0) {
                val page = pdf.getPage(0)
                val coords = mapOf(
                    "namaKoperasi" to 462f,
                    "desa" to 445f,
                    "kecamatan" to 426f,
                    "kabupaten" to 408f,
                    "tanggalKunjungan" to 391f,
                    "alamatGerai" to 374f,
                    "kontakNarasumber" to 353f,
                    "petugasTni" to 330f
                )
                PDPageContentStream(pdf, page, AppendMode.APPEND, true, true).use { stream ->
                    stream.setFont(PDType1Font.HELVETICA, 8f)
                    coords.forEach { (key, y) ->
                        val value = values[key]?.trim().orEmpty()
                        if (value.isNotBlank()) {
                            stream.beginText()
                            stream.newLineAtOffset(264f, y)
                            stream.showText(value.replace("–", "-").replace("’", "'").replace("“", "\"").replace("”", "\"").take(55))
                            stream.endText()
                        }
                    }
                }
            }
            pdf.save(out)
        }
        return out.toByteArray()
    }

    private fun parseXml(bytes: ByteArray): Document {
        // Android's XML parser may not recognize the Xerces-only disallow-doctype
        // feature. The old direct setFeature() call therefore failed before the
        // spreadsheet could be saved on some devices. OOXML parts never need a
        // DOCTYPE, so reject it explicitly and apply supported JAXP hardening flags.
        val xmlText = String(bytes, Charsets.UTF_8)
        if (Regex("(?is)<!DOCTYPE").containsMatchIn(xmlText)) {
            throw IOException("Template XML tidak boleh memuat deklarasi DOCTYPE.")
        }

        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        runCatching { factory.isXIncludeAware = false }
        runCatching { factory.isExpandEntityReferences = false }

        val secureFeatures = listOf(
            "http://apache.org/xml/features/disallow-doctype-decl" to true,
            "http://xml.org/sax/features/external-general-entities" to false,
            "http://xml.org/sax/features/external-parameter-entities" to false,
            "http://apache.org/xml/features/nonvalidating/load-external-dtd" to false
        )
        secureFeatures.forEach { (name, enabled) ->
            runCatching { factory.setFeature(name, enabled) }
        }
        runCatching { factory.setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD", "") }
        runCatching { factory.setAttribute("http://javax.xml.XMLConstants/property/accessExternalSchema", "") }

        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun serializeXml(doc: Document): ByteArray {
        val output = ByteArrayOutputStream()
        val transformer = TransformerFactory.newInstance().newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no")
        transformer.transform(DOMSource(doc), StreamResult(output))
        return output.toByteArray()
    }
}

private fun decodeStoredRows(payload: String?): List<Map<String, String>> {
    if (payload.isNullOrBlank()) return emptyList()
    return try {
        val parsed = JsonParser.parseString(payload)
        val elements = if (parsed.isJsonArray) parsed.asJsonArray.toList() else listOf(parsed)
        elements.mapNotNull { element ->
            if (!element.isJsonObject) null
            else element.asJsonObject.entrySet().associate { entry ->
                entry.key to if (entry.value.isJsonNull) "" else entry.value.asString
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private object MasterDocumentStore {
    fun file(context: Context, module: KitModule): File {
        val directory = File(context.filesDir, "kdkmp_master_documents")
        val safeName = module.id.replace(Regex("[^A-Za-z0-9._-]+"), "_")
        return File(directory, safeName)
    }

    fun hasSavedData(context: Context, module: KitModule, schema: JsonObject): Boolean {
        if (schema.get("type")?.asString == "xlsx") {
            val sheets = schema.getAsJsonArray("sheets") ?: JsonArray()
            return sheets.any { sheetElement ->
                val sheetName = sheetElement.asJsonObject.get("name").asString
                decodeStoredRows(FormStore.read(context, module.id + "::" + sheetName)).isNotEmpty()
            }
        }
        return decodeStoredRows(FormStore.read(context, module.id)).isNotEmpty()
    }

    fun rebuild(context: Context, module: KitModule, schema: JsonObject): File {
        val recordsBySheet: Map<String, List<Map<String, String>>> =
            if (schema.get("type")?.asString == "xlsx") {
                val sheets = schema.getAsJsonArray("sheets") ?: JsonArray()
                sheets.associate { sheetElement ->
                    val name = sheetElement.asJsonObject.get("name").asString
                    name to decodeStoredRows(FormStore.read(context, module.id + "::" + name))
                }
            } else {
                val stored = decodeStoredRows(FormStore.read(context, module.id)).take(1)
                val blankMap = buildFields(schema, null, false).associate { it.key to "" }
                mapOf("" to (if (stored.isEmpty()) listOf(blankMap) else stored))
            }

        val bytes = TemplateExporter.export(context, module, schema, recordsBySheet)
        val destination = file(context, module)
        destination.parentFile?.mkdirs()
        val temporary = File(destination.parentFile, destination.name + ".tmp")
        temporary.writeBytes(bytes)
        if (destination.exists() && !destination.delete()) {
            temporary.delete()
            throw IOException("File utama lama tidak dapat diperbarui.")
        }
        if (!temporary.renameTo(destination)) {
            temporary.copyTo(destination, overwrite = true)
            temporary.delete()
        }
        return destination
    }
    private const val PREFERENCES = "kdkmp_master_storage"
    private const val FOLDER_KEY = "master_folder_uri"

    fun hasFolder(context: Context): Boolean = folderUri(context) != null

    private fun folderUri(context: Context): Uri? =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(FOLDER_KEY, null)?.let(Uri::parse)

    fun setFolder(context: Context, uri: Uri) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putString(FOLDER_KEY, uri.toString()).apply()
    }

    fun folderName(context: Context): String? {
        val uri = folderUri(context) ?: return null
        return DocumentFile.fromTreeUri(context, uri)?.name ?: "Folder utama dipilih"
    }

    fun syncToFolder(context: Context, module: KitModule, source: File): Boolean {
        val treeUri = folderUri(context) ?: return false
        return try {
            val directory = DocumentFile.fromTreeUri(context, treeUri)
                ?: throw IOException("Folder utama tidak dapat dibuka.")
            if (!directory.canWrite()) throw IOException("Folder utama tidak memiliki izin tulis.")

            val outputName = suggestedName(module)
            val existing = directory.findFile(outputName)
            val target = existing ?: directory.createFile(mimeFor(module.extension), outputName)
                ?: throw IOException("File utama tidak dapat dibuat.")

            context.contentResolver.openOutputStream(target.uri, "wt")?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("File utama tidak dapat diperbarui.")
            true
        } catch (_: Exception) {
            false
        }
    }

}

private fun prettyCategory(category: String): String = when (category) {
    "PENGELOLAAN STOK DAN BARANG" -> "Pengelolaan Stok & Barang"
    "ADMINISTRASI KARYAWAN DAN SDM" -> "Administrasi Karyawan & SDM"
    "PELAPORAN DAN EVALUASI" -> "Pelaporan & Evaluasi"
    "OPERASIONAL MANAJER KDKMP" -> "Operasional Manajer KDKMP"
    "BUKU ADMINISTRASI KDKMP" -> "Buku Administrasi KDKMP"
    "VERVAL SAPRAS KDKMP" -> "Verval Sarpras KDKMP"
    "DOKUMEN PENDUKUNG" -> "Dokumen Pendukung"
    "MATERI ONBOARDING" -> "Materi Onboarding"
    "STRUKTUR KDKMP" -> "Struktur Organisasi KDKMP"
    "KEUANGAN KDKMP" -> "Keuangan KDKMP"
    "BUKU SAKU KDKMP" -> "Buku Saku KDKMP"
    else -> category
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    "PENGELOLAAN STOK DAN BARANG" -> Icons.Outlined.Inventory2
    "ADMINISTRASI KARYAWAN DAN SDM" -> Icons.Outlined.Groups
    "BUKU ADMINISTRASI KDKMP" -> Icons.Outlined.Book
    "KEUANGAN KDKMP" -> Icons.Outlined.TableChart
    else -> Icons.Outlined.Folder
}

private fun suggestedName(module: KitModule): String = File(module.name).name
private fun mimeFor(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "pdf" -> "application/pdf"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    else -> "application/octet-stream"
}

private suspend fun <T> withContextIO(block: () -> T): T = withContext(Dispatchers.IO) { block() }
