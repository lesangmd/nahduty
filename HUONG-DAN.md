# NAH Sổ trực – Android 1.0.1
Baseline: Android 1.0.0 đã build và ký thành công tại Actions #6. Android 1.0.1: package `vn.nah.duty`, versionCode 6, minSdk 26. WebApp 0.1.5 dùng giao diện đăng nhập riêng và tài khoản cục bộ; quản trị dùng WP Admin. Không lưu hồ sơ ngoại tuyến.

## Bảo quản khóa ký
- Keystore PKCS12 `NAH-So-truc-release.p12`, alias `nah-duty-release`.
- Mật khẩu tải riêng, không gửi lên WordPress, Git công khai, không cho vào ZIP mã nguồn. Sao lưu khóa và mật khẩu riêng tại kho bảo mật do bệnh viện quản lý. Khóa này là duy nhất cho nhánh phát hành; không tạo lại khi cập nhật.
- SHA-256 chứng thư: `10:92:6C:06:A9:DA:18:42:05:2D:D6:0D:A7:E8:0D:08:12:11:E3:08:9E:9E:25:72:90:01:3A:6F:3C:10:D4:E6`.
- Tệp PEM trong mã nguồn là chứng thư công khai, không chứa khóa bí mật.

## Build trên máy có SDK
JDK 17, Gradle 8.9, SDK Android 35 và build-tools 35.0.0. Mở dự án trong Android Studio hoặc chạy shell trên Linux/macOS:
```bash
export NAH_KEYSTORE=/duong-dan-tuyet-doi/NAH-So-truc-release.p12
read -rs NAH_STORE_PASSWORD; export NAH_STORE_PASSWORD
bash scripts/build-release.sh
unset NAH_STORE_PASSWORD
```
Script kiểm tra APK bằng apksigner, aapt, so sánh chứng thư và tạo thư mục release/ gồm APK, release.json, SHA256SUMS.txt. Không đổi ID, alias, keystore; tăng versionCode ở mỗi lần phát hành. Không sử dụng APK debug làm bản cài chính thức.

## GitHub Actions (tùy chọn)
Đặt nội dung dự án tại gốc repository riêng. Workflow `.github/workflows/android-release.yml` chạy thủ công. Thêm repository secrets `NAH_KEYSTORE_B64` (base64 của keystore), `NAH_STORE_PASSWORD` (mật khẩu) trong Settings > Secrets and variables > Actions. Không commit khóa hoặc mật khẩu. Chạy workflow, tải artifact ký số; không tự xuất bản. Chỉ dùng kho/runner tin cậy và kiểm tra workflow trước khi cung cấp secrets.

## Phân phối và cập nhật
1. Cài đè plugin WordPress v0.1.5 sau sao lưu. Giữ nguyên dữ liệu. WordPress phải sử dụng HTTPS. Loại query `nah_duty_android_update=1` khỏi cache.
2. Sau khi build thành công, đưa APK đã xác minh vào thư mục uploads thực tế của WP `nah-duty/android/`, sau đó đưa `release.json` vào cùng thư mục (cập nhật manifest cuối cùng). Không đưa khóa/mật khẩu lên hosting. Endpoint phải cùng HTTPS origin, không redirect, CDN khác host không được hỗ trợ. Nếu chưa phát hành, endpoint trả 204.
3. Mở ứng dụng, tự kết nối `https://sachyhoc.com/?nah_duty=1` (chấp nhận chuyển hướng HTTPS sang www.sachyhoc.com trong phạm vi WebApp). Trong màn hình đăng nhập hoặc menu, chọn Cài đặt ứng dụng để kiểm tra cập nhật, thiết lập cập nhật hoặc cài bản đã tải. Tự kiểm tra khi mở hoặc trở lại ứng dụng nếu quá 6 giờ kể từ lần kiểm tra thành công. Tự tải là tùy chọn, mặc định tắt. APK phải mới hơn, cùng ID, cùng chứng thư ký đã pin, cùng origin, SHA-256 đúng. Android vẫn yêu cầu cho phép cài từ nguồn này và xác nhận cài. Không có silent install hoặc tác vụ nền khi ứng dụng đóng. Sau khi tải và kiểm tra, cài trong cùng phiên ứng dụng.
4. Kiểm thử trên thiết bị thật: đăng nhập, điều hướng, in PDF, cập nhật từ bản ký release code 5 sang code 6 trở lên, chặn APK sai hash/sai ký/sai ID/hạ phiên bản; kiểm tra dữ liệu đăng nhập sau cập nhật. Kiểm thử WordPress thực tế và thiết bị trước khi phát hành.

## Trạng thái
Android 1.0.0 đã build và xác minh chữ ký trên GitHub Actions #6. Android 1.0.1 cần chạy lại workflow trên main, chưa có APK mới hoặc kiểm thử thiết bị/hosting. Không đổi hai Secrets. Plugin 0.1.5 được phân phối riêng; ZIP 0.1.4 trong repo là bản trước. Không có bảo đảm khóa được lưu tự động giữa các cuộc trò chuyện; quản trị viên phải tải và bảo quản bản gốc.
