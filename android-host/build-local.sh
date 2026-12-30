#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 21 installation}"
: "${ANDROID_HOME:?Set ANDROID_HOME to the existing Android SDK}"
export PATH="$JAVA_HOME/bin:$PATH"
NDK="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/28.2.13676358}"
M3G_GPU_DEPTH_DIAGNOSTIC="${M3G_GPU_DEPTH_DIAGNOSTIC:-0}"
if [ "$M3G_GPU_DEPTH_DIAGNOSTIC" != "0" ] \
    && [ "$M3G_GPU_DEPTH_DIAGNOSTIC" != "1" ]; then
    echo "M3G_GPU_DEPTH_DIAGNOSTIC must be 0 or 1" >&2
    exit 2
fi
rm -rf build/engine build/bridge
mkdir -p build/{engine,bridge,sample,network-test,fileconnection-test,lcdui-test,lcdui-matrix,native-input-test,clone-owner-test,clone-jar-test,canvas-visibility-test,canvas-paint-notify-fixture,canvas-paint-notify-test,audio-test,framebuffer-test,font-mask-test,frame-compat-test,m3g-test,micro3d-test,game-key-test} app/src/main/{assets,jniLibs/arm64-v8a}
mkdir -p app/src/main/assets/licenses
cp native/sonivox/LICENSE-2.0.txt app/src/main/assets/licenses/SONIVOX-APACHE-2.0.txt
cp native/sonivox/NOTICE app/src/main/assets/licenses/SONIVOX-NOTICE.txt
rm -f app/src/main/assets/lcdui-sample.jar
python3 tools/test_prepare_runtime.py
if [ ! -f build/runtime/lib/aarch64/server/libjvm.so ]; then
    : "${RUNTIME_TAR:?Set RUNTIME_TAR to the Android ARM64 Java 8 archive}"
    mkdir -p build/runtime
    tar -xJf "$RUNTIME_TAR" -C build/runtime
fi
if [ ! -f build/runtime/lib/aarch64/libfreetype.so ]; then
    : "${FREETYPE_SO:?Set FREETYPE_SO to the Android ARM64 FreeType library}"
    cp "$FREETYPE_SO" build/runtime/lib/aarch64/libfreetype.so
fi
find ../src -name '*.java' | sort > build/engine-sources.txt
javac --release 8 -encoding UTF-8 -d build/engine @build/engine-sources.txt
jar cf app/src/main/assets/engine.jar -C build/engine . -C ../resources .
mkdir -p build/vibration-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/vibration-test tools/VibrationBridgeSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/vibration-test VibrationBridgeSmoke
native_draw_descriptor=$("$JAVA_HOME/bin/javap" -classpath app/src/main/assets/engine.jar \
    -private -s javax.microedition.m3g.M3GNativeGpu \
    | awk '/nativeDraw\(/ { getline; sub(/^[[:space:]]*descriptor: /, ""); print; exit }')
if [ -z "$native_draw_descriptor" ] \
    || ! grep -Fq "\"nativeDraw\", \"$native_draw_descriptor\"" native/m3g_gpu.c; then
    echo "JNI nativeDraw descriptor in native/m3g_gpu.c does not match M3GNativeGpu" >&2
    exit 1
fi
native_profile_descriptor=$("$JAVA_HOME/bin/javap" -classpath app/src/main/assets/engine.jar \
    -private -s javax.microedition.m3g.M3GNativeGpu \
    | awk '/nativeTakeProfileStats\(/ { getline; sub(/^[[:space:]]*descriptor: /, ""); print; exit }')
if [ -z "$native_profile_descriptor" ] \
    || ! grep -Fq "\"nativeTakeProfileStats\", \"$native_profile_descriptor\"" native/m3g_gpu.c; then
    echo "JNI nativeTakeProfileStats descriptor in native/m3g_gpu.c does not match M3GNativeGpu" >&2
    exit 1
fi
native_depth_descriptor=$("$JAVA_HOME/bin/javap" -classpath app/src/main/assets/engine.jar \
    -private -s javax.microedition.m3g.M3GNativeGpu \
    | awk '/nativeDepthBits\(/ { getline; sub(/^[[:space:]]*descriptor: /, ""); print; exit }')
if [ -z "$native_depth_descriptor" ] \
    || ! grep -Fq "\"nativeDepthBits\", \"$native_depth_descriptor\"" native/m3g_gpu.c; then
    echo "JNI nativeDepthBits descriptor in native/m3g_gpu.c does not match M3GNativeGpu" >&2
    exit 1
fi
native_read_descriptor=$("$JAVA_HOME/bin/javap" -classpath app/src/main/assets/engine.jar \
    -private -s javax.microedition.m3g.M3GNativeGpu \
    | awk '/nativeReadFrame\(/ { getline; sub(/^[[:space:]]*descriptor: /, ""); print; exit }')
if [ -z "$native_read_descriptor" ] \
        || ! grep -Fq "\"nativeReadFrame\", \"$native_read_descriptor\"" native/m3g_gpu.c; then
    echo "JNI nativeReadFrame descriptor in native/m3g_gpu.c does not match M3GNativeGpu" >&2
    exit 1
fi
native_end_descriptor=$("$JAVA_HOME/bin/javap" -classpath app/src/main/assets/engine.jar \
    -private -s javax.microedition.m3g.M3GNativeGpu \
    | awk '/nativeEndFrame\(/ { getline; sub(/^[[:space:]]*descriptor: /, ""); print; exit }')
if [ -z "$native_end_descriptor" ] \
    || ! grep -Fq "\"nativeEndFrame\", \"$native_end_descriptor\"" native/m3g_gpu.c; then
    echo "JNI nativeEndFrame descriptor in native/m3g_gpu.c does not match M3GNativeGpu" >&2
    exit 1
fi
mkdir -p build/manifest-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/manifest-test tools/MIDletManifestPropertySmoke.java
java -cp app/src/main/assets/engine.jar:build/manifest-test MIDletManifestPropertySmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/manifest-test tools/MIDletPlatformPropertySmoke.java
java -cp app/src/main/assets/engine.jar:build/manifest-test MIDletPlatformPropertySmoke
mkdir -p build/platform-request-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/platform-request-test tools/MIDletPlatformRequestSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/platform-request-test \
    MIDletPlatformRequestSmoke
mkdir -p build/update-version-test
javac --release 8 -encoding UTF-8 -d build/update-version-test \
    app/src/main/java/org/recompile/freej2me/lite/ReleaseVersionPolicy.java \
    tools/ReleaseVersionPolicySmoke.java
java -cp build/update-version-test \
    org.recompile.freej2me.lite.ReleaseVersionPolicySmoke
mkdir -p build/storage-policy-test
javac --release 8 -encoding UTF-8 -d build/storage-policy-test \
    app/src/main/java/org/recompile/freej2me/lite/StorageAccessPolicy.java \
    tools/StorageAccessPolicySmoke.java
java -cp build/storage-policy-test org.recompile.freej2me.lite.StorageAccessPolicySmoke
python3 tools/test_storage_manifest.py
python3 tools/test_runtime_recents_manifest.py
mkdir -p build/native-list-viewport-test
javac --release 8 -encoding UTF-8 -d build/native-list-viewport-test \
    app/src/main/java/org/recompile/freej2me/lite/nativeui/NativeListViewportPolicy.java \
    tools/NativeListViewportPolicySmoke.java
java -cp build/native-list-viewport-test \
    org.recompile.freej2me.lite.nativeui.NativeListViewportPolicySmoke
mkdir -p build/runtime-timing-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/runtime-timing-test tools/RuntimeTimingSmoke.java
java -cp app/src/main/assets/engine.jar:build/runtime-timing-test \
    org.recompile.mobile.RuntimeTimingSmoke
mkdir -p build/runtime-command-id-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/runtime-command-id-test tools/RuntimeCommandIdSmoke.java
java -cp app/src/main/assets/engine.jar:build/runtime-command-id-test \
    RuntimeCommandIdSmoke
mkdir -p build/memory-editor-test/fixture-classes build/memory-editor-test/test-classes
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/memory-editor-test/fixture-classes tools/MemoryEditorFixture.java
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/memory-editor-test/test-classes tools/ManagedMemoryEditorSmoke.java
java -cp app/src/main/assets/engine.jar:build/memory-editor-test/test-classes \
    org.recompile.mobile.ManagedMemoryEditorSmoke build/memory-editor-test/fixture-classes
mkdir -p build/memory-editor-socket-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/memory-editor-socket-test tools/MemoryEditorSocketDisconnectSmoke.java
java -cp app/src/main/assets/engine.jar:build/memory-editor-socket-test \
    javax.microedition.io.MemoryEditorSocketDisconnectSmoke
rm -rf build/bridge build/bluetooth-diagnostic
mkdir -p build/bridge build/bluetooth-diagnostic ../generated-artifacts
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/bridge bridge/org/recompile/android/HeadlessMain.java
jar cf app/src/main/assets/bridge.jar -C build/bridge .
javap -classpath app/src/main/assets/bridge.jar:app/src/main/assets/engine.jar \
    -c org.recompile.android.HeadlessMain > build/bluetooth-bridge-check.txt
grep -q 'BluetoothBridge.setTransport' build/bluetooth-bridge-check.txt
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/bluetooth-diagnostic sample/BluetoothDiagnosticMIDlet.java
jar cfm ../generated-artifacts/v2-bluetooth-diagnostic.jar \
    sample/BLUETOOTH-DIAGNOSTIC.MF -C build/bluetooth-diagnostic .
mkdir -p build/graphics-anchor-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar:app/src/main/assets/bridge.jar \
    -d build/graphics-anchor-test tools/PlatformGraphicsBaselineSmoke.java \
    tools/PlatformGraphicsCopyAreaSmoke.java tools/PlatformGraphicsDrawRegionSmoke.java \
    tools/BitmapUpscalingSmoke.java \
    tools/DirectGraphicsAlphaSmoke.java tools/CreateRGBImageAlphaModeSmoke.java \
    tools/BluetoothOptionPresenceSmoke.java tools/SystemFontRenderingSmoke.java \
    tools/AndroidFontBridgeSmoke.java \
    tools/MIDletLocaleSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.PlatformGraphicsBaselineSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.PlatformGraphicsCopyAreaSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.PlatformGraphicsDrawRegionSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.BitmapUpscalingSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.SystemFontRenderingSmoke \
    "${SYSTEM_FONT_TEST_PATH:-/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf}" \
    "${SYSTEM_MONOSPACE_FONT_TEST_PATH:-/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf}"
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.AndroidFontBridgeSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:app/src/main/assets/bridge.jar:build/graphics-anchor-test \
    org.recompile.mobile.MIDletLocaleSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.DirectGraphicsAlphaSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    org.recompile.mobile.CreateRGBImageAlphaModeSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
    BluetoothOptionPresenceSmoke
if [ -n "${BLUETOOTH_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/graphics-anchor-test tools/BluetoothJarLinkageSmoke.java
    java -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/graphics-anchor-test \
        BluetoothJarLinkageSmoke "$BLUETOOTH_TEST_JAR"
fi
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/m3g-test tools/M3GRendererSmoke.java \
    tools/M3GCompositingSmoke.java \
    tools/M3GSprite3DSmoke.java tools/M3GTransformableSemanticsSmoke.java \
    tools/M3GSkinnedMeshSmoke.java tools/M3GSplineInterpolationSmoke.java \
    tools/FigureLayoutSmoke.java \
    tools/M3GVertexBufferNullPositionsSmoke.java tools/M3GLightingSmoke.java \
     tools/M3GGpuPayloadSmoke.java tools/M3GMutableTextureSmoke.java \
    tools/M3GFrustumCullingSmoke.java tools/M3GScopeSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
    com.mascotcapsule.micro3d.v3.FigureLayoutSmoke
mkdir -p build/micro3d-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/micro3d-test tools/Micro3DModelSmoke.java tools/Micro3DTextureSmoke.java \
    tools/Micro3DRendererSmoke.java tools/Micro3DActionTableSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/micro3d-test \
    com.mascotcapsule.micro3d.v3.Micro3DRendererSmoke
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/micro3d-test \
    com.mascotcapsule.micro3d.v3.Micro3DActionTableSmoke
if [ -n "${MICRO3D_TEST_JAR:-}" ]; then
    java -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/micro3d-test \
        com.mascotcapsule.micro3d.v3.Micro3DModelSmoke "$MICRO3D_TEST_JAR"
    java -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/micro3d-test \
        com.mascotcapsule.micro3d.v3.Micro3DTextureSmoke "$MICRO3D_TEST_JAR"
fi
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test M3GRendererSmoke "${M3G_TEST_JAR:-}"
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
    javax.microedition.m3g.M3GGpuPayloadSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
    javax.microedition.m3g.M3GMutableTextureSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
    javax.microedition.m3g.M3GFrustumCullingSmoke
mkdir -p build/bitmap-font-mask-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    app/src/main/java/org/recompile/freej2me/lite/BitmapGlyphMask.java \
    tools/BitmapGlyphMaskSmoke.java \
    -d build/bitmap-font-mask-test
java -cp build/bitmap-font-mask-test \
    org.recompile.freej2me.lite.BitmapGlyphMaskSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test M3GVertexBufferNullPositionsSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test M3GSprite3DSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test M3GTransformableSemanticsSmoke
if [ -n "${NFS_MOST_WANTED_TEST_JAR:-}" ]; then
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        javax.microedition.m3g.M3GSplineInterpolationSmoke "$NFS_MOST_WANTED_TEST_JAR"
else
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        javax.microedition.m3g.M3GSplineInterpolationSmoke
fi
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/m3g-test tools/RgbBlitSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test RgbBlitSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test M3GCompositingSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
    javax.microedition.m3g.M3GScopeSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test M3GLightingSmoke
if [ -n "${SKINNED3D_TEST_JAR:-}" ]; then
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        javax.microedition.m3g.M3GSkinnedMeshSmoke "$SKINNED3D_TEST_JAR"
fi
if [ -n "${BATTLE3D_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/m3g-test tools/M3GLoaderSmoke.java
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        M3GLoaderSmoke "$BATTLE3D_TEST_JAR" build/m3g-test
fi
if [ -n "${CITYBLOXX_TEST_JAR:-}" ] && [ -n "${SNAKE3D_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/m3g-test tools/M3GGameCompatibilitySmoke.java
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        javax.microedition.m3g.M3GGameCompatibilitySmoke \
        "$CITYBLOXX_TEST_JAR" "$SNAKE3D_TEST_JAR" build/m3g-test
fi
if [ -n "${CITYBLOXX_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/m3g-test tools/CityBloxxFirstRunSmoke.java
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        CityBloxxFirstRunSmoke "$CITYBLOXX_TEST_JAR"
fi
if [ -n "${M3G_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/m3g-test tools/MinecraftWorldRenderSmoke.java
    java -Xmx768m -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/m3g-test \
        MinecraftWorldRenderSmoke "$M3G_TEST_JAR" build/minecraft-world.png
fi
if [ -n "${NLTB_TEST_JAR:-}" ]; then
    mkdir -p build/nltb-test
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/nltb-test tools/NltbBytecodeSmoke.java
    java -Xverify:all -cp app/src/main/assets/engine.jar:build/nltb-test \
        NltbBytecodeSmoke "$NLTB_TEST_JAR"
fi
if [ -n "${MIDLET_CLASSLOAD_TEST_JAR:-}" ]; then
    : "${MIDLET_CLASSLOAD_TEST_CLASSES:?Set class names separated by spaces}"
    read -r -a classload_test_classes <<< "$MIDLET_CLASSLOAD_TEST_CLASSES"
    mkdir -p build/class-load-test
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/class-load-test tools/MidletLoaderClassLoadSmoke.java \
        tools/LegacyCodeAttributeVersionSmoke.java
    java -Xverify:all -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/class-load-test \
        org.recompile.mobile.MidletLoaderClassLoadSmoke \
        "$MIDLET_CLASSLOAD_TEST_JAR" "${classload_test_classes[@]}"
    java -Xverify:all -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/class-load-test \
        org.recompile.mobile.LegacyCodeAttributeVersionSmoke \
        "$MIDLET_CLASSLOAD_TEST_JAR" "${classload_test_classes[@]}"
fi
if [ -n "${MIDLET_SELECTION_TEST_JAR:-}" ]; then
    : "${MIDLET_SELECTION_TEST_CLASS:?Set the selected MIDlet class name}"
    : "${MIDLET_SELECTION_TEST_NAME:?Set the selected MIDlet display name}"
    mkdir -p build/midlet-selection-test
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/midlet-selection-test tools/MidletSelectionSmoke.java
    java -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/midlet-selection-test \
        org.recompile.mobile.MidletSelectionSmoke \
        "$MIDLET_SELECTION_TEST_JAR" "$MIDLET_SELECTION_TEST_CLASS" \
        "$MIDLET_SELECTION_TEST_NAME"
fi
mkdir -p build/package-factory-compat-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/package-factory-compat-test tools/PackageQualifiedFactoryCompatibilitySmoke.java
java -Xverify:all -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/package-factory-compat-test \
    org.recompile.mobile.PackageQualifiedFactoryCompatibilitySmoke
if [ -n "${MISSING_STACKMAP_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/frame-compat-test tools/MissingStackMapSmoke.java
    java -Xverify:all -cp app/src/main/assets/engine.jar:build/frame-compat-test \
        org.recompile.mobile.MissingStackMapSmoke \
        "$MISSING_STACKMAP_TEST_JAR" "${MISSING_STACKMAP_TEST_CLASS:-de}"
fi
mkdir -p build/legacy-class-literal-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/legacy-class-literal-test tools/Legacy45ClassLiteralSmoke.java
java -Xverify:all -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/legacy-class-literal-test \
    org.recompile.mobile.Legacy45ClassLiteralSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/legacy-class-literal-test tools/InvalidInterfaceModifiersSmoke.java
java -Xverify:all -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/legacy-class-literal-test \
    org.recompile.mobile.InvalidInterfaceModifiersSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/legacy-class-literal-test tools/InvalidLineNumberTableSmoke.java
java -Xverify:all -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/legacy-class-literal-test \
    org.recompile.mobile.InvalidLineNumberTableSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/fileconnection-test tools/FileConnectionSmoke.java
if [ -n "${PVTK_FILE_TEST_JAR:-}" ]; then
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/fileconnection-test \
        FileConnectionSmoke "$PVTK_FILE_TEST_JAR"
else
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/fileconnection-test \
        FileConnectionSmoke
fi
if [ -n "${AVATAR_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/lcdui-test tools/RmsEmptyRecordSmoke.java
    java -Djava.security.manager=allow -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/lcdui-test RmsEmptyRecordSmoke "$AVATAR_TEST_JAR"
fi
mkdir -p build/rms-large-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/rms-large-test tools/RmsLargeRecordSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/rms-large-test \
    RmsLargeRecordSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/audio-test tools/AudioBridgeSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/audio-test AudioBridgeSmoke
javac --release 8 -encoding UTF-8 -d build/audio-test \
    app/src/main/java/org/recompile/freej2me/lite/SoundFontFileStore.java \
    tools/SoundFontFileStoreSmoke.java
java -cp build/audio-test org.recompile.freej2me.lite.SoundFontFileStoreSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/audio-test tools/AudioFileLocatorSmoke.java
java -cp app/src/main/assets/engine.jar:build/audio-test AudioFileLocatorSmoke
mkdir -p build/audio-mute-test
javac --release 8 -encoding UTF-8 \
    -cp "$ANDROID_HOME/platforms/android-34/android.jar" \
    -d build/audio-mute-test app/src/main/java/org/recompile/freej2me/lite/audio/MidiToneSynth.java \
    tools/MidiToneSynthMuteSmoke.java
java -cp "build/audio-mute-test:$ANDROID_HOME/platforms/android-34/android.jar" \
    org.recompile.freej2me.lite.audio.MidiToneSynthMuteSmoke
mkdir -p build/framebuffer-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/framebuffer-test tools/FramebufferSnapshotSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/framebuffer-test FramebufferSnapshotSmoke
mkdir -p build/render-resolution-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/render-resolution-test tools/RenderResolutionSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/render-resolution-test \
    com.mascotcapsule.micro3d.v3.RenderResolutionSmoke
mkdir -p build/game-key-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/game-key-test tools/GameCanvasKeyStateSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/game-key-test \
    GameCanvasKeyStateSmoke
if [ -n "${CANVAS_RESOLUTION_TEST_JAR:-}" ]; then
    mkdir -p build/canvas-resolution-test
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/canvas-resolution-test tools/CanvasResolutionSmoke.java
    java -cp app/src/main/assets/engine.jar:build/canvas-resolution-test \
        org.recompile.mobile.CanvasResolutionSmoke "$CANVAS_RESOLUTION_TEST_JAR"
fi
mkdir -p build/sprite-layer-dimensions-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/sprite-layer-dimensions-test tools/SpriteLayerDimensionsSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/sprite-layer-dimensions-test \
    SpriteLayerDimensionsSmoke
mkdir -p build/midlet-exit-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/midlet-exit-test tools/MidletExitSmoke.java
exit_smoke_output=$(java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/midlet-exit-test MidletExitSmoke)
printf '%s\n' "$exit_smoke_output"
grep -q 'MidletExitSmoke: 5 checks passed' <<<"$exit_smoke_output"
mkdir -p build/sms-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/sms-test tools/SmsConnectionSmoke.java
java -cp app/src/main/assets/engine.jar:build/sms-test SmsConnectionSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/network-test tools/NetworkConnectorSmoke.java
java -cp app/src/main/assets/engine.jar:build/network-test NetworkConnectorSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/network-test tools/ProxyConnectorSmoke.java
java -cp app/src/main/assets/engine.jar:build/network-test \
    javax.microedition.io.ProxyConnectorSmoke socks5
java -cp app/src/main/assets/engine.jar:build/network-test \
    javax.microedition.io.ProxyConnectorSmoke http
if [ -n "${SECURE_CONNECTION_TEST_URL:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/network-test tools/SecureConnectionSmoke.java
    java -Djavax.net.ssl.trustStore=build/runtime/lib/security/cacerts \
        -Djavax.net.ssl.trustStorePassword=changeit \
        -cp app/src/main/assets/engine.jar:build/network-test \
        org.recompile.mobile.SecureConnectionSmoke "$SECURE_CONNECTION_TEST_URL"
fi
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/network-test tools/SocketConnectorSmoke.java
if [ -n "${ONLINE_TEST_JAR:-}" ]; then
    java -cp app/src/main/assets/engine.jar:build/network-test SocketConnectorSmoke "$ONLINE_TEST_JAR"
else
    java -cp app/src/main/assets/engine.jar:build/network-test SocketConnectorSmoke
fi
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/network-test tools/LanConnectorSmoke.java
java -cp app/src/main/assets/engine.jar:build/network-test LanConnectorSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/lcdui-test tools/LcdUiSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/lcdui-test LcdUiSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/lcdui-test tools/NativeUiModelSmoke.java tools/DateFieldModelSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/lcdui-test NativeUiModelSmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/lcdui-test DateFieldModelSmoke
javac --release 8 -encoding UTF-8 \
    -cp "$ANDROID_HOME/platforms/android-34/android.jar:app/src/main/assets/engine.jar" \
    -d build/native-input-test \
    app/src/main/java/org/recompile/freej2me/lite/nativeui/NativeInputTypes.java \
    tools/NativeInputTypesSmoke.java
java -cp build/native-input-test NativeInputTypesSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/clone-owner-test tools/CloneDisplayOwnerSmoke.java
java -cp app/src/main/assets/engine.jar:build/clone-owner-test CloneDisplayOwnerSmoke
mkdir -p build/caught-exception-test
mkdir -p build/caught-exception-fixture
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/caught-exception-fixture tools/MIDletCaughtThrowableFixture.java
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/caught-exception-test tools/MIDletCaughtThrowableSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/caught-exception-test \
    MIDletCaughtThrowableSmoke build/caught-exception-fixture/MIDletCaughtThrowableFixture.class
mkdir -p build/resource-diagnostic-fixture build/resource-diagnostic-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/resource-diagnostic-fixture tools/MIDletResourceDiagnosticFixture.java \
    tools/EnvironmentAssetsS34.java tools/HellMapLoadTrace.java
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/resource-diagnostic-test tools/MIDletResourceDiagnosticSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/resource-diagnostic-test \
    MIDletResourceDiagnosticSmoke build/resource-diagnostic-fixture
mkdir -p build/double-slash-resource-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/double-slash-resource-test tools/MIDletDuplicateSlashResourceSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/double-slash-resource-test \
    MIDletDuplicateSlashResourceSmoke
mkdir -p build/clone-restart-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/clone-restart-test tools/CloneRestartSmoke.java
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/clone-restart-test CloneRestartSmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/canvas-visibility-test tools/CanvasVisibilitySmoke.java tools/CanvasReentrancySmoke.java
mkdir -p build/startup-paint-barrier-test
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/startup-paint-barrier-test tools/MIDletStartupPaintBarrierSmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/startup-paint-barrier-test \
    MIDletStartupPaintBarrierSmoke
if [ -n "${STARTUP_THREAD_TEST_JAR:-}" ]; then
    mkdir -p build/startup-thread-test/fixture build/startup-thread-test/classes
    javac --release 8 -encoding UTF-8 \
        -d build/startup-thread-test/fixture \
        tools/fixtures/GenericStartupMidlet.java \
        tools/fixtures/BaseStartupMidlet.java
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/startup-thread-test/classes \
        tools/StartupThreadCompatibilitySmoke.java
    java -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/startup-thread-test/classes \
        org.recompile.mobile.StartupThreadCompatibilitySmoke \
        "$STARTUP_THREAD_TEST_JAR" \
        build/startup-thread-test/fixture/GenericStartupMidlet.class \
        build/startup-thread-test/fixture/BaseStartupMidlet.class \
        "${ARMY_TEST_JAR:-}" "${ASPHALT_TEST_JAR:-}"
fi
java -cp app/src/main/assets/engine.jar:build/canvas-visibility-test CanvasVisibilitySmoke
java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/canvas-visibility-test CanvasReentrancySmoke
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/canvas-paint-notify-fixture tools/PaintNotifyCanvasFixture.java
jar cfm build/canvas-paint-notify-fixture/fixture.jar \
    tools/PAINT-NOTIFY.MF \
    -C build/canvas-paint-notify-fixture paintfixture
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/canvas-paint-notify-test tools/MIDletPaintNotifySmoke.java
java -Djava.awt.headless=true \
    -cp app/src/main/assets/engine.jar:build/canvas-paint-notify-test \
    MIDletPaintNotifySmoke build/canvas-paint-notify-fixture/fixture.jar
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/clone-jar-test tools/MIDletLoaderTransformSmoke.java
if [ -n "${CLONE_TEST_JAR:-}" ]; then
    java -cp app/src/main/assets/engine.jar:build/clone-jar-test \
        MIDletLoaderTransformSmoke "$CLONE_TEST_JAR"
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/clone-jar-test tools/CloneJarIsolationSmoke.java
    java -cp app/src/main/assets/engine.jar:build/clone-jar-test \
        org.recompile.mobile.CloneJarIsolationSmoke "$CLONE_TEST_JAR"
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/clone-jar-test tools/CloneResourceSmoke.java
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/clone-jar-test \
        org.recompile.mobile.CloneResourceSmoke "$CLONE_TEST_JAR"
fi
if [ -n "${STARTUP_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/clone-jar-test tools/EntryResourceSmoke.java
    java -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/clone-jar-test \
        EntryResourceSmoke "$STARTUP_TEST_JAR"
fi
if [ -n "${MIDPLAY_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/canvas-visibility-test tools/MidplayScreenSmoke.java
    java -Xmx128m -Xss1m -Djava.security.manager=allow -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/canvas-visibility-test MidplayScreenSmoke "$MIDPLAY_TEST_JAR"
fi
if [ -n "${MAJESTY_TEST_JAR:-}" ]; then
    : "${MAJESTY_ORACLE_JAR:?Set MAJESTY_ORACLE_JAR to the device-tested repaired JAR}"
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/clone-jar-test tools/GameResourceCompatibilitySmoke.java tools/MajestyPackProbe.java
    java -Xmx512m -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/clone-jar-test \
        org.recompile.mobile.GameResourceCompatibilitySmoke "$MAJESTY_TEST_JAR" "$MAJESTY_ORACLE_JAR"
    java -Xmx512m -Djava.awt.headless=true -cp app/src/main/assets/engine.jar:build/clone-jar-test \
        MajestyPackProbe "$MAJESTY_TEST_JAR" --expect-adapted-success
fi
if [ -n "${PNG_TRANSPARENCY_TEST_JAR:-}" ]; then
    javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
        -d build/png-transparency-test tools/PngTransparencySmoke.java
    java -Djava.awt.headless=true \
        -cp app/src/main/assets/engine.jar:build/png-transparency-test \
        org.recompile.mobile.PngTransparencySmoke "$PNG_TRANSPARENCY_TEST_JAR"
fi
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar -d build/sample sample/DiagnosticMIDlet.java
jar cfm app/src/main/assets/sample.jar sample/MANIFEST.MF -C build/sample .
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/lcdui-matrix/classes sample/LcdUiMatrixMIDlet.java
mkdir -p build/lcdui-matrix/stage/META-INF
cp sample/LCDUI-MATRIX.MF build/lcdui-matrix/stage/META-INF/MANIFEST.MF
cp build/lcdui-matrix/classes/*.class build/lcdui-matrix/stage/
rm -f build/lcdui-matrix/v1-lcdui-diagnostic-matrix.jar
(cd build/lcdui-matrix/stage && \
    zip -X -q ../v3-lcdui-diagnostic-matrix.jar META-INF/MANIFEST.MF *.class)
mkdir -p build/bridge-test/classes
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/bridge-test/classes tools/BridgeInputMIDlet.java
printf 'Manifest-Version: 1.0\nMIDlet-1: Input,,BridgeInputMIDlet\nMIDlet-Name: Input\nMIDlet-Version: 1.0\nMIDlet-Vendor: Test\n\n' > build/bridge-test/MANIFEST.MF
jar cfm build/bridge-test/input.jar build/bridge-test/MANIFEST.MF -C build/bridge-test/classes .
javac --release 8 -encoding UTF-8 -cp app/src/main/assets/engine.jar \
    -d build/bridge-test/classes tools/NativeUiBridgeSmoke.java
java -cp app/src/main/assets/engine.jar:build/bridge-test/classes NativeUiBridgeSmoke "$JAVA_HOME/bin/java"
"$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android21-clang" \
    -std=c11 -D_GNU_SOURCE -DM3G_GPU_DEPTH_DIAGNOSTIC="$M3G_GPU_DEPTH_DIAGNOSTIC" \
    -O2 -shared -fPIC -Wall -Wextra -Wno-unused-parameter \
    -Wl,-z,max-page-size=16384 native/host.c native/m3g_gpu.c \
    native/midi_sonivox.c native/sonivox_host.c \
    native/sonivox/host_src/eas_config.c \
    native/sonivox/lib_src/eas_chorus.c \
    native/sonivox/lib_src/eas_dlssynth.c \
    native/sonivox/lib_src/eas_flog.c \
    native/sonivox/lib_src/eas_math.c \
    native/sonivox/lib_src/eas_mdls.c \
    native/sonivox/lib_src/eas_midi.c \
    native/sonivox/lib_src/eas_mixbuf.c \
    native/sonivox/lib_src/eas_mixer.c \
    native/sonivox/lib_src/eas_pan.c \
    native/sonivox/lib_src/eas_pcm.c \
    native/sonivox/lib_src/eas_public.c \
    native/sonivox/lib_src/eas_reverb.c \
    native/sonivox/lib_src/eas_smf.c \
    native/sonivox/lib_src/eas_tonecontrol.c \
    native/sonivox/lib_src/eas_voicemgt.c \
    native/sonivox/lib_src/eas_xmf.c \
    native/sonivox/lib_src/eas_sndlibmgt.c \
    native/sonivox/lib_src/eas_wtengine.c \
    native/sonivox/lib_src/eas_wtsynth.c \
    native/sonivox/lib_src/wt_200k_G.c \
    native/sonivox/lib_src/eas_sf2.c \
    native/sonivox/lib_src/eas_filter_float.c \
    native/sonivox/lib_src/eas_imelody.c \
    native/sonivox/lib_src/eas_ota.c \
    native/sonivox/lib_src/eas_rtttl.c \
    native/sonivox/lib_src/eas_imaadpcm.c \
    native/sonivox/lib_src/eas_ima_tables.c \
    -Inative/sonivox/host_src -Inative/sonivox/lib_src \
    -Inative/sonivox/fakes -ldl -lEGL -lGLESv2 -lm \
    -o app/src/main/jniLibs/arm64-v8a/libfreej2me_host.so
if [ ! -f app/src/main/assets/runtime.tar.xz ] \
    || [ tools/prepare_runtime.py -nt app/src/main/assets/runtime.tar.xz ] \
    || [ -n "$(find build/runtime -type f -newer app/src/main/assets/runtime.tar.xz -print -quit)" ]; then
    python3 tools/prepare_runtime.py build/runtime app/src/main/assets/runtime.tar.xz
fi
gradle_version_args=()
if [ -n "${BUILD_VERSION_CODE:-}" ]; then
    gradle_version_args+=("-PbuildVersionCode=${BUILD_VERSION_CODE}")
fi
if [ -n "${BUILD_VERSION_NAME:-}" ]; then
    gradle_version_args+=("-PbuildVersionName=${BUILD_VERSION_NAME}")
fi
./gradlew --no-daemon clean --rerun-tasks :app:assembleDebug "${gradle_version_args[@]}"
PACKAGED_NATIVE="$(mktemp)"
trap 'rm -f "$PACKAGED_NATIVE"' EXIT
MERGED_NATIVE="app/build/intermediates/merged_jni_libs/debug/mergeDebugJniLibFolders/out/arm64-v8a/libfreej2me_host.so"
STRIPPED_NATIVE="app/build/intermediates/stripped_native_libs/debug/stripDebugDebugSymbols/out/lib/arm64-v8a/libfreej2me_host.so"
if ! cmp -s app/src/main/jniLibs/arm64-v8a/libfreej2me_host.so "$MERGED_NATIVE"; then
    echo "Gradle merged a stale native renderer library" >&2
    exit 1
fi
unzip -p app/build/outputs/apk/debug/app-debug.apk \
    lib/arm64-v8a/libfreej2me_host.so > "$PACKAGED_NATIVE"
if ! cmp -s "$STRIPPED_NATIVE" "$PACKAGED_NATIVE"; then
    echo "Packaged native renderer differs from Gradle's stripped output" >&2
    exit 1
fi
