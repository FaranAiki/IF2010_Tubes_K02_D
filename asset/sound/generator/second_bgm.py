import math
import os
import random
import shutil
import struct
import subprocess
import wave

SAMPLE_RATE = 44100
BPM = 158  # Di tengah-tengah: lebih cepat dari Track 1 (140 BPM), lebih pelan dari Track 3 (178 BPM)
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
    decay: float = 3.8,
    vibrato: bool = False,
) -> None:
    if freq <= 0.0:
        return
    num_samples = int(duration_sec * SAMPLE_RATE)
    end_sample = min(len(buffer), start_sample + num_samples)
    phase = 0.0

    for i in range(start_sample, end_sample):
        t = (i - start_sample) / SAMPLE_RATE
        env = math.exp(-decay * t)
        if t < 0.004:
            env *= t / 0.004

        inst_freq = freq * (1.0 + 0.009 * math.sin(2.0 * math.pi * 6.5 * t)) if (vibrato and t > 0.08) else freq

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
        phase += inst_freq / SAMPLE_RATE


def render_drum(buffer: list[float], start_sample: int, drum_type: str, rng: random.Random) -> None:
    if drum_type == "kick":
        dur = 0.105
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        phase = 0.0
        for i in range(start_sample, end):
            t = (i - start_sample) / SAMPLE_RATE
            freq = 165.0 * math.exp(-28.0 * t) + 40.0
            env = math.exp(-19.0 * t)
            buffer[i] += triangle_wave(phase) * 0.45 * env
            phase += freq / SAMPLE_RATE
    elif drum_type == "snare":
        dur = 0.10
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 3 == 0:
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-24.0 * t)
            buffer[i] += hold * 0.28 * env
    elif drum_type == "hihat":
        dur = 0.032
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            env = math.exp(-75.0 * t)
            buffer[i] += rng.uniform(-1.0, 1.0) * 0.10 * env
    elif drum_type == "openhat":
        dur = 0.09
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 2 == 0:
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-22.0 * t)
            buffer[i] += hold * 0.13 * env


# ==========================================
# KOMPOSISI: TRACK 2 - MID-TEMPO ANDALUSIAN (158 BPM)
# Progresi tetap: Am - G - F - E
# Melodi baru: ritme syncopated, motif naik-turun dramatis + counter-harmony
# ==========================================

CHORDS = [
    ("Am", ["A3", "C4", "E4", "C4"], "A2", "E2"),
    ("G",  ["G3", "B3", "D4", "B3"], "G2", "D2"),
    ("F",  ["F3", "A3", "C4", "A3"], "F2", "C2"),
    ("E",  ["E3", "G#3", "B3", "G#3"], "E2", "B2"),
]

# Section A: Motif syncopated yang tajam & misterius (beda kontur dari Track 1 & 3)
MELODY_A = [
    # Bar 1 (Am) - mulai dari E5 turun-naik sinkopasi
    "E5", None, None, "C5", None, "A4", "B4", "C5",
    None, "D5", None, "C5", "B4", None, "A4", None,
    # Bar 2 (G) - lompatan B4 -> D5 -> G5
    "D5", None, None, "B4", None, "G4", "A4", "B4",
    None, "C5", None, "B4", "A4", None, "G4", None,
    # Bar 3 (F) - motif melankolis naik ke C5 -> E5
    "C5", None, None, "A4", None, "F4", "G4", "A4",
    None, "B4", None, "C5", "D5", None, "C5", None,
    # Bar 4 (E) - tegangan Phrygian (B4 - G#4 - E5 - F5 - E5)
    "B4", None, None, "G#4", None, "E4", "G#4", "B4",
    "E5", None, "F5", None, "E5", "D5", "C5", "B4",
]

# Section B: Melodi heroik lebih tinggi dengan aksen off-beat
MELODY_B = [
    # Bar 5 (Am)
    "C5", None, "E5", None, "A5", None, None, "G5",
    "E5", None, "C5", "D5", "E5", None, "A4", None,
    # Bar 6 (G)
    "B4", None, "D5", None, "G5", None, None, "F5",
    "D5", None, "B4", "C5", "D5", None, "G4", None,
    # Bar 7 (F)
    "A4", None, "C5", None, "F5", None, None, "E5",
    "C5", None, "A4", "B4", "C5", None, "D5", None,
    # Bar 8 (E - klimaks turnaround sebelum balik ke Section A)
    "E5", None, "G#5", None, "B5", None, "A5", "G#5",
    "E5", None, "D5", "C5", "B4", None, "G#4", None,
]

# Counter-harmony ringan (Pulse 25%) yang hanya masuk di Section B biar dinamis
HARMONY_B = [
    # Bar 5 (Am)
    "A4", None, "C5", None, "E5", None, None, "E5",
    "C5", None, "A4", None, "C5", None, None, None,
    # Bar 6 (G)
    "G4", None, "B4", None, "D5", None, None, "D5",
    "B4", None, "G4", None, "B4", None, None, None,
    # Bar 7 (F)
    "F4", None, "A4", None, "C5", None, None, "C5",
    "A4", None, "F4", None, "A4", None, None, None,
    # Bar 8 (E)
    "B4", None, "E5", None, "G#5", None, "F5", "E5",
    "B4", None, None, None, "G#4", None, "E4", None,
]


def synthesize_mid_andalusian_bgm(loops: int = 2) -> list[float]:
    melody = (MELODY_A + MELODY_B) * loops
    harmony = ([None] * len(MELODY_A) + HARMONY_B) * loops
    total_steps = len(melody)
    total_samples = int(total_steps * STEP_DURATION * SAMPLE_RATE) + SAMPLE_RATE // 4
    buffer = [0.0] * total_samples
    rng = random.Random(158)

    for step in range(total_steps):
        start_sample = int(step * STEP_DURATION * SAMPLE_RATE)
        bar_idx = (step // 16) % 4
        step_in_bar = step % 16
        _, chord_notes, bass_root, bass_fifth = CHORDS[bar_idx]

        # 1. Lead Melody (Pulse 50% - warna suara lebih bulat/tegas dari Track 1 & 3)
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
                volume=0.22,
                wave_type="pulse50",
                decay=3.2,
                vibrato=(dur_steps >= 3),
            )

        # 2. Counter-Harmony di Section B (Pulse 25%)
        harm_note = harmony[step]
        if harm_note:
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 1.75,
                note_freq(harm_note),
                volume=0.11,
                wave_type="pulse25",
                decay=5.0,
            )

        # 3. Syncopated Chord Arpeggio (Pulse 12.5%) - pola turun-naik beda dari Track 1 & 3
        if step_in_bar in (0, 2, 3, 6, 8, 10, 11, 14):
            arp_idx = (step_in_bar // 2) % 4
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 0.95,
                note_freq(chord_notes[arp_idx]),
                volume=0.095,
                wave_type="pulse12",
                decay=9.5,
            )

        # 4. Driving Syncopated Bass (Triangle) - root, oktaf, dan fifth
        if step_in_bar in (0, 3, 6, 8, 11, 14):
            if step_in_bar in (0, 8):
                b_freq = note_freq(bass_root)
            elif step_in_bar in (3, 11):
                b_freq = note_freq(bass_root) * 2.0
            else:
                b_freq = note_freq(bass_fifth) * 2.0
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 1.9,
                b_freq,
                volume=0.31,
                wave_type="triangle",
                decay=3.2,
            )

        # 5. Drum Groove (lebih padat dari 140 BPM, tidak se-frantic 178 BPM)
        if step_in_bar in (0, 3, 8, 10):
            render_drum(buffer, start_sample, "kick", rng)
        if step_in_bar in (4, 12) or (bar_idx == 3 and step_in_bar == 15):
            render_drum(buffer, start_sample, "snare", rng)
        if step_in_bar in (2, 6, 10, 14):
            render_drum(buffer, start_sample, "openhat" if step_in_bar == 14 else "hihat", rng)
        elif step_in_bar % 2 == 0:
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
    wav_path = "stage2_andalusian_8bit_bgm.wav"
    mp3_path = "stage2_andalusian_8bit_bgm.mp3"

    print(f"Synthesizing 8-bit Mid-Tempo Andalusian BGM (Am - G - F - E @ {BPM} BPM)...")
    audio_buffer = synthesize_mid_andalusian_bgm(loops=2)
    save_wav(audio_buffer, wav_path)

    if convert_wav_to_mp3(wav_path, mp3_path):
        os.remove(wav_path)
        print(f"Berhasil membuat: {mp3_path}")
    else:
        print(f"File WAV tersimpan di: {wav_path}")
        print("Untuk konversi otomatis ke .mp3, install ffmpeg atau lameenc.")


if __name__ == "__main__":
    main()
