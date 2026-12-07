#!/usr/bin/env python3
"""Print the SHA-256 fingerprint of the first APK Signature Scheme v2 certificate."""
import hashlib
import struct
import sys
import zipfile


def read_length_prefixed(data):
    if len(data) < 4:
        raise ValueError("Truncated length")
    size, = struct.unpack_from('<I', data)
    if size > len(data) - 4:
        raise ValueError("Truncated data")
    return data[4:4 + size], data[4 + size:]


def certificate(path):
    with open(path, 'rb') as apk, zipfile.ZipFile(apk) as zip_file:
        cd_offset = zip_file.start_dir
        apk.seek(cd_offset - 24)
        footer = apk.read(24)
        if len(footer) != 24 or footer[8:] != b'APK Sig Block 42':
            raise ValueError('Missing APK signing block')
        block_size, = struct.unpack_from('<Q', footer)
        if block_size > cd_offset - 8:
            raise ValueError('Invalid APK signing block size')
        apk.seek(cd_offset - block_size - 8)
        block = apk.read(block_size + 8)
        if len(block) != block_size + 8 or struct.unpack_from('<Q', block)[0] != block_size:
            raise ValueError('Invalid APK signing block')
        offset = 8
        while offset < len(block) - 24:
            entry_size, = struct.unpack_from('<Q', block, offset)
            if entry_size < 4 or offset + 8 + entry_size > len(block) - 24:
                raise ValueError('Invalid APK signing entry')
            entry_id, = struct.unpack_from('<I', block, offset + 8)
            entry = block[offset + 12:offset + 8 + entry_size]
            if entry_id == 0x7109871a:  # APK Signature Scheme v2
                signers, _ = read_length_prefixed(entry)
                signer, _ = read_length_prefixed(signers)
                signed_data, _ = read_length_prefixed(signer)
                _, rest = read_length_prefixed(signed_data)  # digests
                certificates, _ = read_length_prefixed(rest)
                cert, _ = read_length_prefixed(certificates)
                return cert
            offset += 8 + entry_size
    raise ValueError('Missing v2 signing certificate')


if __name__ == '__main__':
    print(hashlib.sha256(certificate(sys.argv[1])).hexdigest())
