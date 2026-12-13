# Render4U

<p align="center">
  <img src="src/main/resources/assets/render4u/textures/avatar.png" alt="Render4U Avatar" width="128" height="128" />
</p>

<p align="center">
  <strong>Современная модульная клиентская база и рендер-движок нового поколения для Minecraft Fabric (26.4)</strong>
  <br />
  <em>Поддержка Vulkan & OpenGL | Шейдерный SDF-рендеринг | MSDF & TTF шрифты | ClickGUI, темы и поразрядные анимации</em>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-26.4-informational?style=flat-square&color=38BDF8" alt="Minecraft 26.4" />
  <img src="https://img.shields.io/badge/Fabric%20Loader-0.20.1-informational?style=flat-square&color=A855F7" alt="Fabric 0.20.1" />
  <img src="https://img.shields.io/badge/Java-25-orange?style=flat-square" alt="Java 25" />
  <img src="https://img.shields.io/badge/Version-1.4.0-blue?style=flat-square" alt="Version 1.4.0" />
  <img src="https://img.shields.io/badge/License-MIT-green?style=flat-square" alt="MIT License" />
</p>

---

## Оглавление

- [Обзор](#обзор)
- [Ключевые возможности](#ключевые-возможности)
- [Встроенные модули](#встроенные-модули)
- [ClickGUI и управление](#clickgui-и-управление)
- [Темы оформления](#темы-оформления)
- [Рендер-движок и шейдерная архитектура](#рендер-движок-и-шейдерная-архитектура)
- [Руководство по API (Примеры кода)](#руководство-по-api-примеры-кода)
  - [1. Создание кастомного модуля](#1-создание-кастомного-модуля)
  - [2. Использование системы настроек (Settings)](#2-использование-системы-настроек-settings)
  - [3. Подписка на события (EventBus)](#3-подписка-на-события-eventbus)
  - [4. Отрисовка элементов интерфейса (Draw API)](#4-отрисовка-элементов-интерфейса-draw-api)
  - [5. Отрисовка в трехмерном мире (Render3D)](#5-отрисовка-в-трехмерном-мире-render3d)
  - [6. Анимации, счетчики и цветовые градиенты](#6-анимации-счетчики-и-цветовые-градиенты)
- [Структура проекта](#структура-проекта)
- [Сборка и запуск](#сборка-и-запуск)
- [Система конфигурации](#система-конфигурации)
- [Контакты и лицензия](#контакты-и-лицензия)

---

## Обзор

**Render4U** — это высокотехнологичная основа для создания современных модификаций и клиентов Minecraft на платформе Fabric 26.4. Проект спроектирован с упором на производительность, чистую архитектуру и визуальное качество.

В основе графической части лежит собственный конвейер SDF-шейдеров (Signed Distance Field) и двухпроходное размытие (Gaussian Blur), оптимизированные как под стандартный пайплайн **OpenGL**, так и под современный бэкенд **Vulkan**.

---

## Ключевые возможности

### Графический интерфейс (ClickGUI и Onboarding)
- **Плавные анимации (`AnimUtil`)**: единая система интерполяции (`approach`, `stagger`, `easeOutCubic`, `easeOutBack`, `SpringAnimation`), скользящий индикатор выбранной категории, эластичные переключатели и плавное открытие/закрытие окон.
- **Стартовый туториал (`OnboardingScreen`)**: анимированное окно первого запуска с выбором языка (Русский / English), живыми примерами и встроенной документацией по API прямо перед главным меню (с кнопками навигации «Назад» и «Пропустить»).
- **Два режима отображения**:
  - `Full` — информативные карточки модулей с превью активных настроек (пиллами параметров).
  - `Compact` — компактный список для быстрого доступа и навигации.
- **Интерактивные элементы**: 8 типов настроек, включая `OrderSetting` для перетаскивания порядка блоков в инфо-баре с кнопкой сброса, быструю привязку клавиш на лету, поиск по модулям и перетаскиваемый по экрану HUD (`DragManager`).
- **Поразрядные счетчики цифр (`RollingCounter`)**: плавный вертикальный скролл цифр при изменении FPS и пинга в инфо-баре с автоподстройкой ширины.
- **Поддержка ввода и масштабирования**: совместимость с SDL/GLFW (ЛКМ, ПКМ, колесико мыши), масштаб UI от `50%` до `150%` (`uiScale: 0.5 – 1.5`, по умолчанию `85%`), RU/EN локализация с синхронизацией языка игры.

### Высокопроизводительный рендер-движок
- **16 специализированных шейдерных конвейеров (`Pipelines`)**: отрисовка скругленных прямоугольников со сглаживанием субпикселей, контуров, теней, кругов, линий, голов игроков, текстур и размытия.
- **SDF-рендеринг**: безупречная четкость геометрии при любых углах и коэффициентах масштабирования.
- **Многопроходное размытие (Blur)**: фоновое размытие панелей по алгоритмам Гаусса с поддержкой отсечения (`scissor`) и регулируемой интенсивностью.
- **Система шрифтов MSDF & TTF**:
  - MSDF (Multi-channel Signed Distance Field): шрифты семейств SF Pro (Medium, Semibold, Bold), Roboto, векторные наборы иконок и логотипов с эффектами свечения (`glow`), обводки и градиентов.
  - TTF: нативная поддержка векторных TrueType-шрифтов через `TTFFontManager`.
- **Поддержка текстур и GIF**: декодирование и рендеринг анимированных GIF-файлов (`GifDecoder`, `GifTexture`) и скинов игроков со слоем шапки/брони.

### 3D-рендеринг в мировых координатах (Render3D)
- Проецирование трехмерных мировых координат в двухмерные экранные координаты с учетом матрицы вида и проекции камеры.
- Отрисовка трассеров к сущностям и координатам (`drawTracer`, `draw2DLine`).
- Отрисовка 3D-боксов и каркасных кубов (`draw3DBox`, `draw3DBoxBySize`).
- 2D-ограничивающие рамки и угловые боксы сущностей (`drawBox2D`, `drawCornerBox2D`).
- Проецирование произвольных интерфейсных компонентов (`DrawRect`) над точками в трехмерном мире (`draw2DElement`).

### Модульная архитектура и EventBus
- Быстрый диспетчер событий на базе аннотаций `@EventTarget` и низкоуровневых `MethodHandle`.
- Поддержка приоритетов выполнения: `HIGHEST (0)` -> `HIGH (1)` -> `MEDIUM (2)` -> `LOW (3)` -> `LOWEST (4)`.
- Система событий (полноценный набор для клиентской базы):
  - `EventTick` — игровой тик клиента;
  - `EventKey` — перехват и отмена клавиатурного ввода;
  - `EventChar` — перехват ввода символов (для поиска, чата и текстовых полей);
  - `EventMouseButton` — нажатия и отпускания кнопок мыши с экранными координатами курсора;
  - `EventMouseScroll` — прокрутка колёсика мыши (scrollX, scrollY);
  - `EventPacket` — перехват сетевых пакетов на отправку и приём (`isSend()`, `isReceive()`, `getPacket()`, отмена `cancel()`);
  - `EventInput` — перехват и изменение физического ввода движения игрока (WASD, прыжок, приседание, спринт, векторы импульсов);
  - `EventDisplay` — 2D-рендеринг оверлея и HUD;
  - `EventRender3D` — рендеринг в трехмерном пространстве мира.

### Совместимость с Vulkan и модами оптимизации
- Встроенный класс `VulkanHelper` определяет активный графический бэкенд и безопасно координирует команды рендера перед сбросом кэша конвейеров.
- Полная совместимость со стеком модов оптимизации Fabric: **Sodium**, **Lithium**, **ImmediatelyFast**, **C2ME**, **MoreCulling**, **Dynamic FPS** и др.

---

## Встроенные модули

Render4U поставляется с базовым набором предустановленных модулей:

| Модуль | Категория | Бинд по умолчанию | Статус по умолчанию | Описание | Настройки |
|---|---|:---:|:---:|---|---|
| **ClickGUI** | `RENDER` | `Right Shift` | Выключен | Открывает анимированный графический интерфейс клиента со списком категорий, модулей и настроек. | Нет |
| **HUD** | `RENDER` | `None` | **Включен** | Отображает на экране перетаскиваемый инфо-бар с логотипом, именем игрока, сервером, пингом и FPS (с плавной сменой цифр). | - **Инфо-бар** (`Boolean`)<br />- **Порядок инфо-бара** (`Order`: drag-and-drop блоков и сброс)<br />- **Цвет акцента** (`Mode`: Тема / Кастомный)<br />- **Кастомный цвет** (`Color`)<br />- **FPS** (`Boolean`)<br />- **Пинг** (`Boolean`)<br />- **Сервер** (`Boolean`) |
| **AutoSprint** | `MOVEMENT` | `V` | Выключен | Автоматически активирует спринт при движении вперед (с проверкой уровня голода и препятствий). | Нет |

> **Примечание**: Категории `COMBAT`, `PLAYER` и `MISC` зарезервированы как готовые контейнеры для добавления новых модулей.

---

## ClickGUI и управление

| Действие | Управление |
|---|---|
| **Открыть / Закрыть GUI** | `Right Shift` или `ESC` |
| **Включить / Выключить модуль** | `ЛКМ` по карточке модуля или тумблеру |
| **Открыть панель настроек модуля** | `ПКМ` по карточке модуля или кнопка шестеренки |
| **Изменить порядок блоков инфо-бара** | Перетаскивание плашек в настройке `Порядок инфо-бара` (кнопка `Сброс` возвращает исходный порядок) |
| **Назначить клавишу (Бинд)** | `ЛКМ` по кнопке бинда -> нажать желаемую клавишу |
| **Сбросить бинд** | `ПКМ` по кнопке бинда (или `ESC` / `Delete` / `Backspace` во время ожидания ввода) |
| **Поиск модулей** | Клик по строке поиска вверху панели или шорткат `Ctrl + F` |
| **Настройки интерфейса (Меню)** | Кнопка троеточия в левом нижнем углу карточки игрока |
| **Создать / изменить свою тему** | Карточка `+` во вкладке `Темы` (редактор имени и двухцветного градиента) |
| **Быстрое переключение темы** | Клик по плашке темы в меню профиля или карточка во вкладке `Темы` |
| **Смена языка интерфейса** | Клик по плашке языка в меню профиля |
| **Прокрутка списков и настроек** | Колесико мыши (`Scroll`) |

### Скриншоты

<p align="center">
  <img src="docs/screenshots/2026-12-13_20.05.39.png" alt="Render4U HUD Info Bar" width="49%" />
  <img src="docs/screenshots/2026-12-13_20.05.42.png" alt="Render4U ClickGUI" width="49%" />
</p>
<p align="center">
  <img src="docs/screenshots/2026-12-13_20.05.46.png" alt="Render4U HUD Settings and OrderSetting" width="49%" />
  <img src="docs/screenshots/2026-12-13_20.05.50.png" alt="Render4U Themes Tab" width="49%" />
</p>

---

## Темы оформления

Клиент включает 6 базовых двухцветных градиентных палитр с плавным переливом акцента (`flowFirst` / `flowSecond` / `flowMid`) и поддерживает создание, редактирование и удаление пользовательских тем (`ThemeEditorRender`) с сохранением в `config.json`:

| Тема | Название палитры | Цвета градиента | HEX-коды |
|---|---|---|---|
| **Фиолетовый** (По умолчанию) | Lavender / Purple | Lavender -> Purple | `#C9B8FB` - `#8B5CF6` |
| **Сапфир** | Sapphire | Light Blue -> Deep Blue | `#60A5FA` - `#2563EB` |
| **Изумруд** | Emerald | Mint -> Emerald | `#34D399` - `#059669` |
| **Закат** | Sunset | Coral Orange -> Deep Orange | `#FB923C` - `#EA580C` |
| **Рубин** | Ruby / Crimson | Rose -> Crimson Red | `#F87171` - `#DC2626` |
| **Неон** | Neon / Cyan | Electric Cyan -> Teal | `#22D3EE` - `#0891B2` |

---

## Рендер-движок и шейдерная архитектура

Рендеринг построен на статических фасадах `Draw` (2D) и `Render3D` (3D), взаимодействующих с `DisplayBatcher` и `Pipelines`.

### Список активных шейдерных конвейеров:
- **`ROUNDED_RECT`** — SDF прямоугольники с произвольным радиусом каждого угла и заливкой (сплошной, градиентной).
- **`OUTLINE`** — независимые контуры для каждой стороны с градиентными переходами.
- **`SHADOW`** — физически корректные мягкие тени и неоновое свечение (`glow`).
- **`BLUR_PANEL` / `BLUR_GAUSSIAN` / `BLUR_DOWNSAMPLE` / `BLUR_UPSAMPLE`** — многопроходная система размытия фона.
- **`CIRCLE` / `LINE`** — сглаженные векторные круги, кольца, дуги и линии.
- **`TEXT` / `FONT`** — конвейеры векторных глифов MSDF и растровых шрифтов.
- **`IMAGE` / `HEAD`** — текстурирование элементов со скруглением и наложением скинов игроков.

---

## Руководство по API (Примеры кода)

### 1. Создание кастомного модуля

Для создания нового модуля унаследуйте класс `Module` и зарегистрируйте его в `ModuleManager`:

```java
package dev.render4u.module.impl.render;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.core.event.EventTarget;
import dev.render4u.core.event.Priority;
import dev.render4u.core.event.impl.EventTick;
import dev.render4u.module.Category;
import dev.render4u.module.Module;
import dev.render4u.module.setting.BooleanSetting;
import dev.render4u.module.setting.NumberSetting;

public class CustomESP extends Module {
    public final BooleanSetting showBoxes = new BooleanSetting("Боксы", true, "Отображать 2D рамки вокруг целей");
    public final NumberSetting range = new NumberSetting("Дистанция", 16.0, 4.0, 64.0, 1.0, 0, "m", "Радиус поиска");

    public CustomESP() {
        super("CustomESP", "Отображает игроков и мобов сквозь препятствия", Category.RENDER, InputConstants.KEY_X);
        addSettings(showBoxes, range);
    }

    @Override
    public void onEnable() {
    }

    @Override
    public void onDisable() {
    }

    @EventTarget(Priority.HIGH)
    public void onTick(EventTick event) {
        if (!isEnabled() || mc.player == null) return;
    }
}
```

### 2. Использование системы настроек (Settings)

Библиотека поддерживает 8 типов настроек с гибким контролем видимости:

```java
BooleanSetting flag = new BooleanSetting("Трассеры", true, "Отрисовка линий к сущностям");
NumberSetting slider = new NumberSetting("Толщина", 2.0, 0.5, 5.0, 0.5, 1, "px", "Толщина контура");
ModeSetting mode = new ModeSetting("Режим", "2D", List.of("2D", "3D", "Угловой"), "Тип отображения");
MultiModeSetting targets = new MultiModeSetting("Цели", Set.of("Игроки"), List.of("Игроки", "Мобы", "Предметы"), "Фильтр объектов");
ColorSetting color = new ColorSetting("Цвет бокса", ColorUtil.rgb(56, 189, 248), true, "Основной цвет обводки", () -> mode.is("2D"));
KeybindSetting key = new KeybindSetting("Быстрая клавиша", InputConstants.KEY_G, "Активация альтернативного режима");
StringSetting text = new StringSetting("Префикс", "[Render4U]", 32, "Префикс в чате");
OrderSetting order = new OrderSetting("Порядок", List.of("player", "server", "ping", "fps"), "Порядок элементов");
```

### 3. Подписка на события (EventBus)

```java
Render4U.getEventBus().register(new Object() {
    @EventTarget(Priority.HIGHEST)
    public void onKey(EventKey event) {
        if (event.isPressed() && event.getKey() == InputConstants.KEY_K) {
        }
    }

    @EventTarget
    public void onPacket(EventPacket event) {
        if (event.isSend()) {
        } else if (event.isReceive()) {
        }
    }

    @EventTarget
    public void onInput(EventInput event) {
    }

    @EventTarget
    public void onMouseButton(EventMouseButton event) {
        if (event.isPressed()) {
        }
    }

    @EventTarget
    public void onDisplay(EventDisplay event) {
        GuiGraphicsExtractor graphics = event.graphics();
        Draw.text(graphics, MsdfFonts.SF_BOLD, "Hello World", 20, 20, 14.0F, ColorUtil.WHITE);
    }

    @EventTarget
    public void onRender3D(EventRender3D event) {
    }
});
```

### 4. Отрисовка элементов интерфейса (Draw API)

```java
DrawRect panel = DrawRect.create()
        .bounds(x, y, 280.0F, 120.0F)
        .bg(ColorUtil.rgba(17, 24, 39, 238))
        .blur(4)
        .rounding(10.0F)
        .outline(1.0F, ColorUtil.rgba(255, 255, 255, 51))
        .shadow(14.0F, 0.0F, 6.0F, ColorUtil.rgba(0, 0, 0, 136));

panel.render(graphics);

Draw.textWithGlow(graphics, MsdfFonts.SF_BOLD, "Render4U Client", x + 16, y + 16, 15.0F,
        ColorUtil.WHITE, ColorUtil.rgba(168, 85, 247, 136), 0.4F);
Draw.headSelf(graphics, x + 16, y + 42, 32.0F, 8.0F, 1.0F);
```

### 5. Отрисовка в трехмерном мире (Render3D)

```java
Render3D.drawTracer(graphics, targetX, targetY, targetZ, ColorUtil.rgb(56, 189, 248), 1.5F);
Render3D.drawBox2D(graphics, entity.getBoundingBox(), ColorUtil.rgb(34, 197, 94), 1.5F);
Render3D.draw3DBoxBySize(graphics, targetX, targetY, targetZ, 1.0, 2.0, 1.0, ColorUtil.rgba(129, 140, 248, 85), 1.5F);
Render3D.drawNametag(graphics, targetX, targetY + 2.2, targetZ, "Enemy [100 HP]",
        ColorUtil.rgb(239, 68, 68), ColorUtil.rgba(0, 0, 0, 170));
```

### 6. Анимации, счетчики и цветовые градиенты

```java
float dt = AnimUtil.deltaSeconds(lastTimeMs, System.currentTimeMillis());
value = AnimUtil.approach(value, target, dt, 16.0F);

AnimUtil.RollingCounter fpsCounter = AnimUtil.counter(0.24F);
fpsCounter.update(fps, dt);
fpsCounter.renderWithSuffix(graphics, MsdfFonts.SF_MEDIUM, " FPS", x, y, 9.5F, ColorUtil.WHITE);

SpringAnimation scaleAnim = new SpringAnimation(1.0F, 220.0F, 16.0F);
scaleAnim.target(1.2F);
float currentScale = scaleAnim.update();

float progress = Easing.EASE_OUT_CUBIC.ease(animationTime);

Gradient rainbow = Gradient.RAINBOW.angle(45.0F);
int sampledColor = rainbow.sample(0.75F);

int blended = BlendMode.OVERLAY.blend(ColorUtil.rgb(30, 41, 59), ColorUtil.rgb(56, 189, 248));
```

---

## Структура проекта

```
dev/render4u/
├── Constants.java               # Метаданные клиента (геттеры modId, name, version)
├── Render4U.java                # Главный входной класс инициализации мода
├── config/                      # Менеджер сохранения и загрузки конфигурации (JSON)
├── core/event/                  # Событийная шина (EventBus, Priority, EventTarget)
│   └── impl/                    # События (Packet, Input, Key, Mouse, Char, Tick, Display, Render3D)
├── gui/                         # ClickGUI, GuiStyle, OnboardingScreen (первый запуск и API Docs)
│   └── impl/                    # Рендеры карточек, боковой панели, тем и настроек (в т.ч. OrderSettingRender)
├── mixin/                       # Миксины (Connection, Input, Mouse, Keyboard, Minecraft, Window, Render)
├── module/                      # Модульная система, категории, типы настроек
│   ├── impl/                    # Реализации модулей (AutoSprint, ClickGui, HUD)
│   └── setting/                 # Настройки (Boolean, Number, Mode, MultiMode, Color, Keybind, String, Order)
├── render/                      # Графический рендер-движок
│   ├── display/                 # 2D Draw API, шейдерные конвейеры (Pipelines), размытие
│   ├── drag/                    # Менеджер перетаскивания HUD-элементов (DragManager)
│   ├── font/                    # Движки шрифтов MSDF и TTF
│   ├── vulkan/                  # Адаптер совместимости и детекции Vulkan
│   └── world/                   # 3D Render API (проекции матриц, трассеры, боксы)
├── theme/                       # Менеджер базовых, пользовательских и градиентных тем
└── util/                        # AnimUtil, ColorUtil, градиенты, локализация (Lang), KeyUtil
```

---

## Сборка и запуск

### Требования
- **JDK 25** или новее.
- Установленный **Git**.

### Сборка JAR-файла
```bash
git clone https://github.com/Sanderovich2/Render4U.git
cd Render4U
./gradlew build
```
Готовый JAR-файл будет помещен в папку `build/libs/render4u-1.4.0.jar`.

### Запуск в среде разработки

Запуск клиента со стандартным бэкендом (OpenGL):
```bash
./gradlew runClient
```

Запуск клиента с бэкендом **Vulkan**:
```bash
./gradlew runClientVulkan
```

---

## Система конфигурации

Все параметры сохраняются автоматически при изменении, закрытии ClickGUI, остановке клиента и выходе из игры в файл:
```
.minecraft/render4u/config.json
```

Для защиты от повреждения данных при внезапном завершении процесса используется **атомарная запись** (через временный файл и `StandardCopyOption.ATOMIC_MOVE`). Сохраняются как активная тема, так и все созданные пользователем палитры.

### Пример структуры `config.json`:
```json
{
  "uiScale": 0.85,
  "compact": false,
  "onboardingCompleted": true,
  "theme": "purple",
  "customThemes": [],
  "language": "RU",
  "dragOffsets": {},
  "modules": {
    "AutoSprint": {
      "enabled": false,
      "key": 86,
      "settings": {}
    },
    "ClickGUI": {
      "enabled": false,
      "key": 344,
      "settings": {}
    },
    "HUD": {
      "enabled": true,
      "key": 0,
      "settings": {
        "Инфо-бар": true,
        "Порядок инфо-бара": [
          "player",
          "server",
          "ping",
          "fps"
        ],
        "Цвет акцента": "Тема",
        "Кастомный цвет": -10865463,
        "FPS": true,
        "Пинг": true,
        "Сервер": true
      }
    }
  }
}
```

---

## Контакты и лицензия

- **Репозиторий проекта**: [GitHub — Sanderovich2/Render4U](https://github.com/Sanderovich2/Render4U)
- **Связь с разработчиком**: [Telegram — @wtfcrunk](https://t.me/wtfcrunk)

Проект лицензирован под условиями [MIT License](LICENSE). Вы можете свободно модифицировать, распространять и использовать этот код в личных и коммерческих проектах.
