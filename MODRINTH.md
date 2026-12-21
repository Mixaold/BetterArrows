# Better Arrows — для выкладки на Modrinth

---

# ЧАСТЬ 1. Поля формы (не часть описания)

| Поле | Значение |
|---|---|
| **Name** | Better Arrows |
| **Slug** | `better-arrows` |
| **Summary** | Arrows stick exactly where they hit and stay on the limb they hit — and blocks answer back: ricochets off stone, arrows sliding on ice. |
| **Type / Loader** | Mod / Fabric |
| **Game versions** | 1.21–26.4 |
| **Client side** | **Optional** (Required for stuck-arrow rendering) |
| **Server side** | **Optional** (Required for ricochets, ice sliding, exact server sync) |
| **License** | MIT |
| **Categories** | Game Mechanics, Mobs |

**Зависимости:** Fabric API — Required · Cloth Config — Required · Mod Menu — Optional

**Ссылки в форме:** Source code — `https://github.com/Mixaold/BetterArrows`, Issue tracker — тот же адрес с `/issues`. Wiki и Discord — пусто. Donation — Lava.top (`https://app.lava.top/en/mixaold1337?tabId=donate`) через «Other».

**Client и Server оба Optional:** мод умеет работать как в полном режиме (клиент + сервер), так и только на клиенте (на ванильном/Paper/чужом сервере — локальное отслеживание застрявших стрел и блок-частиц), и только на сервере (ванильные клиенты не кикаются, работают рикошеты/лёд/звуки/блок-частицы).

**Скриншоты в галерею:** стрела в голове зомби, стрелы в двух разных по форме мобах, рикошет от камня, стрела, едущая по льду, экран настроек.

**Иконка проекта:** `icons/Arrow MOD new 512.png`.

---
---

# ЧАСТЬ 2. Описание (English)

## Better Arrows

Arrows stay where they hit, stuck in whatever body part they went into — they swing with the arm,
bend with the leg. Vanilla just counts how many arrows are in you and re-rolls a random spot on a
random body part every single frame: you nail a zombie in the head, and the arrow turns up in its
leg. And on mobs vanilla doesn't draw them at all.

What you shoot at matters too. Graze stone and the arrow skips off; off wood you have to come in
twice as flat. Sand swallows it unless it hits almost sideways. Wool, mud and snow never bounce it,
ever. The steeper the hit, the more speed stays in the block. On ice the arrow slides along the
surface instead of getting kicked off it like glass. And every material has its own hit sound and
its own spray of debris.

| What you shoot | What happens |
|---|---|
| Stone, metal, glass, deepslate | Skips off, even from a fairly straight hit |
| Wood, bamboo, ladders | Skips off too, but you have to shoot flatter |
| Sand, gravel, dirt | Only if it came in razor flat — any straighter and it's swallowed |
| Wool, mud, snow, slime, cobweb | Never bounces, the arrow just sticks |
| Ice | Doesn't bounce — slides along and slowly stops |
| Leaves | Like vanilla: the arrow just stands in them |

Works on players and on any mob, including mobs from other mods. Rejoin and the arrows are still
there, and other players see them too.

**Settings: Mod Menu → Better Arrows.** Anything can be switched off on its own.

### Client vs Server

Works automatically in any setup — never kicks vanilla clients or unmodded servers:

* **Client + Server (or Singleplayer / LAN) — Full experience:** exact server-side hit points, persistence across reloads, synced for everyone, ricochets, ice sliding, material hit sounds, block debris, and sticking through invulnerability frames.
* **Client only (Vanilla / Paper / any server without this mod):** stuck arrows on mobs and players + local block debris particles work client-side via automatic fallback. *Limitations without the server mod:* no ricochets, no ice sliding, no stick-through-i-frames, vanilla block hit sounds, minor drift possible at high ping, arrows stuck before you entered render distance aren't restored, and only you see them.
* **Server only (vanilla clients):** vanilla clients can join freely and get ricochets, ice sliding, material sounds and block particles, with vanilla arrow rendering on bodies.

Fabric · Minecraft 1.21–26.4 · Fabric API · Cloth Config · Mod Menu (optional, for the settings button)

MIT — use it, fork it, put it in your modpack. Arrows on mobs at all were first done by
[Arrow In The Knee](https://modrinth.com/mod/aitk), just not where you actually hit.

---
---

# ЧАСТЬ 3. Описание (Русский)

## Better Arrows

Стрела торчит там, куда воткнулась, и держится за ту часть тела, в которую вошла: рука дёрнулась —
стрела с ней, нога согнулась — и стрела гнётся. А ваниль помнит только, сколько стрел в цели, и
каждый кадр заново кидает кубик: случайное место на случайной части тела. Всадил зомби в голову —
глядь, стрела в ноге. А на мобах ваниль их и вовсе не рисует.

Важно и то, во что ты стреляешь. Стрельни по камню вскользь, почти вдоль стены — стрела чиркнёт и
улетит дальше. С деревом так же, только стрелять надо ещё ровнее. Песок стрелу проглотит, если она
пришла не совсем уж плашмя. Шерсть, грязь и снег не отбрасывают её вообще никогда. Чем прямее попал,
тем сильнее стрела вязнет в блоке. По льду она едет вдоль поверхности, а не отскакивает, как от
стекла. И у каждого материала свой звук удара и своя крошка.

| По чему стреляешь | Что будет |
|---|---|
| Камень, металл, стекло, глубинный сланец | Отскочит, даже если попал довольно прямо |
| Дерево, бамбук, лестницы | Тоже отскочит, но стрелять надо ровнее |
| Песок, гравий, земля | Отскочит, только если прошла впритирку. Чуть прямее — проглотит |
| Шерсть, грязь, снег, слизь, паутина | Не отскакивает никогда, стрела просто втыкается |
| Лёд | Не отскакивает, а едет по льду и постепенно тормозит |
| Листва | Как в обычной игре: стрела торчит в листьях |

Работает на игроках и на любых мобах, хоть из других модов. Перезашёл — стрелы на месте, и другие
игроки их тоже видят.

**Настройки: Mod Menu → Better Arrows.** Что угодно можно выключить по отдельности.

### Клиент и сервер — варианты установки

Мод сам подстраивается под любую схему установки и никогда никого не кикает:

* **Клиент + Сервер (или Одиночная игра / LAN) — полный режим:** точные серверные точки попадания, сохранение после перезахода, синхронизация для всех, рикошеты, скольжение по льду, звуки материалов, крошка блоков и втыкание в кадры неуязвимости.
* **Только клиент (ванильный / Paper / любой сервер без мода):** застрявшие стрелы на мобах и игроках и локальная крошка блоков работают автоматически на стороне клиента. *Ограничения без серверной части:* нет рикошетов, скольжения по льду и втыкания в кадры неуязвимости, звук блока ванильный, при высоком пинге возможно небольшое смещение, старые стрелы (всаженные до твоего прихода) не восстанавливаются, и визуал видишь только ты.
* **Только сервер (ванильные клиенты):** заходят без проблем — работают рикошеты, скольжение по льду, звуки материалов и крошка блоков, а стрелы на теле остаются ванильными.

Fabric · Minecraft 1.21–26.4 · Fabric API · Cloth Config · Mod Menu (по желанию, ради кнопки настроек)

Лицензия MIT — пользуйтесь, форкайте, кладите в сборки. Стрелы на мобах вообще первым показал
[Arrow In The Knee](https://modrinth.com/mod/aitk) — правда, куда попало.
