# Dibuat oleh Gemini
import math
import os
import random
import shutil
import struct
import subprocess
import wave

SAMPLE_RATE = 44100
BPM = 140
STEP_DURATION = 60.0 / BPM / 4.0  # Durasi 1/16 note (sixteenth note)

# Konversi nama nada ke frekuensi (Hz)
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
# OSCILLATOR 8-BIT (NES-STYLE)
# ==========================================

def pulse_wave(phase: float, duty: float = 0.25) -> float:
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
    wave_type: str = "pulse25",
    decay: float = 4.0,
) -> None:
    if freq <= 0.0:
        return
    num_samples = int(duration_sec * SAMPLE_RATE)
    end_sample = min(len(buffer), start_sample + num_samples)
    phase_inc = freq / SAMPLE_RATE
    phase = 0.0

    for i in range(start_sample, end_sample):
        t = (i - start_sample) / SAMPLE_RATE
        # Envelope cepat khas chiptune (attack instan + decay eksponensial)
        env = math.exp(-decay * t)
        if t < 0.004:
            env *= t / 0.004

        if wave_type == "pulse25":
            val = pulse_wave(phase, 0.25)
        elif wave_type == "pulse50":
            val = pulse_wave(phase, 0.50)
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
        dur = 0.11
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        phase = 0.0
        for i in range(start_sample, end):
            t = (i - start_sample) / SAMPLE_RATE
            freq = 155.0 * math.exp(-26.0 * t) + 38.0
            env = math.exp(-18.0 * t)
            buffer[i] += triangle_wave(phase) * 0.42 * env
            phase += freq / SAMPLE_RATE
    elif drum_type == "snare":
        dur = 0.10
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 3 == 0:  # Downsampled noise biar bertekstur 8-bit
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-24.0 * t)
            buffer[i] += hold * 0.26 * env
    elif drum_type == "hihat":
        dur = 0.035
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            env = math.exp(-70.0 * t)
            buffer[i] += rng.uniform(-1.0, 1.0) * 0.11 * env


# ==========================================
# KOMPOSISI: ANDALUSIAN CADENCE (Am - G - F - E)
# ==========================================

# 1 bar = 16 steps (1/16 note)
# Progresi Andalusian klasik: i (Am) -> bVII (G) -> bVI (F) -> V (E)
CHORDS = [
    ("Am", ["A3", "C4", "E4"], "A2"),
    ("G",  ["G3", "B3", "D4"], "G2"),
    ("F",  ["F3", "A3", "C4"], "F2"),
    ("E",  ["E3", "G#3", "B3"], "E2"),
]

# Section A: Melodi ikonik dramatis (4 bar x 16 step = 64 step)
MELODY_A = [
    # Bar 1 (Am)
    "A4", None, "C5", None, "E5", None, "D5", "C5",
    "B4", None, "C5", None, "A4", None, "E4", None,
    # Bar 2 (G)
    "G4", None, "B4", None, "D5", None, "C5", "B4",
    "A4", None, "B4", None, "G4", None, None, None,
    # Bar 3 (F)
    "F4", None, "A4", None, "C5", None, "B4", "A4",
    "G4", None, "A4", None, "F4", None, "A4", None,
    # Bar 4 (E - Phrygian dominant tension dengan G#)
    "G#4", None, "B4", None, "E5", None, "D5", "C5",
    "B4", None, "G#4", None, "E4", None, "G#4", "B4",
]

# Section B: Variasi lebih tinggi & intens (4 bar x 16 step = 64 step)
MELODY_B = [
    # Bar 5 (Am)
    "A5", None, "E5", None, "C5", "D5", "E5", None,
    "A5", None, "G5", "F5", "E5", None, "C5", None,
    # Bar 6 (G)
    "G5", None, "D5", None, "B4", "C5", "D5", None,
    "G5", None, "F5", "E5", "D5", None, "B4", None,
    # Bar 7 (F)
    "F5", None, "C5", None, "A4", "B4", "C5", None,
    "F5", None, "E5", "D5", "C5", None, "A4", None,
    # Bar 8 (E - resolusi cepat balik ke A)
    "E5", "F5", "E5", "D5", "C5", "B4", "A4", "G#4",
    "B4", None, "E5", None, "G#5", None, "E5", None,
]


def synthesize_andalusian_bgm(loops: int = 2) -> list[float]:
    melody = (MELODY_A + MELODY_B) * loops
    total_steps = len(melody)
    total_samples = int(total_steps * STEP_DURATION * SAMPLE_RATE) + SAMPLE_RATE // 4
    buffer = [0.0] * total_samples
    rng = random.Random(42)  # Seed tetap agar suara drum konsisten

    for step in range(total_steps):
        start_sample = int(step * STEP_DURATION * SAMPLE_RATE)
        bar_idx = (step // 16) % 4
        step_in_bar = step % 16
        _, chord_notes, bass_root = CHORDS[bar_idx]

        # 1. Lead Melody (Pulse 25%)
        lead_note = melody[step]
        if lead_note:
            # Cek panjang nada sampai step berikutnya yang berisi nada
            dur_steps = 1
            while step + dur_steps < total_steps and melody[step + dur_steps] is None and dur_steps < 3:
                dur_steps += 1
            render_note(
                buffer,
                start_sample,
                dur_steps * STEP_DURATION * 0.92,
                note_freq(lead_note),
                volume=0.22,
                wave_type="pulse25",
                decay=3.5,
            )

        # 2. Chiptune Arpeggio (Pulse 12.5%) - pola naik turun cepat tiap 1/16 note
        arp_pattern = [0, 1, 2, 1]
        arp_note = chord_notes[arp_pattern[step_in_bar % 4]]
        render_note(
            buffer,
            start_sample,
            STEP_DURATION * 0.85,
            note_freq(arp_note),
            volume=0.11,
            wave_type="pulse12",
            decay=10.0,
        )

        # 3. Bassline (Triangle) - 8th-note octave bounce (root -> oktaf atas)
        if step_in_bar % 2 == 0:
            freq = note_freq(bass_root)
            if (step_in_bar // 2) % 2 == 1:
                freq *= 2.0  # lompat 1 oktaf
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 1.85,
                freq,
                volume=0.30,
                wave_type="triangle",
                decay=2.8,
            )

        # 4. Drum Pattern (Kick, Snare, Hi-Hat)
        if step_in_bar in (0, 6, 8, 10):
            render_drum(buffer, start_sample, "kick", rng)
        if step_in_bar in (4, 12):
            render_drum(buffer, start_sample, "snare", rng)
        if step_in_bar % 2 == 0:
            render_drum(buffer, start_sample, "hihat", rng)

    return buffer


def save_wav(buffer: list[float], wav_path: str) -> None:
    peak = max((abs(s) for s in buffer), default=1.0)
    scale = 0.92 / peak if peak > 0 else 1.0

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
    # Opsi 1: Pakai ffmpeg (paling umum & cepat di Linux/macOS/Windows)
    ffmpeg_bin = shutil.which("ffmpeg")
    if ffmpeg_bin:
        res = subprocess.run(
            [ffmpeg_bin, "-y", "-i", wav_path, "-codec:a", "libmp3lame", "-b:a", "192k", mp3_path],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        return res.returncode == 0

    # Opsi 2: Fallback pakai library Python 'lameenc' (pip install lameenc)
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
    wav_path = "andalusian_8bit_bgm.wav"
    mp3_path = "andalusian_8bit_bgm.mp3"

    print("Synthesizing 8-bit Andalusian BGM (Am - G - F - E)...")
    audio_buffer = synthesize_andalusian_bgm(loops=2)
    save_wav(audio_buffer, wav_path)

    if convert_wav_to_mp3(wav_path, mp3_path):
        os.remove(wav_path)  # Hapus WAV sementara, sisakan MP3 saja
        print(f"Berhasil membuat: {mp3_path}")
    else:
        print(f"File WAV tersimpan di: {wav_path}")
        print("Untuk konversi otomatis ke .mp3, install salah satu:")
        print("  - sudo apt install ffmpeg")
        print("  - atau: pip install lameenc")


if __name__ == "__main__":
    main()
