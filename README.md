<p align="center">
  <img src="media/banner.png" alt="Better Arrows — arrows stay where they hit" width="100%">
</p>

**[v1.2.0 · Download by Minecraft version / Скачать под свою версию](VERSIONS.md)** · [Install](#install) · [Установка](#установка) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/betterarrows)

<p align="center">
  <a href="https://github.com/Mixaold/BetterArrows/issues"><img src="media/btn-issues.png" alt="Report a bug" height="44"></a>
  <a href="https://app.lava.top/en/mixaold1337?tabId=donate"><img src="media/btn-donate.png" alt="Donate" height="44"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/loader-Fabric%20%7C%20Quilt%20%7C%20Forge%20%7C%20NeoForge-dbd0b4?style=flat-square" alt="Fabric, Quilt, Forge, NeoForge">
  <img src="https://img.shields.io/badge/license-MIT-1f5a93?style=flat-square" alt="MIT">
</p>

<p align="center"><b>English</b> · <a href="#русский">Русский</a></p>

---

## About

Shoot a skeleton in the arm and the arrow moves with that arm. Hit stone at a shallow angle and the arrow can bounce. On ice it slides, and in wool or snow it sticks.

- **Client only** — you see arrows on players and mobs. Your game estimates where each one landed, so a laggy connection can shift the spot. Arrows that landed before you came into view may be missing.
- **Server only** — ricochets, sliding on ice and block impact sounds work. Players without the mod see the usual Minecraft arrow graphics.
- **Both sides or singleplayer** — you get both effects. The server remembers where arrows landed and shares that with players who have the mod.

With Mod Menu installed, open **Better Arrows** to switch individual effects on or off.

<details>
<summary>Block types</summary>

| What you shoot | What happens |
|---|---|
| Stone, metal, glass, deepslate | Skips off, even from a fairly straight hit |
| Wood, bamboo, ladders | Skips off too, but you have to shoot flatter |
| Sand, gravel, dirt | Only if it came in razor flat — any straighter and it's swallowed |
| Wool, mud, snow, slime, cobweb | Never bounces, the arrow just sticks |
| Ice | Doesn't bounce — slides along and slowly stops |
| Leaves | Like vanilla: the arrow just stands in them |

</details>

## Install

[Download one JAR](VERSIONS.md) for your Minecraft version and loader. Put it in `mods`.

- **Fabric** (1.16.5+): install [Fabric API](https://modrinth.com/mod/fabric-api). **Quilt** (1.18.2+): use the Fabric JAR and a compatible API version.
- **Forge** (including 1.12.2): use the Forge JAR. **NeoForge**: use the Forge JAR on 1.20.1 and the NeoForge JAR from 1.20.4.

[Cloth Config](https://modrinth.com/mod/cloth-config) and [Mod Menu](https://modrinth.com/mod/modmenu) are optional. The mod includes a settings screen without Cloth Config.

---

## Русский

Попал скелету в руку — стрела останется в ней и будет двигаться вместе с рукой. От камня под острым углом стрела может отскочить, по льду проедет, а в шерсти или снегу застрянет.

- **Только у тебя** — видны стрелы в игроках и мобах. Игра сама определяет место попадания, поэтому при большом пинге стрела может немного сместиться. Старые попадания за пределами видимости могут не отображаться.
- **Только на сервере** — работают рикошеты, скольжение по льду и звуки попаданий по разным блокам. У игроков без мода стрелы на теле выглядят как обычно.
- **У тебя и на сервере или в одиночной игре** — работают все эффекты. Сервер запоминает место попадания и передаёт его игрокам с модом.

Отдельные эффекты можно отключить через **Mod Menu → Better Arrows**.

<details>
<summary>Что происходит при попадании в разные блоки</summary>

| По чему стреляешь | Что будет |
|---|---|
| Камень, металл, стекло, глубинный сланец | Отскочит, даже если попал довольно прямо |
| Дерево, бамбук, лестницы | Тоже отскочит, но стрелять надо ровнее |
| Песок, гравий, земля | Отскочит, только если прошла впритирку. Чуть прямее — проглотит |
| Шерсть, грязь, снег, слизь, паутина | Не отскакивает никогда, стрела просто втыкается |
| Лёд | Не отскакивает, а едет по льду и постепенно тормозит |
| Листва | Как в обычной игре: стрела торчит в листьях |

</details>

### Установка

[Выбери один файл](VERSIONS.md) под свою версию Minecraft и загрузчик. Положи его в папку `mods`.

- **Fabric** (с 1.16.5): нужен [Fabric API](https://modrinth.com/mod/fabric-api). **Quilt** (с 1.18.2): файл Fabric и совместимая версия API.
- **Forge** (включая 1.12.2): файл Forge. **NeoForge**: на 1.20.1 берите файл Forge, с 1.20.4 — NeoForge.

[Cloth Config](https://modrinth.com/mod/cloth-config) и [Mod Menu](https://modrinth.com/mod/modmenu) необязательны. Без Cloth Config работает встроенный экран настроек.

---

## Build

Example: `./gradlew :26.4-fabric:dist` copies the release JAR to `dist/`. See [targets](settings.gradle.kts) and [version ranges](stonecutter.properties.toml). Forge 1.12.2 has its own [build](legacy-1.12.2/build.gradle).

Inspired by [Arrow In The Knee](https://modrinth.com/mod/aitk).

[MIT](LICENSE)

All supported versions share `main`. [Forge 1.12.2](legacy-1.12.2/) builds separately. [Build targets](settings.gradle.kts) · [Version ranges](stonecutter.properties.toml)
