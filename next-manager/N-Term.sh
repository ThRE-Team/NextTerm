#!/usr/bin/env bash
set -e

TERM_REPO="term-repo"
KSU_MANAGER="ksu-src/manager"
SOURCE_XML="$TERM_REPO/next-manager/AndroidManifest.xml"
SOURCE_STRINGS="$TERM_REPO/next-manager/strings.xml"
SOURCE_PERMS="$TERM_REPO/next-manager/permissions.xml"
TARGET_MANIFEST="$KSU_MANAGER/app/src/main/AndroidManifest.xml"
TARGET_STRINGS="$KSU_MANAGER/app/src/main/res/values/strings.xml"

echo "=== Integrating N-Term into Next Manager ==="

# 1. Validasi file manifest
if [ ! -f "$SOURCE_XML" ] || [ ! -f "$TARGET_MANIFEST" ]; then
    echo "Error: $SOURCE_XML or $TARGET_MANIFEST not found!"
    exit 1
fi

# 2. Inject Permissions, Activity & Service ke AndroidManifest.xml + custom strings ke strings.xml
echo "Injecting N-Term permissions & entries into AndroidManifest.xml & strings.xml..."
python3 - << 'EOF'
from pathlib import Path

target_manifest_path = Path("ksu-src/manager/app/src/main/AndroidManifest.xml")
target_manifest = target_manifest_path.read_text(encoding="utf-8")

# A. Suntikkan <uses-permission> di atas <application
source_perm_path = Path("term-repo/next-manager/permissions.xml")
if source_perm_path.exists():
    source_perms = source_perm_path.read_text(encoding="utf-8").strip()
    if "MANAGE_EXTERNAL_STORAGE" not in target_manifest:
        if "<application" not in target_manifest:
            raise RuntimeError("Tag <application> tidak ditemukan di target AndroidManifest.xml")
        target_manifest = target_manifest.replace(
            "<application",
            f"{source_perms}\n\n    <application",
            1
        )
else:
    print("Warning: term-repo/next-manager/permissions.xml tidak ditemukan, melewati injeksi permission.")

# B. Suntikkan <activity> & <service> sebelum </application>
source_xml = Path("term-repo/next-manager/AndroidManifest.xml").read_text(encoding="utf-8").strip()
if "</application>" not in target_manifest:
    raise RuntimeError("Tag </application> tidak ditemukan di target AndroidManifest.xml")

if "id.thre.NTermActivity" not in target_manifest:
    target_manifest = target_manifest.replace(
        "</application>",
        f"\n{source_xml}\n    </application>",
        1
    )

target_manifest = target_manifest.replace(
    'android:label="@string/app_name"',
    'android:label="@string/aaa_app_name"'
)
target_manifest_path.write_text(target_manifest, encoding="utf-8")

# C. Suntikkan custom strings ke strings.xml
source_strings_path = Path("term-repo/next-manager/strings.xml")
target_strings_path = Path("ksu-src/manager/app/src/main/res/values/strings.xml")
if source_strings_path.exists() and target_strings_path.exists():
    source_strings = source_strings_path.read_text(encoding="utf-8").strip()
    target_strings = target_strings_path.read_text(encoding="utf-8")
    if 'name="aaa_app_name"' not in target_strings:
        target_strings = target_strings.replace(
            "</resources>",
            f"\n{source_strings}\n</resources>",
            1
        )
        target_strings_path.write_text(target_strings, encoding="utf-8")
EOF

# 3. Tambahkan aturan ProGuard agar R8 tidak menghapus/meng-obfuscate kelas id.thre
PROGUARD_FILE="$KSU_MANAGER/app/proguard-rules.pro"
if [ -f "$PROGUARD_FILE" ] && ! grep -q "id.thre.\*\*" "$PROGUARD_FILE"; then
    echo "Adding ProGuard keep rules for id.thre..."
    cat << 'EOF' >> "$PROGUARD_FILE"

# Keep N-Term & ThRE suite classes from R8 shrinking/obfuscation
-keep class id.thre.** { *; }
-keepclassmembers class id.thre.** { *; }
EOF
fi

# 4. Salin kode sumber id.thre.* ke source tree Next Manager
echo "Copying id.thre source files..."
mkdir -p "$KSU_MANAGER/app/src/main/java/id"
cp -r "$TERM_REPO/app/src/main/java/id/thre" "$KSU_MANAGER/app/src/main/java/id/"

# 5. Arahkan import id.thre.R ke com.rifsxd.ksunext.R
# (Akan otomatis ter-rename oleh workflow menjadi id.next.manager.R atau id.i.bi.R)
find "$KSU_MANAGER/app/src/main/java/id/thre" -type f -name "*.kt" -exec sed -i \
    's/import id\.thre\.R/import com.rifsxd.ksunext.R/g' {} +

# 5.5. Salin file UI kustom Next Manager (Next*Screen) ke ui/screen KernelSU-Next
NEXT_UI_SRC="$TERM_REPO/next-manager/ui"
NEXT_UI_DEST="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/screen"

if [ -d "$NEXT_UI_SRC" ]; then
    echo "Copying custom Next Manager UI screens to com/rifsxd/ksunext/ui/screen..."
    mkdir -p "$NEXT_UI_DEST"
    cp -r "$NEXT_UI_SRC/"* "$NEXT_UI_DEST/"
else
    echo "Warning: $NEXT_UI_SRC tidak ditemukan, melewati penyalinan UI Next Manager."
fi

# 6. Salin resource ikon, mipmap adaptive icon, dan XML keyboard (tanpa menimpa file bawaan KSU)
echo "Copying drawable, mipmap, and xml resources..."
mkdir -p "$KSU_MANAGER/app/src/main/res/drawable" \
         "$KSU_MANAGER/app/src/main/res/drawable-nodpi" \
         "$KSU_MANAGER/app/src/main/res/mipmap-anydpi-v26" \
         "$KSU_MANAGER/app/src/main/res/xml"

cp -rn "$TERM_REPO/app/src/main/res/drawable/"* "$KSU_MANAGER/app/src/main/res/drawable/" 2>/dev/null || true
cp -rn "$TERM_REPO/app/src/main/res/drawable-nodpi/"* "$KSU_MANAGER/app/src/main/res/drawable-nodpi/" 2>/dev/null || true
cp -rn "$TERM_REPO/app/src/main/res/mipmap-anydpi-v26/"* "$KSU_MANAGER/app/src/main/res/mipmap-anydpi-v26/" 2>/dev/null || true
cp -rn "$TERM_REPO/app/src/main/res/xml/"* "$KSU_MANAGER/app/src/main/res/xml/" 2>/dev/null || true

# 6.5. Salin folder assets (assets/bin & asset bawaan ThRE lainnya) ke Next Manager
ASSETS_SRC="$TERM_REPO/app/src/main/assets"
ASSETS_DEST="$KSU_MANAGER/app/src/main/assets"
if [ -d "$ASSETS_SRC" ]; then
    echo "Copying bundled assets (assets/bin, etc.) to Next Manager..."
    mkdir -p "$ASSETS_DEST"
    cp -rf "$ASSETS_SRC/"* "$ASSETS_DEST/" 2>/dev/null || true
else
    echo "Warning: $ASSETS_SRC tidak ditemukan, melewati penyalinan assets."
fi

# 7. Patch Home.kt (TopBar label, StatusCard click -> id.thre.Activity, dan IssueReportCard links)
HOME_KT="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/screen/Home.kt"
if [ -f "$HOME_KT" ]; then
    echo "Patching Home.kt to launch id.thre.Activity on StatusCard tap..."
    python3 - << 'EOF'
from pathlib import Path
import re

home_path = Path("ksu-src/manager/app/src/main/java/com/rifsxd/ksunext/ui/screen/Home.kt")
content = home_path.read_text(encoding="utf-8")

# 1. Ubah app_name di TopBar -> aaa_app_name
content = content.replace(
    "text = stringResource(R.string.app_name)",
    "text = stringResource(R.string.aaa_app_name)"
)

# 2. Ubah link IssueReportCard -> aaa_issue_report_*
content = content.replace(
    "stringResource(R.string.issue_report_github_link)",
    "stringResource(R.string.aaa_issue_report_github_link)"
)
content = content.replace(
    "stringResource(R.string.issue_report_telegram_link)",
    "stringResource(R.string.aaa_issue_report_telegram_link)"
)

# 3. Ubah aksi klik pada StatusCard (mendukung .clickable, .then, maupun onClick = di combinedClickable)
new_click_body = """{
                    if (ksuVersionParam != null) {
                        runCatching {
                            val threIntent = Intent().apply {
                                setClassName(context.packageName, "id.thre.Activity")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(threIntent)
                        }
                    } else {
                        onClickInstall()
                    }
                }"""

# Pola 1: upstream Home.dev.kt (.clickable { if (ksuVersionParam == null) { onClickInstall() } })
pattern_clickable = re.compile(
    r'\.clickable\s*\{\s*if\s*\(\s*ksuVersionParam\s*==\s*null\s*\)\s*\{\s*onClickInstall\(\)\s*\}\s*\}',
    re.DOTALL
)

# Pola 2: jika memakai combinedClickable (onClick = { ... })
pattern_combined_old = re.compile(
    r'onClick\s*=\s*\{\s*if\s*\(\s*ksuVersionParam\s*!=\s*null\s*\)\s*\{.*?\$targetPkg\.Term.*?\}\s*if\s*\(\s*ksuVersionParam\s*==\s*null\s*\)\s*\{\s*onClickInstall\(\)\s*\}\s*\}',
    re.DOTALL
)
pattern_combined_upstream = re.compile(
    r'onClick\s*=\s*\{\s*if\s*\(\s*ksuVersionParam\s*==\s*null\s*\)\s*\{\s*onClickInstall\(\)\s*\}\s*\}',
    re.DOTALL
)

# Pola 3: .then(if (ksuVersionParam == null) Modifier.clickable { onClickInstall() } else Modifier)
pattern_then_clickable = re.compile(
    r'\.then\s*\(\s*if\s*\(\s*ksuVersionParam\s*==\s*null\s*\)\s*Modifier\.clickable\s*\{\s*onClickInstall\(\)\s*\}\s*else\s*Modifier\s*\)',
    re.DOTALL
)

if pattern_clickable.search(content):
    content = pattern_clickable.sub(f".clickable {new_click_body}", content, count=1)
    print("StatusCard .clickable di Home.kt berhasil di-patch -> id.thre.Activity!")
elif pattern_then_clickable.search(content):
    content = pattern_then_clickable.sub(f".clickable {new_click_body}", content, count=1)
    print("StatusCard .then(Modifier.clickable) di Home.kt berhasil di-patch -> id.thre.Activity!")
elif pattern_combined_old.search(content):
    content = pattern_combined_old.sub(f"onClick = {new_click_body}", content, count=1)
    print("StatusCard onClick (dari patch Term lama) berhasil di-patch -> id.thre.Activity!")
elif pattern_combined_upstream.search(content):
    content = pattern_combined_upstream.sub(f"onClick = {new_click_body}", content, count=1)
    print("StatusCard onClick (dari combinedClickable upstream) berhasil di-patch -> id.thre.Activity!")
else:
    print("Warning: Pola klik pada StatusCard di Home.kt tidak ditemukan!")

home_path.write_text(content, encoding="utf-8")
EOF
fi

# 8. Patch AboutCard.kt
ABOUT_KT="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/component/AboutCard.kt"
if [ -f "$ABOUT_KT" ]; then
    echo "Patching AboutCard.kt..."
    python3 - << 'EOF'
from pathlib import Path

about_path = Path("ksu-src/manager/app/src/main/java/com/rifsxd/ksunext/ui/component/AboutCard.kt")
content = about_path.read_text(encoding="utf-8")

content = content.replace(
    "stringResource(id = R.string.app_name)",
    "stringResource(id = R.string.aaa_app_name)"
).replace(
    "https://github.com/KernelSU-Next/KernelSU-Next",
    "https://github.com/ThRE-Team/KernelSU-Next"
)

about_path.write_text(content, encoding="utf-8")
print("AboutCard.kt berhasil di-patch!")
EOF
fi

# 8.5. Patch 9 Screen (import + redirect ke Next*Screen saat isNextHomeStyle() aktif)
SCREEN_DIR="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/screen"
if [ -d "$SCREEN_DIR" ]; then
    echo "Patching 4 N-Screen imports & redirects..."
    SCREEN_DIR="$SCREEN_DIR" python3 - << 'EOF'
import os
from pathlib import Path
import re

screen_dir = Path(os.environ["SCREEN_DIR"])

targets = [
    ("Home.kt",      "HomeScreen",      "NextHomeScreen",      False),
    ("Module.kt",    "ModuleScreen",    "NextModuleScreen",    True),
    ("Settings.kt",  "SettingScreen",   "NextSettingScreen",   False),
    ("SuperUser.kt", "SuperUserScreen", "NextSuperUserScreen", True),
]

for filename, orig_fn, next_fn, pass_vm in targets:
    file_path = screen_dir / filename
    if not file_path.exists():
        print(f"Warning: {filename} tidak ditemukan, melewati...")
        continue

    content = file_path.read_text(encoding="utf-8")

    if "isNextHomeStyle()" in content:
        print(f"Skip: {filename} sudah di-patch.")
        continue

    content, imp_count = re.subn(
        r"((?:^import [^\n]+\n)+)",
        r"\1import id.thre.ui.isNextHomeStyle\n",
        content,
        count=1,
        flags=re.MULTILINE,
    )
    if imp_count == 0:
        raise RuntimeError(f"Blok import tidak ditemukan di {filename}")

    if pass_vm:
        args = "navigator, viewModel"
        fn_pattern = re.compile(
            rf"(fun\s+{orig_fn}\s*\(\s*navigator\s*:\s*DestinationsNavigator\s*,\s*viewModel\s*:\s*\w+\s*\)\s*\{{\s*\n)"
        )
    else:
        args = "navigator"
        fn_pattern = re.compile(
            rf"(fun\s+{orig_fn}\s*\(\s*navigator\s*:\s*DestinationsNavigator\s*\)\s*\{{\s*\n)"
        )

    redirect_block = (
        f"    if (isNextHomeStyle()) {{\n"
        f"        {next_fn}({args})\n"
        f"        return\n"
        f"    }}\n"
    )
    content, fn_count = fn_pattern.subn(r"\1" + redirect_block, content, count=1)
    if fn_count == 0:
        raise RuntimeError(f"Fungsi {orig_fn} tidak ditemukan di {filename}")

    file_path.write_text(content, encoding="utf-8")
    print(f"Patched {filename} -> {next_fn}({args})")
EOF
fi

# 8.5.1. Patch 5 Sub-Layout Screen (auto-detect Next*.kt -> import + redirect saat isNextHomeStyle() aktif)
if [ -d "$SCREEN_DIR" ]; then
    echo "Patching 5 N-Screen sub-layout imports & redirects..."
    SCREEN_DIR="$SCREEN_DIR" python3 - << 'EOF'
from pathlib import Path
import os
import re

screen_dir = Path(os.environ["SCREEN_DIR"])

targets = [
    ("Customization.kt", "NextCustomizationScreen.kt", "CustomizationScreen", "NextCustomizationScreen"),
    ("Install.kt",       "NextInstallScreen.kt",       "InstallScreen",       "NextInstallScreen"),
    ("MetaModule.kt",    "NextMetaModuleScreen.kt",    "MetaModuleScreen",    "NextMetaModuleScreen"),
    ("ModuleRepo.kt",    "NextModuleRepoScreen.kt",    "ModuleRepoScreen",    "NextModuleRepoScreen"),
    ("SuLog.kt",         "NextSuLogScreen.kt",         "SulogScreen",         "NextSulogScreen"),
]

for filename, next_file, orig_fn, next_fn in targets:
    next_path = screen_dir / next_file
    if not next_path.exists():
        print(f"Skip: {next_file} tidak ditemukan, melewati patch {filename}...")
        continue

    file_path = screen_dir / filename
    if not file_path.exists():
        print(f"Warning: {filename} tidak ditemukan, melewati...")
        continue

    content = file_path.read_text(encoding="utf-8")

    if "isNextHomeStyle()" in content:
        print(f"Skip: {filename} sudah di-patch.")
        continue

    # 1. Tambahkan import (SuLog.kt berbeda package sehingga perlu import NextSulogScreen)
    extra_imports = "import id.thre.ui.isNextHomeStyle\n"
    if filename == "SuLog.kt":
        extra_imports = (
            "import com.rifsxd.ksunext.ui.screen.NextSulogScreen\n"
            + extra_imports
        )

    content, imp_count = re.subn(
        r"((?:^import [^\n]+\n)+)",
        r"\1" + extra_imports,
        content,
        count=1,
        flags=re.MULTILINE,
    )
    if imp_count == 0:
        raise RuntimeError(f"Blok import tidak ditemukan di {filename}")

    # 2. Sisipkan redirect di awal fungsi *Screen(navigator: DestinationsNavigator)
    redirect_block = (
        f"    if (isNextHomeStyle()) {{\n"
        f"        {next_fn}(navigator)\n"
        f"        return\n"
        f"    }}\n"
    )
    fn_pattern = re.compile(
        rf"(fun\s+{orig_fn}\s*\(\s*navigator\s*:\s*DestinationsNavigator\s*\)\s*\{{\s*\n)"
    )
    content, fn_count = fn_pattern.subn(r"\1" + redirect_block, content, count=1)
    if fn_count == 0:
        raise RuntimeError(f"Fungsi {orig_fn} tidak ditemukan di {filename}")

    file_path.write_text(content, encoding="utf-8")
    print(f"Patched {filename} -> {next_fn}")
EOF
fi

# 8.5.2. Patch 5 Screen Part 3 (auto-detect Next*Screen saat isNextHomeStyle() aktif)
SCREEN_DIR="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/screen"
if [ -d "$SCREEN_DIR" ]; then
    echo "Patching Part 3 N-Screen imports & redirects..."
    SCREEN_DIR="$SCREEN_DIR" python3 - << 'EOF'
import os
import re

screen_dir = os.environ["SCREEN_DIR"]

targets = [
    (
        "BackupRestore.kt",
        "NextBackupRestoreScreen.kt",
        "BackupRestoreScreen",
        "NextBackupRestoreScreen(navigator)",
    ),
    (
        "Developer.kt",
        "NextDeveloperScreen.kt",
        "DeveloperScreen",
        "NextDeveloperScreen(navigator)",
    ),
    (
        "AppProfile.kt",
        "NextAppProfileScreen.kt",
        "AppProfileScreen",
        "NextAppProfileScreen(navigator, appInfo)",
    ),
    (
        "Flash.kt",
        "NextFlashScreen.kt",
        "FlashScreen",
        "NextFlashScreen(navigator, flashIt)",
    ),
    (
        "ThemeStyle.kt",
        "NextThemeStyleScreen.kt",
        "ThemeScreen",
        "NextThemeStyleScreen(navigator)",
    ),
    (
        "Template.kt",
        "NextTemplateScreen.kt",
        "AppProfileTemplateScreen",
        "NextTemplateScreen(navigator, editorResult, onEditorResultHandled)",
    ),
    (
        "TemplateEditor.kt",
        "NextTemplateEditorScreen.kt",
        "TemplateEditorScreen",
        "NextTemplateEditorScreen(navigator, initialTemplate, readOnly)",
    ),
]

import_line = "import id.thre.ui.isNextHomeStyle"

def find_fn_body_open(text: str, fn_name: str):
    m = re.search(rf"\bfun\s+{re.escape(fn_name)}\s*\(", text)
    if not m:
        return None
    i = m.end() - 1
    depth = 0
    while i < len(text):
        ch = text[i]
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                brace = text.find("{", i + 1)
                return brace + 1 if brace != -1 else None
        i += 1
    return None

for src_name, next_name, fn_name, next_call in targets:
    src_path = os.path.join(screen_dir, src_name)
    next_path = os.path.join(screen_dir, next_name)

    if not os.path.exists(next_path):
        print(f"  [SKIP] {src_name} ({next_name} not found)")
        continue
    if not os.path.exists(src_path):
        print(f"  [SKIP] {src_name} (upstream file not found)")
        continue

    content = open(src_path, "r", encoding="utf-8").read()
    changed = False

    if import_line not in content:
        pkg_match = re.search(r"^(package\s+[^\n]+\n)", content, re.MULTILINE)
        if pkg_match:
            pos = pkg_match.end()
            content = content[:pos] + f"\n{import_line}\n" + content[pos:]
            changed = True

    redirect_line = f"    if (isNextHomeStyle()) {{ {next_call}; return }}"
    if next_call not in content:
        pos = find_fn_body_open(content, fn_name)
        if pos is not None:
            content = content[:pos] + f"\n{redirect_line}\n" + content[pos:]
            changed = True
            print(f"  [OK] {src_name} -> {next_call}")
        else:
            print(f"  [WARN] {src_name}: signature fun {fn_name}(...) not found")
            continue
    else:
        print(f"  [SKIP] {src_name} (already patched)")

    if changed:
        open(src_path, "w", encoding="utf-8").write(content)
EOF
fi

# 8.5.3. Patch stackShape() agar mengikuti Corner Radius dari EnjoyTheme
COMP_DIR="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/component"
if [ -d "$COMP_DIR" ]; then
    echo "Patching stackShape() for EnjoyTheme corner radius..."
    COMP_DIR="$COMP_DIR" python3 - << 'EOF'
import os
import re

comp_dir = os.environ["COMP_DIR"]
marker = "// enjoy-corner-patched"
import_line = "import id.thre.ui.rememberNextCornerRadius"

patched_any = False

for fname in sorted(os.listdir(comp_dir)):
    if not fname.endswith(".kt"):
        continue
    fpath = os.path.join(comp_dir, fname)
    content = open(fpath, "r", encoding="utf-8").read()
    if "fun stackShape(" not in content:
        continue
    if marker in content:
        print(f"  [SKIP] {fname} (already patched)")
        patched_any = True
        continue

    changed = False

    # 1. Pastikan import rememberNextCornerRadius ada
    if import_line not in content:
        pkg_match = re.search(r"^(package\s+[^\n]+\n)", content, re.MULTILINE)
        if pkg_match:
            pos = pkg_match.end()
            content = content[:pos] + f"\n{import_line}\n" + content[pos:]
            changed = True

    # 2. Cari fun stackShape(isFirst: Boolean = ..., isLast: Boolean = ...)
    fn_match = re.search(
        r"((?:@Composable\s*\n\s*)?fun\s+stackShape\s*\(\s*isFirst\s*:\s*Boolean\s*=\s*false\s*,\s*isLast\s*:\s*Boolean\s*=\s*false\s*\)\s*(?::\s*[\w.]+)?\s*)",
        content,
    )
    if not fn_match:
        print(f"  [WARN] {fname}: signature fun stackShape(isFirst, isLast) not matched")
        continue

    start = fn_match.start()
    end = fn_match.end()
    sig = fn_match.group(1)

    # Tambahkan @Composable jika belum ada
    if "@Composable" not in sig:
        sig = "@Composable\n" + sig.lstrip()

    # Tangani body berupa block '{ ... }' atau expression '= ...'
    rest = content[end:]
    if rest.lstrip().startswith("{"):
        brace_idx = content.index("{", end)
        depth = 0
        i = brace_idx
        while i < len(content):
            if content[i] == "{":
                depth += 1
            elif content[i] == "}":
                depth -= 1
                if depth == 0:
                    close_idx = i
                    break
            i += 1
        else:
            print(f"  [WARN] {fname}: closing brace for stackShape not found")
            continue

        new_body = (
            "{\n"
            f"    {marker}\n"
            "    val outer = rememberNextCornerRadius(24.dp)\n"
            "    val inner = if (outer == 24.dp) 4.dp else (outer * 0.25f).coerceAtMost(8.dp)\n"
            "    return androidx.compose.foundation.shape.RoundedCornerShape(\n"
            "        topStart = if (isFirst) outer else inner,\n"
            "        topEnd = if (isFirst) outer else inner,\n"
            "        bottomStart = if (isLast) outer else inner,\n"
            "        bottomEnd = if (isLast) outer else inner,\n"
            "    )\n"
            "}"
        )
        content = content[:start] + sig + new_body + content[close_idx + 1:]
        changed = True
    elif rest.lstrip().startswith("="):
        line_end = content.find("\n", end)
        if line_end == -1:
            line_end = len(content)
        new_body = (
            "{\n"
            f"    {marker}\n"
            "    val outer = rememberNextCornerRadius(24.dp)\n"
            "    val inner = if (outer == 24.dp) 4.dp else (outer * 0.25f).coerceAtMost(8.dp)\n"
            "    return androidx.compose.foundation.shape.RoundedCornerShape(\n"
            "        topStart = if (isFirst) outer else inner,\n"
            "        topEnd = if (isFirst) outer else inner,\n"
            "        bottomStart = if (isLast) outer else inner,\n"
            "        bottomEnd = if (isLast) outer else inner,\n"
            "    )\n"
            "}"
        )
        content = content[:start] + sig + new_body + content[line_end:]
        changed = True
    else:
        print(f"  [WARN] {fname}: unsupported stackShape body format")
        continue

    if changed:
        open(fpath, "w", encoding="utf-8").write(content)
        print(f"  [OK] {fname} -> stackShape() patched")
        patched_any = True

if not patched_any:
    print("  [SKIP] fun stackShape() not found in ui/component")
EOF
fi

# 8.6. Patch MainActivity.kt (Fix Wallpaper BG: import Color & Scaffold containerColor = Color.Transparent)
MAIN_ACTIVITY_KT="$KSU_MANAGER/app/src/main/java/com/rifsxd/ksunext/ui/MainActivity.kt"
if [ -f "$MAIN_ACTIVITY_KT" ]; then
    echo "Patching MainActivity.kt for transparent Scaffold wallpaper background..."
    python3 - << 'EOF'
from pathlib import Path
import re

main_act_path = Path("ksu-src/manager/app/src/main/java/com/rifsxd/ksunext/ui/MainActivity.kt")
content = main_act_path.read_text(encoding="utf-8")

# 1. Pastikan import androidx.compose.ui.graphics.Color tersedia
if "import androidx.compose.ui.graphics.Color" not in content:
    if "import androidx.compose.ui.graphics.graphicsLayer" in content:
        content = content.replace(
            "import androidx.compose.ui.graphics.graphicsLayer",
            "import androidx.compose.ui.graphics.Color\nimport androidx.compose.ui.graphics.graphicsLayer",
            1,
        )
    else:
        content, imp_count = re.subn(
            r"((?:^import [^\n]+\n)+)",
            r"\1import androidx.compose.ui.graphics.Color\n",
            content,
            count=1,
            flags=re.MULTILINE,
        )
        if imp_count == 0:
            raise RuntimeError("Blok import tidak ditemukan di MainActivity.kt")

# 2. Tambahkan containerColor = Color.Transparent pada Scaffold utama
target_line = "contentWindowInsets = WindowInsets(0, 0, 0, 0)"
replacement_line = "containerColor = Color.Transparent,\n                            contentWindowInsets = WindowInsets(0, 0, 0, 0)"

if "containerColor = Color.Transparent" not in content:
    if target_line not in content:
        raise RuntimeError("Baris contentWindowInsets = WindowInsets(0, 0, 0, 0) tidak ditemukan di MainActivity.kt")
    content = content.replace(target_line, replacement_line, 1)

main_act_path.write_text(content, encoding="utf-8")
print("MainActivity.kt berhasil di-patch (Fix Wallpaper BG)!")
EOF
else
    echo "Warning: $MAIN_ACTIVITY_KT tidak ditemukan, melewati patch MainActivity.kt."
fi

# 9. Verifikasi hasil injeksi di log
echo "Verifying injected permissions & manifest entries:"
grep -n "uses-permission" "$TARGET_MANIFEST"
grep -n "id.thre" "$TARGET_MANIFEST"
echo "N-Term integration completed successfully!"
