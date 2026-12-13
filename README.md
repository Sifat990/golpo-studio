# গল্প Studio (Golpo Studio) v0.5

Original Bengali story-to-cartoon-video app. Everything on-device, no server.

## Use
1. Script লেখো — প্রতি লাইনে `নাম: সংলাপ` (রাফি, রিয়া, দাদু, মা, কৃষক, ডাক্তার)।
2. Scene বাছো: গ্রাম / ঘর / পুকুরপাড় / বাজার।
3. Voice: 🎙 Record (নিজের গলা) অথবা 📂 Audio Import। না দিলেও video হবে।
4. 📐 Format বাছো: 9:16 Reels (720×1280) অথবা 16:9 YouTube (1280×720)।
5. 🔤 বাংলা font style বাছো — caption আর app-এর লেখা সেই font-এ হবে।
6. ▶ Preview দেখো, তারপর 🎞 MP4 Export — video Gallery-র Movies/GolpoStudio-তে যাবে।

যে বলছে শুধু তার মুখ নড়ে (voice-এর amplitude অনুযায়ী), পাশের জন তাকিয়ে থাকে।
Character প্রথমবার পর্দায় হেঁটে ঢুকে নিজের জায়গায় থেকে যায় — পরে আবার কথা বললেও side থেকে ফিরে আসে না (v0.5 fix)। কথা বলার সময় হাত নাড়ে, caption-এ চলমান শব্দ হলুদ হয়।

## Build
`project/build.sh` — native Java, manual pipeline (aapt2 → javac → d8 → zipalign → apksigner),
minSdk 24 / targetSdk 34, own keystore (`project/golpo.keystore`, passwords in `project/KEYSTORE_INFO.txt`).

## v0.5
- **Bug fix — character re-entry**: a character who was already on stage as the
  listener used to vanish to the side and walk in again on their first speaking
  line. Now every character has one fixed home slot and one entrance (opening
  pair together at the start; a later character at their first line), then stays
  on stage for the whole video. No re-entry on subsequent lines, preview and
  export alike. 3+ speakers now all stay on stage in spread-out slots.

## v0.4
- **16:9 landscape export** (1280×720) alongside 9:16 (720×1280): format picker cards,
  preview resizes and relayouts, characters/scenes/captions adapt to the wider frame.
- **Professional UI redesign**: premium dark-green theme, gradient header with logo,
  rounded cards with elevation, character colour chips, scene/format/font picker cards
  with gold selection outline, sticky bottom action bar (Preview / MP4 Export).
- **5 bundled Bengali fonts** (all SIL OFL 1.1, licenses in `project/assets/fonts/`):
  Hind Siliguri, Noto Sans Bengali, Baloo Da 2, Tiro Bangla, Noto Serif Bengali.
  Font picker chips preview each font; captions + UI use the selected font;
  preview and export both respect it. Format + font choice are remembered.
- **High-quality scenes redrawn**: layered trees (dark base → mid → sunlit top, leaf
  speckles, fruit, vines), far hills + treeline depth, foreground bushes/overhanging
  leaves, sun glow, warm light wash + vignette, richer home/pond/market detail
  (window light spill, duck wake + lotus + reeds, bunting + lanterns + crates).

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

## Honest limits (v0.5 vs Cartoon Studio Pro)
- 6 characters (theirs: 367 claimed), 4 scenes (theirs: 250+ items/scenes).
- Detailed but still code-drawn vector characters (not painted art); no actions library (sit/run/age), no music/SFX library,
  no thumbnail/SEO generator, no dialect script generator, one scene per video.
- Line timing is proportional to text length across the voice track (not word-level forced alignment).
- Not yet device-tested: install on the Redmi A4 5G and verify record/import/preview/export.

## v1.0 — Advanced Character Creator
- 10 sections: Basic Info, Body/Appearance, Clothing/Accessories, Expressions (13),
  Poses (12), Views (Front/Side/Back/Three-quarter/Turnaround), Animation Settings,
  Voice Settings (TTS preview, pitch/speed), Asset Management (PNG/SVG import as
  accessory layer, favorite/duplicate/edit/delete/export pack), Library
  (search + category/style/age/gender filters, favorites/recent/downloaded/custom).
- 120 bundled pack presets (12 categories) from GolpoStudio_Character_Packs zip:
  catalog + static SVG starter art bundled; animated character is a rigged
  2D vector config (identity preserved across scenes), NOT the static SVG.
- Custom characters speak in Story Editor scripts by name and render in
  Preview + MP4 Export with lip-sync.
- Storage: local JSON in app private files (Room unavailable in manual
  no-AndroidX pipeline). No server.
