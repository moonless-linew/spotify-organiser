#!/bin/sh
set -eu

# Simulator bundles can load standalone icon PNGs. Device builds use AppIcon from the asset catalog.
if [ "$PLATFORM_NAME" != "iphonesimulator" ]; then
    exit 0
fi
master="$SRCROOT/LauncherIcons.xcassets/AppIcon.appiconset/AppIcon.png"
resources="$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH"
mkdir -p "$resources"
render_icon() {
    /usr/bin/sips --resampleHeightWidth "$1" "$1" "$master" --out "$resources/$2.png" >/dev/null
}
render_icon 120 'AppIcon60x60@2x'
render_icon 180 'AppIcon60x60@3x'
render_icon 152 'AppIcon76x76@2x~ipad'
render_icon 167 'AppIcon83.5x83.5@2x~ipad'
