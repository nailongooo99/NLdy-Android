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
assert "android.enableR8.fullMode=true" in (root / 'gradle.properties').read_text()
assert (root / '.github/workflows/release.yml').is_file()
print(f'PASS: {len(activities)} portrait activities; {len(java)} Java sources; NLdy branding, removed TV remote and update references, R8 release config.')

kotlin = list((root / 'kotlin').rglob('*.kt'))
assert len(kotlin) >= 8
assert "org.jetbrains.kotlin.android" in gradle and "org.jetbrains.kotlin.plugin.compose" in gradle
assert "compose true" in gradle and "testReleaseUnitTest" in (root / 'build.sh').read_text()
assert (root / 'tests/ink/pengfei/douyin/ui/compose/WatchPolicyTest.java').is_file()
for name, component in [('VideoPage','WatchChromeView'),('FeedView','WatchToolPanel'),('CommentDrawerView','WatchDetailHeader')]:
    assert any(component in f.read_text() for f in java if f.stem == name), name
assert any("GlassDockView" in f.read_text() and "ComponentActivity" in f.read_text() for f in java if f.stem == 'MainActivity')
assert any("ComponentActivity" in f.read_text() for f in java if f.stem == 'PlayerActivity')
assert not (root / 'src/ink/pengfei/douyin/ui/GlassMaterial.java').is_file()
print(f'PASS: {len(kotlin)} Kotlin files; actual Compose integration, lifecycle owners, Kotlin/JUnit build gate.')

# Single Glasmio visual contract: no default native loading drawable or alternate token sets.
ui = (root / 'src/ink/pengfei/douyin/ui/Ui.java').read_text()
assert 'GlasmioTokens.palette' in ui and 'new GlasmioSolidDrawable' in ui
assert 'new GlasmioProgressDrawable' in ui and 'GlasmioTokens.text' in ui
for f in java:
    if f.name != 'Ui.java':
        assert 'new ProgressBar(' not in f.read_text(), f
for f in kotlin:
    assert 'RoundedCornerShape(' not in f.read_text(), f
assert 'GlasmioTokens.text' in (root/'kotlin/ink/pengfei/douyin/ui/compose/GlassWidgets.kt').read_text()
assert 'palette.restingLens' in (root/'kotlin/ink/pengfei/douyin/ui/compose/DockGlassBackdrop.kt').read_text()
assert (root/'third_party/glasmio/LICENSE').is_file()
assert 'test_glasmio_tokens.sh' in (root/'.github/workflows/release.yml').read_text()
print('PASS: shared Glasmio tokens, shape adapters, progress indicators, and CI design checks.')

# Live dock: the source and the optical layer are distinct; page body draws beneath.
main = (root/'src/ink/pengfei/douyin/MainActivity.java').read_text()
assert 'root.addView(pageHost, match())' in main
assert 'dockHost.setBackgroundColor(Ui.BG)' not in main
assert 'setBackdropSource(backdrop,live)' in main and 'setBackdropActive(false)' in main
for name in ['FollowPage','MePage','SearchPage']:
    assert 'scroll.setDockInsetPx(pixels)' in (root/f'src/ink/pengfei/douyin/ui/page/{name}.java').read_text()
dock = (root/'kotlin/ink/pengfei/douyin/ui/compose/GlassDockView.kt').read_text()
backdrop = (root/'kotlin/ink/pengfei/douyin/ui/compose/DockGlassBackdrop.kt').read_text()
assert 'addView(optical,LayoutParams(-1,-1))' in dock
assert 'background=Ui.glass' not in dock
assert 'page.draw(c)' in backdrop and 'DockGlassOptics.render' in backdrop
assert 'video.getBitmap' in backdrop and 'Arrays.equals(input,previous)' in backdrop
assert 'zoom.set(' in backdrop and 'canvas.clipPath(lensPath)' in backdrop
assert 'removeOnPreDrawListener(preDraw)' in backdrop and 'removeCallbacks(captureTask)' in backdrop
assert 'test_dock_glass.sh' in (root/'.github/workflows/release.yml').read_text()
print('PASS: live dock backdrop, true sampled optics, scroll-safe insets, lifecycle and tests wired.')
