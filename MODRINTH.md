# Better Arrows — для выкладки на Modrinth

**v1.2.0 · 41 JAR в `dist/`.** Для каждого файла указывать его загрузчик и диапазон из [матрицы](stonecutter.properties.toml), а не весь диапазон проекта. [Релиз GitHub](https://github.com/Mixaold/BetterArrows/releases/tag/v1.2.0).

---

Это шаблон для v1.2.0. [Выбор файла](VERSIONS.md) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/betterarrows). Указывай только загрузчики и версии фактически загруженных файлов.

# ЧАСТЬ 1. Поля формы (не часть описания)

| Поле | Значение |
|---|---|
| **Name** | Better Arrows |
| **Slug** | `betterarrows-mixaold` |
| **Summary** | Arrows move with the limb they hit. With the mod on the server, arrows can also bounce off stone and slide across ice. |
| **Type / Loaders** | Mod / Fabric, Quilt, Forge, NeoForge |
| **Game versions** | 1.12.2–26.4.1 |
| **Client side** | **Optional** (Required for stuck-arrow rendering) |
| **Server side** | **Optional** (Required for ricochets, ice sliding, exact server sync) |
| **License** | MIT |
| **Categories** | Game Mechanics, Mobs |

**Зависимости:** Fabric — Fabric API; Quilt — файл Fabric и совместимый API; Forge и NeoForge — без Fabric API. Для NeoForge 1.20.1 используется файл Forge, с 1.20.4 — NeoForge. Cloth Config и Mod Menu — Optional там, где доступны.

**Ссылки в форме:** Source code — `https://github.com/Mixaold/BetterArrows`, Issue tracker — тот же адрес с `/issues`. Wiki и Discord — пусто. Donation — Lava.top (`https://app.lava.top/en/mixaold1337?tabId=donate`) через «Other».

**Client и Server оба Optional:** мод умеет работать как в полном режиме (клиент + сервер), так и только на клиенте (на ванильном/Paper/чужом сервере — локальное отслеживание застрявших стрел и блок-частиц), и только на сервере (ванильные клиенты не кикаются, работают рикошеты/лёд/звуки/блок-частицы).

**Скриншоты в галерею:** стрела в голове зомби, стрелы в двух разных по форме мобах, рикошет от камня, стрела, едущая по льду, экран настроек.

**Иконка проекта:** `icons/Arrow MOD new 512.png`.

---
---

# ЧАСТЬ 2. Описание (English)

Shoot a skeleton in the arm and the arrow moves with that arm. Hit stone at a shallow angle and the arrow can bounce. On ice it slides, and in wool or snow it sticks.

- **Client only** — you see arrows on players and mobs. Your game estimates where each one landed, so a laggy connection can shift the spot. Arrows that landed before you came into view may be missing.
- **Server only** — ricochets, sliding on ice and block impact sounds work. Players without the mod see the usual Minecraft arrow graphics.
- **Both sides or singleplayer** — you get both effects. The server remembers where arrows landed and shares that with players who have the mod.

With Mod Menu installed, open **Better Arrows** to switch individual effects on or off.

Download one JAR for your Minecraft version and loader. Put it in `mods`.

- **Fabric** (1.16.5+): install [Fabric API](https://modrinth.com/mod/fabric-api). **Quilt** (1.18.2+): use the Fabric JAR and a compatible API version.
- **Forge** (including 1.12.2): use the Forge JAR. **NeoForge**: use the Forge JAR on 1.20.1 and the NeoForge JAR from 1.20.4.

[Cloth Config](https://modrinth.com/mod/cloth-config) and [Mod Menu](https://modrinth.com/mod/modmenu) are optional. The mod includes a settings screen without Cloth Config.

# ЧАСТЬ 3. Описание (Русский)

Попал скелету в руку — стрела останется в ней и будет двигаться вместе с рукой. От камня под острым углом стрела может отскочить, по льду проедет, а в шерсти или снегу застрянет.

- **Только у тебя** — видны стрелы в игроках и мобах. Игра сама определяет место попадания, поэтому при большом пинге стрела может немного сместиться. Старые попадания за пределами видимости могут не отображаться.
- **Только на сервере** — работают рикошеты, скольжение по льду и звуки попаданий по разным блокам. У игроков без мода стрелы на теле выглядят как обычно.
- **У тебя и на сервере или в одиночной игре** — работают все эффекты. Сервер запоминает место попадания и передаёт его игрокам с модом.

Отдельные эффекты можно отключить через **Mod Menu → Better Arrows**.

Выбери один файл под свою версию Minecraft и загрузчик. Положи его в папку `mods`.

- **Fabric** (с 1.16.5): нужен [Fabric API](https://modrinth.com/mod/fabric-api). **Quilt** (с 1.18.2): файл Fabric и совместимая версия API.
- **Forge** (включая 1.12.2): файл Forge. **NeoForge**: на 1.20.1 берите файл Forge, с 1.20.4 — NeoForge.

[Cloth Config](https://modrinth.com/mod/cloth-config) и [Mod Menu](https://modrinth.com/mod/modmenu) необязательны. Без Cloth Config работает встроенный экран настроек.

Inspired by [Arrow In The Knee](https://modrinth.com/mod/aitk).
