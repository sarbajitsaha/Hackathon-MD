## Overview

**Twinkle** is a free, completely offline Android application built to support children aged 5–13 with intellectual disabilities (such as Autism Spectrum Disorder, Down syndrome, or developmental delays) at NGOs and low-income households.

Designed for 2 GB+ RAM Android phones (Android 7.0+ / API 24) in English, Bengali (`বাংলা`), and Hindi (`हिंदी`), Twinkle prioritizes calm sensory ergonomics, visual-first learning, zero distracting ads, and a compact APK footprint.

## Key Features

- **1-Tap AAC Talk Board**: Quick communication tiles (*Water, Hungry, Toilet, Hurt, Too Loud, Tired, Happy, Sad, Help*) with multi-language voice output accessible directly from Home or Daily Activity.
- **Daily Activity**:
  - Visual video routines (*Brush, Hand Wash, Socialize*)
  - Interactive **Daily Routine Checklist** with celebratory star progress
  - Offline **My ID Card** storing student name, guardian, emergency phone, and home/school address with read-aloud support
- **Learning**:
  - **Phonics / Regional Letters (`অ-আ` / `अ-आ` / `A-Z`)**, **Numbers (interactive ten-frame stars)**, **English ABC**, **Fruits, Animals, Vehicles, Stationery, Shapes, Days**
  - **Indian Money (`₹`)**: Learn real `₹1–₹100` coins & notes + interactive Shop Game
  - **Traffic Safety**: Interactive animated road + zebra crossing signal game
  - **Emotions**: Expressive visual emotion cards + quiz with 1-tap breathing support
  - **Time Learning**: Visual Timer, Analog Clock, My Day, and Time Detective
  - **Custom Cards**: Parent-gated photo + recorded voice flashcards stored offline
- **Calming Tools**:
  - Pure-Kotlin OpenGL ES **Wave Game** with low-tier bright colors & tap/poke splashes
  - **Breathing Lotus** guided inhale/hold/exhale circle
  - **Finger Paint & Shape Tracing Pad**
  - **Pop Bubbles**, **Calming Audio**, and **Calming Videos**
- **IQ & Cognitive Games**: **Easy Maths**, **Hard Maths**, **Visual Quiz**, **Memory Match**, and **Basket Sort**, all feeding an offline multi-student **Progress Report** in Parent Settings.

## Verification

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```
