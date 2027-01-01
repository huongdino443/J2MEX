package org.recompile.freej2me.lite;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Translations for J2MEX-owned interface text; MIDlet-provided content is not translated. */
public final class AppLocalization {
    private static final Map<String, String> ENGLISH = new HashMap<>();

    static {
        add("Trang chủ", "Home");
        add("Bộ sưu tập", "Collections");
        add("Thêm", "Add");
        add("Tìm kiếm", "Search");
        add("Khác", "More");
        add("Tác vụ", "Tasks");
        add("Không có tác vụ đang chạy", "No active tasks");
        add("Đang khởi động", "Starting");
        add("Đang hiển thị", "On screen");
        add("Đang chạy nền", "Running in background");
        add("Chưa có game đang chạy", "No games are running");
        add("Ảnh xem trước không khả dụng", "Preview unavailable");
        add("Về trang chủ J2MEX", "Return to J2MEX home");
        add("Icon game", "Game icon");
        add("Các game đang chạy sẽ xuất hiện tại đây.",
                "Running games will appear here.");
        add("Chạm vào một game để quay lại. Game ở nền vẫn giữ phiên chạy.",
                "Tap a game to return. Background games keep running.");
        add("Dừng lại", "Stop");
        add("Dừng", "Stop");
        add("Dừng game", "Stop game");
        add("Dừng game này?", "Stop this game?");
        add("Game đang khởi động.", "The game is starting.");
        add("Game này không còn chạy. Hãy mở lại từ thư viện.",
                "This game is no longer running. Reopen it from your library.");
        add("Đang chạy tối đa 5 game. Hãy đóng một phiên trước khi mở game khác.",
                "At most five games can run at once. Close a session before opening another.");
        add("Phiên game không còn hoạt động.", "This game session is no longer active.");
        add("Phiên game đã dừng; J2MEX không tự khởi động lại game.",
                "The game session has ended; J2MEX will not restart it automatically.");
        add("Game này đã chạy trong phiên khác.",
                "This game is already running in another session.");
        add("Phiên game sẽ bị đóng và kết nối hiện tại sẽ kết thúc.",
                "This game session will close and its current connections will end.");
        add("Không thể tạo phiên game mới.", "Could not create a new game session.");
        add("Không thể lưu phiên game.", "Could not save the game session.");
        add("Tùy chọn", "Options");
        add("Rung", "Vibration");
        add("Cho phép game yêu cầu rung.", "Allow games to request vibration.");
        add("Thêm game", "Add games");
        add("Tìm ứng dụng...", "Search games...");
        add("Xóa nội dung tìm kiếm", "Clear search");
        add("Tạo bộ sưu tập", "Create collection");
        add("Sắp xếp game", "Sort games");
        add("Chạy game", "Launch game");
        add("Khởi chạy", "Launch");
        add("Đổi tên", "Rename");
        add("Đổi tên game", "Rename game");
        add("Tên game", "Game name");
        add("Nhập tên game", "Enter a game name");
        add("Đã đổi tên thành công", "Name changed successfully");
        add("Đã khôi phục về mặc định", "Default name restored");
        add("Không thể khôi phục tên game.", "Couldn't restore the game name.");
        add("Không thể đổi tên game.", "Couldn't rename the game.");
        add("Tên hiển thị", "Display name");
        add("Tên trong JAR", "Name in JAR");
        add("Nhà sản xuất", "Vendor");
        add("Phiên bản", "Version");
        add("Ghi chú", "Description");
        add("Trang thông tin", "Information URL");
        add("Tác giả", "Author");
        add("Bản quyền", "Copyright");
        add("MIDlet", "MIDlet");
        add("Nền tảng MIDP", "MIDP profile");
        add("Cấu hình Java", "Java configuration");
        add("Quản lý Mạng", "Network");
        add("Cấu hình kết nối", "Connection profile");
        add("Cấu hình mới", "New profile");
        add("Cấu hình proxy", "Proxy configuration");
        add("Cấu hình mạng", "Network profile");
        add("Tên cấu hình mạng", "Network profile name");
        add("Loại giao thức", "Protocol");
        add("IP / Tên miền (Host)", "IP address / Host");
        add("Cổng kết nối (Port)", "Port");
        add("Tài khoản (Tùy chọn)", "Username (optional)");
        add("Mật khẩu (Tùy chọn)", "Password (optional)");
        add("VD: 192.168.1.1 hoặc domain.com",
                "E.g. 192.168.1.1 or domain.com");
        add("1080 hoặc 8080", "1080 or 8080");
        add("Bỏ trống nếu không yêu cầu", "Leave blank if not required");
        add("Bỏ trống nếu không có mật khẩu", "Leave blank if no password is required");
        add("Kết nối trực tiếp, không qua proxy", "Connect directly without a proxy");
        add("Sửa cấu hình mạng", "Edit network profile");
        add("Xóa cấu hình mạng", "Delete network profile");
        add("Xóa cấu hình mạng?", "Delete network profile?");
        add("” sẽ bị xóa. Game đã gán cấu hình này sẽ dùng Mặc định ở lần mở tiếp theo.",
                "” will be deleted. Games assigned to it will use Default next time they launch.");
        add("Port phải là số từ 1 đến 65535.", "Port must be a number from 1 to 65535.");
        add("Port phải từ 1 đến 65535.", "Port must be from 1 to 65535.");
        add("Nhập địa chỉ IP hoặc Host.", "Enter an IP address or host.");
        add("Địa chỉ Host không được chứa khoảng trắng.",
                "A host address cannot contain spaces.");
        add("Nhập cả tài khoản và mật khẩu, hoặc để trống cả hai.",
                "Enter both username and password, or leave both blank.");
        add("Nhập tên cấu hình mạng.", "Enter a network profile name.");
        add("Tên cấu hình mạng đã được sử dụng.", "That network profile name is already in use.");
        add("Đã lưu cấu hình mạng.", "Network profile saved.");
        add("Hồ sơ proxy đã lưu không hợp lệ.", "A saved proxy profile is invalid.");
        add("Không tìm thấy cấu hình mạng cần sửa.", "The network profile to edit was not found.");
        add("Không tìm thấy cấu hình mạng cần xóa.", "The network profile to delete was not found.");
        add("Không tìm thấy cấu hình mạng đã chọn.",
                "The selected network profile could not be found.");
        add("Không thể đọc danh sách cấu hình mạng.", "Couldn't read network profiles.");
        add("Không thể tạo thư mục cấu hình mạng.", "Couldn't create the network profile folder.");
        add("Không thể lưu cấu hình mạng.", "Couldn't save the network profile.");
        add("HTTP CONNECT", "HTTP CONNECT");
        add("Quyền truy cập", "Required permissions");
        add("Quyền tùy chọn", "Optional permissions");
        add("Địa chỉ JAR", "JAR URL");
        add("Tên tệp gốc", "Original file name");
        add("Kích thước tệp", "File size");
        add("Kích thước khai báo", "Declared JAR size");
        add("Không thể đọc thông tin", "Couldn't read information");
        add("Không đọc được metadata trong tệp JAR.",
                "Couldn't read metadata from the JAR file.");
        add("Thiết lập", "Settings");
        add("Gỡ khỏi bộ sưu tập", "Remove from collection");
        add("Chỉnh sửa ", "Edit ");
        add("Thu gọn bộ sưu tập", "Collapse collection");
        add("Mở bộ sưu tập", "Open collection");
        add("Chưa có mục nào trong bộ sưu tập này.", "This collection has no items yet.");
        add("Chưa có game trong bộ sưu tập này.", "This collection has no games yet.");
        add("Tạo bộ sưu tập để sắp xếp các game của bạn.",
                "Create collections to organize your games.");
        add("Tạo bộ sưu tập mới", "Create a new collection");
        add("Đã tạo bộ sưu tập.", "Collection created.");
        add("Đã tạo bộ sưu tập và thêm game.", "Collection created and game added.");
        add("Đổi tên bộ sưu tập", "Rename collection");
        add("Tên bộ sưu tập", "Collection name");
        add("Nhập tên bộ sưu tập", "Enter a collection name");
        add("Tên bộ sưu tập đã tồn tại", "A collection with this name already exists");
        add("Xác nhận", "Confirm");
        add("Hủy", "Cancel");
        add("Xóa", "Delete");
        add("Xóa bộ sưu tập?", "Delete collection?");
        add("” sẽ bị xóa. Các game trong thư viện vẫn được giữ nguyên.",
                "” will be deleted. The games will remain in your library.");
        add("Thêm game", "Add games");
        add("Chưa có game trong thư viện.", "There are no games in the library yet.");
        add("Mới thêm trước", "Recently added");
        add("Tên A–Z", "Name A–Z");
        add("Tên Z–A", "Name Z–A");
        add("Hiển thị dạng danh sách", "Show list view");
        add("Hiển thị dạng lưới", "Show grid view");
        add("Không rõ nhà cung cấp", "Unknown vendor");
        add("Tìm ứng dụng", "Search games");
        add("Không tìm thấy ứng dụng", "No games found");
        add("Thư viện đang trống", "Your library is empty");
        add("Không có game phù hợp", "No matching games");
        add("Nhập tên game để tìm kiếm.", "Enter a game name to search.");
        add("Thử một tên khác hoặc xoá nội dung tìm kiếm.",
                "Try another name or clear your search.");
        add("Thêm game từ nhiều tệp cùng lúc.", "Add games from multiple files at once.");
        add("Chưa có game nào trong danh sách này.", "There are no games in this list yet.");
        add("Đã thêm vào bộ sưu tập", "Added to collection");
        add("Game đã có trong bộ sưu tập này.", "This game is already in the collection.");
        add("Chọn tệp", "Choose files");
        add("Chọn thư mục", "Choose folder");
        add("Chọn MIDlet", "Choose MIDlet");
        add("Đồng bộ dữ liệu", "Sync data");
        add("Tìm game nguồn...", "Search source games...");
        add("Không tìm thấy game nguồn phù hợp.", "No matching source games found.");
        add("Chưa có game nào có dữ liệu để đồng bộ.",
                "No games with saved data are available to sync.");
        add("Dữ liệu cần kiểm tra", "Data needs review");
        add("Tệp", "Files");
        add("Thay thế dữ liệu game?", "Replace game data?");
        add("Đã đồng bộ dữ liệu game.", "Game data synced.");
        add("Game nguồn chưa có dữ liệu để đồng bộ.",
                "The source game has no saved data to sync.");
        add("Game đang chạy không thể nhận dữ liệu đồng bộ.",
                "A running game cannot receive synced data.");
        add("Game đang chạy không thể làm nguồn đồng bộ.",
                "A running game cannot be used as a sync source.");
        add("Không thể đồng bộ dữ liệu game.", "Couldn't sync game data.");
        add("Game nguồn", "Source game");
        add("Game đích", "Destination game");
        add("Mở thư mục", "Open folder");
        add("Đường dẫn hiện tại, chạm để lên thư mục cha",
                "Current path. Tap to go to the parent folder.");
        add("Chọn tất cả", "Select all");
        add("Mới", "Newest");
        add("Sắp xếp mới nhất trước. Chạm để sắp xếp A–Z.",
                "Newest first. Tap to sort by name A–Z.");
        add("Sắp xếp A–Z. Chạm để sắp xếp mới nhất trước.",
                "Sorted by name A–Z. Tap to sort newest first.");
        add("Tìm tệp", "Search files");
        add("Đóng tìm kiếm", "Close search");
        add("Tìm tệp...", "Search files...");
        add("Trở về", "Back");
        add("Đang đọc thư mục...", "Loading folder...");
        add("Không thể đọc thư mục này. Hãy cấp quyền truy cập bộ nhớ trong Cài đặt.",
                "Can't read this folder. Allow storage access in Settings.");
        add("Không thể liệt kê nội dung thư mục này.", "Can't list this folder's contents.");
        add("Không thể đọc thư mục này. Hãy kiểm tra quyền truy cập bộ nhớ.",
                "Can't read this folder. Check storage permissions.");
        add("Thư mục này chưa có thư mục con.", "This folder has no subfolders.");
        add("Thư mục này chưa có thư mục con hoặc tệp JAR, ZIP.",
                "This folder has no subfolders or JAR/ZIP files.");
        add("Không tìm thấy tệp khớp với nội dung tìm kiếm.",
                "No files match your search.");
        add("Chọn thư mục để quét", "Select a folder to scan");
        add("Chọn thư mục này", "Select this folder");
        add("Lưu trữ", "Storage");
        add("Chọn một thư mục để lưu trữ", "Choose a folder for storage");
        add("Dùng thư mục này", "Use this folder");
        add("Thư mục làm việc", "Working folder");
        add("Đã đổi thư mục lưu game.", "Game storage folder changed.");
        add("Đã gỡ game khỏi thư viện; dữ liệu lưu vẫn được giữ lại.",
                "Game removed from the library; saved data was kept.");
        add("Đặt lại dữ liệu", "Reset data");
        add("Đặt lại dữ liệu game?", "Reset game data?");
        add("Đã đặt lại dữ liệu game.", "Game data reset.");
        add("Đã gỡ game và xóa toàn bộ thư mục dữ liệu.",
                "Game removed and its entire data folder deleted.");
        add("Không thể gỡ cài đặt game.", "Could not uninstall the game.");
        add("Không xóa được JAR đã nhập.", "Could not delete the imported JAR.");
        add("Không thể xóa toàn bộ thư mục game.", "Could not delete the entire game folder.");
        add("Không thể xác minh game cần gỡ.", "Could not verify the game to uninstall.");
        add("Không tìm thấy game để gỡ cài đặt.", "Could not find the game to uninstall.");
        add("Không thể xóa bản bộ sưu tập cũ khỏi thư mục làm việc.",
                "Could not remove the old collection file from the working folder.");
        add("Không thể đặt lại dữ liệu game.", "Could not reset game data.");
        add("Không tìm thấy game để đặt lại dữ liệu.",
                "Could not find the game to reset.");
        add("Thư mục game không hợp lệ.", "Invalid game folder.");
        add("Thư mục dữ liệu game không hợp lệ.", "Invalid game data folder.");
        add("Không thể xóa dữ liệu game.", "Could not delete game data.");
        add("Không thể đọc dữ liệu game.", "Could not read game data.");
        add("Không thể kiểm tra dữ liệu game.", "Could not inspect game data.");
        add("Thư mục hiện tại còn game hoặc dữ liệu lưu. Không thể đổi vị trí mà không di chuyển dữ liệu.",
                "The current folder contains games or saves. Its location cannot be changed without moving that data.");
        add("Thư mục đã được dùng bởi một định dạng J2MEX khác.",
                "This folder uses a different J2MEX storage format.");
        add("Hãy chọn một thư mục con trong bộ nhớ dùng chung.",
                "Choose a folder inside shared storage.");
        add("Không thể dùng thư mục Android làm nơi lưu game.",
                "Android system folders cannot be used for game storage.");
        add("Thư mục đã chọn không tồn tại.", "The selected folder does not exist.");
        add("Không thể ghi vào thư mục đã chọn.", "The selected folder is not writable.");
        add("Thư mục lưu game không đọc/ghi được.",
                "The game storage folder is not readable or writable.");
        add("Không tìm thấy thư mục lưu game đã chọn.",
                "The selected game storage folder could not be found.");
        add("Không thể tạo thư mục lưu game.", "Could not create the game storage folder.");
        add("Không thể đổi thư mục lưu game.", "Could not change the game storage folder.");
        add("Không thể đọc thư mục thư viện game.",
                "Could not read the game library folder.");
        add("Không thể lưu trạng thái cài đặt game.",
                "Could not save the game's setup state.");
        add("Quay lại trang trước", "Go back");
        add("Trở về thư mục cha", "Go to the parent folder");
        add("Chưa chọn tệp nào", "No files selected");
        add("Hủy chọn và quay lại", "Clear selection and go back");
        add("Bỏ chọn tất cả tệp đang hiển thị", "Deselect all visible files");
        add("Chọn tất cả tệp đang hiển thị", "Select all visible files");
        add("Thiết lập game", "Game settings");
        add("Bắt đầu", "Start");
        add("Lưu", "Save");
        add("Hiển thị", "Display");
        add("Kết xuất", "Rendering");
        add("Chừa chỗ cho gamepad", "Reserve space for gamepad");
        add("Canvas neo phía trên và không chồng lên gamepad",
                "Keep the canvas above the gamepad.");
        add("Kéo giãn toàn màn hình", "Stretch to full screen");
        add("Kéo Canvas tràn màn hình, bỏ qua vùng camera và thanh điều hướng; giữ thanh trạng thái theo cài đặt.",
                "Stretch the canvas across the screen behind the camera cutout and navigation bar; keep the status bar according to its setting.");
        add("Đường bao", "Canvas border");
        add("Vị trí Canvas", "Canvas position");
        add("Tỷ lệ Canvas", "Canvas scale");
        add("Độ phân giải tăng cường", "Enhanced resolution");
        add("Đồ hoạ 2D nâng cao", "Advanced 2D graphics");
        add("Song tuyến tính", "Bilinear");
        add("MMPX", "MMPX");
        add("xBR Lv3", "xBR Lv3");
        add("Mặc định", "Default");
        add("Tự động", "Auto");
        add("Font chữ bitmap", "Bitmap font");
        add("Bộ lọc", "Filter");
        add("Không", "Off");
        add("Không dùng", "None");
        add("CRT Grid", "CRT Grid");
        add("LCD", "LCD");
        add("Điều khiển", "Controls");
        add("Chế độ cảm ứng", "Touch mode");
        add("Bật để game nhận và nhận diện sự kiện chạm; không điều khiển việc hiện gamepad ảo.",
                "Lets the game detect touch input; it does not control the virtual gamepad.");
        add("Hiển thị gamepad ảo", "Show virtual gamepad");
        add("Chỉ điều khiển việc hiện gamepad ảo, độc lập với chế độ cảm ứng của game.",
                "Controls the virtual gamepad independently of the game's touch mode.");
        add("Hồ sơ", "Profiles");
        add("Cấu hình tùy chỉnh", "Custom configuration");
        add("Hồ sơ tùy chỉnh", "Custom profile");
        add("Lưu cấu hình", "Save configuration");
        add("Tùy chọn cấu hình", "Configuration options");
        add("Chọn cấu hình", "Choose configuration");
        add("Xóa hồ sơ", "Delete profile");
        add("Tên cấu hình", "Configuration name");
        add("Cấu hình", "Configuration");
        add("Ghi đè", "Overwrite");
        add("Ghi đè cấu hình", "Overwrite configuration");
        add("Đã ghi đè cấu hình.", "Configuration overwritten.");
        add("Không tìm thấy hồ sơ cần ghi đè.", "Couldn't find the profile to overwrite.");
        add("Sửa hồ sơ", "Edit profile");
        add("Tạo mới", "Create new");
        add("Đổi tên hồ sơ", "Rename profile");
        add("Hãy nhập tên hồ sơ.", "Enter a profile name.");
        add("Tên hồ sơ đã được sử dụng.", "This profile name is already in use.");
        add("Chưa có cấu hình tùy chỉnh nào được lưu.",
                "No custom configurations have been saved yet.");
        add("Không thể đọc danh sách hồ sơ cấu hình.",
                "Couldn't read saved configuration profiles.");
        add("Hồ sơ cấu hình bị lỗi.", "A saved configuration profile is invalid.");
        add("Không thể tạo hồ sơ cấu hình.", "Couldn't create a configuration profile.");
        add("Không thể lưu danh sách hồ sơ cấu hình.",
                "Couldn't save configuration profiles.");
        add("Không tìm thấy hồ sơ cần xóa.", "Couldn't find the profile to delete.");
        add("Không tìm thấy hồ sơ cần đổi tên.", "Couldn't find the profile to rename.");
        add("Không thể đổi tên hồ sơ.", "Couldn't rename the profile.");
        add("Xóa hồ sơ?", "Delete profile?");
        add("Đã lưu cấu hình.", "Configuration saved.");
        add("Đã áp dụng cấu hình.", "Configuration applied.");
        add("Đã xóa hồ sơ.", "Profile deleted.");
        add("Đã đổi tên hồ sơ.", "Profile renamed.");
        add("Bố cục gamepad của hồ sơ không còn; giữ nguyên bố cục hiện tại.",
                "The profile's gamepad layout is unavailable; the current layout was kept.");
        add("Bố cục", "Layout");
        add("Tạo mẫu", "Create layout");
        add("Sửa", "Edit");
        add("Đổi chiều rộng và chiều cao", "Swap width and height");
        add("Chọn preset canvas", "Choose a canvas preset");
        add("Nhập chiều rộng và chiều cao Canvas hợp lệ.",
                "Enter valid canvas width and height values.");
        add("Kích thước Canvas phải từ 64 đến 2048.",
                "Canvas dimensions must be between 64 and 2048.");
        add("Công cụ chỉnh bố cục", "Layout editor tools");
        add("Vuốt sang phải để mở menu nhanh", "Swipe right to open the quick menu");
        add("Bố cục gamepad", "Gamepad layout");
        add("Ánh xạ phím", "Key mapping");
        add("D-pad", "D-pad");
        add("Cần trái ↑", "Left stick ↑");
        add("Cần trái ↓", "Left stick ↓");
        add("Cần trái ←", "Left stick ←");
        add("Cần trái →", "Left stick →");
        add("Cần phải ↑", "Right stick ↑");
        add("Cần phải ↓", "Right stick ↓");
        add("Cần phải ←", "Right stick ←");
        add("Cần phải →", "Right stick →");
        add("Cò trái", "Left trigger");
        add("Cò phải", "Right trigger");
        add("Nhấn phím, nút tay cầm hoặc nghiêng cần cho: ",
                "Press a key, controller button, or move a stick for: ");
        add("Khôi phục ánh xạ cho %s", "Reset mapping for %s");
        add("Bàn phím hoặc tay cầm thật", "Physical keyboard or controller");
        add("Mặc định", "Default");
        add("Tùy chỉnh", "Custom");
        add("Sửa", "Edit");
        add("Chọn một hành động, rồi nhấn phím bàn phím hoặc nút tay cầm cần gán.",
                "Select an action, then press the keyboard key or controller button to assign.");
        add("Chưa chọn hành động.", "No action selected.");
        add("Đang chờ phím cho: ", "Press a key for: ");
        add("Nhấn phím…", "Press a key…");
        add("Đã gán: ", "Assigned: ");
        add("Đã khôi phục ánh xạ mặc định.", "Default key mapping restored.");
        add("Khôi phục ánh xạ?", "Restore mapping?");
        add("Khôi phục các phím mặc định cho %s?", "Restore the default keys for %s?");
        add("Các phím mặc định sau đang được gán cho hành động khác. Nếu tiếp tục, chúng sẽ chuyển sang %s:",
                "These default keys are assigned to other actions. If you continue, they will move to %s:");
        add("• %s — hiện đang gán cho %s", "• %s — currently assigned to %s");
        add("Khôi phục phím mặc định cho %s", "Restore default keys for %s");
        add("Đã khôi phục phím mặc định cho %s.", "Default keys restored for %s.");
        add("Chưa gán", "Not assigned");
        add("Điều hướng", "Navigation");
        add("Phím mềm", "Soft keys");
        add("Bàn phím số", "Keypad");
        add("Lên", "Up");
        add("Xuống", "Down");
        add("Trái", "Left");
        add("Phải", "Right");
        add("Chọn", "Select");
        add("Phím mềm trái", "Left soft key");
        add("Phím mềm phải", "Right soft key");
        add("Gọi", "Send");
        add("Kết thúc", "End");
        add("Đặt lại", "Reset");
        add("Lưu", "Save");
        add("Hủy", "Cancel");
        add("Chưa có mẫu tùy chỉnh để xóa.", "There are no custom layouts to delete.");
        add("Chưa có mẫu tùy chỉnh để sửa.", "There are no custom layouts to edit.");
        add("Chọn mẫu cần xóa", "Select a layout to delete");
        add("Chọn mẫu cần sửa", "Select a layout to edit");
        add("Xóa mẫu gamepad?", "Delete gamepad layout?");
        add("” sẽ bị xóa. Game đang dùng mẫu này sẽ chuyển về Mẫu 1.",
                "” will be deleted. Games using it will switch to Layout 1.");
        add("Xong", "Done");
        add("Cần vùng trống 3×3 để hiện joystick.",
                "A free 3×3 area is required to show the joystick.");
        add("Chạm vào một nút trước.", "Select a button first.");
        add("Không đủ chỗ cho cỡ tiếp theo.", "There isn't enough room for the next size.");
        add("Vị trí Canvas", "Canvas position");
        add("Nhập chiều rộng và chiều cao Canvas hợp lệ.",
                "Enter valid canvas width and height values.");
        add("Kích thước Canvas phải từ 64 đến 2048.",
                "Canvas dimensions must be between 64 and 2048.");
        add("Không thể lưu cài đặt game.", "Couldn't save game settings.");
        add("Chọn tất cả", "Select all");
        add("Lưới", "Grid");
        add("Đổi kích thước", "Resize");
        add("Ẩn nút", "Hide buttons");
        add("Đã lưu", "Saved");
        add("Công cụ chỉnh bố cục", "Layout editor tools");
        add("Đóng công cụ", "Close tools");
        add("Mở công cụ", "Open tools");
        add("Các nút", "Buttons");
        add("Không thể sửa mẫu dựng sẵn.", "Built-in layouts can't be edited.");
        add("Đã lưu mẫu gamepad.", "Gamepad layout saved.");
        add("Không thể lưu mẫu gamepad.", "Couldn't save gamepad layout.");
        add("Không thể xóa mẫu gamepad.", "Couldn't delete gamepad layout.");
        add("Không thể xóa mẫu gamepad.", "Couldn't delete gamepad layout.");
        add("Đã lưu log.", "Log saved.");
        add("Hiển thị FPS", "Show FPS");
        add("Hiển thị tốc độ khung hình.", "Show the frame rate.");
        add("Ghi log để gỡ lỗi", "Diagnostic logging");
        add("Cài đặt", "Settings");
        add("Cài đặt nhanh", "Quick settings");
        add("Menu nhanh", "Quick menu");
        add("Chụp màn hình", "Screenshot");
        add("Đã lưu ảnh vào thư mục Pictures/J2MEX.",
                "Screenshot saved to Pictures/J2MEX.");
        add("Chưa có canvas game để chụp.", "The game canvas is not ready for capture.");
        add("Không thể chụp ảnh màn hình.", "Couldn't capture the screenshot.");
        add("Không thể lưu ảnh chụp.", "Couldn't save the screenshot.");
        add("Chụp ảnh kèm bộ lọc cần Android 8.0 trở lên.",
                "Capturing the filtered canvas requires Android 8.0 or newer.");
        add("Chỉ áp dụng đầy đủ sau khi thoát rồi mở lại game.",
                "This setting takes full effect after restarting the game.");
        add("Theo thiết bị", "Follow device");
        add("Hiển thị toàn màn hình", "Full-screen gameplay");
        add("Ẩn thanh trạng thái và thanh điều hướng, cho phép hiển thị toàn màn hình khi chơi",
                "Hide the status and navigation bars to use the full screen while playing.");
        add("Hướng xoay", "Orientation");
        add("Theo hệ thống", "Follow system");
        add("Dọc", "Portrait");
        add("Ngang", "Landscape");
        add("Ngôn ngữ", "Language");
        add("Chọn tiếng Việt, tiếng Anh hoặc theo thiết bị.",
                "Choose Vietnamese, English, or follow the device.");
        add("Dữ liệu game", "Game data");
        add("Thông tin", "Information");
        add("Phiên bản, nền tảng và thông tin dự án.", "Version, platform, and project details.");
        add("Kính mờ", "Frosted Glass");
        add("Hiệu ứng Frosted Glass được áp dụng cho các thành phần trong giao diện",
                "Frosted Glass effects are applied to interface elements.");
        add("Đổi hình nền", "Change wallpaper");
        add("Chọn một hình nền có sẵn trong thư viện điện thoại",
                "Choose an existing wallpaper from your phone's library.");
        add("Làm mờ hình nền", "Blur wallpaper");
        add("Thêm hiệu ứng blur cho hình nền", "Add a blur effect to the wallpaper.");
        add("Chọn ảnh", "Choose photo");
        add("Khôi phục mặc định", "Restore default");
        add("Loại bỏ nền hiện tại, quay về nền gốc của J2MEX",
                "Remove the current background and return to J2MEX's original background.");
        add("Khôi phục", "Restore");
        add("Đã khôi phục nền mặc định.", "Default background restored.");
        add("Yêu cầu Android 5.0 trở lên.", "Android 5.0 or later is required.");
        add("Đã áp dụng hình nền.", "Wallpaper applied.");
        add("Không thể mở bộ chọn ảnh.", "Couldn't open the photo picker.");
        add("Không thể tải hình nền đã chọn.", "Couldn't load the selected wallpaper.");
        add("Cập nhật", "Updates");
        add("Kiểm tra phiên bản mới và tải bản phát hành từ GitHub.",
                "Check for a newer version and download the GitHub release.");
        add("Kiểm tra", "Check");
        add("Hiện chưa có bản cập nhật", "There are no updates right now");
        add("Đã có bản cập nhật mới", "A new update is available");
        add("Đã có bản cập nhật mới!", "A new update is available!");
        add("Chưa kiểm tra phiên bản mới", "Update status has not been checked");
        add("Tải về", "Download");
        add("Nhắc lại sau", "Remind me later");
        add("Trang phát hành", "Release page");
        add("Kiểm tra lại", "Check again");
        add("Đang kiểm tra cập nhật…", "Checking for updates…");
        add("Đang tải APK…", "Downloading APK…");
        add("Không kiểm tra được cập nhật", "Couldn't check for updates");
        add("Không tải được bản cập nhật.", "Couldn't download the update.");
        add("Đã tải APK. Hãy xác nhận trong trình cài đặt Android.",
                "APK downloaded. Confirm installation in Android's installer.");
        add("Không mở được trang phát hành.", "Couldn't open the release page.");
        add("Không mở được quyền cài ứng dụng không rõ nguồn gốc.",
                "Couldn't open the install unknown apps permission.");
        add("Chưa được cấp quyền cài ứng dụng không rõ nguồn gốc.",
                "Permission to install apps from unknown sources was not granted.");
        add("Không tìm thấy APK đã tải.", "The downloaded APK could not be found.");
        add("Không mở được trình cài đặt Android: ", "Couldn't open Android's installer: ");
        add("Giới thiệu", "About");
        add("Tổng quan ứng dụng và giấy phép thành phần.",
                "App overview and component licenses.");
        add("Xem", "View");
        add("Đóng", "Close");
        add("Không thể thực hiện", "Couldn't complete the action");
        add("Hoàn tất thêm game", "Game import complete");
        add("Không thể mở game", "Could not open game");
        add("Chọn game để mở", "Choose a game to open");
        add("Cần quyền truy cập bộ nhớ", "Storage access required");
        add("J2MEX cần quyền truy cập bộ nhớ để duyệt thư mục và tìm game. Hãy cấp quyền để tiếp tục, hoặc thoát ứng dụng.",
                "J2MEX needs storage access to browse folders and find games. Allow access to continue, or exit the app.");
        add("Cấp quyền", "Allow access");
        add("Thoát", "Exit");
        add("Thoát J2MEX", "Exit J2MEX");
        add("Thoát J2MEX?", "Exit J2MEX?");
        add("Bạn có chắc chắn muốn thoát J2MEX không?",
                "Are you sure you want to exit J2MEX?");
        add("Thoát game", "Exit game");
        add("Thoát game?", "Exit game?");
        add("Bạn có chắc chắn muốn thoát khỏi game hiện tại không?",
                "Are you sure you want to exit the current game?");
        add("Lưu log", "Save log");
         add("Xuất log gần nhất", "Export latest log");
         add("Cần bật ghi log trước để lưu nhật ký",
                 "Enable logging to save a diagnostic log.");
         add("Xuất", "Export");
         add("Chưa có log lần chạy gần nhất. Hãy bật ghi log rồi mở game.",
                 "No recent run log is available. Enable logging before launching a game.");
        add("Bàn phím", "Keyboard");
        add("Vuốt sang phải để mở menu nhanh", "Swipe right to open the quick menu");
        add("Lưu log (bật Ghi log để gỡ lỗi trong mục Khác)",
                "Save log (enable Diagnostic logging in More)");
        add("Không tìm thấy MIDlet JAR", "MIDlet JAR not found");
        add("Java đã dừng", "Java stopped");
        add("Không tìm thấy font", "Font not found");
        add("Không thể thực hiện", "Couldn't complete the action");
        add("Preset canvas", "Canvas preset");
        add("System", "System default");
        add("Theo thiết bị", "System default");
        add("Theo cài đặt hệ thống", "System default");
        add("Mẫu 1", "Layout 1");
        add("Mẫu 2", "Layout 2");
        add("Mẫu 3 (Joystick)", "Layout 3 (Joystick)");
        add("Mẫu 4", "Layout 4");
        add("Đổi tên", "Rename");
        add("Xóa bộ sưu tập", "Delete collection");
        add("Thêm vào bộ sưu tập", "Add to collection");
        add("Chưa có bộ sưu tập", "No collections yet");
        add("Chọn thư mục", "Choose folder");
        add("Chọn tệp", "Choose files");
        add("Chọn thư mục để quét", "Select a folder to scan");
        add("Chưa khả dụng", "Not available yet");
        add("Bật", "On");
        add("Tắt", "Off");
        add("Hoạt động dưới nền", "Background activity");
        add("Duy trì chạy nền, giảm thiểu khả năng khởi động lại hoặc mất kết nối dữ liệu",
                "Keep running in the background, reducing the chance of restarts or data connection loss.");
        add("J2MEX đang chạy nền", "J2MEX is running in the background");
        add("Chạm để quay lại", "Tap to return");
        add("Thông báo khi J2MEX hoạt động dưới nền.",
                "Notification when J2MEX runs in the background.");
        add("Trên", "Top");
        add("Giữa", "Center");
        add("Dưới", "Bottom");
        add("Gỡ cài đặt game?", "Uninstall game?");
        add("Gỡ cài đặt", "Uninstall");
        add("Không có game nào trong danh sách này.", "There are no games in this list yet.");
        add("Hãy bật ghi log trong mục Khác trước khi mở game.",
                "Enable diagnostic logging in More before launching a game.");
        add("Nhập văn bản…", "Enter text…");
        add("Không thể xóa mẫu gamepad.", "Couldn't delete the gamepad layout.");
        add("Không thể lưu cài đặt game.", "Couldn't save game settings.");
        add("Tốc độ giả lập", "Emulation speed");
        add("Thay đổi tốc độ đồng hồ MIDlet và các độ trễ được hỗ trợ. Âm thanh và giao diện Android vẫn ở tốc độ bình thường.",
                "Changes the MIDlet clock and supported delays. Audio and Android UI remain at normal speed.");
        add("Thiết lập lại", "Reset");
        add("Trình sửa bộ nhớ", "Memory editor");
        add("Đã đạt tối đa 20 tác vụ.", "You can add at most 20 actions.");
        add("Không thể lưu auto click.", "Couldn't save auto click.");
        add("Chưa có tác vụ. Hãy thêm phím hoặc điểm chạm.", "No actions yet. Add a key or a tap point.");
        add("Chạm vào tác vụ để chỉnh thời gian.", "Tap an action to adjust its timing.");
        add("Điểm chạm", "Tap point");
        add("Phím", "Key");
        add("Sau", "After");
        add("Lặp", "Repeat");
        add("Giữ", "Hold");
        add("Trễ", "Delay");
        add("lặp", "every");
        add("giữ", "hold");
        add("Thêm điểm", "Add point");
        add("Số điểm muốn thêm", "Number of points to add");
        add("Thêm phím", "Add keys");
        add("Game đang tắt Chế độ cảm ứng nên không dùng được điểm chạm.", "Touch mode is off for this game, so tap points can't be used.");
        add("Chạm lên màn hình game để thêm điểm, rồi bấm Xong.", "Tap the game screen to add points, then press Done.");
        add("Chọn phím", "Choose keys");
        add("Có thể chọn nhiều phím cùng lúc.", "You can select several keys.");
        add("Chọn một hoặc nhiều phím", "Select one or more keys");
        add("Thời gian", "Timing");
        add("Tối thiểu 0 ms", "Minimum 0 ms");
        add("Tối thiểu 50 ms", "Minimum 50 ms");
        add("Bắt đầu sau khi bật", "Start after switching on");
        add("Bắt đầu sau khi bật (ms)", "Start after switching on (ms)");
        add("Lặp lại mỗi", "Repeat every");
        add("Lặp lại mỗi (ms)", "Repeat every (ms)");
        add("Thời gian giữ", "Hold time");
        add("Thời gian giữ (ms)", "Hold time (ms)");
        add("Lặp và giữ tối thiểu 50 ms.", "Repeat interval and hold time must be at least 50 ms.");
        add("Tiếp tục", "Continue");
        add("Chỉ dành cho game offline. Khi xác nhận, kết nối Internet bên ngoài của game bị chặn đến khi khởi động lại; Wi-Fi/dữ liệu di động và các ứng dụng khác vẫn hoạt động, kết nối local/LAN vẫn được phép. Có xác nhận không?",
                "For offline games only. Confirming blocks this game's external Internet access until restart; your device's Wi-Fi/mobile data and other apps remain online, while local/LAN connections are allowed. Do you confirm?");
        add("Tìm giá trị số trong heap Java của MIDlet đang chạy. Kết quả bị giới hạn để tránh làm chậm game.",
                "Search numeric values in the running MIDlet's Java heap. Results are bounded to limit impact on gameplay.");
        add("Tìm kiếm", "Search");
        add("Lọc tiếp", "Refine");
        add("Tìm mới", "New search");
        add("Giá trị hiện tại", "Current value");
        add("Còn", "Remaining");
        add("Đang lọc…", "Refining…");
        add("Giữ để tạm ẩn", "Hold to temporarily hide");
        add("Đã sửa", "Edited");
        add("Gốc", "Original");
        add("Chưa có giá trị nào được sửa.", "No values have been edited yet.");
        add("Lịch sử chỉnh sửa đã đầy.", "The edit history is full.");
        add("Tất cả", "All");
        add("Trang", "Page");
        add("Trang trước", "Previous page");
        add("Trang sau", "Next page");
        add("Chọn giá trị", "Select value");
        add("Chọn kiểu dữ liệu", "Choose value type");
        add("Sửa các giá trị đã chọn", "Edit selected values");
        add("Sửa hàng loạt", "Edit selected values");
        add("giá trị được chọn", "values selected");
        add("Giá trị cần áp dụng", "Value to apply");
        add("Không thể sửa đồng loạt: giá trị không phù hợp hoặc đã mất.",
                "Bulk edit failed: the value is invalid for a selection or an item is unavailable.");
        add("Giá trị không hợp lệ hoặc đã thay đổi.",
                "The value is invalid or has changed.");
        add("Lỗi nhập liệu", "Input error");
        add("Một hoặc nhiều giá trị đã chọn không còn khả dụng.",
                "One or more selected values are no longer available.");
        add("Chọn ít nhất một giá trị.", "Select at least one value.");
        add("Giá trị số", "Numeric value");
        add("Tham chiếu tĩnh", "Static reference");
        add("Tham chiếu đối tượng", "Object reference");
        add("Chưa truy được nguồn", "Source unavailable");
        add("Đối tượng không còn khả dụng", "Object no longer available");
        add("Nhập giá trị rồi tìm kiếm.", "Enter a value and search.");
        add("Đang tìm kiếm…", "Searching…");
        add("Không có kết quả", "No results");
        add("Sửa giá trị", "Edit value");
        add("Lưu", "Save");
        add("Nhập giá trị số", "Enter a numeric value");
        add("Nhập giá trị số cần tìm.", "Enter a numeric value to search for.");
        add("Giá trị nhập không hợp lệ.", "Enter a valid numeric value.");
        add("Game chưa khởi chạy xong.", "The game has not started yet.");
        add("Không tìm thấy giá trị phù hợp.", "No matching values.");
        add("Giá trị này không còn khả dụng.", "This result is no longer available.");
        add("Không thể thay đổi giá trị này.", "This value could not be changed.");
        add("Trình sửa bộ nhớ phải được mở trước.", "Open the memory editor first.");
        add("Hãy xác nhận điều kiện sử dụng trình sửa bộ nhớ.",
                "Confirm the memory-editor use notice first.");
        add("Game đang bắt đầu kết nối mạng bên ngoài. Hãy thử lại sau.",
                "The game is starting an external network connection. Try again after it finishes.");
        add("Không xác định thao tác trình sửa bộ nhớ.", "Unknown memory-editor action.");
        add("Hãy đóng trình sửa bộ nhớ trước khi dùng kết nối mạng bên ngoài.",
                "Close the memory editor before using external network connections.");
        add("Không thể dùng mạng bên ngoài trong phiên này vì trình sửa bộ nhớ đã được mở.",
                "External network access is disabled for this session because the memory editor was opened.");
    }

    private AppLocalization() { }

    private static void add(String vietnamese, String english) {
        ENGLISH.put(vietnamese, english);
    }

    public static boolean isEnglish(Context context) {
        return !"Tiếng Việt".equals(AppPreferences.automaticLanguage(context));
    }

    static String languageTag(Context context) {
        return isEnglish(context) ? "en" : "vi";
    }

    public static Locale locale(Context context) {
        return isEnglish(context) ? Locale.ENGLISH : new Locale("vi");
    }

    static Context localizedContext(Context base) {
        Locale locale = locale(base);
        // Override only the locale. Copying the whole configuration would freeze the
        // orientation seen by views, so the IME would never switch to full-screen input.
        Configuration configuration = new Configuration();
        configuration.fontScale = 0f;
        if (Build.VERSION.SDK_INT >= 24) configuration.setLocale(locale);
        else configuration.locale = locale;
        return base.createConfigurationContext(configuration);
    }

    public static String text(Context context, String value) {
        if (value == null || !isEnglish(context)) return value;
        String translated = ENGLISH.get(value);
        if (translated != null) return translated;
        if (value.startsWith("Đã thêm vào “") && value.endsWith("”.")) {
            return "Added to “" + value.substring("Đã thêm vào “".length(),
                    value.length() - 2) + "”." ;
        }
        if (value.startsWith("Chỉnh sửa ")) return "Edit " + value.substring("Chỉnh sửa ".length());
        if (value.startsWith("“") && value.endsWith("” sẽ bị xóa. Các game trong thư viện vẫn được giữ nguyên.")) {
            return "“" + value.substring(1, value.length()
                    - "” sẽ bị xóa. Các game trong thư viện vẫn được giữ nguyên.".length())
                    + "” will be deleted. The games will remain in your library.";
        }
        if (value.startsWith("“") && value.endsWith("” sẽ bị xóa. Thiết lập hiện tại của game không thay đổi.")) {
            return "“" + value.substring(1, value.length()
                    - "” sẽ bị xóa. Thiết lập hiện tại của game không thay đổi.".length())
                    + "” will be deleted. The game's current settings won't change.";
        }
        if (value.startsWith("“") && value.endsWith("” sẽ bị xóa. Game đang dùng mẫu này sẽ chuyển về Mẫu 1.")) {
            return "“" + value.substring(1, value.length()
                    - "” sẽ bị xóa. Game đang dùng mẫu này sẽ chuyển về Mẫu 1.".length())
                    + "” will be deleted. Games using it will switch to Layout 1.";
        }
        if (value.startsWith("“") && value.endsWith("” sẽ bị gỡ khỏi thiết bị. Tệp game trong J2MEX cũng sẽ bị xóa.")) {
            return "“" + value.substring(1, value.length()
                    - "” sẽ bị gỡ khỏi thiết bị. Tệp game trong J2MEX cũng sẽ bị xóa.".length())
                    + "” will be uninstalled. Its J2MEX game file will also be deleted.";
        }
        if (value.startsWith("Đã gỡ “") && value.endsWith("” khỏi J2MEX.")) {
            return "Removed “" + value.substring("Đã gỡ “".length(),
                    value.length() - "” khỏi J2MEX.".length()) + "” from J2MEX.";
        }
        if (value.startsWith("“") && value.endsWith("” sẽ bị xóa khỏi J2MEX và các bộ sưu tập. Tệp gốc đã nhập vẫn được giữ nguyên.")) {
            return "“" + value.substring(1, value.length()
                    - "” sẽ bị xóa khỏi J2MEX và các bộ sưu tập. Tệp gốc đã nhập vẫn được giữ nguyên.".length())
                    + "” will be removed from J2MEX and collections. The original imported file will remain.";
        }
        if (value.startsWith("Đã chọn ") && value.endsWith(" tệp")) {
            return "Selected " + value.substring("Đã chọn ".length(), value.length() - 4)
                    + " files";
        }
        if (value.startsWith("Đã lưu ")) return "Saved " + value.substring("Đã lưu ".length());
        if (value.startsWith("Mở thư mục ")) return "Open folder " + value.substring("Mở thư mục ".length());
        if (value.startsWith("Chọn tệp ")) return "Select file " + value.substring("Chọn tệp ".length());
        if (value.startsWith("Thêm (") && value.endsWith(")"))
            return "Add (" + value.substring(6);
        if (value.startsWith("Đã thêm ") && value.endsWith(" game")) {
            String count = value.substring("Đã thêm ".length(), value.length() - " game".length());
            return "Added " + count + ("1".equals(count) ? " game" : " games");
        }
        if (value.startsWith("Đã bỏ qua ") && value.contains(" mục bị lỗi:")) {
            return value.replace("Đã bỏ qua ", "Skipped ")
                    .replace(" mục bị lỗi:", " item(s) with errors:")
                    .replace("\n• Và ", "\n• And ")
                    .replace(" lỗi khác.", " more errors.");
        }
        value = value.replace(": chỉ hỗ trợ JAR, JAD hoặc ZIP.", ": only JAR, JAD, or ZIP files are supported.")
                .replace(": không thể đọc tệp.", ": couldn't read the file.")
                .replace("Không có tệp JAR, JAD hoặc ZIP để nhập.",
                        "No JAR, JAD, or ZIP files to import.")
                .replace("Không đọc được descriptor.", "Couldn't read the descriptor.")
                .replace("JAD chỉ là descriptor; hãy chọn tệp JAR đi kèm cùng lúc.",
                        "A JAD is only a descriptor; select its JAR file at the same time.")
                .replace("Không thể mở thư mục:", "Couldn't open folder:")
                .replace(": không thể đọc thư mục.", ": couldn't read the folder.")
                .replace(": không thể đọc nội dung thư mục.", ": couldn't read the folder contents.")
                .replace("JAD vượt 64 KiB.", "JAD exceeds 64 KiB.")
                .replace("ZIP không chứa tệp JAR.", "ZIP archive contains no JAR files.")
                .replace("Không đọc được tệp ZIP và không có JAR hợp lệ bên trong.",
                        "Couldn't read the ZIP archive; it contains no valid JAR.")
                .replace("không có MIDlet-1 hợp lệ trong manifest.",
                        "manifest has no valid MIDlet-1 entry.")
                .replace("không tìm thấy lớp MIDlet trong JAR.", "MIDlet class not found in the JAR.")
                .replace("Tệp vượt giới hạn 512 MiB.", "File exceeds the 512 MiB limit.");
        if (value.startsWith("Đã chọn ")) return "Selected " + value.substring("Đã chọn ".length());
        return value;
    }

    static String[] texts(Context context, String[] values) {
        String[] translated = new String[values.length];
        for (int i = 0; i < values.length; i++) translated[i] = text(context, values[i]);
        return translated;
    }
}
