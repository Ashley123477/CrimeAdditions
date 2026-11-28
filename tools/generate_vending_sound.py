"""Generate original motor/coil/clunk audio, then encode Minecraft-compatible mono Vorbis."""
from pathlib import Path
import math, random, struct, subprocess, wave

root = Path(__file__).resolve().parents[1]
rate, duration = 32000, 1.65
rng = random.Random(274)
samples, low = [], 0.0
for i in range(round(rate * duration)):
    t = i / rate
    noise = rng.uniform(-1, 1)
    low = 0.88 * low + 0.12 * noise
    motor = 0.0
    if 0.10 <= t < 1.15:
        envelope = min(1, (t - 0.10) / 0.12, (1.15 - t) / 0.18)
        phase = 2 * math.pi * (105 * t + 14 * t * t)
        motor = envelope * (0.12 * math.sin(phase) + 0.045 * math.sin(phase * 3) + 0.035 * low)
    value = motor
    for start, amplitude, frequency, decay in [(0.03, 0.24, 1100, 55), (0.29, 0.075, 880, 90),
                                              (0.56, 0.075, 790, 90), (0.84, 0.075, 700, 90),
                                              (1.17, 0.45, 105, 17), (1.30, 0.20, 210, 26)]:
        dt = t - start
        if dt >= 0:
            value += amplitude * math.exp(-decay * dt) * (0.7 * math.sin(2 * math.pi * frequency * dt) + 0.3 * noise)
    samples.append(max(-1, min(1, value)))
temporary = root / "build/audio/vending_dispense.wav"
temporary.parent.mkdir(parents=True, exist_ok=True)
with wave.open(str(temporary), "wb") as output:
    output.setnchannels(1); output.setsampwidth(2); output.setframerate(rate)
    output.writeframes(b"".join(struct.pack("<h", round(value * 32767)) for value in samples))
target = root / "src/main/resources/assets/crimeadditions/sounds/vending_dispense.ogg"
target.parent.mkdir(parents=True, exist_ok=True)
subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", str(temporary),
                "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", str(target)], check=True)
print(target)
