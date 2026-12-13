# Houdbaar: pantry and expiry calendar for Android

Shows what you have at home and what is about to expire. You can add products by scanning, speaking or typing, and you get a reminder before anything goes off.

Inspired by the idea behind the iPhone app Voorraadkalender, but this is an independent Android app with its own name and design. The UI is in Dutch and English and follows the phone's language.

## Features

| Screen | What it does |
|---|---|
| **Voorraad / Stock** | A grid of products sorted by expiry date, soonest first. Badges turn orange when the date is close and red when it has passed. Search, filter by place (Cupboard / Fridge / Freezer, your own places), and an "show emergency stock" toggle. Tap a product to book it off as *used* or *thrown away*, edit it or delete it. |
| **Kalender / Calendar** | A month view with the products that expire on each day. **Previous products / Next products** jumps to the nearest month that has something expiring, even if that's a year away. |
| **Toevoegen / Add** | **Scan** a barcode with the Google Play services scanner (no camera permission needed). It first checks your own saved names, then looks the barcode up in Open Food Facts. **Speak**, e.g. *"twee avocado's, nog twee dagen houdbaar"* or *"rice, 2 packs, good until next month"*; the app fills in name, quantity and date. **Type** with suggestions from a built-in product list. Quick-date chips (+3 days … +2 years), your own photo, contents, place and emergency group. |
| **Noodvoorraad / Emergency** | 7 food groups (water, grains, veg & legumes, fruit & nuts, dairy, protein, fats) compared with a target for *N people × 3/8/14 days*. It's part of your normal stock, so expired items stop counting and you get reminders for them too. |
| **Instellingen / Settings** | Reminder lead time (on the day itself up to 3 months before) and time of day; your places; a 30-day used/thrown-away history; JSON export/import. |

**Privacy:** there's no account, no server and no ads. Data stays on the phone in a Room database and is included in Android's own Google backup. The only network call is the barcode lookup on Open Food Facts.

## Build it

### Option A: Android Studio (easiest)
1. Install [Android Studio](https://developer.android.com/studio).
2. *File → Open* → choose this `houdbaar` folder and let it sync.
3. Plug in your phone with USB debugging on and press ▶ Run.

### Option B: GitHub (no install needed)
Push this folder to a GitHub repository. The workflow in `.github/workflows/build.yml` runs the tests and builds the APKs. Download them under *Actions → latest run → Artifacts → houdbaar-apk* and install the APK on your phone (allow "install unknown apps").

### Option C: command line
Needs JDK 17+ and the Android SDK (`ANDROID_HOME` set):
```bash
./gradlew testDebugUnitTest assembleRelease
```
APK: `app/build/outputs/apk/release/app-release.apk`. It's signed with the debug key; for the Play Store, create your own signing key.

## Code layout

```
app/src/main/java/app/houdbaar/
  domain/     VoiceParser (NL+EN sentences → name, quantity, date), Emergency calculator, Amounts
  data/       Room entities + DAO, Repository (incl. JSON backup), Open Food Facts client, built-in Catalog, Settings
  reminders/  Daily WorkManager job + notifications
  ui/         Compose screens: Stock, Calendar, AddEdit, Emergency, Settings, ItemSheet, Root (nav + stock switcher)
```

The emergency targets per person per day are in `domain/Emergency.kt`. Water is 3 L, as the Dutch government advises; the others are rough estimates, so adjust them as you like.

## Ideas for later
- Sharing a stock with family. This needs a sync backend such as Firebase or Supabase.
- A home-screen widget showing what expires soon.
- Recipe suggestions for products that are about to expire.
