# Bản đồ Đạo Tặc · Hogwarts Atlas

Đồ án Android Java cho đề tài 5, sơ đồ phòng học trong khuôn viên trường đại học. Dữ liệu mô phỏng một học viện bậc đại học hư cấu lấy cảm hứng từ Hogwarts, có phòng học, phòng thực hành và thư viện. Khi khởi động, màn hình Sơ đồ phòng học hiển thị mặt bằng cả sáu khu trên một Canvas. Có thể mở bìa Đạo Tặc bằng nút Gấp/mở. Người dùng tìm phòng, xem giờ học, đặt hoặc hủy phòng trống và tra lại lịch của mình. Có 150 phòng tương tác trên một Canvas. Toàn bộ dữ liệu là giả lập ngoại tuyến cho một ngày thứ Hai với bốn khung giờ.

## Chạy

Mở thư mục chứa `settings.gradle.kts` bằng Android Studio, chọn module **app**, chọn thiết bị rồi nhấn **Run**. Cần SDK Platform 37, JDK tương thích với Android Gradle Plugin 9.4.1 (có thể dùng JBR của Android Studio) và thiết bị Android 7.0 trở lên.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA/Android/Sdk"
.\gradlew.bat :app:installDebug
& "$env:ANDROID_HOME/platform-tools/adb.exe" shell am start -n vn.hogwarts.atlas/.AtlasActivity
```

APK debug nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

## Dùng bản đồ

- Chạm tên tòa nhà để gấp hoặc mở mặt bằng của khu đó. Tách hoặc chụm hai ngón quanh vị trí muốn xem, kéo một ngón để di chuyển. Chạm một ô để chọn phòng và thấy dấu chân từ Đại Sảnh. Chạm lần nữa để bỏ chọn.
- Ở màn hình dọc, chạm **Trống**, **Có lớp**, **Bảo trì** hoặc **Đã đặt** bên dưới bản đồ để lọc nhanh. Chạm lại cùng trạng thái để bỏ lọc.
- Mở **Tìm phòng**. Gõ tên tòa, tên môn hoặc mã phòng, có thể bỏ dấu tiếng Việt. Chạm một kết quả để định vị, hoặc nhấn **Lọc bản đồ** để xem tất cả kết quả ngay trên sơ đồ. **Bộ lọc** kết hợp loại phòng và trạng thái trong khung giờ đang xem. **Xóa lọc** khôi phục toàn bộ phòng.
- Chạm hoặc vuốt thanh **Phòng đã chọn**. Chạm mã để định vị, **×** để bỏ chọn hoặc **Lịch phòng** để xem sức chứa và cả bốn khung giờ. Lịch có lớp và phòng bảo trì không nhận đặt. Nhấn **Đặt phòng** ở một giờ trống rồi **Xác nhận**. Khi đặt hoặc hủy, bộ lọc đang dùng được giữ và số phòng phù hợp được cập nhật theo trạng thái mới. Mở **Lịch của tôi** để xem hoặc hủy một lịch đã đặt.
- **Gấp/mở** đưa về bìa giấy in tên Moony, Wormtail, Padfoot và Prongs. Chạm vào bìa để mở. **Toàn cảnh** đưa camera về vừa khung bằng hoạt ảnh và giữ lựa chọn cùng bộ lọc. **Chú thích** mở bảng ký hiệu ở góc dưới bản đồ. Trên màn hình hẹp, bảng có thể chuyển sang hai cột hoặc sang vùng điều khiển để chừa chỗ xem phòng. Bạn vẫn có thể kéo và chọn phòng bên ngoài bảng. Nhấn lại để đóng, hoặc chọn **Trải tất cả** để mở cả sáu khu và trở về toàn cảnh.
- Bộ lọc làm mờ các phòng ngoài điều kiện và giữ danh sách đang chọn. Phòng đã chọn nằm ngoài bộ lọc có nền đỏ nhạt và vẫn có dấu ✓. Chạm lại phòng đó để bỏ chọn. Định vị một mục ngoài điều kiện sẽ xóa bộ lọc để hiện rõ phòng.

## Dữ liệu và kiến trúc

| Khu trên bản đồ | Mã | Số phòng |
| --- | --- | ---: |
| Tháp Thiên văn | TV | 20 |
| Cánh Bùa chú | BC | 28 |
| Hầm Độc dược | DD | 24 |
| Thư viện | TL | 26 |
| Nhà kính | NK | 24 |
| Cánh Biến hình | BH | 28 |

Mỗi tiền tố trong bảng xác định một khu trên bản đồ. Đại Sảnh có bốn dãy bàn và bàn giáo viên, sân trong có hành lang vòm, Tháp Thiên văn có cầu thang xoắn cạnh dãy phòng, thư viện có gian đọc trung tâm, nhà kính gồm ba dãy nối bằng hành lang. Tìm TV-103 để xem dấu giày dừng ở trụ thang và đi tiếp khi nhịp thang nối tới chiếu nghỉ. Dấu chân đi theo tuyến hành lang riêng của từng mặt bằng đến cửa phòng.

Số phòng trong mỗi khu bắt đầu từ 101. Lịch đặt được lưu theo mã phòng và khung giờ. Phòng mang một trong ba loại (phòng học, phòng Lab, thư viện). Mỗi khung giờ có trạng thái trống, có lớp, bảo trì hoặc đã đặt. Nền đỏ và dấu ✓ biểu thị lựa chọn. Mở lịch phòng để xem trạng thái gốc của phòng đang chọn.

Mã chính nằm trong `app/src/main/java/vn/hogwarts/atlas/`.

| Lớp | Phụ trách |
| --- | --- |
| `Campus` | Dữ liệu khu và phòng, vị trí tường, lối đi, sức chứa, lịch giả lập và tra phòng theo mã. |
| `AtlasState` | Tập phòng chọn theo thứ tự, truy vấn tìm kiếm đã bỏ dấu, bộ lọc và giờ đang xem. Đặt phòng chỉ thành công nếu khung giờ còn trống. |
| `MapCamera`, `CampusMap` | Biến đổi tọa độ, xử lý con trỏ, zoom quanh hai ngón, giới hạn biên, định vị và hoạt ảnh gấp/mở. |
| `AtlasPainter` | Lớp giấy, kiến trúc, phòng và dấu chân trên cùng Canvas. |
| `AtlasActivity`, `AtlasDialogs` | Bố cục dọc/ngang, Bottom Sheet, danh mục tìm kiếm, thời khóa biểu và xác nhận đặt/hủy. |

## Tọa độ, hiệu năng và lưu trạng thái

Không gian bản đồ rộng 520, cao 650 đơn vị. Với mỗi trục, `screen = world × scale + offset` và `world = (screen − offset) / scale`. Tỷ lệ hiển thị bằng tỷ lệ vừa khung nhân với mức zoom từ 1 đến 16. Camera xác định điểm bản đồ dưới trung điểm hai ngón ở mẫu trước và thay đổi độ dịch để điểm đó đi theo trung điểm mới. Các trục bị giới hạn ở biên bản đồ.

Khi chạm, View đổi ngược tọa độ pixel về tọa độ bản đồ rồi kiểm tra biên từng phòng. Hàm vẽ và hàm hit-test dùng chung hình học, kể cả độ rộng khác nhau giữa các phòng. Khe tường và lối đi không chọn phòng. Cử chỉ đã kéo quá ngưỡng hoặc có nhiều con trỏ không kích hoạt chọn ở lần nhấc tay cuối.

Khi xoay màn hình, Activity mới dùng lại bản khắc, mặt bằng và ảnh đệm đã cấp phát. Khi Android tạo lại tiến trình, ứng dụng dựng lại lớp vẽ từ dữ liệu phòng và trạng thái đã lưu. Nền giấy và kiến trúc dùng chung bản ghi vector và ảnh nền 1040 × 1300. Khi trạng thái phòng và nếp gấp ổn định, lớp vẽ có thể dùng lại một ảnh mặt bằng 1560 × 1950 cho nhiều khung hình liên tiếp. Ảnh này gồm màu phòng, ký hiệu, số phòng và nội thất theo mức zoom. Thay đổi phòng chọn, bộ lọc, ca học, nếp gấp hoặc mức chi tiết sẽ cập nhật ảnh khi cần. Dấu chân và nhãn phòng được vẽ riêng nên vẫn chuyển động khi kéo bản đồ. Ở mức phóng lớn, lớp vẽ lấy lại chi tiết từ vector khi dừng kéo. Trong lúc mở từng khu hoặc đổi màu theo ca, Canvas vẽ trực tiếp các phòng trong vùng nhìn thấy. Khi bìa đóng hẳn, Canvas chỉ vẽ bìa.

Lớp vẽ tái sử dụng `Paint`, `Path`, vùng cắt và dữ liệu hình học. Khi Mrs Norris tuần tra trong vùng nhìn thấy, bản đồ cập nhật mỗi 80 ms. Chọn phòng, gấp bản đồ hoặc chuyển cửa sổ sẽ dừng tuần tra. Các hoạt ảnh chỉ đường và đổi màu theo ca chạy trong thời gian giới hạn.

`LinkedHashSet` giữ mã phòng đã chọn theo thứ tự và chống trùng. Mỗi lịch đã đặt được lưu trong `SharedPreferences` với khóa gồm mã phòng và khung giờ. Khi xoay máy, Bundle lưu lựa chọn, tìm kiếm, bộ lọc, giờ học, trạng thái gấp/mở và Bottom Sheet, vị trí cuộn của danh sách, mức zoom, tâm nhìn và hộp thoại đang mở, kể cả bảng chọn giờ học. Danh sách phòng đã chọn tái sử dụng hàng khi cuộn. Ở màn hình dọc, danh sách mở rộng dùng tối đa một nửa phần chiều cao dành cho bản đồ và danh sách. Khi chiều ngang hẹp, năm công cụ bản đồ chuyển sang dạng biểu tượng để vẫn thao tác được. Khi xoay máy giữa lúc định vị, bản đồ mở ở phòng đích. Chế độ ngang chuyển bảng điều khiển sang trái để nhường không gian cho bản đồ.

## Kiểm thử và minh họa

```powershell
.\gradlew.bat :app:installDebug :app:installDebugAndroidTest :app:lintDebug
& "$env:ANDROID_HOME/platform-tools/adb.exe" shell am instrument -w vn.hogwarts.atlas.test/vn.hogwarts.atlas.AtlasChecks
```

Bộ kiểm thử dùng kho đặt phòng riêng, gửi cử chỉ thật qua Android Instrumentation và kiểm tra kết quả qua giao diện cùng trạng thái ứng dụng. Kết quả thành công in ra `PASS`.

[Xem video thao tác trên Pixel 8](docs/demo.mp4) · [Xem toàn cảnh](docs/ban-do.png) · [Bìa gấp](docs/bia-gap.png) · [Lịch phòng](docs/lich-phong.png)

<details>
<summary>Thông tin tranh minh họa</summary>

[Tranh khắc Hogwarts](app/src/main/res/drawable-nodpi/hogwarts_etching.webp) dùng công cụ imagegen tích hợp. Prompt tạo hình:

> Hogwarts as an antique ink engraving for the Marauder’s Map. A wide panoramic skyline, spires, viaduct, boathouse, fir trees and lake, entirely in oxblood-brown pen hatching on transparent ground. Silhouette fills a horizontal strip 3:1. Fine irregular engraved architectural linework. Flat book illustration. No letters, frame or gradients.


</details>


## Nhật ký sử dụng AI Agent

- Codex đã chỉnh đầu trang trong AtlasActivity, nét khắc và hiệu ứng mở giấy trong AtlasPainter và CampusMap. Sau khi đối chiếu đề tài 5, Codex đổi màn hình khởi động từ bìa gấp sang mặt bằng mở đủ 168 phòng để người dùng có thể chọn phòng ngay.
- Codex cập nhật AtlasChecks để kiểm tra trạng thái ban đầu mới, sau đó thử gấp bìa và mở từng khu.

- Codex dựng bản phác theo tỷ lệ màn hình Pixel 8, sửa hình học trong Campus và AtlasPainter, dùng chung tọa độ trụ và chiếu nghỉ cho đường đi và cầu thang xoay. AtlasChecks có thêm lượt tìm TV-103, đổi ca, đặt phòng, xoay máy, hủy đặt rồi trở về toàn cảnh. Lượt kiểm tra thao tác dùng kho đặt phòng riêng.
- Codex chỉnh hệ thống ký hiệu điều khiển và bản khắc đầu bản đồ, phân cấp kết quả tìm kiếm thành mã/tên và khu/trạng thái. Hai kiểm tra trong AtlasChecks xác minh bật/tắt lọc nhanh phòng trống.

- Codex cùng ImageGen dựng bộ tranh sáu khu. Campus xác định vị trí phòng và tuyến đi, AtlasPainter vẽ phòng theo cùng hình học. AtlasChecks kiểm tra tâm, mép và khe tường của từng phòng bằng dữ liệu mới.

- Theo phản hồi về độ rối ở toàn cảnh, Codex gỡ bộ tranh phụ của sáu khu, khôi phục mặt bằng trước đó và chỉnh màu giấy, màu trạng thái phòng, chữ tiêu đề và tên khu.

- Codex giảm còn 150 phòng theo thang điểm Canvas, nới mặt bằng sáu khu và cập nhật kiểm thử số phòng, biên ô và thao tác chọn.
- Codex nới các dãy phòng ở mức toàn cảnh, căn lại cửa và lối vào theo mặt bằng mới, rồi kiểm tra điểm chạm ở bốn góc của cả 150 phòng.
- Codex chuyển Thư viện sang góc đông nam, chia lại 26 phòng thành bốn dãy quanh phòng đọc, cập nhật lối vào và kiểm tra toàn bộ 150 phòng hiển thị ở mức toàn cảnh.
