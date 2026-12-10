package com.azooz.webcodeeditor

import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import java.io.BufferedReader
import java.io.InputStreamReader

private enum class CodeFile(val label: String, val fileName: String, val extension: String) {
    HTML("HTML", "index.html", "html"),
    CSS("CSS", "style.css", "css"),
    JS("JS", "script.js", "js")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AzoozEditorTheme { CodeEditorApp() } }
    }
}

@Composable
private fun AzoozEditorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = androidx.compose.material3.lightColorScheme(
            primary = Color(0xFF1677D2),
            onPrimary = Color.White,
            secondary = Color(0xFF55BDEB),
            background = Color(0xFFF3F8FD),
            surface = Color.White,
            onSurface = Color(0xFF14263A)
        ),
        content = content
    )
}

@Composable
private fun CodeEditorApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("editor_files", 0) }
    var selectedFile by remember { mutableStateOf(CodeFile.HTML) }
    var html by remember { mutableStateOf(prefs.getString("html", defaultHtml) ?: defaultHtml) }
    var css by remember { mutableStateOf(prefs.getString("css", defaultCss) ?: defaultCss) }
    var js by remember { mutableStateOf(prefs.getString("js", defaultJs) ?: defaultJs) }
    var message by remember { mutableStateOf("جاهز للتحرير") }
    var showingPreview by remember { mutableStateOf(false) }
    var previewVersion by remember { mutableStateOf(0) }

    fun currentCode(): String = when (selectedFile) {
        CodeFile.HTML -> html
        CodeFile.CSS -> css
        CodeFile.JS -> js
    }

    fun updateCode(value: String) {
        when (selectedFile) {
            CodeFile.HTML -> { html = value; prefs.edit().putString("html", value).apply() }
            CodeFile.CSS -> { css = value; prefs.edit().putString("css", value).apply() }
            CodeFile.JS -> { js = value; prefs.edit().putString("js", value).apply() }
        }
        message = "تم حفظ التعديلات تلقائيًا"
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(currentCode()) }
                ?: error("تعذر فتح الملف")
        }.onSuccess { message = "تم تصدير ${selectedFile.fileName}" }
            .onFailure { message = "تعذر تصدير الملف" }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input)).readText()
            } ?: error("تعذر قراءة الملف")
        }.onSuccess { updateCode(it); message = "تم استيراد الملف" }
            .onFailure { message = "تعذر استيراد الملف" }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Azooz Code", color = Color(0xFF126BC1), fontSize = 25.sp)
                    Text("محرر HTML • CSS • JavaScript", color = Color(0xFF61758A), fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier.size(44.dp).background(Color(0xFF1677D2), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("</>", color = Color.White, fontSize = 17.sp, fontFamily = FontFamily.Monospace)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showingPreview = false },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!showingPreview) Color(0xFF1677D2) else Color.White,
                        contentColor = if (!showingPreview) Color.White else Color(0xFF42617D)
                    )
                ) { Text("المحرر") }
                Button(
                    onClick = { showingPreview = true; previewVersion++ },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showingPreview) Color(0xFF1677D2) else Color.White,
                        contentColor = if (showingPreview) Color.White else Color(0xFF42617D)
                    )
                ) { Text("معاينة الموقع") }
            }

            if (!showingPreview) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CodeFile.entries.forEach { file ->
                    val active = selectedFile == file
                    Button(
                        onClick = { selectedFile = file; showingPreview = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) Color(0xFF1677D2) else Color.White,
                            contentColor = if (active) Color.White else Color(0xFF42617D)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text(file.label) }
                }
            }

            }

            if (showingPreview) {
                Card(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("معاينة الموقع", color = Color(0xFF126BC1), fontSize = 14.sp)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { previewVersion++ }) { Text("تحديث") }
                        }
                        key(previewVersion) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        webViewClient = WebViewClient()
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = false
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        settings.blockNetworkLoads = true
                                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                        loadDataWithBaseURL(
                                            "https://preview.local/",
                                            buildPreviewHtml(html, css, js),
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
            Card(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101C2B)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedFile.fileName, color = Color(0xFFB8DFFF), fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text("UTF-8", color = Color(0xFF7894B1), fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val lineCount = currentCode().count { it == '\n' } + 1
                        Column(
                            modifier = Modifier.width(34.dp).verticalScroll(rememberScrollState()).padding(top = 10.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            repeat(lineCount) { index ->
                                Text(
                                    text = (index + 1).toString(),
                                    color = Color(0xFF60758D),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 21.sp
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = currentCode(),
                            onValueChange = ::updateCode,
                            modifier = Modifier.fillMaxSize(),
                            textStyle = TextStyle(
                                color = Color(0xFFE4EDF7),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 21.sp
                            ),
                            visualTransformation = CodeSyntaxTransformation(selectedFile.extension),
                            cursorBrush = Brush.verticalGradient(listOf(Color(0xFF63C5FF), Color(0xFF63C5FF))),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrect = false
                            ),
                            decorationBox = { innerTextField ->
                                Box(Modifier.fillMaxSize().padding(top = 8.dp, end = 4.dp)) {
                                    if (currentCode().isEmpty()) {
                                        Text("اكتب الكود هنا...", color = Color(0xFF60758D), fontSize = 13.sp)
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
            }

            }

            if (!showingPreview) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("استيراد") }
                Button(
                    onClick = { exportLauncher.launch(selectedFile.fileName) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("تصدير الملف") }
            }
            Text(message, color = Color(0xFF55718D), fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}


private fun buildPreviewHtml(html: String, css: String, js: String): String {
    var page = html
        .replace(Regex("""<link\\b[^>]*href=["']style\\.css["'][^>]*>""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""<script\\b[^>]*src=["']script\\.js["'][^>]*>\\s*</script>""", RegexOption.IGNORE_CASE), "")

    val styleTag = "<style>\\n$css\\n</style>"
    val scriptTag = "<script>\\n$js\\n</script>"
    page = if (Regex("</head>", RegexOption.IGNORE_CASE).containsMatchIn(page)) {
        page.replaceFirst(Regex("</head>", RegexOption.IGNORE_CASE), "$styleTag\\n</head>")
    } else "$styleTag\\n$page"

    return if (Regex("</body>", RegexOption.IGNORE_CASE).containsMatchIn(page)) {
        page.replaceFirst(Regex("</body>", RegexOption.IGNORE_CASE), "$scriptTag\\n</body>")
    } else "$page\\n$scriptTag"
}

private const val defaultHtml = """<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
    <meta charset="UTF-8">
    <title>صفحتي</title>
    <link rel="stylesheet" href="style.css">
</head>
<body>
    <h1>مرحبًا بالعالم!</h1>
    <script src="script.js"></script>
</body>
</html>
"""
private const val defaultCss = """body {
    font-family: sans-serif;
    background: #f3f8fd;
    color: #14263a;
}

h1 {
    color: #1677d2;
}
"""
private const val defaultJs = """const message = "Hello, world!";

function start() {
    console.log(message);
}

start();
"""
