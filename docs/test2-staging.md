# TokiLive Test.2 staging

This branch is based on feature/codesign-native at c956179. Test.1 was a Windows
x64 portable ZIP only. Test.2 staging does not sign APKs or create tags/releases.

- Android: com.ichiyotsu.tokilive.test, TokiLiveTest, Test.2, version code 2.
  No existing Android Test certificate anchor; record the first approved Test
  certificate SHA-256 for later upgrades. Do not use the stable signing key.
- Windows: different installer ID, directory, and local settings from stable.
  OBS defaults to 7789 instead of 7788. Test.1 shared stable settings; this
  build starts with separate settings. Setup and portable ZIP both stage in CI.
- Test builds direct users to the Test release page for manual updates.
- Before publication compare the artifact workflow head SHA, archive digest and
  SHA256SUMS against the downloaded files. Sign only the verified unsigned APK
  with the approved Test key; then check package ID, version, app label,
  APK signature v2/v3 and exact certificate SHA-256 with aapt/apksigner.
  Compare all APK ZIP entry names and uncompressed digests excluding only
  signing metadata. Recompute SHA256SUMS over the final downloadable signed APK,
  Windows installer and portable ZIP. Publish Test.2 as prerelease, never
  Latest, and preserve Test.1 and stable releases.
