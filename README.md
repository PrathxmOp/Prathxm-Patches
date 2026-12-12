<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Target-Chess.com_v4.10.29-81B64C?style=for-the-badge" />
  <img src="https://img.shields.io/badge/Engine-Stockfish_19_NNUE-4A90D9?style=for-the-badge" />
  <img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" />
</p>

<h1 align="center">♟️ Prathxm Patches</h1>

<p align="center">
  Custom Morphe patches for <b>Chess.com (4.10.29-googleplay)</b> on Android. Enables fully offline analysis powered by local Stockfish 19 NNUE, Lichess puzzles &amp; reviews, AMOLED &amp; board customization, ad-free usage, and unlocked bots.
</p>

<p align="center">
  <a href="https://github.com/PrathxmOp/Prathxm-Patches/discussions"><img src="https://img.shields.io/badge/Discussions-Join_Community-6e5494?style=flat-square&logo=github" /></a>
  <a href="https://github.com/PrathxmOp/Prathxm-Patches/releases"><img src="https://img.shields.io/badge/Releases-Latest-green?style=flat-square&logo=github" /></a>
</p>

---

> [!IMPORTANT]
> **Fair Play Notice:** This repository does **not** promote or support cheating. **Stockfish analysis is strictly disabled in all live online games** and only runs on offline analysis boards, bot games, archived games, game explorer, and post-game reviews.

## 📖 About & Features

Prathxm Patches embeds a native **Stockfish 19 NNUE** chess engine directly into the Chess.com Android app for fully offline analysis, bot practice, and game reviews. All engine analysis features are programmatically disabled during live human matches to ensure fair play.

### 🌟 Key Features
- **Local Stockfish 19 NNUE & Unlimited Game Review**: Centipawn evaluation, 3-color MultiPV best-move arrows, Win/Draw/Loss tracking, move classification, ELO estimation, Bot game arrows, Hide Opponent Arrows (default ON), optional Opponent Threat Arrow, Mate Announcement banner, and Quick Menu **Copy FEN / Open in Lichess** actions.
- **Offline Lichess Puzzles**: Complete puzzle journey map featuring offline puzzles, rating tracking, and thematic practice.
- **Look, Board & Navigation Customization**: AMOLED black theme, custom Accent color, custom Board square colors, Arcade animations, **Blindfold mode**, **All-square coordinates**, **Keep screen on**, and customizable Home screen & bottom navigation tabs.
- **Ad-Free UI & Unlocked Bots**: Removes banner, interstitial, and game-over ads, unlocks Versus Bots & Play Coach, and includes a built-in Global Crash Handler.
- **Redesigned Settings & About UI**: Searchable patch dashboard under **More → Prathxm Patches** with category filters, restart indicators, About/Credits screen, and Diagnostics (`Force Crash`).

---

## 🎮 Gestures & Quick Menu

Control analysis quickly from anywhere inside Chess.com:
- **Long-Press Top Bar** → Opens the scrollable **Engine Settings** quick menu (`Analysis & Display`, `Engine Configuration`, `Advanced Settings`, `All Settings`).
- **Double-Tap Top Bar** → Instantly toggles Stockfish arrows & evaluation bar on/off (**Panic Mode**).
- **More → Prathxm Patches** → Opens the full patch settings & About screen.

---


## 🩹 Patches

<!-- PATCHES_START -->
> **[v1.23.0-dev.2](https://github.com/PrathxmOp/Prathxm-Patches/releases/tag/v1.23.0-dev.2)**&nbsp;&nbsp;•&nbsp;&nbsp;`dev`&nbsp;&nbsp;•&nbsp;&nbsp;26 patches total
<details>
<summary>📦 Chess.com&nbsp;&nbsp;•&nbsp;&nbsp;26 patches</summary>
<br>

**🎯 Supported versions:**

| 4.10.29-googleplay |
| :---: |

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [AMOLED black](#amoled-black) | Pure black backgrounds instead of chess.com's dark gray, in the newer and the older screens. Switch it in Prathxm Patches (then restart the app). |  |
| [Accent color](#accent-color) | Your own color in place of chess.com's green, chosen in Prathxm Patches → Accent color: buttons, highlights, icons and text of the app. |  |
| [All-square coordinates](#all-square-coordinates) | Adds an All-square coordinates toggle in Prathxm Patches and the Quick Menu that shows subtle a1–h8 notation on every square of the board. |  |
| [Arcade animations](#arcade-animations) | Adds the chess.com website's Arcade piece animations to every board: light trails, bursts when a piece is picked up, dropped or captured, a flash on check, outlined last-move squares and animated move hints. Switch it in Prathxm Patches. |  |
| [Arrows in games](#arrows-in-games) | Adds Arrows and Clear buttons to the game bars (live, daily, archived, pass and play, bots, coach). While Arrows is on, dragging on the board draws an arrow and tapping marks a square, as on the website, and pieces don't move. |  |
| [Blindfold mode](#blindfold-mode) | Adds a Blindfold mode toggle in Prathxm Patches and the Quick Menu that hides all pieces on the board while keeping squares, coordinates and moves active. |  |
| [Board colors](#board-colors) | Choose the board's square colors: your own, or one of chess.com's color themes, on every board of the app. In Prathxm Patches → Board colors. |  |
| [Clone Chess.com](#clone-chess-com) | Changes the package name to com.chess.prathxm, allowing the patched app to be installed side-by-side with the original Chess.com app. |  |
| [Custom titles](#custom-titles) | Applies custom chess titles (GM, IM, BM, etc.), verified status, and membership icons (Diamond, Platinum, Gold, Staff) from the remote database. DM PrathxmOp to request yours. |  |
| [Customize Home screen](#customize-home-screen) | Choose which tiles and sections the Home screen shows, and the order of the tiles. |  |
| [Customize bottom bar](#customize-bottom-bar) | Choose the tabs between Home and More (Puzzles, Learn, Watch, Bots, Train, Openings) and their order, in Prathxm Patches → Bottom bar. |  |
| [Global crash handler](#global-crash-handler) | Catches uncaught exceptions and displays a detailed crash report screen with copy and GitHub issue reporting. |  |
| [Hide Premium-only content](#hide-premium-only-content) | Free accounts no longer see what only Premium members can use: Premium-only bots are not listed, and the Home diamond and sale banner, the More banner and Membership row and the Settings Upgrade row are gone. Nothing is unlocked. |  |
| [Keep screen on](#keep-screen-on) | Keeps the screen awake whenever Chess.com is open. Switch it in Prathxm Patches. |  |
| [Lichess Puzzles](#lichess-puzzles) | Puzzles from Lichess becomes the Puzzles tab's big button, with chess.com's Solve Puzzles above it. Lichess's puzzles play in chess.com's own puzzle screen (board, coach, sounds), rated on the phone the way Lichess rates them; nothing is sent to chess.com. |  |
| [Limits as toasts](#limits-as-toasts) | When a free limit is reached (Game Review, puzzles, lessons, drills, videos…) a short toast says so instead of a full-screen Premium offer, and promotional pop-ups are not shown. Nothing is unlocked: the limits stay exactly as they are. |  |
| [No ads](#no-ads) | Banner, full-screen and game-over ads are not loaded or shown, and neither are their Remove Ads links: the app's own "ads enabled" state and the account's show-ads flag, which are off for members, stay off. |  |
| [No rating prompts](#no-rating-prompts) | The app doesn't ask you to rate it on Google Play. Switch it in Prathxm Patches. |  |
| [Prathxm Patches Settings](#prathxm-patches-settings) | Adds the redesigned Prathxm Patches dashboard at the top of the More tab with category filters, patch search, About/Credits screen, and Diagnostics (Force Crash). |  |
| [Stockfish analysis](#stockfish-analysis) | Stockfish 19 NNUE offline (arm64): 3-color MultiPV best-move arrows and eval bar on analysis boards, bot games, archived games, game explorer, and Game Review. Includes Hide Opponent Arrows, optional Mate Announcement banner, and long-press / double-tap top-bar controls. Never activates in live online human matches. Patching downloads Stockfish 19 (80 MB). |  |
| [Time controls under a minute](#time-controls-under-a-minute) | The custom time slider goes below one minute: 10, 15, 20, 30 and 45 seconds, with or without increment, the way the website allows. Labels read "30 sec" and "0:30+1". |  |
| [Unlimited Game Review](#unlimited-game-review) | Game Review asks who reviews the game: chess.com, Lichess's servers (online, with your Lichess account) or, with the Stockfish analysis patch, Stockfish on your phone (offline, no daily limit). The phone and Lichess judge moves the Lichess way (?! inaccuracies, ? mistakes, ?? blunders, accuracy and centipawn loss) in chess.com's own review screen, and the phone marks the moves Lichess leaves unmarked Best, Excellent or Good, as chess.com does. Finished games only; a live game on screen is never analyzed. |  |
| [Unlimited Play Coach](#unlimited-play-coach) | Removes the one-free-game-per-day limit on Play Coach, a bot-only practice mode. |  |
| [Unlock Premium content](#unlock-premium-content) | The app's own premium-tier check always answers with the top tier, so content gated on it (lessons, drills, insights, themes, puzzle-rush extras and anything else that reads the account's tier) treats the account as a member. The server still decides what you may actually play online. |  |
| [Unlock all bots](#unlock-all-bots) | Every bot in Versus Bots can be played, including ones only Premium members may play. |  |
| [Unlock chat emojis](#unlock-chat-emojis) | Unlocks all premium emojis and stickers in game chat and comments. |  |

</details>

<!-- PATCHES_END -->

---

## 🛠️ Installation

### Option 1 · Morphe Manager <sup>Recommended</sup>

1. Install [**Morphe Manager**](https://morphe.software) on your Android device.
2. Add this repository as a patch source:
   <p align="center">
     <a href="https://morphe.software/add-source?github=PrathxmOp/Prathxm-Patches"><b>➕ Add Patches to Morphe Manager</b></a>
   </p>
   Or manually add `https://github.com/PrathxmOp/Prathxm-Patches` under **Patch Sources**.
3. Select **Chess.com**, choose your patches, and tap **Patch**.

### Option 2 · Morphe CLI <sup>Advanced</sup>

1. Clone the repository and compile the patches bundle:
   ```bash
   ./gradlew patches:assemble
   ```
2. Apply the compiled patch bundle to your Chess.com APK using `morphe-cli`:
   ```bash
   java -jar morphe-cli.jar patch \
     -p patches/build/libs/patches-X.X.X.mpp \
     -o patched-chess.apk \
     "com.chess.apk"
   ```

---

## 💖 Support the Project

If you like these patches, consider supporting development!
- **🏅 Donate for a Custom Title**: Donors receive a custom title displayed on their profile. DM **PrathxmOp** after donating to claim yours.

<p align="center">
  <b>UPI:</b> <code>prathammishraop@ybl</code><br><br>
  <img src="https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=upi://pay?pa=prathammishraop@ybl%26pn=Prathxm%26cu=INR" alt="UPI QR Code" width="140" height="140" /><br>
  <a href="upi://pay?pa=prathammishraop@ybl&pn=Prathxm&cu=INR"><b>⚡ Tap to Donate via UPI</b></a>
</p>

---

## 💬 Community

Questions, feedback, or title claims? Reach out:
- [**GitHub Discussions**](https://github.com/PrathxmOp/Prathxm-Patches/discussions)
- [**Signal Private Message**](https://signal.me/#eu/5hn89XV1PsUQlPRc0WhEoUEh197WioxzFJj-CTXOGe1Boymy0-FCub3zwWXa_L3a)

## 📜 Attribution & Credits

This project is created and maintained by [**PrathxmOp**](https://github.com/PrathxmOp), and includes additional features, patches, and fixes derived from / ported from:
- [**ImNoammm/Noams-Morphe-Patches**](https://github.com/ImNoammm/Noams-Morphe-Patches) (GPL-3.0) — Additional Chess.com patches and `4.10.29` updates (`Board Colors`, `AMOLED`, `Accent`, `Arcade`, `Arrows`, `Custom Home/Tabs`, `Lichess Puzzles`, `Game Review`).
- [**VenusIsJaded/Prathxm-Patches**](https://github.com/VenusIsJaded/Prathxm-Patches) (GPL-3.0) — Opening book data integration, Lichess puzzle sound fixes, win-probability review math improvements, and coroutine flow bridge enhancements.
- [**MorpheApp**](https://github.com/MorpheApp) — Morphe Patcher & extension framework.

---

## ⚠️ Disclaimer & License

- **Disclaimer**: For educational and personal use only. Usage may violate the terms of service. The author is not responsible for any account bans.
- **License**: Licensed under the [GNU General Public License v3.0](LICENSE).
