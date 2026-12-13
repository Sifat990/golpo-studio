# গল্প Studio (Golpo Studio) v0.3

Original Bengali story-to-cartoon-video app. Everything on-device, no server.

## Use
1. Script লেখো — প্রতি লাইনে `নাম: সংলাপ` (রাফি, রিয়া, দাদু, মা, কৃষক, ডাক্তার)।
2. Scene বাছো: গ্রাম / ঘর / পুকুরপাড় / বাজার।
3. Voice: 🎙 Record (নিজের গলা) অথবা 📂 Audio Import। না দিলেও video হবে।
4. ▶ Preview দেখো, তারপর 🎞 MP4 Export — 720×1280 video Gallery-র Movies/GolpoStudio-তে যাবে।

যে বলছে শুধু তার মুখ নড়ে (voice-এর amplitude অনুযায়ী), পাশের জন তাকিয়ে থাকে।
Character প্রথমবার পর্দায় হেঁটে ঢোকে, কথা বলার সময় হাত নাড়ে, caption-এ চলমান শব্দ হলুদ হয়।

## Build
`project/build.sh` — native Java, manual pipeline (aapt2 → javac → d8 → zipalign → apksigner),
minSdk 24 / targetSdk 34, own keystore (`project/golpo.keystore`, passwords in `project/KEYSTORE_INFO.txt`).

## v0.3
- **Character name change**: "✏️ Character-এর নাম বদলাও" button — anyone can rename any
  of the 6 characters; names saved on the phone (SharedPreferences), script speaker tags
  auto-rewritten to the new names, caption name chip shows the custom name, old default
  names still parse, duplicate names rejected, "↩️ সব আগের নাম" resets all to default.

## v0.2
- 6 characters redrawn much more detailed: shading, outlines, iris/highlight eyes + blink,
  teeth/tongue mouth, hair detail (spiky / braid+bow / tupi+beard / bun+tip / straw hat / glasses),
  clothing detail (check shirt, polka frock, panjabi, sari+gold border, gamcha, doctor coat+stethoscope),
  bangles/earrings/necklaces, ground shadows, head tilt, speaking gesture.
- Scenes richer: sun rays, clouds, birds, hills, tiled roofs, curtains, fence, flowers;
  home (clock, bookshelf, plant), pond (lotus, duck family), market (striped awnings, baskets, bunting).
- **Auto-update inside the app**: checks GitHub `Sifat990/golpo-studio` on launch
  (jsDelivr → raw → GitHub API), shows update dialog, downloads APK with % progress,
  installs via PackageInstaller. Manual "🔄 আপডেট চেক" button + version label too.
  INTERNET permission is only for this updater; story/voice/video never leave the phone.

## Honest limits (v0.3 vs Cartoon Studio Pro)
- 6 characters (theirs: 367 claimed), 4 scenes (theirs: 250+ items/scenes).
- Detailed but still code-drawn vector characters (not painted art); no actions library (sit/run/age), no music/SFX library,
  no thumbnail/SEO generator, no dialect script generator, one scene per video, max 2 characters on stage.
- Line timing is proportional to text length across the voice track (not word-level forced alignment).
- Not yet device-tested: install on the Redmi A4 5G and verify record/import/preview/export.
