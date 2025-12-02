# 🔨 Инструкции по сборке EpicWorldCore

**Автор:** FX_MOLI  
**Версия:** 1.0.0  
**Paper:** 1.21.8+

---

## 📋 Предварительные требования

### Необходимое программное обеспечение:
- **Java JDK 17** или выше
- **Apache Maven 3.6+**
- **IntelliJ IDEA** (рекомендуется) или другая IDE
- **Paper сервер 1.21.8** для тестирования

### Проверка установки:
```bash
java --version     # Должно показать Java 17+
mvn --version      # Должно показать Maven 3.6+
```

---

## 🚀 Быстрая сборка

### 1. Сборка JAR файла:
```bash
cd EpicWorldCore
mvn clean package
```

### 2. Результат:
Готовый файл будет в: `target/EpicWorldCore-1.0.0.jar`

---

## 🔧 Подробная сборка

### Шаг 1: Очистка проекта
```bash
mvn clean
```

### Шаг 2: Компиляция
```bash
mvn compile
```

### Шаг 3: Тестирование (опционально)
```bash
mvn test
```

### Шаг 4: Создание JAR
```bash
mvn package
```

### Шаг 5: Установка в локальный репозиторий
```bash
mvn install
```

---

## 🏗️ Сборка в IntelliJ IDEA

### 1. Открытие проекта:
1. Открыть IntelliJ IDEA
2. File → Open → Выбрать папку `EpicWorldCore`
3. Подождать индексации Maven

### 2. Настройка проекта:
1. File → Project Structure
2. Project Settings → Project
3. Project SDK: Java 17
4. Project language level: 17

### 3. Сборка через IDE:
1. Открыть Maven панель (справа)
2. EpicWorldCore → Lifecycle → clean
3. EpicWorldCore → Lifecycle → package

---

## 📦 Установка на сервер

### 1. Подготовка сервера:
- Скачать Paper 1.21.8 с https://papermc.io/
- Создать папку для сервера
- Запустить сервер первый раз для генерации файлов

### 2. Установка плагина:
1. Скопировать `EpicWorldCore-1.0.0.jar` в папку `plugins/`
2. Перезапустить сервер
3. Плагин создаст папку `plugins/EpicWorldCore/`
4. Настроить `config.yml` по необходимости

---

## ⚙️ Конфигурация Maven

### pom.xml содержит:
- **Paper API 1.21.1** (совместимо с 1.21.8)
- **Java 17** компиляция
- **Maven Shade Plugin** для создания fat JAR
- **UTF-8** кодировка для русских сообщений

### Зависимости:
```xml
<dependency>
    <groupId>io.papermc.paper</groupId>
    <artifactId>paper-api</artifactId>
    <version>1.21.1-R0.1-SNAPSHOT</version>
    <scope>provided</scope>
</dependency>
```

---

## 🐛 Устранение проблем

### Проблема: "Cannot find symbol"
**Решение:**
```bash
mvn clean
mvn dependency:resolve
mvn compile
```

### Проблема: "Java version mismatch"
**Решение:**
1. Убедиться что JAVA_HOME указывает на JDK 17
2. В IDE настроить Project SDK на Java 17

### Проблема: "Plugin not loading"
**Решение:**
1. Проверить что используется Paper, а не Bukkit/Spigot
2. Проверить версию Paper (должна быть 1.21+)
3. Посмотреть логи сервера для ошибок

### Проблема: "Encoding issues with Russian text"
**Решение:**
1. Убедиться что IDE использует UTF-8
2. В IntelliJ: Settings → Editor → File Encodings → все поставить на UTF-8

---

## 📁 Структура проекта

```
EpicWorldCore/
├── pom.xml                           # Maven конфигурация
├── README.md                         # Документация
├── BUILD_INSTRUCTIONS.md             # Эти инструкции
├── src/
│   └── main/
│       ├── java/
│       │   └── com/fx_moli/epicworldcore/
│       │       ├── EpicWorldCore.java        # Главный класс
│       │       ├── commands/                 # Команды
│       │       ├── listeners/                # Обработчики событий
│       │       ├── managers/                 # Менеджеры систем
│       │       ├── tasks/                    # Задачи
│       │       └── utils/                    # Утилиты
│       └── resources/
│           ├── plugin.yml            # Метаданные плагина
│           └── config.yml            # Конфигурация по умолчанию
└── target/                          # Результаты сборки (создается Maven)
```

---

## 🧪 Тестирование

### Запуск тест-сервера:
1. Создать папку `test-server/`
2. Скачать `paper-1.21.8.jar`
3. Создать `start.bat`:
```batch
@echo off
java -Xmx2G -Xms1G -jar paper-1.21.8.jar nogui
pause
```
4. Запустить сервер
5. Скопировать собранный плагин в `plugins/`
6. Перезапустить сервер

### Базовое тестирование:
```
/ewc help              # Проверить основные команды
/energy info           # Проверить систему энергии
/magic fireball        # Тестировать магию
/rune info             # Проверить руны
/dungeon list          # Проверить подземелья
```

---

## 📈 Производительность

### Оптимизация сборки:
```bash
mvn clean package -DskipTests              # Пропустить тесты
mvn clean package -T 4                     # Многопоточная сборка
mvn clean package -q                       # Тихий режим
```

### Профилирование:
```bash
mvn clean package -X                       # Подробный вывод
mvn dependency:tree                         # Показать зависимости
mvn help:effective-pom                      # Показать итоговый POM
```

---

## 📚 Дополнительные ресурсы

### Документация:
- [Paper API Docs](https://docs.papermc.io/)
- [Maven Guide](https://maven.apache.org/guides/)
- [Bukkit Plugin Tutorial](https://bukkit.fandom.com/wiki/Plugin_Tutorial)

### Полезные команды Maven:
```bash
mvn dependency:analyze                      # Анализ зависимостей
mvn versions:display-dependency-updates     # Обновления зависимостей
mvn clean package -Dcheckstyle.skip        # Пропустить проверки стиля
```

---

## ✅ Checklist для релиза

- [ ] Все тесты проходят
- [ ] Нет ошибок компиляции
- [ ] Плагин загружается на тест-сервере
- [ ] Все команды работают
- [ ] Конфиг корректно создается
- [ ] Русские сообщения отображаются правильно
- [ ] Сохранение данных игроков работает
- [ ] Нет ошибок в логах сервера

---

**Создано для FX_MOLI**  
**EpicWorldCore v1.0.0**  
**Paper 1.21.8 Compatible**