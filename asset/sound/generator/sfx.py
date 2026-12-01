import math
import os
import random
import struct
import wave

SAMPLE_RATE = 44100
OUT_DIR = "sfx_8bit"


def pulse(phase: float, duty: float = 0.5) -> float:
    return 1.0 if (phase % 1.0) < duty else -1.0


def triangle(phase: float) -> float:
    p = phase % 1.0
    return 4.0 * p - 1.0 if p < 0.5 else 3.0 - 4.0 * p


def save_wav(samples: list[float], filename: str) -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, filename)
    peak = max((abs(s) for s in samples), default=1.0)
    scale = 0.90 / peak if peak > 0 else 1.0

    pcm = bytearray()
    for s in samples:
        val = max(-1.0, min(1.0, s * scale))
        pcm.extend(struct.pack("<h", int(val * 32767)))

    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(pcm)


def mix_tone(
    buf: list[float],
    start_sec: float,
    dur_sec: float,
    f_start: float,
    f_end: float,
    vol: float = 0.5,
    wave_type: str = "pulse50",
    decay: float = 6.0,
) -> None:
    start = int(start_sec * SAMPLE_RATE)
    n = int(dur_sec * SAMPLE_RATE)
    end = min(len(buf), start + n)
    phase = 0.0
    for idx, i in enumerate(range(start, end)):
        t = idx / SAMPLE_RATE
        prog = idx / max(1, n)
        freq = f_start + (f_end - f_start) * prog
        env = math.exp(-decay * t)
        if t < 0.003:
            env *= t / 0.003
        if wave_type == "pulse50":
            v = pulse(phase, 0.50)
        elif wave_type == "pulse25":
            v = pulse(phase, 0.25)
        elif wave_type == "pulse12":
            v = pulse(phase, 0.125)
        else:
            v = triangle(phase)
        buf[i] += v * vol * env
        phase += freq / SAMPLE_RATE


def mix_noise(
    buf: list[float],
    start_sec: float,
    dur_sec: float,
    vol: float = 0.5,
    decay: float = 8.0,
    downsample: int = 4,
    seed: int = 1,
) -> None:
    rng = random.Random(seed)
    start = int(start_sec * SAMPLE_RATE)
    n = int(dur_sec * SAMPLE_RATE)
    end = min(len(buf), start + n)
    hold = 0.0
    for idx, i in enumerate(range(start, end)):
        t = idx / SAMPLE_RATE
        if idx % downsample == 0:
            hold = rng.uniform(-1.0, 1.0)
        env = math.exp(-decay * t)
        buf[i] += hold * vol * env


# ==========================================
# 1. BOMB & EXPLOSION
# ==========================================

def sfx_bomb_place() -> list[float]:
    """Suara 'plop/thud' pendek saat taruh bom."""
    buf = [0.0] * int(0.14 * SAMPLE_RATE)
    mix_tone(buf, 0.0, 0.09, 260, 110, vol=0.6, wave_type="triangle", decay=18.0)
    mix_tone(buf, 0.0, 0.05, 520, 220, vol=0.25, wave_type="pulse25", decay=30.0)
    return buf


def sfx_bomb_kick() -> list[float]:
    """Suara tendangan cepat ('whip/thwack') untuk Bomb Kick."""
    buf = [0.0] * int(0.16 * SAMPLE_RATE)
    mix_noise(buf, 0.0, 0.08, vol=0.45, decay=28.0, downsample=3, seed=10)
    mix_tone(buf, 0.0, 0.12, 190, 520, vol=0.5, wave_type="pulse25", decay=16.0)
    return buf


def sfx_remote_detonate() -> list[float]:
    """Suara klik + beep frekuensi tinggi saat menekan tombol Remote Detonate."""
    buf = [0.0] * int(0.18 * SAMPLE_RATE)
    mix_tone(buf, 0.0, 0.06, 980, 980, vol=0.45, wave_type="pulse25", decay=12.0)
    mix_tone(buf, 0.06, 0.10, 1480, 1760, vol=0.5, wave_type="pulse25", decay=14.0)
    return buf


def sfx_explosion_normal() -> list[float]:
    """Ledakan 8-bit klasik (noise kasar + sub-bass drop)."""
    buf = [0.0] * int(0.50 * SAMPLE_RATE)
    mix_noise(buf, 0.0, 0.48, vol=0.75, decay=6.5, downsample=7, seed=42)
    mix_tone(buf, 0.0, 0.35, 160, 32, vol=0.65, wave_type="triangle", decay=7.5)
    return buf


def sfx_explosion_pumped() -> list[float]:
    """Ledakan Pumped Bomb yang lebih dalam, berat, dan panjang."""
    buf = [0.0] * int(0.65 * SAMPLE_RATE)
    mix_noise(buf, 0.0, 0.62, vol=0.85, decay=4.8, downsample=10, seed=99)
    mix_noise(buf, 0.0, 0.20, vol=0.40, decay=12.0, downsample=3, seed=100)
    mix_tone(buf, 0.0, 0.50, 130, 24, vol=0.80, wave_type="triangle", decay=5.5)
    return buf


# ==========================================
# 2. PLAYER, ENEMY & BOSS
# ==========================================

def sfx_player_hit() -> list[float]:
    """Suara menyakitkan turun cepat saat Player kena hit / kehilangan nyawa."""
    buf = [0.0] * int(0.32 * SAMPLE_RATE)
    mix_tone(buf, 0.0, 0.12, 480, 160, vol=0.55, wave_type="pulse25", decay=10.0)
    mix_tone(buf, 0.10, 0.20, 240, 85, vol=0.55, wave_type="pulse50", decay=9.0)
    mix_noise(buf, 0.0, 0.14, vol=0.35, decay=18.0, downsample=5, seed=7)
    return buf


def sfx_enemy_hit() -> list[float]:
    """Suara 'crunch/pop' saat Normal Enemy atau Boss terkena ledakan."""
    buf = [0.0] * int(0.20 * SAMPLE_RATE)
    mix_tone(buf, 0.0, 0.08, 620, 280, vol=0.5, wave_type="pulse25", decay=18.0)
    mix_noise(buf, 0.02, 0.12, vol=0.45, decay=20.0, downsample=4, seed=21)
    mix_tone(buf, 0.08, 0.10, 320, 140, vol=0.4, wave_type="pulse12", decay=16.0)
    return buf


def sfx_boss_warning() -> list[float]:
    """Alarm peringatan singkat ('!') sebelum serangan Boss atau Lava/Laser aktif."""
    buf = [0.0] * int(0.36 * SAMPLE_RATE)
    mix_tone(buf, 0.00, 0.12, 880, 1046, vol=0.45, wave_type="pulse25", decay=8.0)
    mix_tone(buf, 0.16, 0.16, 880, 1046, vol=0.45, wave_type="pulse25", decay=8.0)
    return buf


# ==========================================
# 3. POWER-UP & MAP MECHANICS
# ==========================================

def sfx_powerup_pickup() -> list[float]:
    """Arpeggio naik ceria saat mengambil Power-Up."""
    buf = [0.0] * int(0.34 * SAMPLE_RATE)
    notes = [523.25, 659.25, 783.99, 1046.50]  # C5 - E5 - G5 - C6
    for idx, f in enumerate(notes):
        mix_tone(buf, idx * 0.065, 0.11, f, f, vol=0.45, wave_type="pulse50", decay=11.0)
    return buf


def sfx_switch_gate() -> list[float]:
    """Suara mekanis saat menginjak Switch / membuka-menutup Gate."""
    buf = [0.0] * int(0.24 * SAMPLE_RATE)
    mix_tone(buf, 0.00, 0.08, 330, 440, vol=0.45, wave_type="pulse50", decay=15.0)
    mix_tone(buf, 0.08, 0.12, 440, 660, vol=0.45, wave_type="pulse25", decay=12.0)
    return buf


def sfx_block_break() -> list[float]:
    """Suara runtuhan pendek saat Destructible / Reinforced Block hancur."""
    buf = [0.0] * int(0.22 * SAMPLE_RATE)
    mix_noise(buf, 0.0, 0.18, vol=0.55, decay=15.0, downsample=6, seed=55)
    mix_tone(buf, 0.0, 0.12, 210, 75, vol=0.45, wave_type="triangle", decay=16.0)
    return buf


# ==========================================
# 4. UI & GAME FLOW (MENU, WIN, GAME OVER)
# ==========================================

def sfx_menu_select() -> list[float]:
    """Blip ringan saat memilih tombol di Main Menu / Pause."""
    buf = [0.0] * int(0.11 * SAMPLE_RATE)
    mix_tone(buf, 0.0, 0.05, 660, 880, vol=0.4, wave_type="pulse50", decay=22.0)
    mix_tone(buf, 0.04, 0.06, 880, 1174, vol=0.35, wave_type="pulse25", decay=24.0)
    return buf


def sfx_win_jingle() -> list[float]:
    """Fanfare kemenangan singkat saat mencapai Exit (WIN)."""
    buf = [0.0] * int(1.15 * SAMPLE_RATE)
    melody = [
        (0.00, 0.12, 523.25),  # C5
        (0.12, 0.12, 659.25),  # E5
        (0.24, 0.12, 783.99),  # G5
        (0.36, 0.16, 1046.50), # C6
        (0.54, 0.12, 783.99),  # G5
        (0.66, 0.45, 1046.50), # C6 panjang
    ]
    for start, dur, f in melody:
        mix_tone(buf, start, dur, f, f, vol=0.45, wave_type="pulse25", decay=3.5)
        mix_tone(buf, start, dur, f * 0.5, f * 0.5, vol=0.25, wave_type="triangle", decay=3.0)
    return buf


def sfx_game_over() -> list[float]:
    """Jingle turun dramatis saat nyawa atau waktu habis (LOSE)."""
    buf = [0.0] * int(1.10 * SAMPLE_RATE)
    melody = [
        (0.00, 0.18, 440.00),  # A4
        (0.20, 0.18, 415.30),  # G#4
        (0.40, 0.18, 392.00),  # G4
        (0.60, 0.45, 349.23),  # F4 -> turun halus
    ]
    for idx, (start, dur, f) in enumerate(melody):
        f_end = f * 0.88 if idx == 3 else f
        mix_tone(buf, start, dur, f, f_end, vol=0.45, wave_type="pulse50", decay=3.2)
        mix_tone(buf, start, dur, f * 0.5, f_end * 0.5, vol=0.30, wave_type="triangle", decay=2.8)
    return buf


def main() -> None:
    generators = {
        "bomb_place.wav": sfx_bomb_place,
        "bomb_kick.wav": sfx_bomb_kick,
        "remote_detonate.wav": sfx_remote_detonate,
        "explosion_normal.wav": sfx_explosion_normal,
        "explosion_pumped.wav": sfx_explosion_pumped,
        "player_hit.wav": sfx_player_hit,
        "enemy_hit.wav": sfx_enemy_hit,
        "boss_warning.wav": sfx_boss_warning,
        "powerup_pickup.wav": sfx_powerup_pickup,
        "switch_gate.wav": sfx_switch_gate,
        "block_break.wav": sfx_block_break,
        "menu_select.wav": sfx_menu_select,
        "win_jingle.wav": sfx_win_jingle,
        "game_over.wav": sfx_game_over,
    }

    for filename, fn in generators.items():
        save_wav(fn(), filename)

    print(f"Berhasil generate {len(generators)} file SFX 8-bit di ./{OUT_DIR}/")


if __name__ == "__main__":
    main()
