# Bản đồ Đạo Tặc · Hogwarts Atlas

## Video demo và mã nguồn

**[▶ Xem video demo trên YouTube](https://www.youtube.com/watch?v=_Y49Iexsll8)** (4 phút 11 giây) · **[Xem mã nguồn trên GitHub](https://github.com/thanhhuy0217/HogwartsAtlas)**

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

[Xem toàn cảnh](docs/ban-do.png) · [Bìa gấp](docs/bia-gap.png) · [Lịch phòng](docs/lich-phong.png)

<details>
<summary>Thông tin tranh minh họa</summary>

[Tranh khắc Hogwarts](app/src/main/res/drawable-nodpi/hogwarts_etching.webp) dùng công cụ imagegen tích hợp. Prompt tạo hình:

> Hogwarts as an antique ink engraving for the Marauder’s Map. A wide panoramic skyline, spires, viaduct, boathouse, fir trees and lake, entirely in oxblood-brown pen hatching on transparent ground. Silhouette fills a horizontal strip 3:1. Fine irregular engraved architectural linework. Flat book illustration. No letters, frame or gradients.


</details>


## Nhật ký sử dụng AI Agent

**OpenAI Codex** hỗ trợ phân tích yêu cầu, viết và chỉnh sửa mã Java, xây dựng kiểm thử Android. **ImageGen** hỗ trợ tạo tranh minh họa Hogwarts ở hạng mục mỹ thuật.

*Các prompt dưới đây được biên soạn lại từ yêu cầu và phản hồi trong quá trình phát triển.*

| Nhiệm vụ giao cho AI | Prompt giao cho AI | Mã nguồn hoặc tài nguyên AI hỗ trợ | Hạn chế phát hiện hoặc trường hợp cần kiểm tra | Cách sinh viên đánh giá và điều chỉnh |
| --- | --- | --- | --- | --- |
| **Thiết kế màn hình mở đầu** | Mở ứng dụng là phải thấy ngay các khu và chọn được phòng. Hãy giữ hiệu ứng gấp bìa như một thao tác người dùng có thể tự khám phá. | Codex chỉnh `AtlasActivity` và `CampusMap` để hiển thị mặt bằng sáu khu ngay khi mở ứng dụng. | Bản đầu mở ở bìa Bản đồ Đạo Tặc. Người dùng phải mở bìa mới thấy phòng học. | Đối chiếu với đề tài sơ đồ phòng học, chọn toàn cảnh làm màn hình đầu tiên. Giữ thao tác gấp bìa, mở Thư viện và Hầm Độc dược để người dùng tự khám phá. |
| **Mở Hầm Độc dược từ kết quả tìm kiếm** | Tìm `DD-103` khi cửa hầm đang đóng. Chọn kết quả phải mở đúng khu và đưa phòng vào tầm nhìn, kể cả khi Thư viện đã mở. | `CampusMap` xử lý trạng thái gấp của từng khu và thao tác định vị phòng. | Phòng dưới hầm chưa thể chọn từ mặt bằng khi khu này còn đóng. | Thử chạm vị trí phòng khi hầm đóng, sau đó tìm `DD-103`. Đối chiếu mã phòng đang chọn và trạng thái mở của khu hầm. |
| **Thử phong cách minh họa Hogwarts** | Làm sao để nhìn thoáng qua đã nhận ra Hogwarts, mà trên màn hình nhỏ vẫn đọc được mã phòng? Thử dùng dáng cầu thang, gian đọc và nét mực để phân biệt các khu. | ImageGen tạo tranh thử cho các khu. Codex chỉnh màu giấy, màu phòng và chữ trong `AtlasPainter`. | Khi thu về toàn cảnh trên điện thoại, tranh riêng của sáu khu khiến tên khu và ô phòng khó đọc. | Yêu cầu bỏ bộ tranh phụ, giữ tranh khắc ở đầu bản đồ. Dùng gian đọc ở Thư viện và cầu thang xoắn ở Tháp Thiên văn làm dấu hiệu nhận diện ngay trên mặt bằng. |
| **Bố trí 150 phòng trên một Canvas** | Giữ đủ 150 phòng trên cùng một Canvas. Tận dụng khoảng trống bên phải để nới các dãy ở Thư viện, rồi thử chọn ô ngoài cùng khi bản đồ vẫn ở mức toàn cảnh. | Codex chỉnh tọa độ trong `Campus` và dùng chung biên phòng cho phần vẽ và phần nhận diện điểm chạm. | Bản thử có 168 phòng. Khi giảm còn 150, các ô ở rìa Thư viện vẫn khó bấm ở mức thu phóng mặc định. | Giữ đủ 150 phòng, tận dụng khoảng trống phía đông nam để xếp 26 phòng Thư viện thành bốn dãy. Ca thử chạm sát mép ô `TL-126` ngay ở toàn cảnh, rồi chạm lần nữa để bỏ chọn. |
| **Phóng hai ngón, kéo và chọn phòng** | Khi tôi tách hai ngón quanh một phòng, hãy giữ phòng đó giữa hai ngón. Sau khi kéo ngang, thử chạm hai phía của đường tường để kiểm tra ranh giới chọn. | Codex viết phần biến đổi tọa độ trong `MapCamera` và xử lý cử chỉ trong `CampusMap`. | Điểm chạm sát tường sau khi kéo và phóng là trường hợp dễ chọn nhầm ô liền kề. | Dùng ca thử phóng vào Hầm Độc dược, kéo sang bên rồi chạm mép trong phòng `DD-103`. Chạm mép chọn đúng phòng, chạm khe tường giữ nguyên lựa chọn, chạm lại vào phòng thì bỏ chọn. |
| **Giới hạn vùng kéo và mức phóng** | Phóng hết mức rồi kéo bản đồ về một góc. Người dùng phải còn thấy mặt bằng và có thể thu về toàn cảnh. | `MapCamera` giới hạn tỷ lệ phóng và độ dịch chuyển theo kích thước khung nhìn. | Một đoạn kéo dài ở mức phóng cực đại có thể đưa vùng cần xem ra ngoài màn hình. | Ca thử yêu cầu mức phóng vượt giới hạn, kéo về hai biên rồi thu nhỏ. Đối chiếu mức phóng cực đại, phần bản đồ còn thấy và tỷ lệ mặc định sau khi thu. |
| **Thu gọn bảng chú thích** | Thu gọn bảng chú thích trên màn hình dọc. Khi mở bảng, tôi vẫn cần đọc được từng ký hiệu và chạm được các phòng bên cạnh. | Codex sửa bố cục bảng chú thích trong `AtlasActivity`. | Màn hình dọc còn nhiều khoảng trống trên dưới, trong khi bảng chú thích chiếm diện tích cần để xem phòng. | Yêu cầu thu gọn bảng. Đối chiếu chiều cao bản đồ trước và sau khi mở chú thích, đồng thời thử chọn `TV-103` ở phần bản đồ còn nhìn thấy. |
| **Giữ thanh công cụ trong tầm bấm** | Mở rộng danh sách phòng rồi xoay ngang. Hãy bố trí sao cho năm nút điều khiển vẫn bấm được và người dùng còn nhìn thấy bản đồ. | `AtlasActivity` điều chỉnh thanh công cụ theo chiều rộng và giới hạn chiều cao của danh sách ở màn hình dọc. | Khi không gian hẹp, nút ở cuối thanh dễ bị cắt hoặc bảng danh sách có thể chiếm hết vùng bản đồ. | Kiểm tra toàn bộ kích thước của từng nút ở hai chiều màn hình. Ở chiều dọc, đối chiếu chiều cao danh sách mở rộng với phần còn lại dành cho bản đồ. |
| **Tối ưu thao tác kéo khi phóng lớn** | Xem lại phần nào đang được vẽ lại mỗi lần kéo ở mức phóng lớn. Tối ưu phần mặt bằng tĩnh và kiểm tra màu phòng ngay sau khi đổi lựa chọn. | Codex chỉnh `AtlasPainter` để dùng lại ảnh mặt bằng khi kéo và vẽ chi tiết khi dừng. | Ảnh đệm có thể giữ màu phòng cũ sau khi đổi lựa chọn hoặc bộ lọc. | Kiểm tra trực tiếp màu của cùng một ô khi chọn phòng, khi phòng nằm ngoài kết quả lọc và sau khi bỏ chọn. Đối chiếu màu hiển thị với trạng thái trong dữ liệu. |
| **Tìm phòng và đặt lại góc nhìn** | Cho phép gõ `doc duoc` để tìm Hầm Độc dược. Khi bấm về toàn cảnh, hãy giữ điều kiện tìm kiếm để tôi thấy các phòng phù hợp nằm ở đâu trong khuôn viên. | Codex kết nối tìm kiếm, bộ lọc và bộ đếm với dữ liệu trong `Campus` và `AtlasState`. | Tên khu có dấu cần tìm được bằng truy vấn không dấu. Thao tác về toàn cảnh cũng cần giữ điều kiện lọc đang dùng. | Tìm `doc duoc` và đối chiếu 24 kết quả ở Hầm Độc dược. Lọc riêng Thư viện rồi đặt lại góc nhìn, kiểm tra bản đồ về toàn cảnh và bộ đếm vẫn là 26 phòng. |
| **Xử lý bộ lọc không có kết quả** | Nếu trong ca này chưa có phòng Thư viện nào được đặt, hãy cho người dùng biết vì sao danh sách trống và cho phép xóa bộ lọc tại chỗ. | `AtlasState` kết hợp loại phòng với trạng thái theo ca. `AtlasActivity` cập nhật bộ đếm và thông báo. | Hai điều kiện hợp lệ khi dùng riêng vẫn có thể cho tổng số kết quả bằng 0 khi dùng cùng nhau. | Áp dụng **Thư viện** và **Đã đặt** trên dữ liệu mẫu của ca thử. Kiểm tra kết quả bằng 0, rồi dùng **Xóa lọc** để trở về toàn bộ phòng. |
| **Đặt và hủy phòng theo ca** | Tôi đang lọc phòng trống và vừa đặt một phòng. Hãy giữ bộ lọc, cập nhật số phòng còn trống trong đúng ca đó, rồi thử hủy lịch để kiểm tra chiều ngược lại. | Codex sửa luồng xác nhận trong `AtlasDialogs` và `AtlasActivity`. `AtlasState` lưu lịch theo cặp mã phòng và ca học. | Ở bản trước, xác nhận đặt phòng có thể làm mất bộ lọc **Trống**. | Yêu cầu giữ bộ lọc sau khi xác nhận. Ca thử đặt một phòng trống kiểm tra số kết quả giảm đúng một và phòng vẫn nằm trong danh sách đã chọn. Kiểm tra chiều ngược lại bằng cách hủy lịch khi đang lọc **Đã đặt**. |
| **Lưu lịch qua lần mở ứng dụng sau** | Đặt ca đầu của `DD-103`, đóng ứng dụng rồi mở lại. Trong **Lịch của tôi** phải tìm được đúng phòng, đúng ca và hủy được lịch vừa đặt. | `AtlasState` lưu mã phòng và ca trong `SharedPreferences`. `AtlasDialogs` đọc dữ liệu này khi mở lịch cá nhân. | Lịch hiển thị đúng ngay sau khi đặt vẫn có thể mất khi màn hình chính được tạo lại. | Ca thử đóng và mở lại màn hình chính, kiểm tra `DD-103` còn ở trạng thái **Đã đặt**, sau đó hủy qua **Lịch của tôi** và đối chiếu ca đầu trở về **Trống**. |
| **Đồng bộ bản đồ với Bottom Sheet** | Chọn hai phòng trên bản đồ, bỏ một phòng từ Bottom Sheet rồi định vị phòng còn lại. Lặp lại sau khi cuộn một danh sách dài để kiểm tra nút xóa tác động đúng mã phòng. | Codex dùng tập mã phòng trong `AtlasState` cho cả hai nơi và bổ sung `SelectedRoomsList` để tái sử dụng hàng khi cuộn. | Sau khi cuộn, một hàng có thể hiển thị mã phòng khác. Nút xóa phải tác động đúng phòng đang hiện trên hàng đó. | Chọn hai phòng, xóa một phòng từ bảng rồi định vị phòng còn lại trên bản đồ. Với danh sách 150 mục, cuộn xuống cuối và xóa một mục, đối chiếu đúng mã bị xóa, còn 149 mục và vị trí cuộn vẫn ở gần cuối. |
| **Hủy định vị khi bỏ chọn phòng** | Bấm định vị một phòng rồi xóa ngay phòng ấy khỏi danh sách. Bản đồ phải dừng di chuyển đến phòng vừa bỏ. | `CampusMap` xử lý chuyển động định vị khi phòng đích bị bỏ chọn. | Chuyển động đã lên lịch có thể tiếp tục sau khi mã phòng đã bị xóa khỏi danh sách. | Bắt đầu định vị, xóa phòng trước khi chuyển động kết thúc rồi chờ. Kiểm tra phòng vẫn được bỏ chọn và bản đồ ở mức toàn cảnh. |
| **Giữ trạng thái khi xoay màn hình** | Thử xoay máy ngay lúc bản đồ đang đưa tôi đến một phòng. Khi bố cục ngang xuất hiện, phòng đích phải còn trong tầm nhìn và tôi có thể tiếp tục với danh sách đang mở. | Codex chỉnh `AtlasActivity` và `CampusMap` để khôi phục bảng đang mở và phòng đích khi đổi chiều. | Xoay máy ngay lúc bản đồ đang di chuyển đến phòng đích có thể cho kết quả khác với xoay khi bản đồ đã dừng. | Thử xoay ngay sau khi bấm định vị và kiểm tra tâm phòng đích còn trong khung nhìn. Thử riêng khi Bottom Sheet đang mở để đối chiếu mã phòng đã chọn và trạng thái của bảng ở chiều ngang. |
| **Giữ vị trí cuộn khi đổi ca** | Khi đang đọc một phòng ở giữa danh sách, tôi muốn đổi ca rồi tiếp tục đọc ngay tại dòng đó. Hãy giữ cả phần dòng đang lộ ở mép trên. | `AtlasActivity` lưu và khôi phục hàng đầu tiên đang hiển thị cùng khoảng lệch cuộn. | Chỉ nhớ số thứ tự hàng sẽ làm nội dung nhảy nếu người dùng đang xem dở một hàng. | Đặt hàng đầu lệch khỏi mép trên, đổi ca rồi xoay máy. So sánh chỉ số hàng và khoảng lệch theo pixel trước và sau từng thao tác. |

Các ca kiểm thử tọa độ, cử chỉ và luồng đặt phòng được cài đặt trong [AtlasChecks.java](app/src/androidTest/java/vn/hogwarts/atlas/AtlasChecks.java).
