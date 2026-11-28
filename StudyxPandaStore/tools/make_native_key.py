#!/usr/bin/env python3
"""Usage: python3 make_native_key.py "YOUR-OBF-KEY"
Prints the C array to paste over kEnc[] in app/src/main/cpp/native-lib.cpp.
The key must be the SAME as Cfg.OBF_KEY in the Admin app."""
import sys
key = sys.argv[1].encode()
MASK = 0x5A
enc = [(b ^ ((MASK + i * 7) & 0xFF)) for i, b in enumerate(key)]
print("static const unsigned char kEnc[] = {" + ", ".join("0x%02X" % x for x in enc) + "};")
print("static const int kLen = %d;" % len(enc))
