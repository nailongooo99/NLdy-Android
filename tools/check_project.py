"""Static migration checks. Full APK compilation and signing are done by the CI build."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root = Path(__file__).resolve().parents[1]
ns = '{http://schemas.android.com/apk/res/android}'
manifest = ET.parse(root / 'AndroidManifest.xml').getroot()
app = manifest.find('application')
activities = app.findall('activity')
assert activities and all(a.get(ns + 'screenOrientation') == 'portrait' for a in activities)
assert app.get(ns + 'label') == '@string/app_name'
assert not any('LEANBACK' in (c.get(ns + 'name') or '') for c in manifest.iter('category'))
assert not any(p.get(ns + 'name') == 'android.permission.REQUEST_INSTALL_PACKAGES' for p in manifest.findall('uses-permission'))
assert ET.parse(root / 'res/values/strings.xml').find("./string[@name='app_name']").text == 'NLdy'
for xml in (root / 'res').rglob('*.xml'):
    ET.parse(xml)
java = list((root / 'src').rglob('*.java'))
for f in java:
    s = f.read_text(encoding='utf-8')
    assert not re.search(r'KEYCODE_DPAD_|KEYCODE_BUTTON_B|ShareHub|ShareActivity|UpdateManager|UpdateChecker|update_prefs|enforceLandscape|sensorLandscape', s), f
assert not list((root / 'src').rglob('update/*.java'))
gradle = (root / 'build.gradle').read_text()
assert "minifyEnabled true" in gradle and "shrinkResources true" in gradle
properties = (root / 'gradle.properties').read_text()
assert "android.enableR8.fullMode=true" in properties
assert re.findall(r'^android\.onlyEnableUnitTestForTheTestedBuildType\s*=\s*(\w+)\s*$', properties, re.M) == ["false"], (
    "AGP 9 requires this property to preserve the real Release unit test tasks")
assert re.search(r'(?m)^sh "\$GRADLE" --no-daemon clean testFullReleaseUnitTest testCompatReleaseUnitTest assembleFullRelease assembleCompatRelease$', (root / 'build.sh').read_text()), (
    "Release JVM tests must run before creating the optimized APK; do not skip or fake this gate")
assert (root / '.github/workflows/release.yml').is_file()
print(f'PASS: {len(activities)} portrait activities; {len(java)} Java sources; NLdy branding, removed TV remote and update references, R8 release config.')

kotlin = list((root / 'kotlin').rglob('*.kt')) + list((root / 'flavors').rglob('*.kt'))
assert len(kotlin) >= 8
assert "org.jetbrains.kotlin.plugin.compose" in gradle and "9.3.1" in gradle
assert "compose true" in gradle and "testFullReleaseUnitTest" in (root / 'build.sh').read_text() and "testCompatReleaseUnitTest" in (root / 'build.sh').read_text()
assert (root / 'tests/ink/pengfei/douyin/ui/compose/WatchPolicyTest.java').is_file()
for name, component in [('VideoPage','WatchChromeView'),('FeedView','WatchToolPanel'),('CommentDrawerView','WatchDetailHeader')]:
    assert any(component in f.read_text() for f in java if f.stem == name), name
assert any("GlassDockView" in f.read_text() and "ComponentActivity" in f.read_text() for f in java if f.stem == 'MainActivity')
assert any("ComponentActivity" in f.read_text() for f in java if f.stem == 'PlayerActivity')
assert not (root / 'src/ink/pengfei/douyin/ui/GlassMaterial.java').is_file()
print(f'PASS: {len(kotlin)} Kotlin files; actual Compose integration, lifecycle owners, Kotlin/JUnit build gate.')

# COUI 2.3.0 migration: upstream component, shared native adapter and bounded capture.
ui=(root/'src/ink/pengfei/douyin/ui/Ui.java').read_text()
assert 'CouiTokens.palette' in ui and 'new CouiSolidDrawable' in ui
assert 'new CouiProgressDrawable' in ui and 'CouiTokens.text' in ui
# ParseJava only parses Java syntax. Catch dangling direct palette field references
# in both Java and Kotlin after a token migration, before the Android build.
tokens=(root/'src/ink/pengfei/douyin/ui/CouiTokens.java').read_text()
palette_decl=tokens.split('public static final class Palette {', 1)[1].split('private Palette(', 1)[0]
palette_fields={field.strip() for declaration in re.findall(r'public\s+final\s+(?:int|boolean)\s+([^;]+);', palette_decl)
                for field in declaration.split(',')}
assert 'segmentedIndicator' in palette_fields
for f in java+kotlin:
    for field in re.findall(r'(?:\bUi\s*\.\s*palette\s*\(\s*\)|\bCouiTokens\s*\.\s*(?:LIGHT|DARK))\s*\.\s*(\w+)', f.read_text()):
        assert field in palette_fields, f'{f.relative_to(root)}: unknown CouiTokens.Palette field {field}'
assert 'CouiChipTabs' in (root/'src/ink/pengfei/douyin/ui/page/MePage.java').read_text()
assert 'ChipTabRow(' in (root/'kotlin/ink/pengfei/douyin/ui/compose/CouiChipTabs.kt').read_text()

for module in ('coui-ui','coui-blur','coui-icons','coui-preference'):
    assert f'io.github.suqi8.coui.kmp:{module}:2.3.0' in gradle
for f in java+kotlin:
    assert 'GlasmioTokens' not in f.read_text(), f
    assert 'DockGlassOptics' not in f.read_text(), f
assert 'addSquircleRect' in (root/'kotlin/ink/pengfei/douyin/ui/CouiSolidDrawable.kt').read_text()
assert (root/'third_party/coui/LICENSE').is_file()
assert (root/'gradle/wrapper/gradle-wrapper.jar').is_file()
main=(root/'src/ink/pengfei/douyin/MainActivity.java').read_text()
assert 'root.addView(pageHost, match())' in main
assert 'setBackdropSource(backdrop,live)' in main and 'setBackdropActive(false)' in main
for name in ['FollowPage','MePage','SearchPage']:
    assert 'scroll.setDockInsetPx(pixels)' in (root/f'src/ink/pengfei/douyin/ui/page/{name}.java').read_text()
dock=(root/'kotlin/ink/pengfei/douyin/ui/compose/GlassDockView.kt').read_text()
backdrop=(root/'kotlin/ink/pengfei/douyin/ui/compose/DockGlassBackdrop.kt').read_text()
for token in ('FloatingNavigationBar(', 'FloatingNavigationBarItem(', 'COUITheme(', 'DockMaterialHost(frame)', 'COUI_BLUR_INCLUDED'):
    assert token in dock, token
# The upstream blur AAR is API 33; never load or package it in the API 23 variant.
blur_deps = re.findall(r"(?m)^\s*(\w+)\s+['\"]io\.github\.suqi8\.coui\.kmp:coui-blur:2\.3\.0['\"]", gradle)
assert blur_deps == ['fullImplementation'], blur_deps
for role, minimum in [('full',33),('compat',23)]:
    assert re.search(rf'{role}\s*\{{\s*dimension "material"\s*minSdk {minimum}\s*\}}', gradle)
    assert f"['flavors/{role}/kotlin']" in gradle
assert 'overrideLibrary' not in (root/'AndroidManifest.xml').read_text()
bridge='kotlin/ink/pengfei/douyin/ui/compose/DockMaterialHost.kt'
full=(root/'flavors/full'/bridge).read_text()
compat=(root/'flavors/compat'/bridge).read_text()
for token in ('COUI_BLUR_INCLUDED = true','rememberLayerBackdrop(', 'couiViewBlur(', 'isRuntimeShaderSupported()', 'LocalMaterialBackdrop provides provider'):
    assert token in full, token
assert 'COUI_BLUR_INCLUDED = false' in compat and 'LocalMaterialBackdrop provides null' in compat
assert 'if (COUI_BLUR_INCLUDED) DockGlassBackdrop' in dock and 'capture?.setSource(page,live)' in dock
for f in list((root/'kotlin').rglob('*.kt')) + list((root/'flavors/compat').rglob('*.kt')):
    assert 'import io.github.suqi8.coui.kmp.blur.' not in f.read_text(), f

assert 'page.draw(canvas)' in backdrop and 'video.getBitmap' in backdrop
assert 'Arrays.equals(pixels,previous)' in backdrop and 'bitmap.copy' in backdrop
assert 'removeOnPreDrawListener(preDraw)' in backdrop and 'removeCallbacks(captureTask)' in backdrop
workflow=(root/'.github/workflows/release.yml').read_text()
assert 'test_coui_tokens.sh' in workflow and 'test_dock_capture.sh' in workflow
assert "gradle-version: '9.6.1'" in workflow
assert 'platforms;android-37.0' in workflow and 'platforms/android-37.0/android.jar' in workflow
assert 'platforms;android-37"' not in workflow and 'platforms/android-37/android.jar' not in workflow
assert '--channel=3 --install' in workflow and '--channel=3 --licenses' in workflow
assert 'version = release(37)' in gradle and 'minorApiLevel = 0' in gradle
assert 'org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.10' in gradle
build=(root/'build.sh').read_text()
assert 'platforms/android-37.0/android.jar' in build
assert 'package_variant full 33' in build and 'package_variant compat 23' in build
assert 'dump badging' in build and 'sdkVersion:' in build
assert 'build/outputs/mapping/fullRelease/mapping.txt' in workflow and 'build/outputs/mapping/compatRelease/mapping.txt' in workflow
assert 'gh release upload "$GITHUB_REF_NAME" "$APK" "$COMPAT"' in workflow
assert 'gh release create "$GITHUB_REF_NAME" "$APK" "$COMPAT"' in workflow
assert 'coui-2.3.0.zip文件中的样式为准' in (root/'README.md').read_text()
print('PASS: COUI 2.3.0 dependencies, upstream floating navigation/blur/shape, capture lifecycle and CI wiring.')

# 2.0.7: current-page chrome ownership, two-way speed gesture, per-page video grids.
feed=(root/'src/ink/pengfei/douyin/ui/FeedView.java').read_text()
video=(root/'src/ink/pengfei/douyin/ui/VideoPage.java').read_text()
assert 'setActiveChromePage(false)' in feed and 'setActiveChromePage(true)' in feed
assert 'PlaybackGesture.showPrimaryChrome' in video and 'PlaybackGesture.nextSpeedLock' in feed
assert 'toolAnchor()' in feed and 'setPivotY(panel.getHeight())' in feed
assert 'progressiveTextureBlur(' in full and 'ProgressiveBlur.Top' in full
assert 'MaterialBlurDefaults.popup(isDark=true)' in full and 'ViewBlurDefaults.frameworkBottomBar(true)' in full
for name in ['FollowPage','SearchPage','MePage']:
    assert 'ProgressiveTopView' in (root/f'src/ink/pengfei/douyin/ui/page/{name}.java').read_text()
assert 'test_grid_layout.sh' in workflow
assert 'versionCode = (System.getenv(\'NLDY_VERSION_CODE\') ?: \'2007\')' in gradle
assert "NLDY_VERSION_NAME:-2.0.7" in build
print('PASS: NLdy 2.0.7 ownership, gesture, COUI materials, responsive grid and version wiring.')

# COUI-only native surface roles and actual full/compat separation.
assert all(x in ui for x in ('actionBackground(', 'fieldBackground(', 'styleInput(', 'dialogSurface(', 'StateListDrawable'))
assert 'new CouiSolidDrawable(c,p.card,CouiTokens.CARD_RADIUS,0,0,2.5f)' in ui
assert 'new CouiSolidDrawable(c,palette().elevatedBackground,CouiTokens.DIALOG_RADIUS,0,0,3f)' in ui
glyphs=(root/'src/ink/pengfei/douyin/ui/CouiGlyphs.java').read_text()
assert 'SPDX-License-Identifier: Apache-2.0' in glyphs and 'PathParser.createPathFromPathData' in glyphs
assert glyphs.count('private static final Glyph ')>=20
assert 'CouiGlyphs.draw(type,filled,canvas,paint,color)' in (root/'src/ink/pengfei/douyin/ui/IconDrawable.java').read_text()
native=(root/'kotlin/ink/pengfei/douyin/ui/compose/NativeMaterialLayer.kt').read_text()
assert 'if (COUI_BLUR_INCLUDED) DockGlassBackdrop' in native and 'NativePanelMaterial(frame' in native
assert 'MaterialBlurDefaults.bottomSheet(isDark=true)' in full and 'NativePanelMaterial' in compat
assert all(x in backdrop for x in ('if ((ancestor as? View) === page) return false','if (!drewPage && !drewVideo)','else if (hasFrame) clearFrame()'))
for name in ('CommentDrawerView','LivePageView'):
    assert 'NativeMaterialLayer' in (root/f'src/ink/pengfei/douyin/ui/{name}.java').read_text()
assert 'drawer.setBackdropSource(curPage,curPage::getToolBackdropTexture)' in feed
fallback=(root/'kotlin/ink/pengfei/douyin/ui/GlassMaterial.kt').read_text()
assert 'LinearGradient' not in fallback and 'setFrameSample' not in fallback
assert 'TextButton(' in (root/'kotlin/ink/pengfei/douyin/ui/compose/WatchDetailHeader.kt').read_text()
assert 'AppThemeLight' in (root/'res/values/styles.xml').read_text()
print('PASS: COUI native semantic controls, source vector paths, full live/sheet materials, solid compatibility fallback and theme roles.')
