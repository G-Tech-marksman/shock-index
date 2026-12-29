# Shock Index

Android 8+ educational prototype. Unvalidated for clinical use. Install ShockIndex.apk from Files. No patient data is sent. Session data, including the medication log, is temporary and can be lost if the app closes.

Adult SI uses HR / systolic BP. The bar caps at 1.4 and the numeric result continues. Thresholds apply before rounding. Below 0.50 is below typical, 0.50 to under 0.70 typical, 0.70 to under 0.90 watch, 0.90 and up higher risk. SI cannot exclude shock. [Review](https://pmc.ncbi.nlm.nih.gov/articles/PMC6698590/)

Select Adult, Child (1–3, 4–6, 7–12, 13–16 years) or Baby (under 1 year). Pediatric trauma screening flags ratios above 1.22, 1.0 and 0.9 for the three older child groups respectively. Under 4, only the ratio is displayed. Follow local pediatric guidance. Excludes neonatal resuscitation at birth.

CPR uses a two-minute cycle beep. Test media volume first. Keep the app foregrounded. Log epinephrine only after administration. Separate review alerts at 3 and 5 minutes use elapsed time since confirmation even while CPR timing is paused. A new entry restarts the reminder. Other medications are manually logged against the CPR clock. Follow local protocols and the [AHA adult advanced life support guidelines](https://cpr.heart.org/en/resuscitation-science/cpr-and-ecc-guidelines/adult-advanced-life-support). Never rely on this app as your only timer.

## Updates

The default is https://github.com/G-Tech-marksman/shock-index on main. Save any changes to the GitHub URL and branch. For private repositories supply a fine-grained Contents read-only token. Android Keystore protects the stored token. Tap Check & install update to fetch ShockIndex.apk from the branch root, falling back to shock-index/ShockIndex.apk on HTTP 404. If newer and signed by the same key, the app immediately requests installation. Android 12+ may approve self-updates automatically. Confirm if prompted. Allow installs from Shock Index if prompted.

## Build

Use Linux, Java 21, zip, Android SDK platform 35, build tools 35.0.0 and Eclipse ECJ 3.38.0. Export ANDROID_HOME and ECJ (absolute path to compiler jar). Keep shock.p12 and signing-password.txt one directory above this repository, backed up privately. Increase versionCode and versionName in AndroidManifest.xml for releases. Run bash build.sh and commit the signed APK with source. Never commit signing secrets.

Run tests with
```
java -jar "$ECJ" -1.8 -proc:none -d /tmp/si-tests Score.java Cycle.java tests/Test.java
java -cp /tmp/si-tests dev.gtech.shockindex.Test
```
