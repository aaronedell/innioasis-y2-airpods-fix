# Innioasis Y2 Discovery for AirPods Pro 3

**AirPods Pro 3 paired and played music on an Innioasis Y2 running 3.2.8 FM with Y2 Discovery installed.** Squeezing the stem paused and resumed playback. The higher volume setting persisted after reconnecting. This result covers one player and one pair of AirPods.

## Hardware test

We tested [build 3276efc](https://github.com/aaronedell/innioasis-y2-airpods-fix/commit/3276efc39bc64e0e3e1f1d21d8c573d277633e66) with Updater CE 2.5.6.5 on macOS and Keep Data enabled. Three details mattered during setup.

- **Black screen after flashing.** After Updater reported success, the Y2 initially showed no logo and did not respond. With USB disconnected, a [soft reset](https://www.innioasis.com/a/docs/y2/reset-your-device) got it to the main menu. Gently press and release the marked RESET pinhole, wait a few seconds, then hold Power/OK for about three seconds. No factory reset or second flash was needed.
- **Unnamed devices.** Y2 Discovery showed seven results, most unnamed. We used the AirPods’ Bluetooth address saved on a Mac to identify the correct entry. Match the full address before pairing.
- **Music sounded silent at first.** The playback timer advanced, but the music was barely audible. Keeping the Y2 volume low and [swiping up on the AirPod stem](https://support.apple.com/guide/airpods/use-controls-and-gestures-with-your-airpods-devb2c431317/web) one step at a time made it louder. **The increased volume was remembered after reconnecting**, so we only needed to adjust it once.

## What the picker changes

On [stock 3.2.8 FM](https://github.com/y1-community/y1-stock-rom/issues/3), other Bluetooth devices appeared during a search while AirPods Pro 3 stayed invisible with their case light flashing white. The stock launcher filters some discovery results. We haven't confirmed which condition excluded the AirPods.

Y2 Discovery adds a second picker that keeps unnamed and unclassified devices visible and updates them as more information arrives. It cannot help if Android never reports the device. The stock launcher, radio firmware and audio codecs stay unchanged.

## Download

**Only for an Innioasis Y2 already running Original Software 3.2.8 FM.** Check the FM designation on the player yourself. Updater's version check compares only the numbers. This is an unofficial community build.

Download `rom_y2.zip` and `rom_y2.zip.sha256` from [Y2 Discovery v0.1.0](https://github.com/aaronedell/innioasis-y2-airpods-fix/releases/tag/v0.1.0). On macOS, run `shasum -a 256 -c rom_y2.zip.sha256` in the download folder. Stop if verification fails.

The release uses the [stock 3.2.8 FM image](https://github.com/y1-community/y1-stock-rom/releases/tag/3.2.8-fm) with one added app. Only `fw_package.ini` changed since the hardware test, to identify the project, required base and setup instructions. The system image, scatter file and partition references match the tested files byte for byte. The [build instructions](#rebuild) generate the test and restore ZIPs locally. The restore ZIP is separate from the download.

## Before installing

1. Check the Y2's existing paired devices for the AirPods, including any personalized name. The stock search excludes devices already paired. Try one more complete search with the case flashing white, then a second search. A previously missing name might now be cached.
2. Check that a different, previously unpaired device can see the AirPods while the light flashes white. Leave them unpaired on that device. If they are invisible there too, defer flashing and check [Apple's pairing instructions](https://support.apple.com/guide/airpods/pair-airpods-with-a-non-apple-device-dev499c9718b/27/web/27).
3. Use these archives only on a Y2 already running **3.2.8 FM**. Back up the internal music library, playlists and other personal files, verify the copies, charge the player and keep the restore ZIP available locally. A failed write can leave the player unable to boot. The restore package requires working USB recovery and cannot restore lost personal data.

## Install and test

1. In [Innioasis Updater CE](https://innioasis.app/guide.html) on the Mac, use **Install from a file** and choose the verified Y2 Discovery `rom_y2.zip` or your local `packages/Y2-3.2.8-FM-Discovery-test.zip`. The stock download has the same filename as the release, so keep them in separate folders. Confirm the target is Y2. Keep user data. Use the normal download-only install flow. If the tool requests a format, other partition writes, missing files or an address override, stop. Do not override a layout or verification failure.
2. Follow the Updater prompts for powering off and connecting over USB. Wait for completion before disconnecting. The original About version stays the same.
3. Open Bluetooth and let a search complete. Start a second search **within 90 seconds of the first starting**. An automatic search counts. The separate **Y2 Discovery** screen should open. If it does not, report that outcome separately from a screen that opens with zero results.
4. After scanning ends, put both AirPods in the case, open the lid next to the player and double-tap the front until the light flashes white. Select **Search again** inside Y2 Discovery. This ensures the picker is already listening for the first results. Leave the lid open. Turn the wheel or press previous/next to review all results, including unnamed devices. The first row is the search command.
5. Check the name and address. If an entry is ambiguous, do not pair it. For an unnamed candidate, compare searches with the case closed and then flashing white, and verify its Bluetooth address independently before pairing. Select once to review and again to pair. Back cancels the review. After a successful bond, return to the stock Bluetooth screen, close and reopen it, and choose the AirPods from the paired list. Test playback at low volume, then disconnect and reconnect.
6. Record whether the AirPods appeared, the **First seen** line, whether pairing succeeded and whether music played. There is no need to share Bluetooth addresses. If other devices appear but no identifiable AirPods appear after a fresh in-picker search, the next step is a Bluetooth trace on the player. A picker cannot recover discoveries that Android never reports.

## Restore

The locally built `packages/Y2-3.2.8-FM-Stock-restore.zip` is intended for the same local-file flow. It targets only the system partition and contains the archived stock image. Recovery has not been tested on hardware. See the [Y2 firmware archive](https://innioasis.app/firmware.html?model=Y2) and its recovery guide.

## Evidence and limits

The [3.2.8 FM release](https://github.com/y1-community/y1-stock-rom/releases/tag/3.2.8-fm) contains launcher 3.2.9, package com.innioasis.y2. Its build.prop reports Android 4.4.2, API 19. In MyLauncher.apk, classes.dex, BLUtils$initReceiver$1.onReceive (code item 0x4fd40c, byte offsets 0x858–0x8a0), the FOUND handler skips bonded devices, null names, absent Bluetooth classes and major classes other than 0x0400. Its registered filters lack NAME_CHANGED. This is a possible explanation for a missing device. No capture has established what these particular AirPods report. The extra app accepts all FOUND events while open, updates existing rows on name/class changes and uses Android's normal createBond call only after confirmation. It does not modify the vendor-signed launcher.

The downloaded rom_y2.zip matched the GitHub asset SHA-256 `72255744d040f6348c9b4d2b71555f6826f87829fd75a91fedebef2943aa8113`. Its embedded readback manifest dated Nov 13 lists a different system hash from the packaged Nov 26 system.img. The reason is unconfirmed. The restore ZIP reproduces the actual released image, SHA-256 `40636c913f404d60770adb42f223852c62a2095fc2af4b352c4a394edde2f547`. It is not a backup of this individual player. The original image has an end-of-inode-bitmap padding warning in e2fsck. The newly written image passes e2fsck -fn.

The build verifies every original path, mode, owner, group, regular file digest and symlink target. It adds /system/app/Y2Discovery.apk with the ordinary system-file label. Both ZIPs mark only ANDROID (system.img) downloadable. MBR and EBR1 are disabled reference files for Updater CE's layout check. Offline tests exercised the installed Mac Updater's parser and write planner with simulated partition table reads for two address layouts. On the test Y2, Updater reported writing and verifying only ANDROID. Rollback remains untested. The build writes archive digests to `packages/SHA256SUMS`.

## Rebuild

Use JDK 17, Android API 19, Android build-tools 34, Python 3.12 with dissect.extfs 3.15 and e2fsprogs 1.47.4. Set WORK to a private temporary directory containing the GitHub release ZIP named rom.zip, ANDROID_JAR to the absolute platform jar path, and BUILD_TOOLS to the absolute build-tools directory. Put debugfs and e2fsck on PATH. The build generates a disposable local test signing key. Retain it privately for compatible rebuilds. Newly generated keys and timestamps change archive hashes.

```sh
javac -d "$WORK" src/Results.java tests/ResultsTest.java
java -ea -cp "$WORK" local.y2.discovery.ResultsTest
sh build.sh
python3 package.py
```
