# modern-calculator-android

A modern, lightweight Android calculator built with Material Design principles. Featuring a clean interface, smooth interactions, and essential calculation functions for a simple and intuitive user experience.

Built with Kotlin and Jetpack Compose, in the Material 3 Expressive style.

*Tiếng Việt ở bên dưới.*

## Features

- Add, subtract, multiply and divide (+ − × ÷), percent (%) and parentheses
- Live result preview while you type
- Long-press backspace to clear everything
- Long-press the display to copy the result
- Dynamic color from your wallpaper on Android 12 and newer
- Light and dark theme
- Exact decimal math (`BigDecimal`), so 0.1 + 0.2 = 0.3
- 36 unit tests (logic, evaluator, number format and screen)

## Requirements

- Android 8.0 (API 26) or newer to run
- To build: JDK 17 or newer and the Android SDK (compileSdk 37, targetSdk 36)

## Build

```bash
git clone https://github.com/tienanh109pc/modern-calculator-android.git
cd modern-calculator-android
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

Run the tests:

```bash
./gradlew testDebugUnitTest
```

`./gradlew assembleRelease` makes a minified release build. It is signed with the debug key so it can be sideloaded; set up your own signing config before publishing it anywhere.

## Project layout

```
app/src/main/java/dev/expressive/calculator/
  MainActivity.kt          entry point
  CalculatorLogic.kt       key handling and input rules
  Evaluator.kt             expression parser and evaluator
  DisplayFormat.kt         number formatting for the display
  ui/CalculatorScreen.kt   Compose UI
  ui/Theme.kt              Material 3 theme and dynamic color
app/src/test/              unit tests (JUnit + Robolectric)
```

## License

MIT, see [LICENSE](LICENSE).

---

# Tiếng Việt

Ứng dụng máy tính Android gọn nhẹ, viết bằng Kotlin và Jetpack Compose theo phong cách Material 3 Expressive.

## Tính năng

- Cộng, trừ, nhân, chia (+ − × ÷), phần trăm (%) và dấu ngoặc
- Hiện kết quả ngay khi đang gõ
- Nhấn giữ nút xoá lùi để xoá hết
- Nhấn giữ màn hình hiển thị để sao chép kết quả
- Màu động theo hình nền từ Android 12 trở lên
- Giao diện sáng và tối
- Tính số thập phân chính xác (`BigDecimal`), nên 0.1 + 0.2 = 0.3
- 36 bài kiểm thử (unit test)

## Yêu cầu

- Chạy trên Android 8.0 (API 26) trở lên
- Để build: JDK 17 trở lên và Android SDK (compileSdk 37, targetSdk 36)

## Cách build

```bash
git clone https://github.com/tienanh109pc/modern-calculator-android.git
cd modern-calculator-android
./gradlew assembleDebug
```

File APK nằm trong `app/build/outputs/apk/debug/`. Chạy kiểm thử bằng `./gradlew testDebugUnitTest`.

## Giấy phép

MIT, xem [LICENSE](LICENSE).
