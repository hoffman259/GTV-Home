# GTV Home

A clean, minimal, Projectivy-inspired **Google TV / Android TV Home Screen** featuring **only your streaming service & TV app buttons** in a wrapping, scrollable grid over a slow-changing slideshow of **US National Parks grand scenery**.

## Features

- **Just Your App Buttons**: Clean, ad-free wrapping grid (`LazyVerticalGrid`) that wraps onto multiple lines and scrolls vertically as needed. Known streaming apps (Netflix, YouTube, Disney+, Prime Video, Hulu, Max, Apple TV, Peacock, Paramount+, Plex, Jellyfin, Kodi, Twitch, Spotify, Tubi, Pluto TV, SmartTube, Stremio, etc.) are prioritized first.
- **Instant Live Button Sizing**: Resize buttons from `60%` to `160%` directly from the top bar (`− 100% +`) or inside Settings, and toggle between **Wide Banner (16:9)** and **Square Card (1:1)** tiles.
- **US National Parks Background Slideshow**: 19 curated high-resolution US National Park vistas (Yosemite, Grand Canyon, Grand Teton, Glacier, Yellowstone, Bryce Canyon, Arches, Rocky Mountain, Zion, Crater Lake, Mount Rainier, Acadia, Olympic, Denali, Great Smoky Mountains, Canyonlands, Joshua Tree, Badlands, Sequoia) with smooth 2.5s crossfades, gentle Ken Burns motion, and local disk caching.
- **Adjustable Slideshow Speed**: Defaults to **60 seconds**, adjustable from `15s` up to `10 min`, plus shuffle toggle, dimness control, park name caption toggle, and instant Next Photo skip.
- **Full Remote / D-Pad Control**:
  - **Hold OK / Select** on any app tile to reorder (Move Earlier / Move Later), Hide from Home, or open App Info / Uninstall.
  - **Settings Drawer** (gear icon or remote Menu button) lets you tweak every option live while watching the grid update beside it.

## Build from Source

```bash
gradle assembleDebug
```

The APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

## Install on Google TV / Android TV

1. Enable **Developer Options** and **USB / Network Debugging** on your Google TV device.
2. Connect via ADB and install:
   ```bash
   adb connect <YOUR_TV_IP>:5555
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Set **GTV Home** as the default Home screen:
   - Open **GTV Home → Settings → Set as Default Home Screen**, or run via ADB:
     ```bash
     adb shell cmd package set-home-activity com.gtvhome.launcher/.MainActivity
     ```
