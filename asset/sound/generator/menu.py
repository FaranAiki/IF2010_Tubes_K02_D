import math
import os
import random
import shutil
import struct
import subprocess
import wave

SAMPLE_RATE = 44100
BPM = 112  # Tempo santai & upbeat khas Main Menu
STEP_DURATION = 60.0 / BPM / 4.0  # Durasi 1/16 note

NOTE_OFFSETS = {
    "C": -9, "C#": -8, "Db": -8,
    "D": -7, "D#": -6, "Eb": -6,
    "E": -5,
    "F": -4, "F#": -3, "Gb": -3,
    "G": -2, "G#": -1, "Ab": -1,
    "A": 0,  "A#": 1,  "Bb": 1,
    "B": 2,
}


def note_freq(note: str | None) -> float:
    if not note:
        return 0.0
    if len(note) == 3:
        pitch, octave = note[:2], int(note[2])
    else:
        pitch, octave = note[0], int(note[1])
    semitones = NOTE_OFFSETS[pitch] + (octave - 4) * 12
    return 440.0 * (2.0 ** (semitones / 12.0))


# ==========================================
# OSCILLATOR 8-BIT
# ==========================================

def pulse_wave(phase: float, duty: float = 0.50) -> float:
    return 1.0 if (phase % 1.0) < duty else -1.0


def triangle_wave(phase: float) -> float:
    p = phase % 1.0
    return 4.0 * p - 1.0 if p < 0.5 else 3.0 - 4.0 * p


def render_note(
    buffer: list[float],
    start_sample: int,
    duration_sec: float,
    freq: float,
    volume: float,
    wave_type: str = "pulse50",
    decay: float = 3.2,
) -> None:
    if freq <= 0.0:
        return
    num_samples = int(duration_sec * SAMPLE_RATE)
    end_sample = min(len(buffer), start_sample + num_samples)
    phase_inc = freq / SAMPLE_RATE
    phase = 0.0

    for i in range(start_sample, end_sample):
        t = (i - start_sample) / SAMPLE_RATE
        env = math.exp(-decay * t)
        if t < 0.006:  # Attack sedikit lebih lembut biar cocok untuk menu
            env *= t / 0.006

        if wave_type == "pulse50":
            val = pulse_wave(phase, 0.50)
        elif wave_type == "pulse25":
            val = pulse_wave(phase, 0.25)
        elif wave_type == "pulse12":
            val = pulse_wave(phase, 0.125)
        elif wave_type == "triangle":
            val = triangle_wave(phase)
        else:
            val = 0.0

        buffer[i] += val * volume * env
        phase += phase_inc


def render_drum(buffer: list[float], start_sample: int, drum_type: str, rng: random.Random) -> None:
    if drum_type == "kick":
        dur = 0.10
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        phase = 0.0
        for i in range(start_sample, end):
            t = (i - start_sample) / SAMPLE_RATE
            freq = 125.0 * math.exp(-24.0 * t) + 40.0
            env = math.exp(-20.0 * t)
            buffer[i] += triangle_wave(phase) * 0.30 * env
            phase += freq / SAMPLE_RATE
    elif drum_type == "rim":
        # Rimshot ringan khas jazz/bossa 8-bit
        dur = 0.05
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 2 == 0:
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-45.0 * t)
            buffer[i] += hold * 0.16 * env
    elif drum_type == "hat":
        dur = 0.03
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            env = math.exp(-80.0 * t)
            buffer[i] += rng.uniform(-1.0, 1.0) * 0.08 * env


# ==========================================
# KOMPOSISI: II - V - I - (VI7 Turnaround) di C Mayor
# Dm7 -> G7 -> Cmaj7 -> A7
# ==========================================

CHORDS = [
    # (Nama, Chord 7th untuk arpeggio, Walking Bass 4 ketuk per bar)
    ("Dm7",   ["D3", "F3", "A3", "C4"], ["D2", "F2", "A2", "Ab2"]),
    ("G7",    ["G3", "B3", "D4", "F4"], ["G2", "B2", "D3", "F2"]),
    ("Cmaj7", ["C3", "E3", "G3", "B3"], ["C2", "E2", "G2", "B2"]),
    ("A7",    ["A3", "C#4", "E4", "G4"], ["A2", "G2", "E2", "Eb2"]),
]

# Section A: Melodi ceria, hangat, dan santai (4 bar x 16 step = 64 step)
MELODY_A = [
    # Bar 1 (Dm7)
    "F5", None, None, "E5", "D5", None, "C5", None,
    "A4", None, "C5", None, "D5", None, "F5", None,
    # Bar 2 (G7)
    "G5", None, None, "F5", "E5", None, "D5", None,
    "B4", None, "D5", None, "F5", None, "D5", None,
    # Bar 3 (Cmaj7)
    "E5", None, None, "D5", "C5", None, "B4", None,
    "G4", None, "B4", None, "C5", None, "E5", None,
    # Bar 4 (A7 - turnaround manis balik ke Dm7)
    "G5", None, "E5", None, "C#5", None, "A4", None,
    "B4", None, "C#5", None, "E5", None, None, None,
]

# Section B: Variasi lebih playful (4 bar x 16 step = 64 step)
MELODY_B = [
    # Bar 5 (Dm7)
    "A5", None, "F5", None, "D5", None, "C5", "D5",
    "F5", None, "E5", None, "D5", None, None, None,
    # Bar 6 (G7)
    "B5", None, "G5", None, "F5", None, "D5", "F5",
    "G5", None, "F5", None, "D5", None, "B4", None,
    # Bar 7 (Cmaj7)
    "C5", None, "E5", None, "G5", None, "B5", None,
    "A5", None, "G5", None, "E5", None, "C5", None,
    # Bar 8 (A7 - resolusi halus ke awal loop)
    "E5", None, "G5", None, "F5", "E5", "C#5", None,
    "A4", None, "C#5", None, "E5", None, "G5", None,
]


def synthesize_menu_bgm(loops: int = 2) -> list[float]:
    melody = (MELODY_A + MELODY_B) * loops
    total_steps = len(melody)
    total_samples = int(total_steps * STEP_DURATION * SAMPLE_RATE) + SAMPLE_RATE // 4
    buffer = [0.0] * total_samples
    rng = random.Random(2026)

    for step in range(total_steps):
        # Sentuhan swing halus pada step ganjil (off-beat 1/16)
        swing_offset = STEP_DURATION * 0.12 if (step % 2 == 1) else 0.0
        start_sample = int((step * STEP_DURATION + swing_offset) * SAMPLE_RATE)

        bar_idx = (step // 16) % 4
        step_in_bar = step % 16
        _, chord_notes, walking_bass = CHORDS[bar_idx]

        # 1. Lead Melody (Square / Pulse 50% yang hangat)
        lead_note = melody[step]
        if lead_note:
            dur_steps = 1
            while step + dur_steps < total_steps and melody[step + dur_steps] is None and dur_steps < 4:
                dur_steps += 1
            render_note(
                buffer,
                start_sample,
                dur_steps * STEP_DURATION * 0.90,
                note_freq(lead_note),
                volume=0.20,
                wave_type="pulse50",
                decay=3.0,
            )

        # 2. Shimmering 7th-Chord Arpeggio (Pulse 25% lembut di latar)
        if step_in_bar % 2 == 0:
            arp_note = chord_notes[(step_in_bar // 2) % 4]
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 1.6,
                note_freq(arp_note),
                volume=0.085,
                wave_type="pulse25",
                decay=6.5,
            )

        # 3. Walking Bassline (Triangle) - 1 nada tiap ketuk (quarter note)
        if step_in_bar % 4 == 0:
            bass_note = walking_bass[step_in_bar // 4]
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 3.6,
                note_freq(bass_note),
                volume=0.32,
                wave_type="triangle",
                decay=2.2,
            )

        # 4. Light Jazz/Menu Percussion
        if step_in_bar in (0, 10):
            render_drum(buffer, start_sample, "kick", rng)
        if step_in_bar in (4, 12):
            render_drum(buffer, start_sample, "rim", rng)
        if step_in_bar in (0, 4, 7, 8, 12, 15):
            render_drum(buffer, start_sample, "hat", rng)

    return buffer


def save_wav(buffer: list[float], wav_path: str) -> None:
    peak = max((abs(s) for s in buffer), default=1.0)
    scale = 0.90 / peak if peak > 0 else 1.0

    pcm = bytearray()
    for s in buffer:
        val = max(-1.0, min(1.0, s * scale))
        pcm.extend(struct.pack("<h", int(val * 32767)))

    with wave.open(wav_path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(pcm)


def convert_wav_to_mp3(wav_path: str, mp3_path: str) -> bool:
    ffmpeg_bin = shutil.which("ffmpeg")
    if ffmpeg_bin:
        res = subprocess.run(
            [ffmpeg_bin, "-y", "-i", wav_path, "-codec:a", "libmp3lame", "-b:a", "192k", mp3_path],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        return res.returncode == 0

    try:
        import lameenc
        with wave.open(wav_path, "rb") as wf:
            pcm_data = wf.readframes(wf.getnframes())
        encoder = lameenc.Encoder()
        encoder.set_bit_rate(192)
        encoder.set_in_sample_rate(SAMPLE_RATE)
        encoder.set_channels(1)
        encoder.set_quality(2)
        mp3_data = encoder.encode(pcm_data) + encoder.flush()
        with open(mp3_path, "wb") as f:
            f.write(mp3_data)
        return True
    except ImportError:
        return False


def main() -> None:
    wav_path = "main_menu_ii_v_i_bgm.wav"
    mp3_path = "main_menu_ii_v_i_bgm.mp3"

    print("Synthesizing 8-bit Main Menu BGM (Dm7 - G7 - Cmaj7 - A7)...")
    audio_buffer = synthesize_menu_bgm(loops=2)
    save_wav(audio_buffer, wav_path)

    if convert_wav_to_mp3(wav_path, mp3_path):
        os.remove(wav_path)
        print(f"Berhasil membuat: {mp3_path}")
    else:
        print(f"File WAV tersimpan di: {wav_path}")
        print("Untuk konversi otomatis ke .mp3, install ffmpeg atau lameenc.")


if __name__ == "__main__":
    main()
