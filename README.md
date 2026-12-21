<p align="center">
  <img src="media/banner.png" alt="Better Arrows — arrows stay where they hit" width="100%">
</p>

<p align="center">
  <a href="https://modrinth.com/mod/betterarrows-mixaold"><img src="media/btn-modrinth.png" alt="Download on Modrinth" height="44"></a>
  <a href="https://github.com/Mixaold/BetterArrows/issues"><img src="media/btn-issues.png" alt="Report a bug" height="44"></a>
  <a href="https://app.lava.top/en/mixaold1337?tabId=donate"><img src="media/btn-donate.png" alt="Donate" height="44"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/loader-Fabric-dbd0b4?style=flat-square" alt="Fabric">
  <img src="https://img.shields.io/badge/minecraft-1.21%E2%80%9326.4-1f5a93?style=flat-square" alt="Minecraft 1.21–26.4">
  <img src="https://img.shields.io/badge/side-client_or_both-0f2f52?style=flat-square" alt="Client-only or client and server">
  <img src="https://img.shields.io/badge/license-MIT-1f5a93?style=flat-square" alt="MIT">
</p>

<p align="center"><b>English</b> · <a href="#русский">Русский</a></p>

---

## About

Arrows stay where they hit, stuck in whatever body part they went into — they swing with the arm,
bend with the leg. Vanilla just counts how many arrows are in you and re-rolls a random spot on a
random body part every single frame: you nail a zombie in the head, and the arrow turns up in its
leg. And on mobs vanilla doesn't draw them at all.

Works on players and on any mob, including mobs from other mods. Rejoin and the arrows are still
there, and other players see them too.

## Blocks react too

What you shoot at matters too. The steeper the hit, the more speed stays in the block. Every material
has its own hit sound and its own spray of debris.

| What you shoot | What happens |
|---|---|
| Stone, metal, glass, deepslate | Skips off, even from a fairly straight hit |
| Wood, bamboo, ladders | Skips off too, but you have to shoot flatter |
| Sand, gravel, dirt | Only if it came in razor flat — any straighter and it's swallowed |
| Wool, mud, snow, slime, cobweb | Never bounces, the arrow just sticks |
| Ice | Doesn't bounce — slides along and slowly stops |
| Leaves | Like vanilla: the arrow just stands in them |

The angles on the banner are the default windows, measured from the surface: a ricochet is allowed up
to 35° on stone, about 19° on wood and about 9° on sand; an arrow slides on ice up to 40°.

Each part can be switched off on its own: **Mod Menu → Better Arrows**.

## Install

Needs [Fabric API](https://modrinth.com/mod/fabric-api) and
[Cloth Config](https://modrinth.com/mod/cloth-config). [Mod Menu](https://modrinth.com/mod/modmenu)
is optional — it just adds the settings button.

### Client vs Server

The mod adapts automatically depending on where it is installed:

- **Client + Server (or Singleplayer / LAN) — Full experience:** exact server-authoritative hit points
  and bone anchoring on all players and mobs, persistence across reloads and reconnects, sync to all
  players, block ricochets, ice sliding, material impact sounds, block crumble particles, and sticking
  through invulnerability frames.
- **Client only (Vanilla / Paper / Fabric server without the mod):** safe to join (never kicks).
  Automatically switches to client-side fallback: stuck arrows on players and mobs are tracked and
  pinned locally from flying arrow trajectories, and local block-crumble particles still spawn.
  *Limitations without the server mod:* no ricochets, no ice sliding, no stick-through-i-frames,
  vanilla block hit sounds, minor placement drift possible at high ping, arrows stuck *before* you
  came into range cannot be reconstructed, and only you see the stuck arrows.
- **Server only (vanilla clients without the mod):** safe to join (never kicks). Vanilla clients still
  get server-side ricochets, ice sliding, material sounds and block particles, with vanilla arrow
  rendering on bodies.

## Build

```
./gradlew build
```

The jar lands in `build/libs/` — the plain one, not `-sources`.

## License

[MIT](LICENSE). Mobs getting visible stuck arrows at all was first done by
[Arrow In The Knee](https://modrinth.com/mod/aitk), with vanilla's random placement; this one tracks
the real hit point.

---

<p align="center"><a href="#about">English</a> · <b>Русский</b></p>

## Русский

### О моде

Стрела торчит там, куда воткнулась, и держится за ту часть тела, в которую вошла: рука дёрнулась —
стрела с ней, нога согнулась — и стрела гнётся. А ваниль помнит только, сколько стрел в цели, и
каждый кадр заново кидает кубик: случайное место на случайной части тела. Всадил зомби в голову —
глядь, стрела в ноге. А на мобах ваниль их и вовсе не рисует.

Работает на игроках и на любых мобах, хоть из других модов. Перезашёл — стрелы на месте, и другие
игроки их тоже видят.

### Блоки тоже реагируют

Важно и то, во что ты стреляешь. Чем прямее попал, тем сильнее стрела вязнет в блоке. У каждого
материала свой звук удара и своя крошка.

| По чему стреляешь | Что будет |
|---|---|
| Камень, металл, стекло, глубинный сланец | Отскочит, даже если попал довольно прямо |
| Дерево, бамбук, лестницы | Тоже отскочит, но стрелять надо ровнее |
| Песок, гравий, земля | Отскочит, только если прошла впритирку. Чуть прямее — проглотит |
| Шерсть, грязь, снег, слизь, паутина | Не отскакивает никогда, стрела просто втыкается |
| Лёд | Не отскакивает, а едет по льду и постепенно тормозит |
| Листва | Как в обычной игре: стрела торчит в листьях |

Углы на баннере — стандартные значения, отсчитываются от поверхности: рикошет от камня — до 35°, от
дерева — примерно до 19°, от песка — примерно до 9°; по льду стрела едет при угле до 40°.

Каждую часть можно выключить отдельно: **Mod Menu → Better Arrows**.

### Установка

Нужны [Fabric API](https://modrinth.com/mod/fabric-api) и
[Cloth Config](https://modrinth.com/mod/cloth-config). [Mod Menu](https://modrinth.com/mod/modmenu)
по желанию — он только добавляет кнопку настроек.

### Клиент и сервер — как работает в разных вариантах

Мод сам подстраивается под то, где он установлен:

- **Клиент + Сервер (или Одиночная игра / LAN) — полный режим:** точные серверные точки попадания и
  привязка к костям на игроках и любых мобах, сохранение после перезахода, синхронизация для всех,
  рикошеты от блоков, скольжение по льду, звуки материалов, крошка блоков и втыкание во время кадров
  неуязвимости.
- **Только клиент (ванильный / Paper / Fabric-сервер без мода):** заходит спокойно, не кикает.
  Автоматически включается локальная адаптация: застрявшие стрелы на мобах и игроках отслеживаются и
  крепятся на нужную часть тела по траектории летящей стрелы, плюс работают локальные частицы крошки
  при попадании в блоки. *Ограничения без серверной части:* нет рикошетов, скольжения по льду и
  втыкания в кадры неуязвимости (физику стрел решает сервер), звук попадания в блок остаётся ванильным,
  при высоком пинге возможно лёгкое смещение стрелы, стрелы, всаженные *до* того как ты подошёл к мобу,
  не восстанавливаются, и визуал видишь только ты.
- **Только сервер (ванильные клиенты без мода):** заходят спокойно, не кикает. Работают серверные
  рикошеты, скольжение по льду, звуки материалов и крошка блоков, но стрелы на теле остаются ванильными.

### Сборка

```
./gradlew build
```

Готовый jar появится в `build/libs/` — обычный, не `-sources`.

### Лицензия

[MIT](LICENSE). Видимыми на мобах застрявшие стрелы первым сделал
[Arrow In The Knee](https://modrinth.com/mod/aitk), со случайным расположением из ванили; этот
отслеживает реальную точку попадания.
