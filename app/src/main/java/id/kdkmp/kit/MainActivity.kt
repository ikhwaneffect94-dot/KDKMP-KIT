package id.kdkmp.kit

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Presentation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.zip.ZipInputStream

private val Forest = Color(0xFF17483E)
private val ForestDark = Color(0xFF10382F)
private val Mint = Color(0xFFE8F2ED)
private val Canvas = Color(0xFFF6F8F6)
private val Ink = Color(0xFF172B27)
private val Muted = Color(0xFF71817B)
private val Line = Color(0xFFE5EBE7)

private data class KitFile(val source: File, val relativePath: String, val category: String) {
    val name: String get() = source.name
    val extension: String get() = source.extension.lowercase(Locale.ROOT)
}
private data class KitCategory(val name: String, val count: Int, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KdkmpKitApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KdkmpKitApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val preferences = remember { context.getSharedPreferences("kdkmp-kit", Context.MODE_PRIVATE) }

    var files by remember { mutableStateOf(emptyList<KitFile>()) }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("Memproses...") }
    var showGuide by remember { mutableStateOf(false) }
    var pendingFolderFile by remember { mutableStateOf<KitFile?>(null) }
    var pendingReplace by remember { mutableStateOf<KitFile?>(null) }
    var outputTree by remember { mutableStateOf(preferences.getString("output_tree", null)) }

    fun showMessage(message: String) { scope.launch { snackbar.showSnackbar(message) } }
    fun reloadFiles() {
        scope.launch { files = withContext(Dispatchers.IO) { loadKitFiles(context) } }
    }
    LaunchedEffect(Unit) { reloadFiles() }

    fun openDocument(uri: Uri, extension: String, displayName: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeFor(extension))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            clipData = ClipData.newUri(context.contentResolver, displayName, uri)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Buka ${displayName} dengan"))
        } catch (_: ActivityNotFoundException) {
            showMessage("Belum ada aplikasi untuk membuka file ini. Pasang WPS Office atau Microsoft Office.")
        } catch (e: Exception) {
            showMessage("Gagal membuka file: ${e.localizedMessage ?: "aplikasi pembuka tidak tersedia"}")
        }
    }

    fun copyAndOpen(item: KitFile, treeString: String, replace: Boolean) {
        scope.launch {
            isBusy = true
            busyLabel = "Menyiapkan salinan ${item.name}..."
            try {
                val uri = withContext(Dispatchers.IO) {
                    copyTemplateToFolder(context, Uri.parse(treeString), item, replace)
                }
                openDocument(uri, item.extension, item.name)
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Gagal menyiapkan file.")
            } finally {
                isBusy = false
                busyLabel = "Memproses..."
            }
        }
    }

    fun requestUseWithFolder(item: KitFile, treeString: String) {
        scope.launch {
            try {
                val exists = withContext(Dispatchers.IO) {
                    outputFileExists(context, Uri.parse(treeString), item)
                }
                if (exists) pendingReplace = item else copyAndOpen(item, treeString, false)
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Folder keluaran tidak dapat diakses.")
            }
        }
    }

    fun requestUse(item: KitFile, launchFolderPicker: () -> Unit) {
        val tree = outputTree
        if (tree.isNullOrBlank()) {
            pendingFolderFile = item
            launchFolderPicker()
        } else requestUseWithFolder(item, tree)
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                busyLabel = "Mengimpor paket modul..."
                try {
                    val count = withContext(Dispatchers.IO) { importKitZip(context, uri) }
                    files = withContext(Dispatchers.IO) { loadKitFiles(context) }
                    selectedCategory = null
                    query = ""
                    showMessage("Berhasil mengimpor ${count} file modul.")
                } catch (e: Exception) {
                    showMessage(e.localizedMessage ?: "ZIP tidak dapat dibaca.")
                } finally {
                    isBusy = false
                    busyLabel = "Memproses..."
                }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            outputTree = uri.toString()
            preferences.edit().putString("output_tree", uri.toString()).apply()
            val waiting = pendingFolderFile
            pendingFolderFile = null
            if (waiting != null) requestUseWithFolder(waiting, uri.toString())
            showMessage("Folder keluaran berhasil dipilih.")
        }
    }

    val launchFolderPicker = { folderPicker.launch(null) }
    val launchImport = {
        importPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
    }

    BackHandler(enabled = selectedCategory != null) { selectedCategory = null }

    val categories = remember(files) {
        files.groupBy { it.category }
            .map { (name, entries) -> KitCategory(name, entries.size, categoryIcon(name)) }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
    }
    val visibleFiles = remember(files, query, selectedCategory) {
        files.filter { file ->
            (selectedCategory == null || file.category == selectedCategory) &&
                (query.isBlank() || file.name.contains(query, true) || file.category.contains(query, true))
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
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
                                if (selectedCategory == null) "KDKMP KIT" else displayCategory(selectedCategory!!),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink
                            )
                            Text(
                                if (selectedCategory == null) "Pusat dokumen & formulir koperasi"
                                else "${visibleFiles.size} dokumen dalam kelompok ini",
                                fontSize = 11.sp, color = Muted
                            )
                        }
                    },
                    navigationIcon = {
                        if (selectedCategory != null) IconButton(onClick = { selectedCategory = null }) {
                            Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali", tint = Ink)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showGuide = true }) {
                            Icon(Icons.Outlined.HelpOutline, contentDescription = "Panduan", tint = Muted)
                        }
                        IconButton(onClick = launchFolderPicker) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = "Pilih folder keluaran", tint = Muted)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                if (selectedCategory == null) {
                    HomeHeader(
                        fileCount = files.size, categoryCount = categories.size,
                        hasOutputFolder = !outputTree.isNullOrBlank(),
                        onImport = launchImport, onChooseFolder = launchFolderPicker
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(categoryIcon(selectedCategory!!), null, tint = Forest, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(displayCategory(selectedCategory!!), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                            Text("Templat asli dari paket KDKMP", fontSize = 12.sp, color = Muted)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Cari nama modul atau dokumen...", color = Muted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = Muted) },
                    trailingIcon = {
                        if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Hapus") }
                    },
                    singleLine = true, shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(16.dp))

                if (files.isEmpty()) {
                    EmptyKitState(onImport = launchImport)
                } else if (selectedCategory == null && query.isBlank()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kelompok modul", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("${categories.size} kelompok", fontSize = 12.sp, color = Muted)
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 26.dp)
                    ) {
                        gridItems(categories) { category ->
                            CategoryCard(category) { selectedCategory = category.name }
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (query.isNotBlank()) "Hasil pencarian" else "Daftar dokumen", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("${visibleFiles.size} file", fontSize = 12.sp, color = Muted)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (visibleFiles.isEmpty()) {
                        Surface(
                            color = Color.White, shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Dokumen tidak ditemukan", color = Ink, fontWeight = FontWeight.SemiBold)
                                Text("Coba kata kunci yang berbeda.", color = Muted, fontSize = 12.sp)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                            contentPadding = PaddingValues(bottom = 28.dp)
                        ) {
                            items(visibleFiles, key = { it.relativePath }) { file ->
                                FileCard(file, showCategory = selectedCategory == null) {
                                    requestUse(file, launchFolderPicker)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isBusy) {
        AlertDialog(
            onDismissRequest = {}, confirmButton = {},
            icon = { CircularProgressIndicator(color = Forest) },
            title = { Text(busyLabel, fontSize = 15.sp) },
            text = { Text("Jangan tutup aplikasi sampai proses selesai.", fontSize = 12.sp, color = Muted) }
        )
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            confirmButton = { TextButton(onClick = { showGuide = false }) { Text("Mengerti") } },
            title = { Text("Panduan KDKMP KIT", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    GuideLine("1", "Impor ZIP", "Pilih file ZIP KDKMP KIT yang berisi seluruh folder modul.")
                    GuideLine("2", "Pilih kelompok", "Buka kelompok sesuai isi paket, lalu pilih dokumen yang akan diisi.")
                    GuideLine("3", "Isi dokumen", "Pilih Isi / Buka. Aplikasi membuat salinan kerja dan membukanya dengan WPS Office, Microsoft Office, atau pembaca yang sesuai.")
                    GuideLine("4", "Simpan hasil", "Simpan perubahan di aplikasi pembuka. File tersimpan di folder keluaran yang dipilih.")
                    Text("Template sumber tidak diedit oleh KDKMP KIT. Salinan kerja mempertahankan nama file dan format aslinya.", fontSize = 12.sp, color = Forest, fontWeight = FontWeight.SemiBold)
                    Text("Untuk Excel/Word/PPT, pasang aplikasi Office yang dapat membuka dan menyimpan format tersebut. PDF memerlukan aplikasi pembaca/editor PDF.", fontSize = 11.sp, color = Muted)
                }
            }
        )
    }

    if (pendingReplace != null) {
        AlertDialog(
            onDismissRequest = { pendingReplace = null },
            title = { Text("File hasil sudah ada") },
            text = { Text("Ganti salinan kerja ${pendingReplace!!.name}? Template asli di dalam aplikasi tetap aman.") },
            confirmButton = {
                TextButton(onClick = {
                    val file = pendingReplace
                    val tree = outputTree
                    pendingReplace = null
                    if (file != null && !tree.isNullOrBlank()) copyAndOpen(file, tree, true)
                }) { Text("Ganti file", color = Forest) }
            },
            dismissButton = { TextButton(onClick = { pendingReplace = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun HomeHeader(
    fileCount: Int, categoryCount: Int, hasOutputFolder: Boolean,
    onImport: () -> Unit, onChooseFolder: () -> Unit
) {
    Surface(Modifier.fillMaxWidth(), color = ForestDark, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(0xFF2B5D50), shape = RoundedCornerShape(14.dp), modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Archive, null, tint = Color.White, modifier = Modifier.size(23.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("KDKMP DOCUMENT KIT", fontSize = 10.sp, color = Color(0xFFBFD7CC), fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("Semua dokumen dalam satu tempat.", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Metric("${fileCount}", "Dokumen")
                Metric("${categoryCount}", "Kelompok")
                Metric(if (hasOutputFolder) "Siap" else "Belum", "Folder hasil")
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    onClick = onImport,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ForestDark),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Outlined.Archive, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Impor ZIP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onChooseFolder,
                    border = BorderStroke(1.dp, Color(0xFF799B8E)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Outlined.Folder, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Folder hasil", fontSize = 12.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Mint).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.CheckCircle, null, tint = Forest, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text("Template asli aman. Aplikasi bekerja menggunakan salinan dokumen.", fontSize = 11.sp, color = ForestDark)
    }
    Spacer(Modifier.height(17.dp))
}

@Composable
private fun Metric(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text(label, color = Color(0xFFBFD7CC), fontSize = 10.sp)
    }
}

@Composable
private fun CategoryCard(category: KitCategory, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 126.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Surface(color = Mint, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(39.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(category.icon, null, tint = Forest, modifier = Modifier.size(21.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(displayCategory(category.name), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("${category.count} dokumen", color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ArrowForward, null, tint = Forest, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun FileCard(file: KitFile, showCategory: Boolean, onUse: () -> Unit) {
    val tint = extensionColor(file.extension)
    Surface(
        Modifier.fillMaxWidth(), color = Color.White,
        shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = tint.copy(alpha = 0.11f), shape = RoundedCornerShape(12.dp), modifier = Modifier.size(43.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(extensionIcon(file.extension), null, tint = tint, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(file.name, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(
                    buildString {
                        append(file.extension.uppercase(Locale.ROOT))
                        append(" • ")
                        append(formatBytes(file.source.length()))
                        if (showCategory) { append(" • "); append(displayCategory(file.category)) }
                    },
                    color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(7.dp))
                Button(
                    onClick = onUse, colors = ButtonDefaults.buttonColors(containerColor = Forest),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Isi / Buka", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Outlined.OpenInNew, null, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyKitState(onImport: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(color = Mint, shape = CircleShape, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.FolderOpen, null, tint = Forest, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(15.dp))
        Text("Paket modul belum diimpor", fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
        Spacer(Modifier.height(5.dp))
        Text(
            "Pilih ZIP KDKMP KIT dari penyimpanan perangkat untuk memuat seluruh kelompok dan dokumennya.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp
        )
        Spacer(Modifier.height(15.dp))
        Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = Forest), shape = RoundedCornerShape(13.dp)) {
            Icon(Icons.Outlined.Archive, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pilih file ZIP")
        }
    }
}

@Composable
private fun GuideLine(number: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(color = Mint, shape = CircleShape, modifier = Modifier.size(25.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, color = Forest, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(9.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 13.sp)
            Text(description, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

private fun loadKitFiles(context: Context): List<KitFile> {
    val root = File(context.filesDir, "kdkmp_templates")
    if (!root.exists()) return emptyList()
    return root.walkTopDown().filter { it.isFile }.map { file ->
        val relative = file.relativeTo(root).invariantSeparatorsPath
        val category = relative.substringBefore('/', "LAINNYA").trim().ifBlank { "LAINNYA" }
        KitFile(file, relative, category)
    }.toList()
}

private fun importKitZip(context: Context, uri: Uri): Int {
    val staging = File(context.filesDir, "kdkmp_import_staging")
    val current = File(context.filesDir, "kdkmp_templates")
    val backup = File(context.filesDir, "kdkmp_templates_backup")
    staging.deleteRecursively()
    if (!staging.mkdirs() && !staging.exists()) throw IOException("Tidak dapat membuat folder sementara.")

    var extracted = 0
    var totalBytes = 0L
    val maxTotalBytes = 350L * 1024L * 1024L
    val maxEntryBytes = 100L * 1024L * 1024L
    val input = context.contentResolver.openInputStream(uri) ?: throw IOException("File ZIP tidak dapat dibuka.")

    try {
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            var entriesSeen = 0
            while (entry != null) {
                entriesSeen++
                if (entriesSeen > 5000) throw IOException("ZIP berisi terlalu banyak entri.")
                val normalized = entry.name.replace('\\', '/').trimStart('/')
                val segments = normalized.split('/')
                if (normalized.isNotBlank() && segments.none { it == ".." }) {
                    val target = File(staging, normalized)
                    val canonicalRoot = staging.canonicalFile
                    val canonicalTarget = target.canonicalFile
                    if (canonicalTarget.path.startsWith(canonicalRoot.path + File.separator) || canonicalTarget == canonicalRoot) {
                        if (entry.isDirectory) target.mkdirs() else {
                            target.parentFile?.mkdirs()
                            var entryBytes = 0L
                            BufferedOutputStream(FileOutputStream(target)).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    val read = zip.read(buffer)
                                    if (read < 0) break
                                    entryBytes += read
                                    totalBytes += read
                                    if (entryBytes > maxEntryBytes || totalBytes > maxTotalBytes) {
                                        throw IOException("Ukuran hasil ekstrak melebihi batas aman.")
                                    }
                                    output.write(buffer, 0, read)
                                }
                            }
                            if (target.length() > 0L || entry.size == 0L) extracted++
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    } catch (e: Exception) {
        staging.deleteRecursively()
        throw e
    }

    if (extracted == 0) {
        staging.deleteRecursively()
        throw IOException("Tidak ada dokumen yang dapat diimpor dari ZIP.")
    }
    backup.deleteRecursively()
    if (current.exists() && !current.renameTo(backup)) {
        staging.deleteRecursively()
        throw IOException("Tidak dapat mengganti paket modul lama.")
    }
    if (!staging.renameTo(current)) {
        if (backup.exists()) backup.renameTo(current)
        throw IOException("Gagal menyimpan hasil impor.")
    }
    backup.deleteRecursively()
    return extracted
}

private fun outputFolder(context: Context, treeUri: Uri, category: String): DocumentFile {
    val root = DocumentFile.fromTreeUri(context, treeUri) ?: throw IOException("Folder keluaran tidak valid.")
    if (!root.canWrite()) throw IOException("Folder keluaran tidak memiliki izin tulis.")
    val safeCategory = category.replace("/", "_").trim().ifBlank { "LAINNYA" }
    return root.findFile(safeCategory) ?: root.createDirectory(safeCategory)
        ?: throw IOException("Tidak dapat membuat folder ${safeCategory}.")
}

private fun outputFileExists(context: Context, treeUri: Uri, item: KitFile): Boolean {
    return outputFolder(context, treeUri, item.category).findFile(item.name) != null
}

private fun copyTemplateToFolder(context: Context, treeUri: Uri, item: KitFile, replace: Boolean): Uri {
    val folder = outputFolder(context, treeUri, item.category)
    val existing = folder.findFile(item.name)
    if (existing != null) {
        if (!replace) throw IOException("File hasil sudah ada.")
        if (!existing.delete()) throw IOException("Tidak dapat mengganti file hasil yang lama.")
    }
    val created = folder.createFile(mimeFor(item.extension), item.name)
        ?: throw IOException("Tidak dapat membuat file keluaran.")
    try {
        FileInputStream(item.source).use { input ->
            context.contentResolver.openOutputStream(created.uri, "wt")?.use { output ->
                input.copyTo(output)
            } ?: throw IOException("Tidak dapat menulis file keluaran.")
        }
    } catch (e: Exception) {
        created.delete()
        throw e
    }
    return created.uri
}

private fun displayCategory(name: String): String = when (name.trim()) {
    "ADMINISTRASI KARYAWAN DAN SDM" -> "Administrasi Karyawan & SDM"
    "BUKU ADMINISTRASI KDKMP" -> "Buku Administrasi KDKMP"
    "PENGELOLAAN STOK DAN BARANG" -> "Pengelolaan Stok & Barang"
    "PELAPORAN DAN EVALUASI" -> "Pelaporan & Evaluasi"
    "OPERASIONAL MANAJER KDKMP" -> "Operasional Manajer KDKMP"
    "VERVAL SAPRAS KDKMP" -> "Verval Sarpras KDKMP"
    "DOKUMEN PENDUKUNG" -> "Dokumen Pendukung"
    "MATERI ONBOARDING" -> "Materi Onboarding"
    "STRUKTUR KDKMP" -> "Struktur Organisasi KDKMP"
    "KEUANGAN KDKMP" -> "Keuangan KDKMP"
    "BUKU SAKU KDKMP" -> "Buku Saku KDKMP"
    else -> name.trim()
}

private fun categoryIcon(name: String): ImageVector = when (name.trim()) {
    "ADMINISTRASI KARYAWAN DAN SDM" -> Icons.Outlined.Groups
    "BUKU ADMINISTRASI KDKMP" -> Icons.Outlined.Book
    "PENGELOLAAN STOK DAN BARANG" -> Icons.Outlined.Inventory2
    "PELAPORAN DAN EVALUASI" -> Icons.Outlined.Assignment
    "OPERASIONAL MANAJER KDKMP" -> Icons.Outlined.Business
    "VERVAL SAPRAS KDKMP" -> Icons.Outlined.CheckCircle
    "DOKUMEN PENDUKUNG" -> Icons.Outlined.Folder
    "MATERI ONBOARDING" -> Icons.Outlined.Presentation
    "STRUKTUR KDKMP" -> Icons.Outlined.Groups
    "KEUANGAN KDKMP" -> Icons.Outlined.TableChart
    "BUKU SAKU KDKMP" -> Icons.Outlined.Book
    else -> Icons.Outlined.Folder
}

private fun extensionIcon(extension: String): ImageVector = when (extension.lowercase(Locale.ROOT)) {
    "xlsx", "xls", "csv" -> Icons.Outlined.TableChart
    "docx", "doc" -> Icons.Outlined.Description
    "pdf" -> Icons.Outlined.PictureAsPdf
    "pptx", "ppt" -> Icons.Outlined.Presentation
    else -> Icons.Outlined.InsertDriveFile
}

private fun extensionColor(extension: String): Color = when (extension.lowercase(Locale.ROOT)) {
    "xlsx", "xls", "csv" -> Color(0xFF1C8B61)
    "docx", "doc" -> Color(0xFF326BC4)
    "pdf" -> Color(0xFFC44F45)
    "pptx", "ppt" -> Color(0xFFD17A2D)
    else -> Muted
}

private fun mimeFor(extension: String): String = when (extension.lowercase(Locale.ROOT)) {
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "xls" -> "application/vnd.ms-excel"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "doc" -> "application/msword"
    "pdf" -> "application/pdf"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    "ppt" -> "application/vnd.ms-powerpoint"
    else -> "application/octet-stream"
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    else -> "${bytes} B"
}
