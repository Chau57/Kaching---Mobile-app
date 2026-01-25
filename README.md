# Kaching - AI-Powered Automated Expense Manager

## Overview

**Kaching** is an innovative Android application designed to revolutionize personal finance management. Unlike traditional apps that require tedious manual input, Kaching leverages system-level services and Artificial Intelligence to **automatically** track and categorize expenses in real-time. It acts as a digital financial assistant that "listens" to your transaction ecosystem to keep your budget up to date effortlessly.



## Key Features

### 1. Automated Interception

* **Bank/E-wallet Sync:** Automatically parses incoming notifications from banking apps (VCB, Techcombank, etc.) and e-wallets (Momo, ShopeePay).
* **SMS Engine:** Extracts transaction details from offline SMS alerts using optimized Regular Expressions (Regex).

### 2. Smart Manual Entry

* **AI Receipt Scanner:** Uses **OCR (Optical Character Recognition)** to instantly convert paper receipts into digital entries.
* **Voice-to-Expense:** Allows users to log cash spending hands-free using natural voice commands.

### 3. AI Category Classification

* **Gemini AI Integration:** Automatically classifies transaction categories based on description text.
* **Confidence Threshold:** Categories with confidence < 0.7 are marked as Uncategorized.
* **On-Device TFLite Model:** Collects user-labeled data to train a local TFLite model for fast, offline predictions.
* **Hybrid Approach:** Uses TFLite first (fast, offline) → Falls back to Gemini API (accurate, online).

**Setup Gemini API Key:**
1. Get your API key from [AI Studio](https://aistudio.google.com)
2. Add to `local.properties`: `GEMINI_API_KEY=your_api_key_here`
3. Or configure in app: Settings → AI Classification → Configure API Key

### 4. Analytics & Optimization

* **Deduplication Logic:** Intelligently prevents double-entry when a single transaction triggers both an SMS and a push notification.
* **Visual Insights:** Interactive charts for category breakdowns and monthly budget tracking.



## How to Run

### Prerequisites

* **Android Studio:** Version Ladybug (2024.2.1) or newer.
* **SDK:** Android API 26 (Android 8.0) or higher.
* **Device:** A physical Android device is **highly recommended** to test SMS and Notification interception (Emulators have limitations with system-level services).

### Installation Steps

1. **Clone the Repository:**
```bash
git clone https://github.com/Chau57/Kaching---Mobile-app.git

```

2. **Open Project:** Open Android Studio and select the `Kaching` folder.
3. **Sync Gradle:** Wait for the IDE to finish syncing and downloading dependencies.
4. **Critical Permissions:** For the app to function, you must manually grant the following after installation:
* **Notification Access:** Go to *Settings > Apps > Special app access > Notification access* and enable **Kaching**.
* **SMS Permission:** Grant when prompted by the app.
* **Camera Permission:** Required for the OCR receipt scanner.
