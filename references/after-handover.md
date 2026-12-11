# After handover

Tell the family, in their language:
- Everything keeps working with ADB closed: prayer times, adhan, adhkar, screensaver, wallpapers, all of Noor's
  settings.
- ADB is needed only to update the launcher or Noor, or to add adhan files.
- To reopen it: Settings → Developer options → ADB/Network debugging on. If Developer options is hidden:
  Settings → About → press Build number 7 times. The menu names vary by brand.
- On sets where `ro.adb.secure` is empty, any device on the home network can control the TV while ADB is on,
  so switch it off again afterwards.
- After a launcher update over ADB, re-register the Home helper (`scripts/tv.sh rebind-home`).
