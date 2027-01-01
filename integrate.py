"""Build STAR as the main entry point of a pinned GPL-3.0 Android launcher source tree."""
from pathlib import Path
import shutil
import sys
import re
from xml.etree import ElementTree as ET

root = Path(__file__).resolve().parent
engine = Path(sys.argv[1]) / 'ZalithLauncher'
src = engine / 'src/main'
star = src / 'java/star'
star.mkdir(parents=True,exist_ok=True)
for name in ['Profiles.java','Packs.java','Phone.java','Exports.java']:
    shutil.copyfile(root/name,star/name)
for name in ['icon.png','sky.png','index.html','style.css','app.js','studio.js']:
    shutil.copyfile(root/name,src/'assets'/name)
icons = src/'res/drawable-nodpi'
icons.mkdir(exist_ok=True)
shutil.copyfile(root/'icon.png',icons/'star_launcher.png')
shutil.copyfile(root/'LICENSE',src/'assets/STAR-LICENSE.txt')

manifest = src/'AndroidManifest.xml'
ns = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android',ns)
ET.register_namespace('tools','http://schemas.android.com/tools')
a = '{'+ns+'}'
tree = ET.parse(manifest)
app = tree.getroot().find('application')
app.set(a+'icon','@drawable/star_launcher')
app.set(a+'roundIcon','@drawable/star_launcher')
app.set(a+'allowBackup','false')
splash = next(x for x in app.findall('activity') if x.attrib[a+'name'].endswith('.SplashActivity'))
launcher = next(x for x in splash.findall('intent-filter') if any(y.get(a+'name')=='android.intent.action.MAIN' for y in x.findall('action')))
splash.remove(launcher)
main = ET.SubElement(app,'activity',{
    a+'name':'star.Phone', a+'exported':'true', a+'theme':'@android:style/Theme.Material.NoActionBar',
    a+'windowSoftInputMode':'adjustResize', a+'configChanges':'orientation|screenSize|smallestScreenSize|keyboardHidden|uiMode'})
main.append(launcher)
ET.SubElement(app,'provider',{a+'name':'star.Exports',a+'authorities':'$'+'{applicationId}.star.files',
    a+'exported':'false',a+'grantUriPermissions':'true'})
tree.write(manifest,encoding='utf-8',xml_declaration=True)

config=engine/'gradle.properties'
text=config.read_text(encoding='utf-8')
for key,value in dict(launcher_name='StarLauncher',launcher_short_name='STAR',launcher_app_name='STAR LAUNCHER',
        launcher_version_name='1.1.0-star',url_home='https://github.com/foyzen777-oss/STAR-LAUNCHER').items():
    text,count=re.subn('^'+key+'=.*$',key+'='+value,text,flags=re.MULTILINE)
    assert count==1,key
text=re.sub(r'^launcher_version_code=.*$','launcher_version_code=200054',text,flags=re.MULTILINE)
config.write_text(text,encoding='utf-8')
gradle=engine/'build.gradle.kts'
text=gradle.read_text(encoding='utf-8')
assert 'applicationId = zalithPackageName' in text
text=text.replace('applicationId = zalithPackageName','applicationId = "dev.star.launcher"')
text=text.replace('applicationIdSuffix = ".v2"','').replace('applicationIdSuffix = ".debug"','')
# Use the Android build tools' own generated development key instead of upstream signing credentials.
text=text.replace('signingConfig = signingConfigs.getByName("debugBuild")','signingConfig = signingConfigs.getByName("debug")')
gradle.write_text(text,encoding='utf-8')
print("Integrated STAR LAUNCHER into",engine)

# The Android package targets arm64, so compile Rust for the same ABI.
pet = Path(sys.argv[1]) / 'PetLib/build.gradle.kts'
rust = pet.read_text(encoding='utf-8')
rust = re.sub(r'val rustAbis = mapOf\(.*?\n\)', 'val rustAbis = mapOf("arm64-v8a" to "aarch64-linux-android")', rust, flags=re.DOTALL)
pet.write_text(rust,encoding='utf-8')
