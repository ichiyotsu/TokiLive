# Overlay behavior parity

Reference: public v0.1.0 source tag and the corresponding checksum-verified
Windows portable asset. The old source includes both the Electron overlay and
a WinUI project. The branch retains Test's current WinUI 3 and Android
Codesign surfaces, independent Test identifiers, configuration and update lane.

- Port from the older standalone overlay: preserve existing cards on new events,
  append in event order, expire each row once, and fade departing cards. A
  bounded display list doesn’t need to replay entrance or clear on each tick.
- Windows coalesces real events during bursts without restarting the timer.
  Dispatcher-only UI operations stay on the UI thread. Counts still update
  when the corresponding message type is hidden from the overlay.
- A missing metric displays a dash. Watched totals are labeled “看过”, separate
  from measured concurrent viewers; a reported zero is shown as zero.
  The native realtime window adjusts to resizing and can show explicitly marked
  sample statistics without feeding them into the live session or OBS data.
- Android follows the newest ID rather than list length, including after the
  rolling list hits its cap. Reading older rows pauses auto-follow and offers
  a “回到最新弹幕” action. Sample statistics are labeled.
- Test without credentials: Windows > 实时窗 > 预览示例数据; change Auto width;
  Windows > 弹幕面板 > send a local preview message; confirm old rows do not
  restart. Android > 直播 > 预览示例弹幕, scroll and switch to 直播间数据.
