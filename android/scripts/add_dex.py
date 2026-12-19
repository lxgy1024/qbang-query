"""Append classes.dex to the linked APK without rewriting existing entries.

Existing entries (especially the uncompressed, 4-byte aligned resources.arsc
required on Android 11+) are preserved as-is; zipalign runs afterwards.
"""

import shutil
import sys
import zipfile


def main():
    base_apk, dex_path, out_apk = sys.argv[1], sys.argv[2], sys.argv[3]
    shutil.copyfile(base_apk, out_apk)
    with zipfile.ZipFile(out_apk, "a", compression=zipfile.ZIP_DEFLATED) as zout:
        zout.write(dex_path, "classes.dex")
    print("wrote", out_apk)


if __name__ == "__main__":
    main()
