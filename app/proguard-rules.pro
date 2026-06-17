# Proguard rules for ScreenToggle
# Keep the TileService since it's referenced by the system
-keep class com.khasmek.screentoggle.ScreenTimeoutTileService { *; }
