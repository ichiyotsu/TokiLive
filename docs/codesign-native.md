# CodesignⅠ native preview

Based on the existing Android and Windows implementations. The project versions,
signing, Electron compatibility tree and iOS app are unchanged.

## Native controls and verification

- Android: the three destinations remain Live, Statistics and Settings. The
  narrow navigation bar and wide rail use Material 3. The room controls and
  sample preview remain separate; preview does not require login. The same
  component tree uses window insets and preserves each destination's scroll state.
- WinUI: settings, live view, danmaku overlay, lyrics and OBS sources remain
  independent tasks in the existing NavigationView. The shell adapts pane mode
  by width. WinUI InfoBar keeps results visible on the originating page.
  Standard PasswordBox masks manual cookie input; stored values are not loaded
  back into the field. Room validation leaves the entered value available to edit.
- Product-specific rendering (danmaku cards, lyrics and floating capture windows)
  remains in the existing native implementation. No new service and no
  external control code added.

Windows references: [WinUI](https://github.com/microsoft/microsoft-ui-xaml),
[Windows App SDK](https://github.com/microsoft/WindowsAppSDK),
[WinUI Gallery](https://github.com/microsoft/WinUI-Gallery), and
[Windows Community Toolkit](https://github.com/CommunityToolkit/Windows).
These are upstream component and example references, not copied dependencies.
The preview retains its existing Windows App SDK version; it does not install
Toolkit or mix in WinUI 2 or experimental packages.

Run Android unit/Compose tests and assemble the debug APK. Windows CI publishes
the unpackaged app to an artifact staging directory, verifies XAML resources,
and launches the actual app window; it does not post a release for this branch.
For manual acceptance, check Android phone and tablet navigation, empty and sample
live room, statistics and settings. On Windows, narrow and widen the actual HWND,
navigate the six menu routes, try an invalid connection number, and try sample
messages, lyrics and sources without credentials before testing a live room.
