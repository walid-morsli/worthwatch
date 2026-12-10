# Worthwatch — Android TV & phones

Worthwatch picks great YouTube videos for the moment you're in (**Eating / Before sleep / Surprise me**),
from the languages and interests each user chooses. **OK** on a pick opens it in **SmartTube**.

- First launch: a 3-step setup (languages, interests, favourite channels). Everything is editable later in Settings.
- 12 video languages: English, Français, العربية, Español, Português, Italiano, Deutsch, Nederlands, Türkçe, Русский, हिन्दी, Bahasa Indonesia.
- App interface in English or French (follows the TV language, changeable in Settings).
- **Sponsored videos**: a hidden admin page where you (and only you) add YouTube videos that appear for everyone, clearly labelled **SPONSORED**.
- Free to run: YouTube Data API (free key) + Firebase free "Spark" plan (no credit card).

---

## How it works

```
TV app ──► YouTube Data API          (video details, popular charts, searches)
   │
   └──► Firebase (free)
         ├─ cache/   shared search results: one user's search serves everyone after them
         └─ promos/  your sponsored videos (only your account can write)
```

YouTube's free quota is per project: about **100 searches + 10,000 other units per day, shared by all users**.
Worthwatch spends it carefully:
- searches are cached in Firebase for 3 days and shared by every user,
- "popular in your country & category" charts (cheap: 1 unit) are cached 6 h,
- a user's favourite channels cost 1 unit each, cached 12 h,
- changing the length or going back to a mood reuses the videos already fetched (0 units).

That's enough for a few hundred rounds of picks a day. When Worthwatch grows past that, ask Google
for more quota (free, via the YouTube API audit form).

---

## 1. YouTube API key (free, 5 min)

1. https://console.cloud.google.com → create a project (e.g. `worthwatch`).
2. **APIs & Services → Library → YouTube Data API v3 → Enable**.
3. **APIs & Services → Credentials → Create credentials → API key**.
4. Edit the key:
   - **API restrictions** → YouTube Data API v3 only.
   - **Application restrictions → Websites**, add `https://appassets.androidplatform.net/*`
     (that's the address the app's pages use) and, if you use step 4, `https://<your-project>.web.app/*`.

## 2. Firebase (free, 10 min)

1. https://console.firebase.google.com → **Add project** (you can pick the same Google Cloud project). Analytics not needed.
2. **Build → Authentication → Get started**, enable **Email/Password** and **Anonymous**.
   Then **Users → Add user** with your email and a strong password: this is your admin login.
   Copy your **User UID** from that list.
3. **Build → Firestore Database → Create database** (production mode, a region near you, e.g. `europe-west`).
4. **Firestore → Rules**: paste the content of `firestore.rules`, replace `PUT_YOUR_UID_HERE` with your UID, **Publish**.
5. **Project settings (gear) → Your apps → Web (</>)** → register an app → copy `apiKey`, `authDomain`,
   `projectId`, `appId` into `app/src/main/assets/config.js`.
6. **Authentication → Settings → Authorized domains → Add domain**: `appassets.androidplatform.net`.

## 3. Build the APK with GitHub

1. Create a **public** GitHub repo (e.g. `worthwatch`). Public, so Downloader can download the APK without a login.
2. **Settings → Secrets and variables → Actions → New repository secret**: `YT_API_KEY` = your YouTube key.
3. Push:
   ```bash
   git init && git add . && git commit -m "Worthwatch"
   git branch -M main
   git remote add origin https://github.com/<you>/worthwatch.git
   git push -u origin main
   ```
4. **Actions** tab: wait for the green check (~4 min). A release with `worthwatch.apk` appears.

Permanent download link, always the newest build:

```
https://github.com/<you>/worthwatch/releases/latest/download/worthwatch.apk
```

Shorten it (https://is.gd) and give that short link to your users.

## 4. Optional: admin page on your phone or PC

Typing on a TV remote is slow. Put the admin page online (free Firebase Hosting):

```bash
npm install -g firebase-tools
firebase login
firebase use --add          # pick your project
firebase deploy             # publishes the rules and the pages
```

Admin page: `https://<your-project>.web.app/admin.html`. For this web version, also put your YouTube key in
`config.js` → `youtubeApiKey` (or type it once on the admin page).
The same deploy also gives a web version of Worthwatch at `https://<your-project>.web.app`.

## 5. Install on a TV (you and your users)

1. Install **Downloader** (by AFTVnews) from the Play Store.
2. Open Downloader, type the short link → **Go** → **Install**.
   The first time, Downloader asks to allow installing apps: say yes
   (or **Settings → Apps → Security & restrictions → Unknown sources → Downloader**; names vary by brand).
3. Install **SmartTube** the same way, from its official site link, if it isn't on the TV yet.
   Without SmartTube, videos open in the TV's YouTube app.

**Updates:** push a change → GitHub builds a new version → open the same link in Downloader → Install.
It installs over the old one and keeps everyone's settings (every build is signed with the same key, `app/worthwatch.keystore`).

---

## Phones and tablets

The same APK works on Android phones and tablets: share the same Downloader / GitHub link, or send the
`.apk` file directly (the phone asks to allow installing from that app once).

Worthwatch picks its layout by itself:
- **TV** (detected by Android): the 10-foot layout with D-pad focus and the row of picks.
- **Phone** (or any narrow / portrait screen): big preview at the top, picks as a vertical list,
  moods in a bottom bar, touch-sized buttons. It works in portrait and landscape.

On a phone, tapping a pick shows it in the preview (with Loved it / Not for me); **Play** opens it.
Phones usually don't have SmartTube, so videos open in the **YouTube app** instead, automatically.

## Sponsored videos

**Open the hidden admin page in the app:** Settings → scroll to **About** → press OK on **Version** 7 times.
Or use the web admin page from step 4.

Sign in → paste a YouTube link → **Load video** → choose:
- **languages** (nothing selected = everyone),
- **how often** (Rarely / Normal / Often, compared with your other promos),
- optional **label** (default "SPONSORED"/"SPONSORISÉ") and **start/end dates**,

→ **Publish**. Users see it on their next round (within 30 min): one card in 3rd position with a red
**SPONSORED** label, and the big preview says *"This is a paid promotion, shown by Worthwatch."*
Each viewer sees the same promo at most once every 20 hours. Pause, resume or delete from the list.

### Sponsor requests

Creators and brands can ask for a slot from the app: **Settings → "Want your video on Worthwatch?" →
Send a sponsorship request** (name or brand, email or WhatsApp, YouTube link, message).
Requests land in the admin page under **Sponsorship requests**, newest first, with a **NEW** tag.
From there: **Use this video** (fills in the "Add a sponsored video" form), **Mark handled**, or **Delete**.
Only your account can read them (see `firestore.rules`). One request per TV per hour, to limit spam.

⚠️ **Before you sell these slots:** YouTube's API policies forbid selling ads *on or within* YouTube content
and have rules about commercial use. Worthwatch's sponsored card sits outside the video, but read the
YouTube API Services Developer Policies (and your local advertising-disclosure rules) before charging money.

---

## Before sharing Worthwatch publicly

YouTube requires every app using its API to show a privacy policy. A ready-to-edit one is in `PRIVACY.md`:
put your name and email in it and publish it (for example as a GitHub page). Settings → About already
shows the "uses YouTube API Services" notice with links to YouTube's Terms and Google's Privacy Policy.

## Files

| File | What it is |
|---|---|
| `app/src/main/assets/index.html` | The whole app: UI, setup, settings, recommender |
| `app/src/main/assets/admin.html` | Hidden admin page for sponsored videos |
| `app/src/main/assets/config.js` | Your Firebase config |
| `app/src/main/java/.../MainActivity.java` | Android TV shell: WebView, Back button, opens SmartTube |
| `firestore.rules` | Who can read/write what in Firebase |
| `.github/workflows/build.yml` | Builds and publishes the APK on every push |

Preview the UI in a desktop browser with sample data: open `app/src/main/assets/index.html#demo`.
