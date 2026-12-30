# Твики: команды, эффект, откат

Все команды выполняются через `ShizukuRemoteProcess(arrayOf("sh", "-c", cmd), null, null)` с правами shell (uid 2000) — без root. Перед применением исходные значения читаются через `settings get` и сохраняются в SharedPreferences (`boost/saved_values`), откат выполняется в обратном порядке.

## 1. Очистка фона (`kill_background`)

```bash
am kill-all
```

Завершает фоновые процессы приложений, которые система считает безопасными для убийства (кэшированные процессы). Освобождает ОЗУ перед запуском игры. Foreground-приложения и сервисы с активными уведомлениями не затрагиваются. Откат не нужен — приложения перезапустятся по мере необходимости.

## 2. Отключение анимаций (`animations`)

```bash
settings get global window_animation_scale      # сохраняем
settings get global transition_animation_scale
settings get global animator_duration_scale
settings put global window_animation_scale 0
settings put global transition_animation_scale 0
settings put global animator_duration_scale 0
```

Убирает задержки интерфейса при переключении окон. На FPS внутри игры не влияет, но убирает микрофризы при сворачивании/разворачивании и снижает нагрузку на системный рендеринг. Откат: возвращаем сохранённые значения; если значения не было (`null`) — `settings delete global <key>`.

## 3. Фиксированный режим производительности (`performance_mode`, Android 10+)

```bash
cmd power set-fixed-performance-mode-enabled true
```

Отключает динамическое управление частотами для устойчивой производительности (API `PowerManager.setFixedPerformanceModeEnabled`). Минусы: нагрев и расход батареи. На устройствах без поддержки команда вернёт ошибку — твик помечается как failed, остальные применяются. Откат: `... false`.

## 4. Не беспокоить (`do_not_disturb`, Android 8.1+)

```bash
settings get global zen_mode        # сохраняем: 0=off, 1=priority, 2=none, 3=alarms
cmd notification set_dnd priority
```

Уведомления не всплывают поверх игры. Откат — маппинг сохранённого zen_mode обратно: `0→off, 1→priority, 2→none, 3→alarms`.

Примечание: если доступ к DND для shell запрещён политикой устройства, команда может не сработать — это отобразится в UI как ошибка твика.

## 5. Максимальная частота экрана (`refresh_rate`)

```bash
settings get system peak_refresh_rate   # например 120.0
settings get system min_refresh_rate    # сохраняем
settings put system min_refresh_rate 120.0
settings put system peak_refresh_rate 120.0
```

Не даёт системе опускать частоту ниже пиковой (LTPO-панели любят снижать её «для экономии»). Если `peak_refresh_rate` отсутствует или не число — твик пропускается с ошибкой. Откат: исходные min/peak (или `settings delete system <key>`, если значения не было).

## 6. Отключение энергосбережения (`battery_saver`)

```bash
settings get global low_power   # сохраняем
settings put global low_power 0
```

Режим энергосбережения ограничивает частоты CPU и фоновую активность — в играх это заметные просадки. Откат: возвращаем сохранённое значение (обычно `0` или `1`).

## Что сознательно НЕ делается

- `cmd thermalservice override-status` — отключение троттлинга опасно перегревом.
- Изменение `game_driver` / GPU-драйвера — зависит от прошивки и может вызвать crashes.
- `device_config` твики ART/фиксация частот через sysfs — требуют root или нестабильны между прошивками.

## Восстановление после сбоя

Если приложение было убито с активным бустом, исходные значения остаются в SharedPreferences — при следующем запуске переключатель покажет «включено», и выключение вернёт настройки. Крайний случай: удалить данные приложения и вернуть значения вручную командами из таблиц выше (или перезагрузить устройство — анимации и DND переживут перезагрузку, fixed performance mode сбросится).
