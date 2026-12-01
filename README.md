# RegionBGM

RegionBGM 是 Paper 26.3 伺服器用的區域背景音樂插件：在不同區域、不同時段播放不同的音樂，可以用原版唱片，也可以放自己的 .ogg 音檔。自訂音樂會自動打包成材質包，交給 [MCPackHub](https://github.com/clre20/MCPackHub) 和其他插件的材質包合併後發送，Java 版與基岩版（Geyser）都支援。音樂不是一直播，每首之間會隨機停一段時間，也可以設定某些時段完全沒有配樂。

> **版本檢查提示**：若伺服器有安裝 [HttpHub](https://github.com/clre20/HttpHub)，本插件自動由 HttpHub 集中處理版本檢查與管理員登入通知，避免各插件自開連線與背景執行緒。

## 功能特性

* **區域**：
  * 長方體區域：用 `/bgm pos1`、`/bgm pos2` 站在兩個角落選取，或在箱子介面把角落設成自己站的位置。
  * 整個世界：可以當作最底層的預設配樂，例如主世界、地獄各一套。
  * 區域重疊時，優先度數字大的優先；一樣大時範圍小的優先，所以城裡的商店會蓋過整座城。
  * 不需要 WorldGuard。
* **播放清單**：
  * 三種模式：依序輪播、洗牌（每輪打亂順序，每首播一次）、隨機（每首隨機挑，可能重複）。
  * 一條規則可以選多個播放清單，一個清單播完一輪就換下一個。
  * 播放清單可以用 `/` 分資料夾，例如 `town/day`。
* **時段規則與無配樂時段**：
  * 每個區域可以有多條規則，由上往下找，第一條條件都符合的生效；都不符合時沒有配樂。
  * 條件可以是遊戲內時間（例如 `13000-1000` 代表晚上）、現實時間（例如 `02:00-06:00`），或兩個都設。
  * 規則可以設成「無配樂」，例如每天深夜不播。
  * 每首之間的空檔可以逐區設定，例如 `30-120` 秒每次隨機，不會一直播。
* **音樂來源**：
  * 原版唱片：內建每張唱片的長度，直接選就能用。
  * 其他原版音效（例如生態域音樂）：自己輸入長度後也能加入。
  * 自訂音樂：把 .ogg（Ogg Vorbis）放進 `plugins/RegionBGM/sounds/`，可用子資料夾分類，中文檔名也可以；長度自動讀取。
* **換區域**：
  * 舊音樂停止後隔一小段時間（預設 1 秒）再播新的；新區域的清單裡也有正在播的這首時不會打斷。
  * 伺服器只能開始與停止音效，無法在播放中改音量，所以沒有真正的漸強漸弱；想要淡入淡出，建議直接做在 .ogg 檔案裡。
* **音量**：
  * 玩家不能在插件裡關掉或調整，用自己客戶端的音量滑桿調。
  * 預設在「音樂」滑桿，每個區域可以改成「唱片機／音符盒」、「環境」等。
  * 音樂跟著玩家播放，走動時不會因為距離變小聲。
* **原版背景音樂**：
  * 我們的音樂開始時，先停掉客戶端正在播的原版背景音樂，播放期間也會定時再停一次。
  * 可以開啟「用材質包把原版背景音樂換成無聲」（`vanilla-music.silence-with-pack`，預設關閉；只影響 Java 版，會影響整個伺服器）。
* **材質包（MCPackHub）**：
  * 自訂音樂打包成 Java 版與基岩版材質包，交給 MCPackHub 合併發送；內容沒變時雜湊值不變，玩家不用重新下載。
  * 玩家載入材質包後才會播自訂音樂；還沒載入或拒絕下載時只播原版音樂。
  * 沒有安裝 MCPackHub 時，原版音樂照常播放，自訂音樂會略過，後台會提醒。
* **箱子介面管理**：
  * 管理員輸入 `/bgm` 開啟，可以新增與編輯區域、優先度、音量滑桿、曲間空檔、時段規則、播放清單與曲目，也能試聽。
  * 所有點擊一律只接受左鍵，右鍵、Shift、數字鍵與拖曳都會被取消。
  * 名稱、時段等文字在聊天室輸入，輸入內容不會被其他玩家看到。
  * 介面帶有插件識別（自訂 `InventoryHolder` 與 `regionbgm:gui` 標籤），方便其他插件辨識。
* **儲存**：
  * 區域存在 `regions/`、播放清單存在 `playlists/`，一個一個 .yml，都可以用子資料夾分類，也能手動編輯後 `/bgm reload`。
  * 修改只在記憶體標記，每 5 秒把有變的寫回一次，關服時一定會存。
* **效能**：
  * 每 0.5 秒（可設定）檢查一次玩家所在區域，不監聽移動事件；區域依區塊建立索引，只檢查附近的區域。
  * 讀檔、掃描音檔、打包都在一條背景執行緒；播放時只查記憶體。
  * 玩家狀態以 UUID 記錄，離線時清除。
* **所有文字都可自訂**：
  * 聊天訊息、介面標題、按鈕、物品名稱與描述、後台訊息全部放在 `messages.yml`，支援變數替換。
  * `config.yml` 與 `messages.yml` 缺少的項目會在啟動與 `/bgm reload` 時自動補上，保留原本的值與註解。
* **版本檢查**：
  * 啟動時在背景向 GitHub Releases 檢查一次，也可以用 `/bgm version` 手動檢查；結果快取 10 分鐘，不會定時輪詢。
  * 有新版本時，具有 `regionbgm.version` 權限的管理員登入 3 秒後會收到提醒；兩項功能都能在 `config.yml` 關閉。

## 指令與權限

本插件主指令為 `/regionbgm`。

| 指令 | 說明 | 執行端 | 權限節點 | 預設 |
| :--- | :--- | :--- | :--- | :--- |
| `/bgm help` | 顯示指令說明 | 遊戲內 / 控制台 | `regionbgm.help` | 所有人 |
| `/bgm info` | 查看目前所在區域與正在播放的音樂 | 僅限玩家 | `regionbgm.info` | 所有人 |
| `/bgm` 或 `/bgm gui` | 開啟管理介面 | 僅限玩家 | `regionbgm.admin` | OP |
| `/bgm pos1`、`/bgm pos2` | 把區域的兩個角落設成你站的位置 | 僅限玩家 | `regionbgm.admin` | OP |
| `/bgm create <名稱> [世界]` | 新增區域：有選角落時用選取範圍；指定世界或沒選角落時是整個世界 | 遊戲內 / 控制台（控制台要指定世界） | `regionbgm.admin` | OP |
| `/bgm edit <名稱>` | 開啟區域的編輯介面 | 僅限玩家 | `regionbgm.admin` | OP |
| `/bgm delete <名稱>` | 刪除區域 | 遊戲內 / 控制台 | `regionbgm.admin` | OP |
| `/bgm list` | 列出所有區域（依優先順序） | 遊戲內 / 控制台 | `regionbgm.admin` | OP |
| `/bgm playlist <create\|delete> <名稱>` | 新增或刪除播放清單 | 遊戲內 / 控制台 | `regionbgm.admin` | OP |
| `/bgm reload` | 重新載入設定、區域、播放清單與音樂庫 | 遊戲內 / 控制台 | `regionbgm.reload` | OP |
| `/bgm version` | 查看版本並檢查更新 | 遊戲內 / 控制台 | `regionbgm.version` | OP |

> 指令別名：`/bgm`、`/rbgm` 等同 `/regionbgm`。`regionbgm.*` 包含以上全部權限。

## 使用範例

### 1. 整個主世界的預設配樂
```bash
/bgm create 主世界 world
```
在 `/bgm` 介面點「主世界」→「時段規則」→「規則 #1」→「播放清單」→「新增播放清單並加入」，輸入 `day`，再到「播放清單」把唱片加進 `day`。

### 2. 城鎮：白天、晚上不同，深夜不播
1. 站在城鎮兩個對角輸入 `/bgm pos1`、`/bgm pos2`，再輸入 `/bgm create town`（優先度預設 10，會蓋過整個世界的配樂）。
2. 在介面的「時段規則」依序設定：
   * 規則 #1：現實時段 `02:00-06:00`，無配樂：開啟。
   * 規則 #2：遊戲時段 `13000-0`，播放清單 `town/night`。
   * 規則 #3：不設條件，播放清單 `town/day`、`town/festival`（兩個清單輪流）。
3. 「曲間空檔」輸入 `30-120`，每首之間隨機停 30～120 秒。

### 3. 加入自訂音樂
1. 把 .ogg 放進 `plugins/RegionBGM/sounds/`，例如 `sounds/town/市集.ogg`。
2. 輸入 `/bgm reload`，插件會讀取長度並把材質包交給 MCPackHub。
3. 在播放清單點「新增曲目」，就會看到 `town/市集`。

`playlists/town/day.yml` 也可以直接寫：
```yaml
mode: shuffle
tracks:
  - "custom:town/市集"
  - "minecraft:music_disc.cat"
  - "minecraft:music.overworld.cherry_grove|180"
```
長度不固定的原版音效要在後面加 `|秒數`。

## 設定檔

所有顯示文字都在 `messages.yml`；`config.yml` 主要項目如下：

| 項目 | 說明 | 預設 |
| :--- | :--- | :--- |
| `prefix` | 訊息前綴 | `&8[&dRegionBGM&8] &r` |
| `update-checker.check-on-startup`／`notify-on-join` | 啟動時檢查更新／管理員登入提醒 | `true`／`true` |
| `playback.check-interval-ticks` | 多久檢查一次玩家所在區域（tick） | `10` |
| `playback.join-delay-seconds` | 登入後幾秒才開始播放 | `3` |
| `playback.switch-delay-seconds` | 換區域時，舊音樂停止後隔幾秒才播新的 | `1` |
| `playback.default-gap` | 區域沒設定時的曲間空檔（秒，「最少-最多」） | `20-60` |
| `playback.default-category` | 區域沒設定時的音量滑桿 | `music` |
| `playback.time-zone` | 現實時段用的時區（留空 = 伺服器時區） | 空白 |
| `vanilla-music.stop-on-start` | 我們的音樂開始時停掉原版背景音樂 | `true` |
| `vanilla-music.stop-interval-seconds` | 播放期間每幾秒再停一次原版背景音樂（0 = 不重複停） | `15` |
| `vanilla-music.silence-with-pack` | 用材質包把原版背景音樂換成無聲（只影響 Java 版） | `false` |
| `pack.use-mcpackhub` | 自訂音樂交給 MCPackHub 發送 | `true` |
| `pack.bedrock-category` | 基岩版自訂音樂的音量類別（`music` 或 `record`） | `music` |
| `gui.cancel-word`／`input-timeout-seconds` | 聊天室輸入的取消字與等待秒數 | `取消`／`60` |

## 需求

* Paper 26.3、Java 21 以上。
* 自訂音樂需要 [MCPackHub](https://github.com/clre20/MCPackHub)；只用原版唱片時不需要。
* 基岩版需要 Geyser（可搭配 Floodgate）。基岩版的音效固定在開始播放的位置；自訂音樂已加大播放距離，原版唱片則會在走遠時變小聲。

---

# RegionBGM

RegionBGM is a region background music plugin for Paper 26.3 servers: it plays different music in different regions and at different times, using vanilla music discs or your own .ogg files. Custom music is packed into a resource pack automatically and handed to [MCPackHub](https://github.com/clre20/MCPackHub), which merges it with other plugins' packs and sends it; both Java and Bedrock (Geyser) are supported. Music doesn't play nonstop: there is a random pause between tracks, and you can set times with no music at all.

> **Update check note**: if [HttpHub](https://github.com/clre20/HttpHub) is installed, it handles update checks and admin join notices for this plugin, so plugins don't each open their own connections and background threads.

## Features

* **Regions**:
  * Box regions: stand at two corners and use `/bgm pos1` and `/bgm pos2`, or set a corner to where you stand in the chest menu.
  * Whole world: works as the base default music, e.g. one set for the Overworld and one for the Nether.
  * When regions overlap, the higher priority wins; on a tie the smaller region wins, so a shop inside a town overrides the town.
  * No WorldGuard needed.
* **Playlists**:
  * Three modes: in order, shuffle (new order each round, each track once) and random (each track picked at random, may repeat).
  * A rule can use several playlists; after one playlist finishes a round, the next one starts.
  * Playlists can use `/` for folders, e.g. `town/day`.
* **Time rules and silent times**:
  * Each region can have several rules, checked from the top; the first rule whose conditions all match is used. If none match, there is no music.
  * Conditions can be in-game time (e.g. `13000-1000` for night), real time (e.g. `02:00-06:00`), or both.
  * A rule can be set to "no music", e.g. no music late at night.
  * The pause between tracks can be set per region, e.g. `30-120` seconds at random, so music doesn't play nonstop.
* **Music sources**:
  * Vanilla music discs: their lengths are built in, so just pick them.
  * Other vanilla sounds (e.g. biome music): can be added once you enter their length.
  * Custom music: put .ogg (Ogg Vorbis) files in `plugins/RegionBGM/sounds/`, with sub-folders if you like; non-English file names work, and the length is read automatically.
* **Changing regions**:
  * The old music stops and the new music starts after a short delay (1 second by default); if the new region's playlists include the track that is playing, it keeps playing.
  * The server can only start and stop sounds, not change their volume while playing, so there is no true fade in or out; for fades, build them into the .ogg files.
* **Volume**:
  * Players can't turn the music off or change its volume in the plugin; they use their own client volume sliders.
  * The "Music" slider is used by default; each region can switch to "Jukebox/Note Blocks", "Ambient/Environment", etc.
  * Music follows the player, so it doesn't get quieter while walking around.
* **Vanilla background music**:
  * When our music starts, the vanilla background music playing on the client is stopped, and it is stopped again regularly while ours plays.
  * You can turn on "replace vanilla background music with silence through the resource pack" (`vanilla-music.silence-with-pack`, off by default; Java only, affects the whole server).
* **Resource pack (MCPackHub)**:
  * Custom music is packed into Java and Bedrock resource packs and handed to MCPackHub to merge and send; when nothing changes the hash stays the same, so players don't download again.
  * Custom music only plays after a player has loaded the pack; players who haven't loaded it or declined it only hear vanilla music.
  * Without MCPackHub, vanilla music plays as usual, custom music is skipped, and the console says so.
* **Chest menu management**:
  * Admins open it with `/bgm` to create and edit regions, priority, volume slider, track pauses, time rules, playlists and tracks, and to preview tracks.
  * Only left clicks are accepted; right clicks, Shift, number keys and dragging are all cancelled.
  * Names, times and other text are typed in chat, and other players don't see what you type.
  * Menus carry a plugin signature (custom `InventoryHolder` and the `regionbgm:gui` tag) so other plugins can recognise them.
* **Storage**:
  * Regions are stored in `regions/` and playlists in `playlists/`, one .yml each, with sub-folders allowed; you can also edit them by hand and run `/bgm reload`.
  * Changes are only marked in memory, changed files are written every 5 seconds, and everything is saved on shutdown.
* **Performance**:
  * Player locations are checked every 0.5 seconds (configurable) without a movement listener; regions are indexed by chunk, so only nearby regions are checked.
  * Reading files, scanning sounds and building packs run on one background thread; playback only reads memory.
  * Player state is keyed by UUID and cleared when players leave.
* **All text is customisable**:
  * Chat messages, menu titles, buttons, item names and lore, and console messages are all in `messages.yml`, with placeholders.
  * Missing entries in `config.yml` and `messages.yml` are added on startup and `/bgm reload`, keeping your values and comments.
* **Update checks**:
  * Checks GitHub Releases once in the background on startup, or manually with `/bgm version`; results are cached for 10 minutes with no polling.
  * When a new version exists, admins with `regionbgm.version` get a notice 3 seconds after joining; both can be turned off in `config.yml`.

## Commands & Permissions

The main command is `/regionbgm`.

| Command | Description | Sender | Permission | Default |
| :--- | :--- | :--- | :--- | :--- |
| `/bgm help` | Show the command list | Player / Console | `regionbgm.help` | Everyone |
| `/bgm info` | Show your current region and the track playing | Player only | `regionbgm.info` | Everyone |
| `/bgm` or `/bgm gui` | Open the admin menu | Player only | `regionbgm.admin` | OP |
| `/bgm pos1`, `/bgm pos2` | Set the two region corners to where you stand | Player only | `regionbgm.admin` | OP |
| `/bgm create <name> [world]` | Create a region: uses your selection if you have one; a whole world if a world is given or nothing is selected | Player / Console (console must give a world) | `regionbgm.admin` | OP |
| `/bgm edit <name>` | Open a region's edit menu | Player only | `regionbgm.admin` | OP |
| `/bgm delete <name>` | Delete a region | Player / Console | `regionbgm.admin` | OP |
| `/bgm list` | List all regions (by priority) | Player / Console | `regionbgm.admin` | OP |
| `/bgm playlist <create\|delete> <name>` | Create or delete a playlist | Player / Console | `regionbgm.admin` | OP |
| `/bgm reload` | Reload settings, regions, playlists and the music library | Player / Console | `regionbgm.reload` | OP |
| `/bgm version` | Show the version and check for updates | Player / Console | `regionbgm.version` | OP |

> Aliases: `/bgm` and `/rbgm` are the same as `/regionbgm`. `regionbgm.*` includes all permissions above.

## Usage Examples

### 1. Default music for the whole Overworld
```bash
/bgm create overworld world
```
In the `/bgm` menu click "overworld" → "Time rules" → "Rule #1" → "Playlists" → "Create a playlist and add it", type `day`, then add music discs to `day` under "Playlists".

### 2. A town: different music by day and night, none late at night
1. Stand at two opposite corners of the town and run `/bgm pos1` and `/bgm pos2`, then `/bgm create town` (priority defaults to 10, above whole-world music).
2. Under "Time rules" in the menu, set in order:
   * Rule #1: real time `02:00-06:00`, no music: on.
   * Rule #2: in-game time `13000-0`, playlist `town/night`.
   * Rule #3: no conditions, playlists `town/day` and `town/festival` (taking turns).
3. Set "Pause between tracks" to `30-120` for a random 30–120 second pause after each track.

### 3. Add custom music
1. Put .ogg files in `plugins/RegionBGM/sounds/`, e.g. `sounds/town/market.ogg`.
2. Run `/bgm reload`; the plugin reads the lengths and hands the pack to MCPackHub.
3. Click "Add tracks" in a playlist and you'll see `town/market`.

You can also write `playlists/town/day.yml` directly:
```yaml
mode: shuffle
tracks:
  - "custom:town/market"
  - "minecraft:music_disc.cat"
  - "minecraft:music.overworld.cherry_grove|180"
```
Vanilla sounds without a fixed length need `|seconds` at the end.

## Configuration

All display text is in `messages.yml`; the main `config.yml` options are:

| Option | Description | Default |
| :--- | :--- | :--- |
| `prefix` | Message prefix | `&8[&dRegionBGM&8] &r` |
| `update-checker.check-on-startup` / `notify-on-join` | Check for updates on startup / remind admins on join | `true` / `true` |
| `playback.check-interval-ticks` | How often player regions are checked (ticks) | `10` |
| `playback.join-delay-seconds` | Seconds after joining before music starts | `3` |
| `playback.switch-delay-seconds` | Seconds between the old music stopping and the new music starting when changing regions | `1` |
| `playback.default-gap` | Pause between tracks for regions without their own (seconds, "min-max") | `20-60` |
| `playback.default-category` | Volume slider for regions without their own | `music` |
| `playback.time-zone` | Time zone for real-time rules (empty = server time zone) | empty |
| `vanilla-music.stop-on-start` | Stop vanilla background music when our music starts | `true` |
| `vanilla-music.stop-interval-seconds` | Stop vanilla background music again every N seconds while ours plays (0 = don't repeat) | `15` |
| `vanilla-music.silence-with-pack` | Replace vanilla background music with silence through the resource pack (Java only) | `false` |
| `pack.use-mcpackhub` | Hand custom music to MCPackHub | `true` |
| `pack.bedrock-category` | Sound category for custom music on Bedrock (`music` or `record`) | `music` |
| `gui.cancel-word` / `input-timeout-seconds` | Cancel word and wait time for chat input | `取消` / `60` |

## Requirements

* Paper 26.3, Java 21 or newer.
* Custom music needs [MCPackHub](https://github.com/clre20/MCPackHub); it isn't needed if you only use vanilla discs.
* Bedrock needs Geyser (Floodgate optional). On Bedrock a sound stays where it started; custom music uses a larger play distance, while vanilla discs get quieter if the player walks far away.
