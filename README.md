# FitTimer

Интервальный таймер для тренировок на iOS и Android. Настраивает время работы, отдыха и число раундов. Показывает фазу, оставшееся время и номер раунда крупными цифрами. Пауза сохраняется при перезапуске приложения, а таймер без паузы при возвращении пересчитывает фазу по сохранённому времени.

| | Интервалы | Тренировка | Пауза |
|---|---|---|---|
| iOS | <img src="screenshots/ios-setup.jpg" width="220" alt="Настройка интервалов на iOS"> | <img src="screenshots/ios-training.jpg" width="220" alt="Тренировка на iOS"> | <img src="screenshots/ios-paused.jpg" width="220" alt="Пауза на iOS"> |
| Android | <img src="screenshots/android-setup.jpg" width="220" alt="Настройка интервалов на Android"> | <img src="screenshots/android-training.jpg" width="220" alt="Тренировка на Android"> | <img src="screenshots/android-paused.jpg" width="220" alt="Пауза на Android"> |

## Сборка

**iOS** — Xcode 26 или новее, iOS 26 или новее, XcodeGen.

```sh
cd ios
xcodegen generate
open FitTimer.xcodeproj
```

Выберите симулятор iPhone и схему FitTimer.

**Android** — JDK 17, Android SDK 35 и Build Tools 35.0.1. Минимальная версия Android — 8.0 (API 26).

```sh
cd android
./gradlew :app:assembleDebug
```

APK находится в `android/app/build/outputs/apk/debug/app-debug.apk`.

## Данные и звук

Настройки, момент старта и момент паузы хранятся локально. После последнего раунда отдых пропускается. Опциональные сигналы фаз воспроизводятся, пока открыт экран приложения. Звуки синтезированы для проекта, иконка нарисована для проекта.

[Лицензия MIT](LICENSE)
