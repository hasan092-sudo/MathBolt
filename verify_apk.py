#!/usr/bin/env python3
"""Verify MathBolt APK: manifest components exist in dex, no referenced
non-framework class is missing (the 1.1.0 launch-crash class of bug:
androidx.tracing.Trace / DefaultLifecycleObserver / emoji flatbuffer were
referenced but not bundled), native OCR libs present, not debuggable."""
import struct, subprocess, sys, zipfile, os, re

apk = sys.argv[1]
z = zipfile.ZipFile(apk)
names = z.namelist()
fail = []

# native libs for real phones
for abi in ("arm64-v8a", "armeabi-v7a", "x86_64"):
    if f"lib/{abi}/libmlkit_google_ocr_pipeline.so" not in names:
        fail.append(f"missing native OCR lib for {abi}")
if not any(n.startswith("assets/mlkit-google-ocr-models/") for n in names):
    fail.append("missing bundled OCR model assets")

# parse dex type/class tables
defined, referenced = set(), set()
for dexname in [n for n in names if re.fullmatch(r"classes\d*\.dex", n)]:
    d = z.read(dexname)
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    str_sz, str_off = u32(0x38), u32(0x3C)
    typ_sz, typ_off = u32(0x40), u32(0x44)
    cls_sz, cls_off = u32(0x60), u32(0x64)
    def readstr(i):
        o = u32(str_off + 4 * i); p = o
        while d[p] & 0x80: p += 1
        p += 1
        return d[p:d.index(b"\0", p)].decode("utf-8", "replace")
    types = [readstr(u32(typ_off + 4 * i)) for i in range(typ_sz)]
    referenced.update(types)
    for i in range(cls_sz):
        defined.add(types[u32(cls_off + 32 * i)])

# manifest components must be defined classes
bt = os.path.expanduser("~/workspace/toolchain/android-sdk/build-tools/34.0.0")
xml = subprocess.run([f"{bt}/aapt", "dump", "xmltree", apk, "AndroidManifest.xml"],
                     capture_output=True, text=True).stdout
if "debuggable" in xml and "0xffffffff" in xml.split("debuggable")[1][:60]:
    fail.append("APK is debuggable")
comps = set(re.findall(r'android:name\(0x[0-9a-f]+\)="([a-z][\w.]+)"', xml))
for c in comps:
    if c.startswith(("android.", "com.shahriar.mathbolt.permission")) or c == "com.google.mlkit.vision.DEPENDENCIES":
        continue
    desc = "L" + c.replace(".", "/") + ";"
    if desc not in defined:
        fail.append(f"manifest component not in dex: {c}")

# referenced but undefined non-framework classes = launch/runtime crash risk.
# Allowlist: annotations and optional-framework types that are never loaded
# as superclasses/interfaces on our code paths.
ALLOW = {
    "Lcom/google/android/apps/common/proguard/UsedByNative;",
    "Lcom/google/auto/value/AutoValue;", "Lcom/google/auto/value/AutoValue$Builder;",
    "Lcom/google/errorprone/annotations/concurrent/GuardedBy;",
    "Llibcore/io/Memory;",
    # gms optional fragment types, only touched if fragment APIs used (we don't)
    "Landroidx/fragment/app/DialogFragment;",
    "Landroidx/fragment/app/FragmentActivity;",
    "Landroidx/fragment/app/FragmentManager;",
}
missing = sorted(t for t in referenced
                 if t.startswith("L") and t not in defined and t not in ALLOW
                 and not t.startswith(("Landroid/", "Ljava/", "Ljavax/", "Lsun/",
                                       "Ljdk/", "Ldalvik/", "Lorg/xml", "Lorg/json",
                                       "Lorg/w3c", "Lorg/apache/http")))
for m in missing:
    fail.append(f"referenced class missing from dex: {m}")

print(f"defined classes: {len(defined)}, referenced types: {len(referenced)}")
if fail:
    print("APK VERIFY FAILED:")
    for f in fail: print(" -", f)
    sys.exit(1)
print("APK VERIFY OK: components present, no missing referenced classes, OCR libs+models present")
