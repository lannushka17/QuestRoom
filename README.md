# QuestRooms

Система управління квест-кімнатами: бронювання сеансів, облік підказок (Stack) та рейтинг команд за часом проходження.

## Вимоги

- Java 21+
- Maven 3.9+

## Збірка

```bash
mvn clean package -DskipTests
```

Fat JAR: `target/QuestRooms-fat.jar`

## Локальний запуск (dist)

```bash
chmod +x build-dist.sh dist/start.sh
./build-dist.sh
./dist/start.sh
```

На Windows: `dist\start.bat`

## Інсталятори для всіх ОС

Після push у GitHub Actions автоматично збираються інсталятори:

| ОС | Формат |
|----|--------|
| Windows | `.msi` |
| macOS | `.dmg` |
| Linux | `.deb` |

1. Відкрийте вкладку **Actions** у репозиторії.
2. Оберіть workflow **Build Installers**.
3. Завантажте артефакти `QuestRooms-<os>-<installer>`.

Ручний запуск: **Actions → Build Installers → Run workflow**.

## Авторизація за замовчуванням

- Логін: `admin`
- Пароль: `admin123`
