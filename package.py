"""Build Y2 3.2.8 FM system-only test and restore archives. No USB access."""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile, ZIP_DEFLATED
import os, shutil, subprocess, re
from dissect.extfs.extfs import ExtFS

work = Path(os.environ["WORK"]).resolve()
output = Path(__file__).resolve().parent / "packages"
output.mkdir(exist_ok=True)
stock = work / "rom.zip"
original = work / "original.img"
trial = work / "trial.img"
apk = work / "Y2Discovery.apk"
scatter = "MT6582_Android_scatter.txt"

def digest(stream):
    h = sha256()
    for chunk in iter(lambda: stream.read(2**20), b""):
        h.update(chunk)
    return h.hexdigest()

def require(condition, reason):
    if not condition:
        raise ValueError(reason)

with stock.open("rb") as stream:
    require(digest(stream) == "72255744d040f6348c9b4d2b71555f6826f87829fd75a91fedebef2943aa8113", "Unexpected ROM")
with ZipFile(stock) as archive:
    parts = archive.read(scatter).decode().split("- partition_index:")
    # Updater CE compares these two headers to live readbacks before a write.
    # Keep the filenames, but mark both non-downloadable.
    references = {key: archive.read(key) for key in ("MBR", "EBR1")}
    with archive.open("system.img") as src, original.open("wb") as dest:
        shutil.copyfileobj(src, dest)

for i in range(1, len(parts)):
    if "partition_name: ANDROID\n" in parts[i]:
        require("file_name: system.img" in parts[i] and "partition_size: 0x33400000" in parts[i], "System layout")
    else:
        parts[i] = parts[i].replace("is_download: true", "is_download: false")
        if not any("file_name: " + key + "\n" in parts[i] for key in references):
            parts[i] = re.sub("file_name: [^\n]*", "file_name: NONE", parts[i])
layout = "- partition_index:".join(parts)
require(layout.count("is_download: true") == 1 and "system.img\n  is_download: true" in layout, "Partition count")
require(original.stat().st_size == 0x33400000, "Image size")
shutil.copyfile(original, trial)
(work / "context.bin").write_bytes(b"u:object_r:system_file:s0\0")
commands = """write Y2Discovery.apk /app/Y2Discovery.apk
set_inode_field /app/Y2Discovery.apk mode 0100644
set_inode_field /app/Y2Discovery.apk uid 0
set_inode_field /app/Y2Discovery.apk gid 0
ea_set -f context.bin /app/Y2Discovery.apk security.selinux
ea_list /app/Y2Discovery.apk
"""
proc = subprocess.run(["debugfs", "-w", "-f", "-", "trial.img"], cwd=work, input=commands,
                      capture_output=True, text=True, check=True)
print(proc.stdout, proc.stderr)
require('security.selinux (26)' in proc.stdout, "Missing context")
subprocess.run(["e2fsck", "-fn", trial], check=True)

def inventory(image):
    files = {}
    def visit(node, name):
        meta = node.inode
        kind = meta.i_mode & 0xf000
        value = None
        if kind == 0x8000:
            value = digest(node.open())
        elif kind == 0xa000:
            value = node.link
        elif kind == 0x4000:
            for k, child in node.listdir().items():
                if k not in (".", ".."):
                    visit(child, name + "/" + k)
        files[name] = (meta.i_mode, meta.i_uid, meta.i_gid, value)
    with image.open("rb") as stream:
        visit(ExtFS(stream).get("/"), "")
    return files

before, after = inventory(original), inventory(trial)
require(after.pop("/app/Y2Discovery.apk") == (0o100644, 0, 0, sha256(apk.read_bytes()).hexdigest()), "APK mismatch")
require(before == after, "Unexpected changes to stock files")
print("Verified", len(before), "original entries and one new app", flush=True)
checks = []
for image, name in [(trial, "Discovery-test"), (original, "Stock-restore")]:
    path = output / ("Y2-3.2.8-FM-" + name + ".zip")
    if image == trial:
        ini = Path(__file__).with_name("fw_package.ini").read_text(encoding="utf-8")
    else:
        ini = f"""[Firmware]
software_name = Y2 {name}
version = 3.2.8
target_model = Y2
target_type = Stock
description = Y2 3.2.8 FM only - {name} - system only
enabled = true
"""
    with ZipFile(path, "w", ZIP_DEFLATED, compresslevel=2) as z:
        z.writestr(scatter, layout)
        z.writestr("fw_package.ini", ini)
        for key, data in references.items():
            z.writestr(key, data)
        z.write(image, "system.img")
    with ZipFile(path) as z, z.open("system.img") as src, image.open("rb") as ref:
        require(z.read(scatter) == layout.encode() and z.read("fw_package.ini") == ini.encode(), "Metadata mismatch")
        require(all(z.read(key) == data for key, data in references.items()), "Table reference mismatch")
        require(digest(src) == digest(ref), "System archive mismatch")
    with path.open("rb") as stream:
        checks.append(digest(stream) + "  " + path.name)
    print(checks[-1], flush=True)
(output / "SHA256SUMS").write_text("\n".join(checks) + "\n")
