# Shizuku Game Booster

Android-приложение на Kotlin для оптимизации игр **без root** — все системные команды выполняются через [Shizuku](https://shizuku.rikka.app/).

## Возможности

- **Игровой режим** — один переключатель применяет набор твиков, выключение возвращает исходные настройки.
- **Запуск игр с бустом** — вкладка «Игры»: поиск по установленным приложениям, кнопка «Играть» включает игровой режим и запускает игру.
- **Настраиваемый профиль** — каждый твик можно включить или выключить отдельно.
- **Статус Shizuku** — приложение показывает, запущен ли Shizuku, и запрашивает разрешение в один тап.

## Твики

| Твик | Команда | Откат |
|---|---|---|
| Очистка фона | `am kill-all` | не требуется |
| Отключение анимаций | `settings put global window_animation_scale 0` (+ transition, animator) | исходные значения |
| Фиксированный режим производительности (Android 10+) | `cmd power set-fixed-performance-mode-enabled true` | `false` |
| Не беспокоить (Android 8.1+) | `cmd notification set_dnd priority` | прежний zen_mode |
| Максимальная частота экрана | `settings put system min_refresh_rate <peak>` | исходные min/peak |
| Отключение энергосбережения | `settings put global low_power 0` | исходное значение |

Исходные значения сохраняются в SharedPreferences, поэтому настройки восстанавливаются даже после перезапуска приложения. Подробности и риски — в [docs/TWEAKS.md](docs/TWEAKS.md).

## Требования

- Android 8.0+ (minSdk 26)
- Установленный и запущенный [Shizuku](https://shizuku.rikka.app/) (чер беспроводную отладку или adb, root не нужен)

## Настройка Shizuku

1. Установите Shizuku из [Google Play](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) или с [GitHub Releases](https://github.com/RikkaApps/Shizuku/releases).
2. Запустите его: [инструкция по беспроводной отладке](https://shizuku.rikka.app/user_guide/start_by_wireless_debugging/) (Android 11+) или через adb: `adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh`.
3. Откройте Game Booster и нажмите «Разрешить» в диалоге Shizuku.

После перезагрузки телефона Shizuku нужно запускать заново (без root).

## Сборка

### Android Studio

Откройте папку проекта в Android Studio (Koala или новее) — Gradle 8.7 скачается автоматически по `gradle/wrapper/gradle-wrapper.properties`. Затем Run ▶.

### Командная строка

Нужен JDK 17 и Android SDK (`ANDROID_HOME`). В репозитории нет бинарного `gradle-wrapper.jar`, поэтому один раз сгенерируйте wrapper установленным Gradle:

```bash
gradle wrapper --gradle-version 8.7 --distribution-type bin
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

### GitHub Actions

Workflow [Build](.github/workflows/build.yml) собирает debug-APK на каждый push и выкладывает его артефактом в разделе Actions.

## Структура

```
app/src/main/java/com/gamebooster/shizuku/
├── MainActivity.kt          # точка входа, Compose
├── shizuku/
│   ├── ShizukuManager.kt    # статус binder'а и разрешения
│   └── Shell.kt             # выполнение команд через ShizukuRemoteProcess
├── boost/
│   ├── Tweak.kt             # твики: apply/restore
│   └── BoostManager.kt      # применение профиля, сохранение исходных значений
├── apps/AppsRepository.kt   # список запускаемых приложений
└── ui/                      # ViewModel и экраны Compose (Буст / Игры)
```

## Ограничения и предупреждения

- Это **не** «ускоритель FPS»: приложение меняет системные настройки, которые могут мешать играм (анимации, энергосбережение, троттлинг частоты экрана). Реальный прирост зависит от устройства и игры.
- Фиксированный режим производительности увеличивает нагрев и расход батареи; на некоторых устройствах команда недоступна — твик сообщит об ошибке, остальные продолжат работать.
- `am kill-all` завершает только фоновые процессы, которые система разрешает убить; активные приложения не пострадают.
- Приложение не предназначено для Google Play из-за `QUERY_ALL_PACKAGES` — распространяется как APK/с исходниками.

## Лицензия

[MIT](LICENSE)
