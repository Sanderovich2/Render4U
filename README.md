# Render4U

<p align="center">
  <img src="src/main/resources/assets/render4u/textures/avatar.png" alt="Render4U Avatar" width="128" height="128" />
</p>

<p align="center">
  <strong>Современная модульная клиентская база и рендер-движок нового поколения для Minecraft Fabric (26.4)</strong>
  <br />
  <em>Поддержка Vulkan & OpenGL | Шейдерный SDF-рендеринг | MSDF & TTF шрифты | Mid-GUI Blur, World3D, чат-команды и пресеты конфигов</em>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-26.4-informational?style=flat-square&color=38BDF8" alt="Minecraft 26.4" />
  <img src="https://img.shields.io/badge/Fabric%20Loader-0.20.1-informational?style=flat-square&color=A855F7" alt="Fabric 0.20.1" />
  <img src="https://img.shields.io/badge/Java-25-orange?style=flat-square" alt="Java 25" />
  <img src="https://img.shields.io/badge/Version-1.5.1-blue?style=flat-square" alt="Version 1.5.1" />
  <img src="https://img.shields.io/badge/License-MIT-green?style=flat-square" alt="MIT License" />
</p>

---

## Оглавление

- [Обзор](#обзор)
- [Ключевые возможности](#ключевые-возможности)
- [Встроенные модули](#встроенные-модули)
- [ClickGUI и управление](#clickgui-и-управление)
- [Чат-команды](#чат-команды)
- [Темы оформления](#темы-оформления)
- [Рендер-движок и шейдерная архитектура](#рендер-движок-и-шейдерная-архитектура)
- [Руководство по API (Примеры кода)](#руководство-по-api-примеры-кода)
  - [1. Создание кастомного модуля](#1-создание-кастомного-модуля)
  - [2. Использование системы настроек (Settings)](#2-использование-системы-настроек-settings)
  - [3. Подписка на события (EventBus)](#3-подписка-на-события-eventbus)
  - [4. Отрисовка элементов интерфейса (Draw API)](#4-отрисовка-элементов-интерфейса-draw-api)
  - [5. Отрисовка в трехмерном мире (Render3D и World3D)](#5-отрисовка-в-трехмерном-мире-render3d-и-world3d)
  - [6. Анимации, счетчики и цветовые градиенты](#6-анимации-счетчики-и-цветовые-градиенты)
- [Структура проекта](#структура-проекта)
- [Сборка и запуск](#сборка-и-запуск)
- [Система конфигурации](#система-конфигурации)
- [Контакты и лицензия](#контакты-и-лицензия)

---

## Обзор

**Render4U** — это высокотехнологичная основа для создания современных модификаций и клиентов Minecraft на платформе Fabric 26.4. Проект спроектирован с упором на производительность, чистую архитектуру и визуальное качество.

В основе графической части лежит единый реестр шейдерных конвейеров **`Shaders`** с SDF-геометрией (Signed Distance Field), двухпроходным размытием (**Gaussian / Box Blur** с поддержкой mid-GUI размытия) и мировыми 3D-примитивами **`World3D`**, работающими как под **OpenGL**, так и под **Vulkan**.

---

## Ключевые возможности

### Графический интерфейс (ClickGUI и Onboarding)
- **Плавные анимации (`AnimUtil`)**: единая система интерполяции (`approach`, `stagger`, `easeOutCubic`, `easeOutBack`, `SpringAnimation`), скользящий индикатор выбранной категории, эластичные переключатели и плавное открытие/закрытие окон.
- **Стартовый туториал (`OnboardingScreen`)**: анимированное окно первого запуска с выбором языка (Русский / English), спокойным фоном (`Draw.glow`, разреженная сетка и орбитальные дуги), встроенной документацией по API (`onboarding_docs.json`) с подсветкой синтаксиса, номерами строк, кнопкой копирования сниппета и интерактивными демо-виджетами.
- **Два режима отображения**:
  - `Full` — информативные карточки модулей с превью активных настроек (пиллами параметров).
  - `Compact` — компактный список для быстрого доступа и навигации.
- **Интерактивные элементы**: 8 типов настроек, включая `OrderSetting` для перетаскивания порядка блоков в инфо-баре с кнопкой сброса, быструю привязку клавиш на лету, поиск по модулям и перетаскиваемый по экрану HUD (`DragManager`).
- **Поразрядные счетчики цифр (`RollingCounter`)**: плавный вертикальный скролл цифр при изменении FPS и пинга в инфо-баре с автоподстройкой ширины.
- **Поддержка ввода и масштабирования**: совместимость с SDL/GLFW (ЛКМ, ПКМ, колесико мыши), масштаб UI от `50%` до `150%` (`uiScale: 0.5 – 1.5`, по умолчанию `85%`), RU/EN локализация с синхронизацией языка игры.

### Высокопроизводительный рендер-движок
- **Реестр шейдеров (`Shaders` + `Pipelines`)**: централизованная регистрация и поиск GUI и полноэкранных `RenderPipeline` конвейеров (прямоугольники, контуры, тени, круги/дуги, линии, головы игроков, текстуры, шрифты, размытие).
- **SDF-рендеринг**: безупречная четкость геометрии при любых углах и коэффициентах масштабирования.
- **Mid-GUI Blur (`Blur` + `GuiRendererMixin`)**: корректное размытие панелей не только над 3D-миром, но и поверх ранее отрисованных GUI-элементов того же кадра с автоматическим разделением render pass.
- **Масштабонезависимое отсечение (`DisplayUtil.enableScissor` / `withScissor`)**: точный пересчёт прямоугольников отсечения через текущую матрицу `graphics.pose()`.
- **Система шрифтов MSDF & TTF и ресурсы**:
  - MSDF (Multi-channel Signed Distance Field): семейства SF Pro (Medium, Semibold, Bold), Roboto, иконки и логотипы с поддержкой `\n`, эффектами свечения (`glow`), обводки и градиентов.
  - TTF: векторные TrueType-шрифты через `TTFFontManager` с динамическим расчётом атласа.
  - Текстуры и GIF: декодирование и рендеринг анимированных GIF (`GifDecoder`, `GifTexture`), голов игроков со слоем шапки и корректной очисткой при перезагрузке ресурсов (`F3+T`).

### 3D-рендеринг и мировые оверлеи (`Render3D`, `Render2D`, `World3D`)
- **`Render3D` (матричная проекция и 3D-каркасы)**: проецирование мировых координат в пространство текущего `GuiGraphicsExtractor` (`project`, `projectBox`, `draw3DLine`, `draw3DBox`, `drawBox3D`).
- **`Render2D` (2D-оверлей по мировым координатам)**: трассеры (`drawTracer`, `draw2DLine`), плоские и угловые рамки (`drawBox2D`, `drawCornerBox2D`), проецируемые элементы (`draw2DElement`) и неймтеги (`drawNametag`, `drawDistanceTag`).
- **`World3D` (мировой 3D-рендер через `EventWorld3D`)**: залитые и контурные боксы (`filledBox`, `outlineBox`, `box`), круги, кольца и цилиндры (`filledCircle`, `ring`, `cylinderBand`), линии, стрелки, плоскости и world-space текст с выбором `depthTest` (`true` с тестом глубины или `false` сквозь блоки).
- **`EntityRenderUtil`**: интерполяция хитбоксов по `partialTick` и готовые обёртки под `Render2D`, `Render3D` и `World3D` (`drawEntityBox2D`, `drawEntityBoxWorld`, `drawEntityRingWorld` и др.).

### Модульная архитектура, EventBus и команды
- Быстрый диспетчер событий на базе аннотаций `@EventTarget` и низкоуровневых `MethodHandle`.
- Приоритеты выполнения: `HIGHEST (0)` -> `HIGH (1)` -> `MEDIUM (2)` -> `LOW (3)` -> `LOWEST (4)`.
- События:
  - `EventTick` — игровой тик клиента;
  - `EventKey` — клавиатурный ввод;
  - `EventChar` — ввод символов;
  - `EventMouseButton` — нажатия и отпускания кнопок мыши;
  - `EventMouseScroll` — прокрутка колёсика мыши;
  - `EventPacket` — входящие и исходящие сетевые пакеты;
  - `EventInput` — физический ввод движения игрока;
  - `EventDisplay` — 2D-рендеринг оверлея и HUD;
  - `EventRender3D` — оверлейная 3D→2D проекция;
  - `EventWorld3D` — мировой 3D-рендер в контексте `LevelRenderer`.
- **Чат-команды (`CommandManager`)**: локальные команды с префиксом `.`, нативным выпадающим автодополнением в чате (`CommandSuggestionsMixin`) и кликабельными кнопками в выводе.

### Совместимость с Vulkan и модами оптимизации
- Встроенный `VulkanHelper` определяет активный графический бэкенд и безопасно координирует работу конвейеров.
- Полная совместимость со стеком модов оптимизации Fabric: **Sodium**, **Lithium**, **ImmediatelyFast**, **C2ME**, **MoreCulling**, **Dynamic FPS** и др.

---

## Встроенные модули

| Модуль | Категория | Бинд по умолчанию | Статус по умолчанию | Описание | Настройки |
|---|---|:---:|:---:|---|---|
| **ClickGUI** | `RENDER` | `Right Shift` | Выключен | Графический интерфейс клиента с категориями, поиском, темами и настройками. | Нет |
| **HUD** | `RENDER` | `None` | **Включен** | Перетаскиваемый инфо-бар с логотипом, именем игрока, сервером, пингом и FPS. | - **Инфо-бар** (`Boolean`)<br />- **Порядок инфо-бара** (`Order`: drag-and-drop блоков и сброс)<br />- **Цвет акцента** (`Mode`: Тема / Кастомный)<br />- **Кастомный цвет** (`Color`)<br />- **FPS** (`Boolean`)<br />- **Пинг** (`Boolean`)<br />- **Сервер** (`Boolean`) |
| **AutoSprint** | `MOVEMENT` | `V` | Выключен | Автоматический спринт при движении вперед. | Нет |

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

---

## Чат-команды

При вводе `.` в строке чата автоматически появляется список доступных команд, а далее — подсказки аргументов (имена модулей, клавиш, подкоманд и сохранённых пресетов конфигов) с завершением по `Tab` или клику.

| Команда | Алиасы | Синтаксис | Описание |
|---|---|---|---|
| `.help` | `.h`, `.?` | `.help [command]` | Выводит список команд с кликабельной подстановкой или справку по конкретной команде. |
| `.toggle` | `.t` | `.toggle <module>` | Включает или выключает указанный модуль и помечает конфиг к сохранению. |
| `.bind` | `.b` | `.bind <module> <key / clear>`<br />`.bind list`<br />`.bind clear [module]` | Показывает бинды с кнопками `[Clear]` / `[Clear All]`, назначает или очищает клавиши модулей. |
| `.config` | `.cfg` | `.config <list / save / load / delete> [name]` | Управляет пресетами в `.minecraft/render4u/configs/`. В списке `.cfg list` есть кнопка `[Load]`. |
| `.memory` | `.mem`, `.gc` | `.memory` | Сбрасывает кэш раскладки текста (`TextLayout`), запускает `System.gc()` и выводит освобождённую память. |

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

Рендеринг построен на статических фасадах `Draw` (2D), `Render3D` (3D->2D оверлей) и `World3D` (мировой 3D), взаимодействующих с `DisplayBatcher`, `Shaders` и `Pipelines`.

### Список активных шейдерных конвейеров:
- **`ROUNDED_RECT`** — SDF прямоугольники с произвольным радиусом каждого угла и заливкой (сплошной, градиентной).
- **`OUTLINE`** — независимые контуры для каждой стороны с градиентными переходами.
- **`SHADOW`** — физически корректные мягкие тени и неоновое свечение (`glow`).
- **`BLUR_PANEL` / `BLUR_GAUSSIAN` / `BLUR_DOWNSAMPLE` / `BLUR_UPSAMPLE` / `BLUR_BOX`** — многопроходная система размытия с поддержкой mid-GUI размытия внутри кадра.
- **`CIRCLE` / `LINE`** — сглаженные векторные круги, кольца, дуги (включая переход через `0°`) и линии.
- **`TEXT` / `FONT`** — конвейеры векторных глифов MSDF и растровых шрифтов.
- **`IMAGE` / `HEAD`** — текстурирование элементов со скруглением, GIF и скинами игроков.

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

    @EventTarget(Priority.HIGH)
    public void onTick(EventTick event) {
        if (!isEnabled() || mc.player == null) return;
    }
}
```

### 2. Использование системы настроек (Settings)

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
    public void onDisplay(EventDisplay event) {
        GuiGraphicsExtractor graphics = event.graphics();
        Draw.text(graphics, MsdfFonts.SF_BOLD, "Hello World", 20, 20, 14.0F, ColorUtil.WHITE);
    }

    @EventTarget
    public void onWorld3D(EventWorld3D event) {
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

DisplayUtil.withScissor(graphics, x, y, 280.0F, 120.0F, () -> {
    panel.render(graphics);
    Draw.textWithGlow(graphics, MsdfFonts.SF_BOLD, "Render4U Client", x + 16, y + 16, 15.0F,
            ColorUtil.WHITE, ColorUtil.rgba(168, 85, 247, 136), 0.4F);
    Draw.headSelf(graphics, x + 16, y + 42, 32.0F, 8.0F, 1.0F);
});
```

### 5. Отрисовка в трехмерном мире (Render3D и World3D)

В `EventRender3D` (проекция 3D -> 2D через `Render3D` и 2D-оверлеи через `Render2D`):

```java
Vector2f screen = Render3D.project(graphics, targetX, targetY, targetZ);
Render3D.drawBox3D(graphics, entity.getBoundingBox(), ColorUtil.rgb(56, 189, 248), 1.5F);
Render2D.drawTracer(graphics, targetX, targetY, targetZ, ColorUtil.rgb(56, 189, 248), 1.5F);
Render2D.drawBox2D(graphics, entity.getBoundingBox(), ColorUtil.rgb(34, 197, 94), 1.5F);
Render2D.drawDistanceTag(graphics, "Enemy", targetX, targetY + 2.2, targetZ, ColorUtil.rgba(0, 0, 0, 170));
```

В `EventWorld3D` (нативные мировые 3D-примитивы с контролем `depthTest`):

```java
World3D.box(entityBox, ColorUtil.rgba(56, 189, 248, 48), ColorUtil.rgb(56, 189, 248), 1.5F, false);
World3D.ring(pos, 0.9F, ColorUtil.rgb(168, 85, 247), 2.0F, true);
World3D.cylinderBand(pos, 0.85F, 0.35F, 36, ColorUtil.rgba(168, 85, 247, 70), true);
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

Gradient rainbow = Gradient.RAINBOW.angle(45.0F);
int sampledColor = rainbow.sample(0.75F);
```

---

## Структура проекта

```
dev/render4u/
├── Constants.java               # Метаданные клиента (версия из FabricLoader)
├── Render4U.java                # Главный входной класс инициализации мода
├── command/                     # Чат-команды (Command, CommandManager)
│   └── impl/                    # Help, Toggle, Bind, Config, Memory
├── config/                      # Конфиг-менеджер (config.json и configs/*.json)
├── core/event/                  # Событийная шина (EventBus, Priority, EventTarget)
│   └── impl/                    # События (Packet, Input, Key, Mouse, Char, Tick, Display, Render3D, World3D)
├── gui/                         # ClickGUI, GuiStyle, OnboardingScreen (документация и превью)
│   └── impl/                    # Рендеры карточек, боковой панели, тем и настроек
├── mixin/                       # Миксины (ClientPacketListener, CommandSuggestions, Connection, Render и др.)
├── module/                      # Модульная система, категории, типы настроек
│   ├── impl/                    # Реализации модулей (AutoSprint, ClickGui, HUD)
│   └── setting/                 # Настройки (Boolean, Number, Mode, MultiMode, Color, Keybind, String, Order)
├── render/                      # Графический рендер-движок
│   ├── display/                 # 2D Draw API, реестр Shaders, Pipelines, Blur, DisplayUtil (scissor)
│   ├── drag/                    # Менеджер перетаскивания HUD-элементов (DragManager)
│   ├── font/                    # Движки шрифтов MSDF и TTF
│   ├── vulkan/                  # Адаптер совместимости и детекции Vulkan
│   └── world/                   # Render3D (проекция), Render2D (2D-оверлеи) и World3D (depthTest)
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
Готовый JAR-файл будет помещен в папку `build/libs/render4u-1.5.1.jar`.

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

Основные настройки сохраняются автоматически в файл:
```
.minecraft/render4u/config.json
```
Именованные пресеты (`.cfg save <name>`, `.cfg load <name>`, `.cfg list`, `.cfg delete <name>`) хранятся отдельно в:
```
.minecraft/render4u/configs/<name>.json
```

Для защиты от повреждения данных используется **атомарная запись** (`StandardCopyOption.ATOMIC_MOVE`). При загрузке пресета `onboardingCompleted` и текущий язык интерфейса сохраняются.

### Пример структуры `config.json`:
```json
{
  "uiScale": 0.85,
  "compact": false,
  "onboardingCompleted": true,
  "activePreset": "default",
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
