package vn.nah.duty
import android.app.Activity
import android.os.Bundle
import android.net.Uri
import android.webkit.*
import android.widget.*
import android.print.PrintManager
import android.view.ViewGroup
class MainActivity : Activity() {
 private lateinit var web: WebView
 private val updater by lazy { Updater(this) }
 private var server: String? = null
 private var origin: String = ""
 private val prefs by lazy { getSharedPreferences("nah_duty", MODE_PRIVATE) }
 override fun onCreate(state: Bundle?) { super.onCreate(state); window.statusBarColor=0xff143c52.toInt();window.navigationBarColor=0xff143c52.toInt();val saved=prefs.getString("url",null);if(saved!=null&&valid(saved))open(saved) else setup() }
 private fun valid(s:String):Boolean { val u=Uri.parse(s);return u.scheme=="https"&&!u.host.isNullOrEmpty()&&u.userInfo==null }
 private fun authority(u:Uri)= "${u.scheme}://${u.host}:${if(u.port==-1)443 else u.port}"
 private fun setup(){val layout=LinearLayout(this);layout.orientation=LinearLayout.VERTICAL;layout.setPadding(40,48,40,24);val title=TextView(this);title.text="NAH Sổ trực";title.textSize=25f;layout.addView(title);val url=EditText(this);url.hint="https://…/?nah_duty=1";url.inputType=17;layout.addView(url);val b=Button(this);b.text="Kết nối";layout.addView(b);b.setOnClickListener { val s=url.text.toString().trim();if(valid(s)){prefs.edit().putString("url",s).apply();open(s)}else url.error="Cần địa chỉ HTTPS hợp lệ" };setContentView(layout)}
 private fun open(s:String){server=s;origin=authority(Uri.parse(s));web=WebView(this);web.settings.javaScriptEnabled=true;web.settings.domStorageEnabled=true;web.settings.allowFileAccess=false;web.settings.allowContentAccess=false;web.settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW;web.settings.setSupportMultipleWindows(false);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);web.webViewClient=object:WebViewClient(){override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean{if(request.url.toString()=="nahduty://print"&&view.url?.let{authority(Uri.parse(it))}==origin){print();return true};return authority(request.url)!=origin};override fun onPageFinished(view:WebView,url:String){if(authority(Uri.parse(url))==origin)view.evaluateJavascript("window.print=()=>{location.href='nahduty://print'}",null)};override fun shouldOverrideUrlLoading(view:WebView,url:String):Boolean{val u=Uri.parse(url);if(url=="nahduty://print"&&view.url?.let{authority(Uri.parse(it))}==origin){print();return true};return authority(u)!=origin}};web.webChromeClient=WebChromeClient();val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff143c52.toInt())};val bar=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL;setPadding(16,0,8,0)};val brand=TextView(this).apply{text="NAH Sổ trực";textSize=15f;setTextColor(0xffffffff.toInt())};bar.addView(brand,LinearLayout.LayoutParams(0,48.dp(),1f));brand.gravity=android.view.Gravity.CENTER_VERTICAL;val menu=ImageButton(this).apply{setImageResource(android.R.drawable.ic_menu_more);setColorFilter(0xffffffff.toInt());setBackgroundColor(android.graphics.Color.TRANSPARENT);contentDescription="Tùy chọn ứng dụng"};bar.addView(menu,LinearLayout.LayoutParams(48.dp(),48.dp()));menu.setOnClickListener { val popup=PopupMenu(this,menu);listOf("Kiểm tra cập nhật","Thiết lập cập nhật","Cài bản đã tải","Phiên bản ${packageManager.getPackageInfo(packageName,0).versionName}").forEachIndexed{i,t->popup.menu.add(0,i,0,t)};popup.setOnMenuItemClickListener { item -> when(item.itemId){0->updater.check(s,true);1->updater.settings();2->updater.installPending();3->Toast.makeText(this,"NAH Sổ trực ${packageManager.getPackageInfo(packageName,0).versionName}",Toast.LENGTH_SHORT).show()};true };popup.show() };root.addView(bar);root.addView(web,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);web.loadUrl(s);updater.check(s,false)}
 private fun Int.dp():Int=(this*resources.displayMetrics.density+0.5f).toInt()
 override fun onResume(){super.onResume();server?.let{updater.check(it,false)}}
 private fun print(){val manager=getSystemService(PRINT_SERVICE) as PrintManager;manager.print("NAH - So truc lanh dao",web.createPrintDocumentAdapter("So truc lanh dao"),null)}
 override fun onBackPressed(){if(::web.isInitialized&&web.canGoBack())web.goBack() else super.onBackPressed()}
}
