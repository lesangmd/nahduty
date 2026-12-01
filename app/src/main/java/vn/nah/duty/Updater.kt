package vn.nah.duty

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

class Updater(private val activity: Activity) {
 private val prefs = activity.getSharedPreferences("nah_duty", Activity.MODE_PRIVATE)
 private val pinned = "10926c06a9da1842052dd60da7e80d081211e3089e9e257290013a6f3c10d4e6"
 private val maxSize = 150L * 1024 * 1024
 @Volatile private var busy = false
 private var pending: File? = null
 private data class Release(val code: Long, val name: String, val url: String, val sha: String, val notes: String)
 private fun tell(s: String) = Toast.makeText(activity,s,Toast.LENGTH_LONG).show()
 private fun sameOrigin(a: Uri,b: Uri): Boolean = a.scheme=="https" && b.scheme=="https" && a.host!=null && a.host.equals(b.host,true) && (if(a.port==-1)443 else a.port)==(if(b.port==-1)443 else b.port) && a.userInfo==null && b.userInfo==null
 private fun conn(url: String): HttpsURLConnection = (URL(url).openConnection() as HttpsURLConnection).apply { instanceFollowRedirects=false; connectTimeout=15000; readTimeout=30000; useCaches=false; setRequestProperty("Cache-Control","no-cache") }
 private fun hex(b: ByteArray)=b.joinToString(""){"%02x".format(it.toInt() and 255)}
 @Suppress("DEPRECATION") private fun currentCode(): Long { val p=activity.packageManager.getPackageInfo(activity.packageName,0);return if(Build.VERSION.SDK_INT>=28)p.longVersionCode else p.versionCode.toLong() }
 fun check(server: String, manual: Boolean) {
  if(busy) { if(manual)tell("Đang kiểm tra hoặc tải bản cập nhật.");return }
  if(!manual && !prefs.getBoolean("auto_check",true))return
  if(!manual && System.currentTimeMillis()-prefs.getLong("checked_at",0)<6*3600*1000L)return
  busy=true
  Thread {
   try {
    val base=Uri.parse(server)
    val endpoint=base.buildUpon().clearQuery().fragment(null).appendQueryParameter("nah_duty_android_update","1").build().toString()
    val c=conn(endpoint)
    val r: Release? = try {
     when(c.responseCode){
      204 -> null
      200 -> { val data=c.inputStream.use { input -> val out=java.io.ByteArrayOutputStream();val buf=ByteArray(4096);while(true){val n=input.read(buf);if(n<0)break;out.write(buf,0,n);require(out.size()<=32768)};out.toString("UTF-8") }; val j=JSONObject(data);require(j.getString("package_id")==activity.packageName);val url=j.getString("apk_url");require(sameOrigin(base,Uri.parse(url)));val sha=j.getString("sha256").lowercase();require(sha.matches(Regex("[a-f0-9]{64}")));Release(j.getLong("version_code"),j.getString("version_name").take(60),url,sha,j.optString("notes").take(1000)) }
      else -> error("HTTP ${c.responseCode}")
     }
    } finally { c.disconnect() }
    prefs.edit().putLong("checked_at",System.currentTimeMillis()).apply()
    activity.runOnUiThread { busy=false;if(activity.isFinishing||activity.isDestroyed)return@runOnUiThread
      if(r==null){if(manual)tell("Chưa có bản phát hành trên máy chủ.")}
      else if(r.code<=currentCode()){if(manual)tell("Ứng dụng đang ở phiên bản mới nhất.")}
      else if(!manual && prefs.getBoolean("auto_download",false))download(r)
      else AlertDialog.Builder(activity).setTitle("Có phiên bản ${r.name}").setMessage(r.notes.ifBlank { "Đã có bản cập nhật NAH Sổ trực." }).setNegativeButton("Để sau",null).setPositiveButton("Tải cập nhật"){_,_->download(r)}.show()
    }
   } catch(e:Exception){activity.runOnUiThread { busy=false;if(manual&&!activity.isFinishing)tell("Không kiểm tra được phiên bản. Kiểm tra kết nối và kênh phát hành.") }}
  }.start()
 }
 private fun download(r: Release){
  if(busy)return;busy=true;tell("Đang tải bản cập nhật…")
  Thread {
   val dir=File(activity.cacheDir,"updates").apply{mkdirs()};val temp=File(dir,"download.tmp.apk");val apk=File(dir,"nah-duty-${r.code}.apk")
   try {
    val c=conn(r.url);val md=MessageDigest.getInstance("SHA-256")
    try {require(c.responseCode==200);require(c.contentLengthLong<=maxSize);c.inputStream.use { input -> temp.outputStream().use { out -> val b=ByteArray(65536);var total=0L;while(true){val n=input.read(b);if(n<0)break;total+=n;require(total<=maxSize);md.update(b,0,n);out.write(b,0,n)};require(total>0)}}}finally{c.disconnect()}
    require(hex(md.digest())==r.sha);verify(temp,r.code);if(apk.exists())require(apk.delete());require(temp.renameTo(apk));dir.listFiles()?.filter{it!=apk}?.forEach{it.delete()}
    activity.runOnUiThread { busy=false;if(!activity.isFinishing&&!activity.isDestroyed){pending=apk;AlertDialog.Builder(activity).setTitle("Bản cập nhật đã sẵn sàng").setMessage("Phiên bản ${r.name} đã được kiểm tra chữ ký và mã SHA-256. Xác nhận để cài đặt.").setNegativeButton("Để sau",null).setPositiveButton("Cài đặt"){_,_->install(apk)}.show()} }
   }catch(e:Exception){temp.delete();activity.runOnUiThread{busy=false;if(!activity.isFinishing)tell("Không thể tải hoặc xác minh bản cập nhật.")}}
  }.start()
 }
 @Suppress("DEPRECATION") private fun verify(file: File, code: Long){
  val pm=activity.packageManager;val flags=if(Build.VERSION.SDK_INT>=28)PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
  val p=pm.getPackageArchiveInfo(file.absolutePath,flags)?:error("APK")
  val installed=pm.getPackageInfo(activity.packageName,flags)
  require(p.packageName==activity.packageName)
  require((if(Build.VERSION.SDK_INT>=28)p.longVersionCode else p.versionCode.toLong())==code && code>currentCode())
  val a=if(Build.VERSION.SDK_INT>=28)p.signingInfo?.apkContentsSigners else p.signatures
  val b=if(Build.VERSION.SDK_INT>=28)installed.signingInfo?.apkContentsSigners else installed.signatures
  require(a?.size==1&&b?.size==1)
  val sha=MessageDigest.getInstance("SHA-256")
  require(hex(sha.digest(a!![0].toByteArray()))==pinned && hex(sha.digest(b!![0].toByteArray()))==pinned)
 }
 private fun install(file:File){
  try { if(!activity.packageManager.canRequestPackageInstalls()){pending=file;AlertDialog.Builder(activity).setTitle("Cho phép cài bản cập nhật").setMessage("Trong Cài đặt Android, cho phép NAH Sổ trực cài ứng dụng từ nguồn này, sau đó quay lại và chọn Cài bản đã tải.").setNegativeButton("Để sau",null).setPositiveButton("Mở cài đặt"){_,_->activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:${activity.packageName}")))}.show();return}
   val uri=FileProvider.getUriForFile(activity,"${activity.packageName}.updates",file);activity.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
  }catch(e:Exception){tell("Không mở được trình cài đặt Android.")}
 }
 fun installPending(){ val f=pending;if(f!=null&&f.isFile)install(f) else tell("Chưa có bản cập nhật đã xác minh trong phiên này.") }
 fun settings(){ val checks=booleanArrayOf(prefs.getBoolean("auto_check",true),prefs.getBoolean("auto_download",false));AlertDialog.Builder(activity).setTitle("Cập nhật ứng dụng").setMultiChoiceItems(arrayOf("Tự kiểm tra khi mở ứng dụng","Tự tải bản cập nhật khi phát hiện"),checks){_,i,v->checks[i]=v}.setPositiveButton("Lưu"){_,_->prefs.edit().putBoolean("auto_check",checks[0]).putBoolean("auto_download",checks[1]).apply()}.setNegativeButton("Hủy",null).show() }
}
