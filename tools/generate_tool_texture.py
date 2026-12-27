"""Original hand-authored 32x32 indexed pixel art. No external images or services."""
from pathlib import Path
import struct
import zlib

pixels = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]
ink = (21, 33, 48, 255)
navy = (31, 76, 110, 255)
blue = (43, 119, 158, 255)
paper = (215, 240, 235, 255)
mint = (82, 222, 181, 255)
gold = (250, 188, 81, 255)


def rect(x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            pixels[y][x] = color


# Blueprint folio with a house plan and a golden carpenter's square.
rect(4, 4, 25, 28, ink)
rect(5, 5, 24, 27, navy)
rect(6, 6, 23, 26, blue)
for x in (8, 12, 16, 20):
    rect(x, 7, x, 25, (62, 142, 171, 255))
for y in (9, 13, 17, 21, 25):
    rect(7, y, 22, y, (62, 142, 171, 255))
for i in range(7):
    rect(8 + i, 14 - i, 9 + i, 15 - i, paper)
    rect(15 + i, 8 + i, 16 + i, 9 + i, paper)
rect(10, 15, 20, 23, paper)
rect(12, 17, 14, 19, navy)
rect(17, 18, 19, 23, navy)
rect(10, 24, 21, 24, mint)
rect(2, 5, 4, 7, ink)
rect(2, 25, 5, 27, mint)
rect(23, 3, 28, 23, ink)
rect(24, 4, 27, 24, gold)
rect(19, 23, 27, 26, gold)
for y in (7, 11, 15, 19):
    rect(25, y, 27, y, ink)
rect(24, 4, 24, 21, (255, 222, 146, 255))


def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))


raw = b''.join(b'\x00' + bytes(c for pixel in row for c in pixel) for row in pixels)
png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 32, 32, 8, 6, 0, 0, 0))
png += chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b'')
target = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/dejvax_structure_builder/textures/item/structure_builder_tool.png'
target.parent.mkdir(parents=True, exist_ok=True)
target.write_bytes(png)
