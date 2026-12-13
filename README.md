# Golpo Studio v1.5

Original Bengali story-to-cartoon-video app. Everything on-device, no server.

## v1.5
- **কথা অনুযায়ী হাতের gesture (সবসময় না — script/prompt পড়ে detect করে)**:
  বকা দিলে আঙুল নাড়ে, শেখালে এক আঙুল উপরে, প্রশ্নে দুই হাত উল্টে, প্রতিশ্রুতিতে
  বুকে হাত, ভাবলে থুতনিতে হাত, অবাক হলে গালে হাত, হাততালি, সালাম/হাত নাড়া,
  দোয়ায় দুই হাত তোলা, বই পড়লে বই ধরে, খেলে মুখে হাত যায়, ফোনে কানে ফোন,
  সাধারণ কথায় দুই হাত পালা করে বোঝায়। Built-in + 33 family/pack + Creator
  character সবার ক্ষেত্রেই; শুধু যে বলছে তার হাত নড়ে।
- **গল্পের prop scene-এ আসে (detect করে, সবসময় না)**: গাছ/চারার কথা বললে
  চারা গাছ সামনে থাকে, পানি দিলে বালতি + হাতে মগ + পানির ফোঁটা চারায় পড়ে,
  টব, বই, টাকা, খাবার, ফুল, বল, ছাতা, ব্যাগ, ফোন, চেয়ার, সাইকেল, হারিকেন —
  prop একবার এলে গল্পে থেকে যায় (continuity), scene বদলালে সরে যায়।

## v1.4
- **যৌথ ফ্যামিলি + পেশা character pack (৩৩ জন)**: দাদা, দাদি, নানা, নানি, বাবা, মা,
  চাচা, চাচি, মামা, মামি, খালা, ফুফু, ভাই, বোন, ছেলে, মেয়ে, শিশু, কিশোর, কিশোরী,
  বৃদ্ধ, বৃদ্ধা + কৃষক, ডাক্তার, শিক্ষক, পুলিশ, দোকানদার, রিকশাওয়ালা, নার্স, ইমাম,
  জেলে, দর্জি, ড্রাইভার, মিস্ত্রি — প্রত্যেকের আলাদা পোশাক/রং, rigged (মুখ নড়ে,
  blink, হাত নাড়ে, বয়স বাড়ে)। Chip-এ tap করলেই script-এ নাম বসে।
- **👕 পোশাক বদলাও picker**: প্রত্যেক চরিত্রের ৪টা পোশাক (শাড়ি/সালোয়ার/হিজাব,
  পাঞ্জাবি/শার্ট/লুঙ্গি+গামছা, স্কুল ড্রেস…), choice ফোনে save থাকে, মুখ/পরিচয় একই।
- **পরিবেশ/আবহাওয়া ১৯টা environment**: গ্রাম, ঘর, পুকুরপাড়, বাজার, হাসপাতাল, শহর,
  ইতিহাস + **নদী (বয়ে যাওয়া স্রোত, নৌকা, মাঝি, মাছ লাফ), বৃষ্টি (ঝুম বৃষ্টি, বজ্র,
  পানির ফোঁটা), রাত (চাঁদ, তারা, জোনাকি, পেঁচা), সন্ধ্যা (সূর্যাস্ত, পাখি ঘরে ফেরে),
  বন (হরিণ, প্রজাপতি, আলোর রশ্মি), পাহাড় (বরফচূড়া, ঝরনা), সমুদ্র (ঢেউ, জাহাজ,
  বাতিঘর), মাঠ (ধানক্ষেত, কাকতাড়ুয়া), রাস্তা (রিকশা চলে), স্কুল (পতাকা, দোলনা),
  মসজিদ (গম্বুজ, মিনার, ওজুর ফোয়ারা), হাট (ছাতা-দোকান, দাঁড়িপাল্লা)** — সব animated,
  গল্পের শব্দ থেকে auto বদলায়, picker-এ manual-ও বাছা যায়।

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

## v1.1 — Age progression + auto scene + sound + ready clip
- **Age progression (Cartoon Studio v5.3-এর মতো)**: script-এ "বিশ বছর পর / ২০ বছর পরে /
  অনেক বছর পর / বছর পেরোলে" লিখলেই সব character বয়সে বাড়ে — ছোট রাফি লম্বা বড় হয়
  (shorts ছেড়ে long pants, গোঁফ), "বৃদ্ধ হলে / চুল পেকে" লিখলে চুল-দাড়ি পাকে, বলিরেখা,
  চশমা, হালকা কুঁজো ভাব। "বড় হয়ে" লিখলে প্রাপ্তবয়স্ক, "ছোটবেলায়" লিখলে ছোট। Time-skip
  লাইনে "⏳ ২০ বছর পর" badge আসে। যে বলছে সে পর্দায় সামনে থাকে (আগের মতোই)।
  টাকা/উপহার/বই/খাবার দিলে যে দিচ্ছে সে হাত বাড়িয়ে জিনিসটা ধরে থাকে।
  Custom/pack character-ও বয়সে বাড়ে (height, grey hair/beard, wrinkles), identity একই থাকে।
- **Auto scene**: গল্পের শব্দ থেকে প্রতি লাইনে scene নিজে বদলায় — হাসপাতাল/ডাক্তার/রোগী →
  হাসপাতাল, শহর/ঢাকা/বাস/জ্যাম → শহর, মসজিদ/আজান/ইতিহাস/রাজা → ইতিহাস, বাজার/দোকান →
  বাজার, পুকুর/মাছ → পুকুরপাড়, ঘরে/রান্না → ঘর, গ্রাম/ক্ষেত/স্কুল → গ্রাম। নতুন আঁকা
  scene: হাসপাতাল (bed, IV, heart monitor), শহর (building, চলন্ত bus, traffic light),
  ইতিহাস (মসজিদের গম্বুজ-মিনার, দুর্গের দেয়াল, খেজুর গাছ)। Manual scene picker override হিসেবে আছে।
- **Sound effects**: built-in synthesized library (original, ফোনেই তৈরি) — বৃষ্টি, পাখি,
  বাজার, ট্রাফিক, পানি, হাসপাতাল ambience + দরজা, ঘণ্টা, হাসি, কান্না, পায়ের শব্দ,
  টাকার শব্দ, পানির ছিটা, বজ্র, কুকুর, বিড়াল, হর্ন। Auto mode-এ scene + script-এর শব্দ
  থেকে নিজে আসে, manual picker-ও আছে, voice-এর নিচে volume duck হয়। Preview + export
  দুটোতেই mix থাকে।
- **Ready clip upload**: নিজের video clip import করে trim (শুরু + কত sec, সর্বোচ্চ 15 sec)
  আর কোন লাইনের আগে বসবে বেছে নেওয়া যায়; clip timeline-এ full-frame চলে, তার audio-ও
  mix হয়, voice clip-এর সময় থেমে পরে আবার শুরু হয়। Preview + export দুটোতেই।
- Sample script-এই বিশ বছর পর + টাকা দেওয়ার উদাহরণ আছে।
