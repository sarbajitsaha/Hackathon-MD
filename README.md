<div align="center">
  <img src="docs/screenshots/app_icon.png" width="110" alt="Twinkle App Icon" />
  <h1>Twinkle</h1>
  <p><strong>Free, 100% Offline Learning, Daily Routine &amp; Sensory-Calm Companion for Neurodivergent Children</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+ (API 24)" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Offline-100%25%20%E2%80%A2%20Zero%20Ads-0288D1?style=for-the-badge" alt="100% Offline Zero Ads" />
    <img src="https://img.shields.io/badge/Languages-English%20%E2%80%A2%20%E0%A6%AC%E0%A6%BE%E0%A6%82%E0%A6%B2%E0%A6%BE%20%E2%80%A2%20%E0%A4%B9%E0%A4%BF%E0%A4%82%E0%A4%A6%E0%A5%80-FF8F00?style=for-the-badge" alt="Trilingual English Bengali Hindi" />
    <img src="https://img.shields.io/badge/Release%20APK-~16.9%20MB-2E7D32?style=for-the-badge" alt="Release APK ~16.9 MB" />
  </p>

  <p>
    <a href="#-why-twinkle">Why Twinkle</a> •
    <a href="#-app-walkthrough">Screenshots</a> •
    <a href="#%EF%B8%8F-engineering-highlights">Engineering</a> •
    <a href="#-project-structure">Architecture</a> •
    <a href="#-build--verify">Build &amp; Verify</a>
  </p>

  <br />
  <img src="docs/screenshots/01_home.jpg" alt="Twinkle Home Dashboard" width="92%" />
  <br />
  <sub><em>Twinkle's landscape Home Dashboard — oversized visual hubs, 1-tap AAC Talk button, and direct Parent Settings.</em></sub>
</div>

---

## 🌟 Why Twinkle?

**Twinkle** is a free, zero-ad, completely offline Android application created for children aged **5–13 with intellectual disabilities** — including Autism Spectrum Disorder (ASD), Down syndrome, and developmental delays (where older children often learn at a 5–7 year developmental stage).

Built in collaboration with special-education NGOs (such as **HUPPK in Howrah**) and low-income families across India, every design choice prioritizes real-world accessibility:

- **Runs smoothly on older budget phones** — targets `minSdk = 24` (Android 7.0+) with 2 GB RAM, lightweight Jetpack Compose UI, and a compact **~16.9 MB** release APK.
- **Works with zero internet** — all trilingual voice prompts, flashcards, calming nature videos, and progress records live locally on-device.
- **Designed for non-verbal & early-literacy learners** — large high-contrast visual cards, warm audio narration, non-punitive feedback, and simple 1-tap controls for both students and low-tech parents.

---

## 📸 App Walkthrough

### 1. 1-Tap AAC Communication & Trilingual Settings

Quick visual communication for non-verbal children alongside straightforward language and audio controls in **English**, **Bengali (`বাংলা`)**, and **Hindi (`हिंदी`)**.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/02_talk_aac.jpg" alt="1-Tap AAC Talk Board" width="100%" /><br />
      <strong>1-Tap AAC Talk Board</strong><br />
      <sub>Instant spoken needs: <em>Water, Hungry, Toilet, Hurt/Pain, Too Loud, Tired, Happy, Sad, Help</em>.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/16_settings.jpg" alt="Trilingual Settings & Progress" width="100%" /><br />
      <strong>Parent Settings &amp; Language Switcher</strong><br />
      <sub>Instant EN / বাংলা / हिंदी switch, Music/Voice/SFX toggles, speech speed, ID Card editor &amp; Progress Report.</sub>
    </td>
  </tr>
</table>

---

### 2. Daily Activity & Self-Care Independence

Predictable visual routines and personal safety tools that help children build everyday independence and reduce transition anxiety.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/03_daily_hub.jpg" alt="Daily Activity Hub" width="100%" /><br />
      <strong>Daily Activity Hub</strong><br />
      <sub>Guided routine videos (<em>Brush, Hand Wash, Socialize</em>), Checklist, My ID Card, and Talk shortcut.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/04_routine_checklist.jpg" alt="Interactive Routine Checklist" width="100%" /><br />
      <strong>Interactive Routine Checklist</strong><br />
      <sub>Tap each daily step from <em>Wake Up</em> to <em>Sleep</em> to collect celebratory stars (8/8).</sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="docs/screenshots/05_my_id_card.jpg" alt="Offline My ID Card" width="66%" /><br />
      <strong>Offline My ID Card</strong><br />
      <sub>Stores student name, guardian, emergency phone, and home/school address offline with 1-tap <em>Read My ID</em> voice playback.</sub>
    </td>
  </tr>
</table>

---

### 3. Practical Life-Skills & Visual Learning

14 interactive decks and games covering everyday Indian life skills alongside core numeracy, phonics, and vocabulary:

- **Core Decks**: Regional Phonics (`অ-আ` / `अ-आ` / `A-Z`), Interactive Ten-Frame Numbers, English ABC, Fruits & Veggies, Animals & Birds, Vehicles, Stationery, Days, Shapes, and parent-recorded **My Cards** (custom photos + voice).
- **Life Skills**: **Indian Money (`₹1–₹100`)** with interactive Shop Game, animated **Traffic Safety** zebra crossing, **Emotions** recognition & quiz, and **Time Learning** (Visual Timer, Analog Clock, My Day, Time Detective).

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/06_learning_hub.jpg" alt="Learning Hub" width="100%" /><br />
      <strong>Learning Hub (14 Modules)</strong><br />
      <sub>Clean paged grid covering phonics, numbers, time, money, road safety, emotions, and flashcards.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/07_indian_money.jpg" alt="Indian Money Coins and Notes" width="100%" /><br />
      <strong>Indian Money (₹) &amp; Shop Game</strong><br />
      <sub>Real ₹1–₹10 coins and ₹10–₹100 notes with spoken values and a guided checkout practice game.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/08_traffic_safety.jpg" alt="Traffic Safety Zebra Crossing" width="100%" /><br />
      <strong>Traffic Safety &amp; Zebra Crossing</strong><br />
      <sub>Interactive red/yellow/green signal simulation teaching when to stop, wait, and cross safely.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/09_emotions.jpg" alt="Emotions Cards and Quiz" width="100%" /><br />
      <strong>Emotions &amp; Self-Regulation</strong><br />
      <sub>Learn 6 core feelings (<em>Happy, Sad, Angry, Scared, Tired, Calm</em>) with quiz mode and breathing help.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="docs/screenshots/10_visual_timer.jpg" alt="Visual Timer for Time Learning" width="66%" /><br />
      <strong>Time Learning — Visual Timer</strong><br />
      <sub>Kid-friendly rabbit-and-carrot countdown clock alongside Analog Clock, My Day, and Time Detective.</sub>
    </td>
  </tr>
</table>

---

### 4. Sensory Calming & Overstimulation Relief

Designed to soothe meltdowns, sensory overload, or quiet downtime without ads or jarring menus:

- **Wave Game**: Pure-Kotlin OpenGL ES 2.0/3.0 Navier-Stokes fluid simulator with multi-touch swirls and gentle tap/poke splashes.
- **Calming Videos & Audio**: Seamless looping nature videos (*Ocean Waves, Waterfall, Forest, Koi Pond*) and ambient soothing soundscapes.
- **Guided Tools**: **Breathing Lotus** (inhale/hold/exhale visual pacer), **Finger Paint** creative pad, and **Pop Bubbles**.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/11_calm_hub.jpg" alt="Calm Hub" width="100%" /><br />
      <strong>Calming Tools Hub</strong><br />
      <sub>6 soothing sensory tools framed in full-bleed widescreen tiles.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/12_wave_game.jpg" alt="OpenGL ES Wave Game" width="100%" /><br />
      <strong>Pure-Kotlin OpenGL ES Wave Game</strong><br />
      <sub>3D shaded fluid swirls &amp; tap splashes tuned with Reinhard tone-mapping to stay velvety and never wash out.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="docs/screenshots/13_calm_koi_pond.jpg" alt="Calming Koi Pond Video" width="66%" /><br />
      <strong>Soothing Nature Videos (Offline MP4)</strong><br />
      <sub>Distraction-free fullscreen looping scenes (Koi Pond, Ocean Waves, Waterfall, Forest) with a single close button.</sub>
    </td>
  </tr>
</table>

---

### 5. Cognitive Games & Offline Progress Insights

Playful, stress-free exercises (**Easy Maths**, **Hard Maths**, **Visual Quiz**, **Memory Match**, and **Basket Sort**) that track stars and accuracy locally in a multi-student **Progress Report** for parents and NGO teachers.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/14_iq_hub.jpg" alt="IQ and Cognitive Games Hub" width="100%" /><br />
      <strong>IQ &amp; Cognitive Games Hub</strong><br />
      <sub>5 progressive visual-first games with celebratory star rewards and gentle retry prompts.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/15_basket_sort.jpg" alt="Basket Sort Game" width="100%" /><br />
      <strong>Basket Sort</strong><br />
      <sub>Categorization challenge sorting Fruits, Animals, Vehicles, and Stationery with spoken prompts.</sub>
    </td>
  </tr>
</table>

---

## ⚙️ Engineering Highlights

| Area | Implementation |
| --- | --- |
| **Low-End Device Support** | `minSdk = 24` (Android 7.0+), R8 code & resource shrinking (`~16.9 MB` release APK), zero background telemetry, offline-first storage. |
| **Pure-Kotlin OpenGL ES Fluid Engine** | Native GLES 2.0/3.0 Navier-Stokes simulation (`FluidRenderer`, `FluidShaders`, `FluidConfig`) replacing heavy WebView JS — adaptive `LOW`/`MEDIUM`/`HIGH` GPU tiers, normalized sunrays, hue-preserving Reinhard tone-mapping, and tap/poke splashes. |
| **Unified Design System** | Shared `TwinkleDesignSystem` (`TwinkleMenuHubScaffold`, `TwinkleActivityScaffold`, `TwinkleTileCard`) ensuring uniform typography, rounded cards, and head-safe `16:9` widescreen framing across every screen. |
| **Offline Trilingual Voice & Media** | Pre-bundled English, Bengali, and Hindi voice clips (`SpeechHelper`) with automatic Android TTS fallback; H.264 Constrained Baseline Level 3.0 MP4 videos (`Media3 ExoPlayer`) and compressed WebP/MP3 assets. |
| **Accessibility & Ergonomics** | Landscape-locked tablet/phone layout, oversized touch targets, high-contrast palettes, single-tap navigation, and zero confusing lockouts for low-tech caregivers. |

---

## 📁 Project Structure

```text
Hackathon-MD/
├── app/src/main/
│   ├── assets/media/                 # Optimized offline MP4 videos, ambient MP3s & en/bn/hi voice packs
│   ├── res/
│   │   ├── drawable-nodpi/           # Compressed WebP illustrations & 16:9 hub card art
│   │   └── values/, values-bn/, values-hi/   # Trilingual strings (English, Bengali, Hindi)
│   └── java/com/coredumped/project/
│       ├── common/                   # TwinkleDesignSystem, VideoPlayer, SpeechHelper, ProgressTracker, SFX
│       ├── features/
│       │   ├── calm/                 # CalmScreen, CalmAudio, CalmVideo, Breathing, DrawingPad, PopBubble, fluid/
│       │   ├── daily_activity/       # Brush, HandWash, Socialize, RoutineChecklist, MyIdCard
│       │   ├── home/                 # HomeScreen dashboard
│       │   ├── iq/                   # Maths0, Maths1, IQTest, MemoryMatch, BasketSort
│       │   ├── learning/             # Flashcards, IndianMoney, TrafficSafety, Emotions, CustomCards, time/
│       │   ├── settings/             # SettingsScreen, ProgressScreen
│       │   └── talk/                 # 1-Tap AAC TalkBoardScreen
│       └── navigation/               # AppNavigation routes
├── docs/screenshots/                 # README visual assets (excluded from APK build)
└── Twinkle - User Manual.pdf         # Printable caregiver & NGO user guide
```

---

## 🚀 Build & Verify

### Prerequisites
- **JDK 17 or 21**
- **Android SDK** (compileSdk 35 / minSdk 24)

### Commands

```bash
# Clone the repository
git clone https://github.com/sarbajitsaha/Hackathon-MD.git
cd Hackathon-MD

# Run unit tests, Android Lint, and build both Debug & shrunk Release APKs
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease

# Install debug build on a connected device or emulator
./gradlew installDebug
```

📄 **Caregiver Guide**: See [Twinkle - User Manual.pdf](./Twinkle%20-%20User%20Manual.pdf) for an illustrated guide tailored for parents and NGO educators.
