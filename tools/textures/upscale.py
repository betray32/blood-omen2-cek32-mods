"""Makes sharper textures from your own copy of the game, for the launcher's Textures page.

    python upscale.py extract "<game>/DATA" work [sl02 sl01]   writes work/in/*.png; every archive if none is named
    realesrgan-ncnn-vulkan -i work/in -o work/out -n realesrgan-x4plus -s 4
    python upscale.py pack work <folder of .dds files>
    python upscale.py font "<game>/DATA" <folder of .dds files>   sharper letters; needs no model

Each texture is named after the hash and size that native/textures.c looks for. Needs numpy and av.
"""
import json
import struct
import sys
import zlib
from multiprocessing import Pool
from pathlib import Path

import av
import numpy as np

PAD = 16  # Textures repeat, so each one is enlarged with a border of itself to keep the seams invisible.
SCALE = 4
LETTER_EDGE = 0.45  # How much of a pixel a letter must cover to count; lower makes the letters bolder.


def fnv(data):
    value = 0xCBF29CE484222325
    for byte in data:
        value = ((value ^ byte) * 0x100000001B3) & 0xFFFFFFFFFFFFFFFF
    return value


def textures(archive):
    """Yields (width, height, format, first level) of every compressed texture."""
    data = archive.read_bytes()
    at = data.find(b"DDS ")
    while at >= 0:
        if struct.unpack_from("<I", data, at + 4)[0] == 124:
            height, width = struct.unpack_from("<II", data, at + 12)
            kind = data[at + 84:at + 88]
            if kind[:3] == b"DXT":
                size = max(1, (width + 3) // 4) * max(1, (height + 3) // 4) * (8 if kind == b"DXT1" else 16)
                yield width, height, kind.decode(), data[at + 128:at + 128 + size]
        at = data.find(b"DDS ", at + 4)


def rgb565(value):
    r, g, b = value >> 11 & 31, value >> 5 & 63, value & 31
    return np.stack([r * 255 // 31, g * 255 // 63, b * 255 // 31], -1).astype(np.int32)


def decode(width, height, kind, data):
    blocks_x, blocks_y = (width + 3) // 4, (height + 3) // 4
    raw = np.frombuffer(data, np.uint8).reshape(blocks_x * blocks_y, -1)
    color = raw[:, -8:]
    ends = color[:, :4].copy().view("<u2").astype(np.int32)
    bits = color[:, 4:].copy().view("<u4").astype(np.int64)
    index = (bits >> (2 * np.arange(16))) & 3
    a, b = rgb565(ends[:, 0]), rgb565(ends[:, 1])
    four = (ends[:, 0] > ends[:, 1]) | (kind != "DXT1")
    palette = np.stack([a, b, np.where(four[:, None], (2 * a + b) // 3, (a + b) // 2),
                        np.where(four[:, None], (a + 2 * b) // 3, 0)], 1)
    pixels = np.empty((len(raw), 16, 4), np.uint8)
    pixels[..., :3] = np.take_along_axis(palette, index[..., None], 1)
    pixels[..., 3] = np.where(~four[:, None] & (index == 3), 0, 255)
    if kind in ("DXT2", "DXT3"):
        alpha = raw[:, :8].copy().view("<u8").astype(np.uint64)
        pixels[..., 3] = ((alpha >> (4 * np.arange(16, dtype=np.uint64))) & np.uint64(15)).astype(np.uint8) * 17
    elif kind in ("DXT4", "DXT5"):
        alpha = raw[:, :8].copy().view("<u8").astype(np.uint64)
        index = ((alpha >> (np.uint64(16) + 3 * np.arange(16, dtype=np.uint64))) & np.uint64(7)).astype(np.int64)
        lo, hi = raw[:, 0].astype(np.int32), raw[:, 1].astype(np.int32)
        steps = [lo, hi]
        for i in range(1, 7):
            five = (lo * (5 - i) + hi * i) // 5 if i < 5 else np.full_like(lo, 0 if i == 5 else 255)
            steps.append(np.where(lo > hi, (lo * (7 - i) + hi * i) // 7, five))
        pixels[..., 3] = np.take_along_axis(np.stack(steps, 1), index, 1)
    image = pixels.reshape(blocks_y, blocks_x, 4, 4, 4).transpose(0, 2, 1, 3, 4)
    return image.reshape(blocks_y * 4, blocks_x * 4, 4)[:height, :width]


def encode_color(blocks):
    """BC1 in four-colour mode: the two ends of each block along its main axis, then the nearest step."""
    pixels = blocks[..., :3].astype(np.float32)
    mean = pixels.mean(1, keepdims=True)
    centered = pixels - mean
    axis = np.linalg.eigh(np.einsum("nij,nik->njk", centered, centered))[1][:, :, -1]
    along = np.einsum("nij,nj->ni", centered, axis)
    inset = (along.max(1) - along.min(1)) / 32
    ends = [mean[:, 0] + (along.max(1) - inset)[:, None] * axis, mean[:, 0] + (along.min(1) + inset)[:, None] * axis]
    packed = []
    for end in ends:
        end = np.clip(end, 0, 255)
        r, g, b = (np.rint(end[:, i] * m / 255).astype(np.int32) for i, m in ((0, 31), (1, 63), (2, 31)))
        packed.append(r << 11 | g << 5 | b)
    first, second = np.maximum(*packed), np.minimum(*packed)
    a, b = rgb565(first).astype(np.float32), rgb565(second).astype(np.float32)
    palette = np.stack([a, b, (2 * a + b) / 3, (a + 2 * b) / 3], 1)
    index = ((pixels[:, :, None] - palette[:, None]) ** 2).sum(-1).argmin(-1).astype(np.uint32)
    index[first == second] = 0
    out = np.empty((len(blocks), 8), np.uint8)
    out[:, :4] = np.stack([first, second], 1).astype("<u2").view(np.uint8)
    out[:, 4:] = (index << (2 * np.arange(16, dtype=np.uint32))).sum(1).astype("<u4")[:, None].view(np.uint8)
    return out


def encode_alpha(blocks):
    alpha = blocks[..., 3].astype(np.int32)
    hi, lo = alpha.max(1), alpha.min(1)
    steps = np.stack([hi, lo] + [(hi * (7 - i) + lo * i) // 7 for i in range(1, 7)], 1)
    index = np.abs(alpha[:, :, None] - steps[:, None]).argmin(-1).astype(np.uint64)
    index[hi == lo] = 0
    bits = (index << (3 * np.arange(16, dtype=np.uint64))).sum(1).astype(np.uint64)
    out = np.empty((len(blocks), 8), np.uint8)
    out[:, 0], out[:, 1] = hi, lo
    out[:, 2:] = bits.astype("<u8")[:, None].view(np.uint8)[:, :6]
    return out


def dds(image):
    """The image with all its smaller levels, as DXT1, or DXT5 when it has transparency."""
    height, width = image.shape[:2]
    clear = bool((image[..., 3] < 255).any())
    levels, body, level = 0, b"", image.astype(np.float32)
    while True:
        h, w = level.shape[:2]
        full = np.pad(level, ((0, -h % 4), (0, -w % 4), (0, 0)), "edge")
        blocks = full.reshape(full.shape[0] // 4, 4, -1, 4, 4).transpose(0, 2, 1, 3, 4).reshape(-1, 16, 4)
        blocks = np.rint(blocks).astype(np.uint8)
        color = encode_color(blocks)
        body += (np.hstack([encode_alpha(blocks), color]) if clear else color).tobytes()
        levels += 1
        if h == w == 1:
            break
        level = np.pad(level, ((0, h % 2 if h > 1 else 1), (0, w % 2 if w > 1 else 1), (0, 0)), "edge")
        level = (level[::2, ::2] + level[1::2, ::2] + level[::2, 1::2] + level[1::2, 1::2]) / 4
    size = max(1, (width + 3) // 4) * max(1, (height + 3) // 4) * (16 if clear else 8)
    return (struct.pack("<4s7I44x", b"DDS ", 124, 0xA1007, height, width, size, 0, levels)
            + struct.pack("<2I4s5I", 32, 4, b"DXT5" if clear else b"DXT1", 0, 0, 0, 0, 0)
            + struct.pack("<5I", 0x401008, 0, 0, 0, 0) + body)


def cubic(image, scale):
    """Enlargement with smooth curves (Catmull-Rom)."""
    for axis in (0, 1):
        size = image.shape[axis]
        place = (np.arange(size * scale) + 0.5) / scale - 0.5
        low = np.floor(place).astype(int)
        t = place - low
        weights = ((-t + 2 * t**2 - t**3) / 2, (2 - 5 * t**2 + 3 * t**3) / 2,
                   (t + 4 * t**2 - 3 * t**3) / 2, (-t**2 + t**3) / 2)
        shape = [-1 if i == axis else 1 for i in range(image.ndim)]
        image = sum(np.take(image, np.clip(low + i - 1, 0, size - 1), axis) * weight.reshape(shape)
                    for i, weight in enumerate(weights))
    return image


def sharpen_letters(pixels):
    """Twice the size, with the outline redrawn: the soft edge is found eight times finer, then made crisp."""
    alpha = cubic(pixels[..., 3] / 255.0, 8)
    alpha = np.clip((alpha - LETTER_EDGE) * 4 + 0.5, 0, 1)
    size = pixels.shape[0] * 2
    result = cubic(pixels.astype(np.float64), 2)
    result[..., 3] = alpha.reshape(size, 4, size, 4).mean((1, 3)) * 255
    return np.rint(np.clip(result, 0, 255)).astype(np.uint8)


def font(data, target):
    """The letters are in an uncompressed image that the game keeps twice, one of them upside down."""
    target.mkdir(parents=True, exist_ok=True)
    for archive in ("Code.big", "precode.big"):
        content = (data / archive).read_bytes()
        at = content.find(b"DDS ")
        while at >= 0 and struct.unpack_from("<2I", content, at + 12) + struct.unpack_from("<I", content, at + 88) != (
                256, 256, 32):
            at = content.find(b"DDS ", at + 4)
        if at < 0:
            print("no letters in", archive)
            continue
        first = content[at + 128:at + 128 + 256 * 256 * 4]
        level = sharpen_letters(np.frombuffer(first, np.uint8).reshape(256, 256, 4))
        side, body, levels = level.shape[0], b"", 0
        while True:
            body += level.tobytes()
            levels += 1
            size = level.shape[0] // 2
            if not size:
                break
            level = np.rint(level.reshape(size, 2, size, 2, 4).mean((1, 3))).astype(np.uint8)
        head = (struct.pack("<4s7I44x", b"DDS ", 124, 0x2100F, side, side, side * 4, 0, levels)
                + struct.pack("<8I", 32, 0x41, 0, 32, 0xFF0000, 0xFF00, 0xFF, 0xFF000000)
                + struct.pack("<5I", 0x401008, 0, 0, 0, 0))
        (target / f"{fnv(first):016x}_256x256.dds").write_bytes(head + body)
        print("letters of", archive)


def write_png(path, image):
    height, width, channels = image.shape
    rows = b"".join(b"\0" + row.tobytes() for row in image)

    def chunk(name, data):
        return struct.pack(">I", len(data)) + name + data + struct.pack(">I", zlib.crc32(name + data))

    path.write_bytes(b"\x89PNG\r\n\x1a\n"
                     + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, {3: 2, 4: 6}[channels], 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(rows, 6)) + chunk(b"IEND", b""))


def read_png(path):
    with av.open(str(path)) as file:
        return next(file.decode(video=0)).to_ndarray(format="rgb24")


def enlarge(image, scale):
    """Smooth enlargement that wraps around the edges."""
    image = image.astype(np.float32)
    for axis in (0, 1):
        size = image.shape[axis]
        place = (np.arange(size * scale) + 0.5) / scale - 0.5
        low = np.floor(place).astype(int)
        part = (place - low).reshape([-1 if i == axis else 1 for i in range(image.ndim)])
        image = np.take(image, low % size, axis) * (1 - part) + np.take(image, (low + 1) % size, axis) * part
    return image


def extract(data, work, levels):
    for folder in ("in", "raw", "out"):
        (work / folder).mkdir(parents=True, exist_ok=True)
    found, done = {}, set()
    archives = [data / (level + ".big") for level in levels] or sorted(data.glob("*.big"))
    for archive in archives:
        for width, height, kind, first in textures(archive):
            # The same texture is repeated in many archives.
            if (width, height, kind, first) in done:
                continue
            done.add((width, height, kind, first))
            name = f"{fnv(first):016x}_{width}x{height}"
            # Tiny ones are glows and particles; there is nothing to recover in them.
            if name in found or min(width, height) < 32:
                continue
            image = decode(width, height, kind, first)
            found[name] = kind
            np.save(work / "raw" / (name + ".npy"), image)
            write_png(work / "in" / (name + ".png"), np.pad(image, ((PAD, PAD), (PAD, PAD), (0, 0)), "wrap")[..., :3])
    (work / "textures.json").write_text(json.dumps(found, indent=1))
    print(len(found), "textures")


def improve(original, sharp):
    """Cuts the border off and keeps the original's colours, which the model shifts slightly."""
    edge = PAD * SCALE
    sharp = sharp[edge:-edge, edge:-edge, :3].astype(np.float32)
    height, width = original.shape[:2]
    small = sharp.reshape(height, SCALE, width, SCALE, 3).mean((1, 3))
    error = original[..., :3] - small
    error = sum(np.roll(error, (y, x), (0, 1)) for y in (-1, 0, 1) for x in (-1, 0, 1)) / 9
    result = np.empty((height * SCALE, width * SCALE, 4), np.float32)
    result[..., :3] = sharp + enlarge(error, SCALE)
    result[..., 3] = enlarge(original[..., 3], SCALE)
    return np.rint(np.clip(result, 0, 255)).astype(np.uint8)


def faithful(original, sharp):
    """False where the model lost the pattern, or drew lines into the grey frames of the water's shimmer."""
    color = original[..., :3].astype(np.float32)
    if max(original.shape[:2]) <= 64 and (color.max(-1) - color.min(-1)).mean() < 3:
        return False
    edge = PAD * SCALE
    height, width = original.shape[:2]
    small = sharp[edge:-edge, edge:-edge].reshape(height, SCALE, width, SCALE, 3).mean((1, 3, 4))
    grey = color.mean(-1)
    return grey.std() < 1 or np.corrcoef(grey.ravel(), small.ravel())[0, 1] > 0.85


def animations(work, names):
    """The frames of animated water and the like: the model would invent something else in each, and it would flicker."""
    groups = {}
    for name in names:
        image = np.load(work / "raw" / (name + ".npy")).astype(np.float32)
        look = np.append(np.append(image[..., :3].mean((0, 1)), image[..., :3].std((0, 1))), image[..., 3].mean() / 2)
        groups.setdefault((name.split("_")[1], names[name]), []).append((name, look))
    frames = set()
    for group in groups.values():
        looks, left = np.array([look for _, look in group]), set(range(len(group)))
        while left:
            alike = reached = {left.pop()}
            while reached:
                near = {i for i in left if any(np.abs(looks[i] - looks[j]).max() < 1.5 for j in reached)}
                left -= near
                alike, reached = alike | near, near
            if len(alike) >= 6:
                frames |= {group[i][0] for i in alike}
    return frames


def pack_one(job):
    raw, sharp, target = job
    original, sharp = np.load(raw), read_png(sharp)
    if not faithful(original, sharp):
        return 0
    target.write_bytes(dds(improve(original, sharp)))
    return 1


def pack(work, target):
    target.mkdir(parents=True, exist_ok=True)
    names = json.loads((work / "textures.json").read_text())
    still = animations(work, names)
    jobs = [(work / "raw" / (name + ".npy"), work / "out" / (name + ".png"), target / (name + ".dds"))
            for name in names if name not in still and (work / "out" / (name + ".png")).exists()]
    with Pool(6) as pool:
        packed = sum(pool.map(pack_one, jobs, 4))
    print(packed, "of", len(names), "textures packed; the rest keep the original")


if __name__ == "__main__":
    if sys.argv[1] == "extract":
        extract(Path(sys.argv[2]), Path(sys.argv[3]), sys.argv[4:])
    elif sys.argv[1] == "font":
        font(Path(sys.argv[2]), Path(sys.argv[3]))
    else:
        pack(Path(sys.argv[2]), Path(sys.argv[3]))
