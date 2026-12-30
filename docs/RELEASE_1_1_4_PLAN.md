# Release plan: version 1.1.4 (third release)

For the next agent. The owner is NOT a coder: explain every step in plain words, one step at a time, and do the work yourself where a tool allows. The owner is on a free quota, so do not read unnecessary files.

## Your only job
Help the owner build, publish and announce version 1.1.4 on GitHub Releases and Telegram. All app code work is finished. Do not start new features.

## What is already done
- Supabase table `public.app_versions` (project `amieczmpqrvavzjikbdi`, Wisdom tower academy) has the new row: version_code 8, version_name 1.1.4, min_version_code 8, published = FALSE (hidden from students), apk_url pointing to the v1.1.4 release asset, telegram_url empty.
- The change log in that row is written for students (design, navigation, games, lab simulations and lab games, faster updater). Keep it user-facing. Never mention internal code, the video lecture engine or anything a competitor could copy.
- Update screen and force-update lock are in the repo through two patch scripts: `scripts/update_gate_lock.py` then `scripts/update_speed_readout.py`.

## Before anything else: check the two patches landed
The owner runs the GitHub Actions workflow "Apply pending patches" with each script name, in that order. Confirm with the commit list that both commits exist. If not, ask the owner to run them. Each run builds first and only commits if the build passes.

## Previous releases (for the pattern)
| version_code | version_name | apk file | min_version_code |
|---|---|---|---|
| 6 | 1.1.2 | Wisdom-tower-academy-telegram.apk | 5 |
| 7 | 1.1.3 | Wisdom-tower-academy.apk | 7 |

Releases live in the separate repo `hiyabteklu/wisdom-tower-releases`, tag `v<version_name>`.

## Steps
1. **Bump the version in the app.** In `app/build.gradle.kts` the current values are versionCode 7 and versionName "1.1.3-libri". Change to versionCode 8 and versionName "1.1.4" (check how the earlier release named it; the Supabase row uses plain 1.1.4). The versionCode MUST equal the Supabase version_code, or the app will keep asking to update.
2. **Build the signed Telegram APK** with the existing CI step "Build Telegram APK" (paid UI switch on). It needs the keystore secrets in GitHub. If the build says the upload keystore secrets are missing, stop and tell the owner.
3. **Check the APK**: package name com.wisdomtower.academy, versionCode 8, signed with the same key as 1.1.3. The app refuses an APK with a different signature or version.
4. **Create the GitHub Release** in `hiyabteklu/wisdom-tower-releases`: tag `v1.1.4`, title Wisdom Tower Academy 1.1.4, attach the APK named exactly `Wisdom-tower-academy.apk` so it matches the apk_url in Supabase. Open the download link in a browser to confirm it downloads.
5. **Post on Telegram** (channel t.me/wisdom_tower_academy) with the APK and the change log. Copy the post link, then save it in Supabase: `update public.app_versions set telegram_url = '<link>' where version_code = 8;` (must start with https://t.me/).
6. **Test the update on one phone that has 1.1.3**: temporarily publish, open the app, confirm the update screen appears, shows speed in KB/s, downloads, installs. Then confirm the screen cannot be closed with Back.
7. **Publish for everyone**: `update public.app_versions set published = true where version_code = 8;` Only do this after steps 4 to 6 pass. Because min_version_code is 8, every older install is locked until it updates.

## If something goes wrong
- Students stuck on the update screen with a broken download: set published = false for version 8 and fix the file. Students on 1.1.3 can open the app again only if the cached release no longer applies, so fix the APK fast.
- Wrong APK uploaded: delete the release asset, upload the right file with the same name.

## Rules for the owner’s change log
Student features only: better design, cleaner navigation, updated games, lab simulations and lab games, stronger updater. No internal changes, no secret technology.
