# StudySpace — Bishkek (бэкенд на Java)

Карта мест для учёбы в Бишкеке. Бэкенд — **Java 17 + Spring Boot 3 + H2**, сайт (HTML/CSS/JS) лежит внутри проекта и открывается тем же сервером.

---

## Что где лежит

```
studyspace-java/
├── pom.xml                         ← список библиотек (Maven). По нему IntelliJ всё скачивает
├── Dockerfile                      ← для деплоя на Render
├── .gitignore                      ← что НЕ загружать в GitHub
└── src/main/
    ├── java/kg/studyspace/
    │   ├── StudySpaceApplication.java   ← ЗАПУСК (метод main)
    │   ├── logic/      ← «чистая» логика: часы работы, прогноз загруженности, пароли, расстояния
    │   │   ├── Hours.java       — «Пн–Пт: 08:00–22:00» → открыто ли сейчас, до скольки
    │   │   ├── Forecast.java    — прогноз загруженности по часам + лучшее время
    │   │   ├── Security.java    — хэш паролей и токены входа
    │   │   └── Geo.java         — расстояние «1,2 км», plus-коды парков
    │   ├── service/    ← работа с базой данных (SQL)
    │   │   ├── PlaceLoader.java    — при запуске загружает места из places.csv
    │   │   ├── PlaceService.java   — список мест, фильтры, карточка места
    │   │   ├── UserService.java    — регистрация, вход, профиль (дом / учёба)
    │   │   ├── SocialService.java  — отзывы, «Я здесь», избранное, друзья
    │   │   └── BookingService.java — бронь и демо-оплата
    │   └── web/        ← REST API (адреса /api/...)
    │       ├── AuthController.java    — /api/auth/..., /api/me
    │       ├── PlaceController.java   — /api/places, отзывы, check-in, избранное
    │       ├── SocialController.java  — /api/friends, /api/bookings
    │       ├── MapController.java     — главная страница, /api/config, /api/geocode (2ГИС)
    │       ├── CurrentUser.java       — кто вошёл (по токену)
    │       ├── ApiException.java, ErrorHandler.java — ошибки в виде {"detail": "..."}
    └── resources/
        ├── application.properties  ← настройки (порт, база, ключ 2ГИС)
        ├── schema.sql              ← таблицы базы данных
        ├── data/places.csv         ← 46 мест (правьте здесь)
        └── static/                 ← сайт: index.html, app.js, styles.css, логотип
```

---

## ЧАСТЬ 1. Первый запуск в IntelliJ IDEA (Mac)

### Шаг 1. Распаковать архив
1. Скачайте `StudySpace-java.zip`.
2. Дважды нажмите на него в Finder → появится папка `studyspace-java`.
3. Переложите её туда, где храните учебные проекты (например, `Documents/Projects`).
   Важно: в пути лучше не иметь русских букв и пробелов.

### Шаг 2. Открыть проект
1. Откройте **IntelliJ IDEA**.
2. На стартовом экране нажмите **Open** (если открыт другой проект: меню **File → Open…**).
3. Выберите **папку `studyspace-java`** (ту, в которой лежит `pom.xml`) → **Open**.
4. Если спросит *«Trust and Open Project?»* → **Trust Project**.
5. Если спросит *«Open as Maven project / Load Maven project»* → нажмите **Load**.

👉 Справа внизу появится полоска загрузки — IntelliJ скачивает Spring Boot и H2 из интернета.
В первый раз это 1–5 минут. Дождитесь, пока она исчезнет.

Как проверить, что всё загрузилось: справа на краю окна есть вкладка **Maven** (буква *m*).
Откройте её — внутри должен быть `StudySpace`, ошибок красным быть не должно.
Если вкладки нет: правой кнопкой по `pom.xml` → **Add as Maven Project** (или **Maven → Reload project**).

### Шаг 3. Проверить версию Java (JDK)
Нужна Java **17 или новее**.
1. Меню **File → Project Structure…** (или `⌘ ;`).
2. Слева **Project** → поле **SDK**.
3. Если там стоит 17, 21 или выше — всё хорошо, нажмите **OK**.
4. Если пусто или «8/11»: в списке SDK → **Download JDK…** → Version **21**, Vendor **Eclipse Temurin** (или любой) → **Download** → **OK**.
5. После смены SDK: вкладка Maven → кнопка ⟳ **Reload All Maven Projects**.

### Шаг 4. Первый запуск
1. Слева в дереве проекта откройте: `src → main → java → kg.studyspace → StudySpaceApplication`.
2. Рядом со строкой `public class StudySpaceApplication` есть зелёный треугольник ▶.
   Нажмите его → **Run 'StudySpaceApplication'**.
3. Внизу откроется окно **Run** с логами. Успешный запуск выглядит так:
   ```
   Tomcat started on port 8080 (http) ...
   Started StudySpaceApplication in 3.2 seconds
   StudySpace: загружено мест — 41. Откройте http://localhost:8080
   ```
4. Откройте в браузере **http://localhost:8080** — появится сайт со списком мест.

На этом шаге карта может не загрузиться (нет ключа 2ГИС) — сайт тогда сам переключится на бесплатную карту OpenStreetMap. Ключ добавим в шаге 5.

Остановить сервер: красный квадрат ■ в окне Run. Перезапустить: зелёная стрелка ⟳ там же.

### Шаг 5. Добавить ключ 2ГИС (безопасно, не в код)
Ключ **нельзя** писать в файлы проекта — иначе он попадёт в GitHub. Кладём его в настройки запуска:

1. Сверху справа, рядом с ▶, есть выпадающее меню **StudySpaceApplication** → **Edit Configurations…**
2. Слева выбрана `StudySpaceApplication` (Application).
3. Найдите поле **Environment variables**.
   Если его не видно: **Modify options** → отметьте **Environment variables**.
4. Впишите (без пробелов):
   ```
   TWOGIS_KEY=ваш_ключ_2гис;SECRET_KEY=любая_длинная_строка_123
   ```
   - `TWOGIS_KEY` — ключ из кабинета 2ГИС (тот, что вы создали; действует до 15.01.2027).
   - `SECRET_KEY` — придумайте любую длинную строку. Ею подписываются токены входа.
5. **Apply → OK**, затем перезапустите сервер (■ и ▶).
6. Обновите http://localhost:8080 — теперь карта 2ГИС и поиск адреса в профиле работают.

Проверить: откройте http://localhost:8080/api/config — в `twogis_key` должен быть ваш ключ.

### Шаг 6. Проверить всё на сайте
1. **Войти → Регистрация**: имя, почта, пароль (от 6 символов).
2. Фильтры сверху: *Бесплатно, Wi-Fi, Розетки, Тихо, Открыто сейчас, Можно забронировать*.
3. **Профиль** → укажите адрес дома и учёбы (поиск через 2ГИС или «Выбрать на карте»).
   После этого работают кнопки **«Ближе к дому» / «Ближе к учёбе»**.
4. Откройте место → прогноз загруженности, часы работы, отзывы, кнопка **«Я здесь»**.
5. В коворкинге (например, IT-Hub Technopark) → **Забронировать** → дата, время, часы, люди → **Оплатить … сом** (оплата демонстрационная).
6. **Друзья**: зарегистрируйте второй аккаунт в другом браузере (или в режиме инкогнито),
   отправьте заявку по почте, примите её. Когда друг нажмёт «Я здесь», он появится на карте на 3 часа.

---

## ЧАСТЬ 2. База данных

База H2 хранится в файле `studyspace-db.mv.db` в папке проекта (появится после первого запуска).
Пользователи, отзывы и брони сохраняются между перезапусками. Чтобы начать с нуля — остановите сервер и удалите этот файл.

### Посмотреть базу в браузере (проще всего)
1. Сервер запущен → откройте **http://localhost:8080/h2-console**
2. Заполните:
   - **JDBC URL:** `jdbc:h2:file:./studyspace-db;AUTO_SERVER=TRUE`
   - **User Name:** `sa`
   - **Password:** пусто
3. **Connect** → слева таблицы. Пример запроса: `SELECT * FROM PLACES;`

### Через DBeaver (как вы привыкли)
1. **Новое соединение** → **H2 Embedded** (DBeaver сам скачает драйвер).
2. **Path/URL:** `jdbc:h2:file:/ПОЛНЫЙ/ПУТЬ/к/studyspace-java/studyspace-db;AUTO_SERVER=TRUE`
   (полный путь: правой кнопкой по папке проекта в IntelliJ → **Copy Path/Reference → Absolute Path**).
3. User `sa`, пароль пустой → **Test Connection** → **Готово**.
   Благодаря `AUTO_SERVER=TRUE` можно смотреть базу и при запущенном сервере.

### Таблицы
| Таблица | Что хранит |
|---|---|
| `places` | места (загружаются из `places.csv` при каждом запуске) |
| `users` | пользователи, адрес дома и учёбы |
| `reviews` | отзывы и оценки |
| `checkins` | отметки «Я здесь» (загруженность, шум) |
| `friends` | заявки и друзья |
| `favorites` | избранное |
| `bookings` | брони и статус оплаты |

---

## ЧАСТЬ 3. Координаты мест (теперь автоматически)

При запуске сервер сам ищет координаты по адресу через 2ГИС — **нужен только ключ `TWOGIS_KEY`** (Часть 1, шаг 5).
В окне Run появится строка:
```
StudySpace: координаты — из CSV: 0, по plus-коду: 3, найдено через 2ГИС: 42, из сохранённых: 0, не найдено: 1
```
- Найденные координаты сохраняются в базу (таблица `geo_cache`), следующий запуск быстрый.
- Копия в файле `places-coords.csv` в папке проекта — можно перенести `lat`/`lng` в `places.csv`, чтобы они были у всей команды.
- Если адрес без номера дома («юг города»), сервер ищет место по названию.
- Строка «без координат: …» — эти места впишите вручную: найдите в 2ГИС → правой кнопкой по точке → скопируйте координаты → первое число в `lat`, второе в `lng` (через точку).
- Если 2ГИС поставил точку не туда — тоже впишите координаты вручную: значения из CSV всегда главнее.

Остальные колонки `places.csv`:
- `hours_text` — формат `Пн–Пт: 08:00–22:00; Сб–Вс: 10:00–20:00` или `Пн–Вс: круглосуточно`. После полуночи пишите как есть: `10:00–02:00`.
- `is_free, wifi, sockets, quiet, food, bookable`: `1` = да, `0` = нет, пусто = неизвестно.
- `price_per_hour` и `capacity` — для брони коворкингов (150 сом/ч — примерная цена, уточните).

---

## ЧАСТЬ 3б. Вход через Google

1. https://console.cloud.google.com → войдите → сверху **Select a project → New Project** → имя `StudySpace` → **Create**.
2. Меню ☰ → **APIs & Services → OAuth consent screen** (или **Google Auth Platform**) → **Get started**:
   App name `StudySpace`, ваша почта → **Audience: External** → почта для связи → **Create**.
3. Слева **Clients → Create client** → Application type **Web application**, Name `StudySpace web`.
   **Authorized JavaScript origins → Add URI:** `http://localhost`, `http://localhost:8080` и текущая ссылка cloudflared (`https://….trycloudflare.com`). → **Create**.
4. Скопируйте **Client ID** (заканчивается на `.apps.googleusercontent.com`).
5. Слева **Audience → Publish app** — иначе войти смогут только добавленные тестовые пользователи.
6. IntelliJ → Edit Configurations → Environment variables → допишите `;GOOGLE_CLIENT_ID=ваш_client_id` → перезапуск.

Кнопка «Войти через Google» появится в окне входа. У новой ссылки cloudflared другой адрес — его нужно каждый раз добавлять в пункт 3 (применяется через 1–5 минут).

---

## ЧАСТЬ 4. Загрузка в GitHub (ветка backend)

В IntelliJ (меню **Git**), если репозиторий команды уже склонирован:
1. Скопируйте содержимое `studyspace-java` в папку репозитория (например в подпапку `backend-java/`).
2. Внизу справа нажмите на имя ветки → **New Branch** → `backend` → **Create**.
3. **⌘K** (Commit) → проверьте, что в списке **нет** `studyspace-db.mv.db`, `.env`, папки `target/` → сообщение `Java backend: Spring Boot + H2` → **Commit and Push**.
4. На GitHub → **Compare & pull request** → Наргиз проверяет и сливает.

Через терминал (то же самое):
```bash
git checkout -b backend
git add .
git commit -m "Java backend: Spring Boot + H2"
git push -u origin backend
```

⚠️ Ключ 2ГИС в GitHub не попадает: он только в настройках запуска IntelliJ. Команде отправляйте его лично в сообщении.

---

## ЧАСТЬ 5. Собрать готовый .jar и деплой

### Собрать jar
Вкладка **Maven** → `StudySpace → Lifecycle` → двойной клик **package**.
Готовый файл: `target/studyspace-1.0.0.jar`. Запуск без IntelliJ (в терминале):
```bash
TWOGIS_KEY=ваш_ключ SECRET_KEY=любая_строка java -jar target/studyspace-1.0.0.jar
```

### Деплой на Render (бесплатно)
1. render.com → **New → Web Service** → подключите репозиторий GitHub.
2. **Root Directory:** папка, где лежит `pom.xml` и `Dockerfile` (например `backend-java`).
3. **Runtime / Language:** **Docker** (Render сам найдёт `Dockerfile`).
4. **Environment** → добавьте `TWOGIS_KEY` и `SECRET_KEY`.
5. **Create Web Service** → через 5–10 минут появится ссылка вида `https://studyspace.onrender.com`.
6. В кабинете 2ГИС у ключа → **Ограничения** → добавьте этот домен, чтобы ключом не пользовались другие.

На бесплатном Render база (H2-файл) очищается при каждом перезапуске — для демо на хакатоне это нормально; места снова загрузятся из CSV.

---

## ЧАСТЬ 6. Если что-то не работает

| Проблема | Что делать |
|---|---|
| Красным подчёркнуты `org.springframework...` | Maven не загрузил библиотеки: вкладка Maven → ⟳ Reload. Проверьте интернет. |
| `Port 8080 was already in use` | Сервер уже запущен (остановите ■) или в `application.properties` поменяйте `server.port=8081` и откройте http://localhost:8081 |
| `release version 17 not supported` | Шаг 3: выберите JDK 17 или 21. |
| На сайте «Карта не загрузилась» | Проверьте `TWOGIS_KEY` (шаг 5) и интернет. Список мест работает и без карты. |
| Мест нет на карте | Не задан `TWOGIS_KEY` или 2ГИС не нашёл адрес — смотрите строку «координаты» в окне Run (Часть 3). |
| «Ключ 2ГИС не настроен» при поиске адреса | Не задана переменная `TWOGIS_KEY` или сервер не перезапущен. |
| Ошибка про `studyspace-db` / база занята | Закройте соединение в DBeaver или удалите `studyspace-db.mv.db` при остановленном сервере. |
| После выхода и перезапуска «Нужно войти» | Если менялся `SECRET_KEY`, старые токены недействительны — просто войдите снова. |

---

## API (для фронтендера)

Все ответы — JSON, ошибки — `{"detail": "текст"}`. Вход: заголовок `Authorization: Bearer <token>`.

| Метод | Адрес | Что делает |
|---|---|---|
| GET | `/api/config` | ключ карты и центр Бишкека |
| POST | `/api/auth/register` | `{name, email, password}` → `{token, user}` |
| POST | `/api/auth/login` | `{email, password}` → `{token, user}` |
| GET / PUT | `/api/me` | профиль; PUT `{name?, home?: {lat,lng,label}, study?: {...}}` |
| GET | `/api/places` | фильтры: `q, type, free, wifi, sockets, quiet, open_now, bookable, favorites, near=home/study, lat, lng` |
| GET | `/api/places/{id}` | карточка: часы, прогноз, шум, вместимость |
| GET | `/api/places/{id}/forecast?weekday=0..6` | прогноз на день недели (0 = Пн) |
| GET / POST | `/api/places/{id}/reviews` | отзывы; POST `{rating 1–5, text, tags[]}` |
| POST | `/api/checkins` | «Я здесь»: `{place_id, level: low/mid/high, noise: quiet/normal/loud}` |
| POST / DELETE | `/api/favorites/{id}` | избранное |
| GET | `/api/friends` | `{friends, incoming, outgoing}` |
| POST | `/api/friends/request` | `{email}` |
| POST | `/api/friends/{id}/accept` | принять заявку |
| GET | `/api/friends/checkins` | где друзья за последние 3 часа |
| POST | `/api/bookings` | `{place_id, date, time_from, hours, people}` → предоплата 30% |
| GET | `/api/bookings` | мои брони |
| POST | `/api/bookings/{id}/pay` | демо-оплата |
| POST | `/api/bookings/{id}/cancel` | отмена |
| GET | `/api/geocode?q=` | поиск адреса через 2ГИС |

**Как считается прогноз загруженности:** у каждого типа места (кафе, коворкинг, библиотека, парк) есть типичный профиль по часам и дням недели. Отметки «Я здесь» за последние 4 недели в тот же день и час подмешиваются к профилю, а отметки за последний час сильнее всего влияют на «сейчас». Чем больше людей отмечаются, тем точнее прогноз.

**Оплата — демонстрационная**: деньги не списываются. Для настоящей оплаты подключают платёжный сервис (например, Freedom Pay, PayBox или Mbank) — это следующий шаг после хакатона.
