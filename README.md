# Azimuth

Android-приложение для сравнения стран и выбора места для жизни, обучения и удалённой работы,
вместе с серверной частью на FastAPI.

## Возможности

- Каталог стран с поиском и фильтрацией по региону.
- Карточка страны: показатели, рейтинги purchasing power и HDI, экономическая динамика (IMF WEO),
  новости, справочная информация.
- Персональные рекомендации: приоритеты 1–10 по 12 критериям, отдельная целевая температура,
  объяснение вклада каждого критерия.
- Поиск стран, похожих на выбранную или текущую (по геолокации при разрешении).
- Избранное с пользовательскими папками, профиль, переключение языка и темы.

## Стек

| Часть | Технологии |
|---|---|
| Android (`azimuth-mobile/`) | Kotlin, Jetpack Compose, MVVM + Clean Architecture, Hilt, Retrofit, Room, DataStore, Coil, MapLibre |
| Backend (`azimuth-backend/`) | Python, FastAPI, SQLAlchemy, PostgreSQL, Alembic, pandas/numpy, pytest |
| Данные | Numbeo-индексы, CMYK CSV за активный год, IMF WEO, Currents, Frankfurter, Open-Meteo Archive, UNDP HDI |

## Структура репозитория

```
azimuth-mobile/     Android-приложение (модуль :app)
azimuth-backend/    FastAPI-сервер, миграции, тесты, данные
docs/               проектная документация, OpenAPI, диаграммы, презентация
.github/workflows/  CI (UI-тесты на эмуляторе)
```

## Требования

- JDK 21 (например, Android Studio JBR). Системный JDK 25 не поддерживается Gradle 8.13.
- Android SDK 36 (compileSdk/targetSdk 36, minSdk 24).
- Python 3.11+.
- PostgreSQL 14+ или доступ к серверной БД; для локальных тестов backend достаточно SQLite.

## Запуск серверной части

```powershell
cd azimuth-backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

Создайте `.env` (файл не коммитится):

```env
DATABASE_URL=postgresql+psycopg://user:password@localhost:5432/azimuth
JWT_SECRET_KEY=your-secret-key
CURRENTS_API_KEY=optional
```

Подготовка базы и запуск:

```powershell
python -m alembic upgrade head
python seed_data.py
python -m uvicorn app.main:app --reload
```

API доступно на `http://localhost:8000/api/v1`, документация — `http://localhost:8000/docs`.

Docker:

```powershell
docker build -t azimuth-backend .
docker run -p 10000:10000 --env-file .env azimuth-backend
```

## Тесты

```powershell
# Android unit-тесты (131 тест) и покрытие Kover
cd azimuth-mobile
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:koverHtmlReport
# отчёт: app/build/reports/kover/html/index.html

# Android UI-тесты (нужен эмулятор или подключённое устройство)
.\gradlew.bat :app:connectedDebugAndroidTest

# Backend
cd azimuth-backend
$env:DATABASE_URL = "sqlite:///:memory:"
$env:JWT_SECRET_KEY = "test-secret-for-unit-tests"
python -m pytest app/tests app/recsys/tests.py -q
```

UI-тесты также запускаются в GitHub Actions на эмуляторе (`.github/workflows/ui-tests.yml`).

## Документация

- `docs/01-idea.docx` … `docs/07-server-testing.docx` — проектные документы по этапам.
- `docs/08-app-testing.docx` — тест-план, тест-кейсы, трассировка, баг-репорты.
- `docs/09-general-report.docx` — общий отчёт по проекту.
- `docs/10-presentation.pptx` — краткая презентация.
- `docs/openapi.yaml` — контракт REST API.
- `docs/*.drawio`, `docs/er-diagram.mmd` — диаграммы.
