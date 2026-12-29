package com.mohan.htmlviewer

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var preview: WebView
    private lateinit var status: TextView
    private var currentFileName = "my-page.html"

    private val openHtml = registerForActivityResultCompatOpen()
    private val saveHtml = registerForActivityResultCompatSave()

    private fun registerForActivityResultCompatOpen() = Unit
    private fun registerForActivityResultCompatSave() = Unit

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(13, 16, 32))
        }

        val heading = TextView(this).apply {
            text = "HTML VIEWER PRO"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 8, 4, 14)
        }
        root.addView(heading)

        val row1 = makeRow()
        addButton(row1, "OPEN", true) { chooseHtmlFile() }
        addButton(row1, "SAVE", false) { saveHtmlFile() }
        addButton(row1, "RUN", true) { runPreview() }
        root.addView(row1)

        val row2 = makeRow()
        addButton(row2, "COPY", false) { copyCode() }
        addButton(row2, "PASTE", false) { pasteCode() }
        addButton(row2, "SELECT ALL", false) { editor.selectAll() }
        addButton(row2, "CLEAR", false) { editor.setText("") }
        root.addView(row2)

        editor = EditText(this).apply {
            setTextColor(Color.rgb(220, 230, 255))
            setHintTextColor(Color.LTGRAY)
            hint = "यहाँ HTML कोड लिखें या Paste करें..."
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            typeface = Typeface.MONOSPACE
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(25, 30, 48))
            minLines = 8
            setHorizontallyScrolling(true)
        }
        root.addView(editor, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.15f
        ))

        status = TextView(this).apply {
            text = "Ready • HTML लिखें या OPEN दबाएँ"
            textSize = 12f
            setTextColor(Color.rgb(40, 220, 165))
            setPadding(4, 8, 4, 8)
        }
        root.addView(status)

        val previewTitle = TextView(this).apply {
            text = "LIVE PREVIEW"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(4, 6, 4, 6)
        }
        root.addView(previewTitle)

        preview = WebView(this).apply {
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            setBackgroundColor(Color.WHITE)
        }
        root.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
        editor.setText(DEFAULT_HTML)
        runPreview()
    }

    private fun makeRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    private fun addButton(row: LinearLayout, label: String, primary: Boolean, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            textSize = 10f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(if (primary) Color.rgb(102, 86, 235) else Color.rgb(43, 51, 76))
            setOnClickListener { action() }
        }
        row.addView(button, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun chooseHtmlFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/html", "text/plain", "application/xhtml+xml"))
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, 101)
    }

    private fun saveHtmlFile() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/html"
            putExtra(Intent.EXTRA_TITLE, currentFileName)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, 102)
    }

    @Deprecated("Uses document picker result for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            when (requestCode) {
                101 -> {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        editor.setText(it.readText())
                    }
                    currentFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "opened.html"
                    status.text = "✓ HTML फाइल खुल गई"
                }
                102 -> {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(editor.text.toString())
                    }
                    status.text = "✓ HTML फाइल सेव हो गई"
                }
            }
        } catch (e: Exception) {
            status.text = "Error: ${e.message}"
        }
    }

    private fun runPreview() {
        preview.loadDataWithBaseURL("https://appassets.androidplatform.net/", editor.text.toString(),
            "text/html", "UTF-8", null)
        status.text = "✓ Preview चल रहा है"
    }

    private fun copyCode() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("HTML", editor.text))
        toast("कोड कॉपी हो गया")
    }

    private fun pasteCode() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val value = clip.getItemAt(0).coerceToText(this)
            val start = editor.selectionStart.coerceAtLeast(0)
            editor.text.insert(start, value)
            toast("कोड Paste हो गया")
        } else toast("Clipboard खाली है")
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    companion object {
        private const val DEFAULT_HTML = """<!DOCTYPE html>
<html lang="hi">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>My HTML Page</title>
<style>
body{font-family:Arial;text-align:center;padding:30px;background:linear-gradient(135deg,#17163d,#493c87);color:white}
h1{color:#ffe082}button{padding:12px 22px;border:0;border-radius:25px;background:#ffe082;color:#222}
</style>
</head>
<body>
<h1>नमस्ते मोहन लाल! 👋</h1>
<p>आपका Kotlin HTML Viewer Pro तैयार है।</p>
<button onclick="alert('JavaScript काम कर रहा है!')">मुझे दबाएँ</button>
</body>
</html>"""
    }
}
