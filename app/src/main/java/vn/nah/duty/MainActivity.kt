package vn.nah.duty

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.net.Uri
import android.webkit.*
import android.widget.*
import android.print.PrintManager
import android.view.Gravity
import android.view.View
import android.graphics.Color

class MainActivity : Activity() {
 private companion object {
  const val HOME = "https://sachyhoc.com/?nah_duty=1"
 }
 private lateinit var web: WebView
 private lateinit var root: FrameLayout
 private lateinit var cover: LinearLayout
 private lateinit var status: TextView
 private lateinit var retry: Button
 private val updater by lazy { Updater(this) }
 private var server: String? = null
 private var failed = false
 private var ready = false
 override fun onCreate(state: Bundle?) {
  super.onCreate(state)
  window.statusBarColor = 0xff183e55.toInt()
  window.navigationBarColor = 0xfff4f7fb.toInt()
  window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
  getSharedPreferences("nah_duty", MODE_PRIVATE).edit().remove("url").apply()
  createScreen()
  loadHome()
 }
 private fun allowed(u: Uri): Boolean =
  u.scheme == "https" && u.userInfo == null &&
  (u.port == -1 || u.port == 443) &&
  u.host?.lowercase() in setOf("sachyhoc.com", "www.sachyhoc.com") &&
  (u.path.isNullOrEmpty() || u.path == "/") &&
  u.getQueryParameter("nah_duty") == "1"
 private fun dp(n: Int): Int = (n * resources.displayMetrics.density + .5f).toInt()
 private fun createScreen() {
  root = FrameLayout(this).apply { setBackgroundColor(0xfff4f7fb.toInt()) }
  web = WebView(this)
  web.settings.apply {
   javaScriptEnabled = true
   domStorageEnabled = true
   allowFileAccess = false
   allowContentAccess = false
   mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
   setSupportMultipleWindows(false)
   javaScriptCanOpenWindowsAutomatically = false
   userAgentString = userAgentString + " NAHDutyAndroid/1.0.1"
  }
  CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
  web.webChromeClient = WebChromeClient()
  web.webViewClient = object : WebViewClient() {
   override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
    if (!request.isForMainFrame) return true
    return route(request.url)
   }
   @Suppress("DEPRECATION")
   override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = route(Uri.parse(url))
   override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
    if (!allowed(Uri.parse(url))) { view.stopLoading(); showError() }
   }
   override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
    if (request.isForMainFrame) showError()
   }
   override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
    if (request.isForMainFrame) showError()
   }
   override fun onPageFinished(view: WebView, url: String) {
    if (failed || !allowed(Uri.parse(url))) return
    view.evaluateJavascript("(function(){if(!window.NAH_CONFIG || !document.getElementById('app'))return false; window.print=function(){location.href='nahduty://print'};return true})()") { result ->
     if (failed || view.url != url || isFinishing || isDestroyed) return@evaluateJavascript
     if (result != "true") { showError(); return@evaluateJavascript }
     ready = true
     server = url
     cover.visibility = View.GONE
     updater.check(url, false)
    }
   }
  }
  root.addView(web, FrameLayout.LayoutParams(-1,-1))
  cover = LinearLayout(this).apply {
   orientation = LinearLayout.VERTICAL
   gravity = Gravity.CENTER
   setPadding(dp(30), dp(24), dp(30), dp(24))
   setBackgroundColor(0xfff4f7fb.toInt())
   isClickable = true
  }
  val mark = ImageView(this).apply { setImageResource(vn.nah.duty.R.drawable.ic_nah_duty) }
  cover.addView(mark, LinearLayout.LayoutParams(dp(78),dp(78)))
  val title = TextView(this).apply { text = "NAH Sổ trực"; textSize = 26f; gravity = Gravity.CENTER; setTextColor(0xff183e55.toInt()); setPadding(0,dp(16),0,dp(8)) }
  cover.addView(title)
  status = TextView(this).apply { textSize = 15f; gravity = Gravity.CENTER; setTextColor(0xff596e80.toInt()) }
  cover.addView(status)
  retry = Button(this).apply { text = "Thử lại"; setOnClickListener { loadHome() }; visibility = View.GONE }
  cover.addView(retry)
  val settings = Button(this).apply { text = "Cài đặt ứng dụng"; setOnClickListener { settingsMenu() } }
  cover.addView(settings)
  root.addView(cover, FrameLayout.LayoutParams(-1,-1))
  setContentView(root)
 }
 private fun route(u: Uri): Boolean {
  if (ready && web.url?.let { allowed(Uri.parse(it)) } == true) {
   when (u.toString()) {
    "nahduty://print" -> { print(); return true }
    "nahduty://settings" -> { settingsMenu(); return true }
   }
  }
  return !allowed(u)
 }
 private fun loadHome() {
  failed = false
  ready = false
  server = null
  status.text = "Đang kết nối…"
  retry.visibility = View.GONE
  cover.visibility = View.VISIBLE
  web.loadUrl(HOME)
 }
 private fun showError() {
  failed = true
  ready = false
  status.text = "Chưa thể mở Sổ trực. Vui lòng kiểm tra kết nối và thử lại."
  retry.visibility = View.VISIBLE
  cover.visibility = View.VISIBLE
 }
 private fun settingsMenu() {
  val version = packageManager.getPackageInfo(packageName,0).versionName
  AlertDialog.Builder(this).setTitle("NAH Sổ trực · $version")
   .setItems(arrayOf("Kiểm tra cập nhật", "Thiết lập cập nhật", "Cài bản đã tải")) { _, i ->
    when (i) {
     0 -> updater.check(server ?: HOME, true)
     1 -> updater.settings()
     2 -> updater.installPending()
    }
   }.setNegativeButton("Đóng",null).show()
 }
 override fun onResume() { super.onResume(); server?.let { updater.check(it,false) } }
 private fun print() {
  val manager = getSystemService(PRINT_SERVICE) as PrintManager
  manager.print("NAH - Sổ trực lãnh đạo",web.createPrintDocumentAdapter("Sổ trực lãnh đạo"),null)
 }
 @Suppress("DEPRECATION")
 override fun onBackPressed() {
  if (ready && web.canGoBack()) web.goBack() else super.onBackPressed()
 }
}
