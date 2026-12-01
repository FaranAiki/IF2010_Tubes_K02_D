import math
import os
import random
import shutil
import struct
import subprocess
import wave

SAMPLE_RATE = 44100
BPM = 178  # Lebih cepat & intens untuk Boss Fight (vs 140 BPM BGM normal)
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
# OSCILLATOR 8-BIT (AGGRESSIVE BOSS STYLE)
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
    decay: float = 4.5,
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
        if t < 0.003:
            env *= t / 0.003

        # Vibrato cepat khas NES boss theme untuk nada panjang
        inst_freq = freq * (1.0 + 0.012 * math.sin(2.0 * math.pi * 7.5 * t)) if (vibrato and t > 0.06) else freq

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
        phase += inst_freq / SAMPLE_RATE


def render_drum(buffer: list[float], start_sample: int, drum_type: str, rng: random.Random) -> None:
    if drum_type == "kick":
        dur = 0.095
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        phase = 0.0
        for i in range(start_sample, end):
            t = (i - start_sample) / SAMPLE_RATE
            freq = 185.0 * math.exp(-32.0 * t) + 42.0
            env = math.exp(-20.0 * t)
            buffer[i] += triangle_wave(phase) * 0.48 * env
            phase += freq / SAMPLE_RATE
    elif drum_type == "snare":
        dur = 0.095
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 3 == 0:
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-26.0 * t)
            buffer[i] += hold * 0.30 * env
    elif drum_type == "hihat":
        dur = 0.028
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            env = math.exp(-85.0 * t)
            buffer[i] += rng.uniform(-1.0, 1.0) * 0.11 * env
    elif drum_type == "crash":
        dur = 0.26
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 2 == 0:
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-10.0 * t)
            buffer[i] += hold * 0.22 * env


# ==========================================
# KOMPOSISI: BOSS ANDALUSIAN (Am - G - F - E) @ 178 BPM
# ==========================================

CHORDS = [
    ("Am", ["A3", "C4", "E4", "A4"], "A2"),
    ("G",  ["G3", "B3", "D4", "G4"], "G2"),
    ("F",  ["F3", "A3", "C4", "F4"], "F2"),
    ("E",  ["E3", "G#3", "B3", "E4"], "E2"),
]

# Section A: Riff Boss agresif dengan ritme cepat & ketegangan Phrygian
MELODY_A = [
    # Bar 1 (Am)
    "A4", "A4", "C5", "E5", "A5", None, "G5", "E5",
    "F5", "E5", "D5", "C5", "B4", "C5", "E5", None,
    # Bar 2 (G)
    "G4", "G4", "B4", "D5", "G5", None, "F5", "D5",
    "E5", "D5", "C5", "B4", "A4", "B4", "D5", None,
    # Bar 3 (F)
    "F4", "F4", "A4", "C5", "F5", None, "E5", "C5",
    "D5", "C5", "B4", "A4", "G4", "A4", "C5", None,
    # Bar 4 (E - Phrygian dominant run tajam)
    "E5", None, "D5", "C5", "B4", "C5", "B4", "G#4",
    "E4", "G#4", "B4", "E5", "G#5", None, "E5", None,
]

# Section B: Klimaks oktaf tinggi + shredding 16th-note (Boss Phase 2 vibe)
MELODY_B = [
    # Bar 5 (Am)
    "A5", None, "E5", "A5", "C6", "B5", "A5", "G5",
    "A5", "E5", "C5", "E5", "A5", None, "E5", None,
    # Bar 6 (G)
    "G5", None, "D5", "G5", "B5", "A5", "G5", "F5",
    "G5", "D5", "B4", "D5", "G5", None, "D5", None,
    # Bar 7 (F)
    "F5", None, "C5", "F5", "A5", "G5", "F5", "E5",
    "F5", "C5", "A4", "C5", "F5", None, "C5", None,
    # Bar 8 (E - rapid turnaround kembali ke Am)
    "E5", "F5", "G#5", "A5", "G#5", "F5", "E5", "D5",
    "C5", "B4", "A4", "G#4", "E5", "G#5", "B5", "E5",
]


def synthesize_boss_bgm(loops: int = 2) -> list[float]:
    melody = (MELODY_A + MELODY_B) * loops
    total_steps = len(melody)
    total_samples = int(total_steps * STEP_DURATION * SAMPLE_RATE) + SAMPLE_RATE // 4
    buffer = [0.0] * total_samples
    rng = random.Random(666)

    for step in range(total_steps):
        start_sample = int(step * STEP_DURATION * SAMPLE_RATE)
        bar_idx = (step // 16) % 4
        step_in_bar = step % 16
        _, chord_notes, bass_root = CHORDS[bar_idx]

        # 1. Lead Melody (Pulse 25% + vibrato untuk nada panjang)
        lead_note = melody[step]
        if lead_note:
            dur_steps = 1
            while step + dur_steps < total_steps and melody[step + dur_steps] is None and dur_steps < 3:
                dur_steps += 1
            render_note(
                buffer,
                start_sample,
                dur_steps * STEP_DURATION * 0.92,
                note_freq(lead_note),
                volume=0.23,
                wave_type="pulse25",
                decay=3.2,
                vibrato=(dur_steps >= 2),
            )

        # 2. High-Speed Power Arpeggio (Pulse 12.5% setiap 1/16 note)
        arp_pattern = [0, 2, 1, 3]
        arp_note = chord_notes[arp_pattern[step_in_bar % 4]]
        render_note(
            buffer,
            start_sample,
            STEP_DURATION * 0.80,
            note_freq(arp_note),
            volume=0.10,
            wave_type="pulse12",
            decay=12.0,
        )

        # 3. Driving Galloping Bass (Triangle 16th-note: root - root - octave - root)
        base_f = note_freq(bass_root)
        bass_mult = [1.0, 1.0, 2.0, 1.0][step_in_bar % 4]
        render_note(
            buffer,
            start_sample,
            STEP_DURATION * 0.90,
            base_f * bass_mult,
            volume=0.31,
            wave_type="triangle",
            decay=4.5,
        )

        # 4. Boss Double-Kick Drums + Snare Fill di akhir bar ke-4
        if step_in_bar == 0 and bar_idx == 0:
            render_drum(buffer, start_sample, "crash", rng)

        if step_in_bar in (0, 2, 6, 8, 10, 14):
            render_drum(buffer, start_sample, "kick", rng)

        if bar_idx == 3 and step_in_bar in (12, 13, 14, 15):
            # Snare roll intens sebelum kembali ke bar 1
            render_drum(buffer, start_sample, "snare", rng)
        elif step_in_bar in (4, 12):
            render_drum(buffer, start_sample, "snare", rng)

        # Hi-hat cepat di tiap 1/16 note
        render_drum(buffer, start_sample, "hihat", rng)

    return buffer


def save_wav(buffer: list[float], wav_path: str) -> None:
    peak = max((abs(s) for s in buffer), default=1.0)
    scale = 0.94 / peak if peak > 0 else 1.0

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
    wav_path = "boss_andalusian_8bit_bgm.wav"
    mp3_path = "boss_andalusian_8bit_bgm.mp3"

    print(f"Synthesizing 8-bit Boss Andalusian BGM (Am - G - F - E @ {BPM} BPM)...")
    audio_buffer = synthesize_boss_bgm(loops=2)
    save_wav(audio_buffer, wav_path)

    if convert_wav_to_mp3(wav_path, mp3_path):
        os.remove(wav_path)
        print(f"Berhasil membuat: {mp3_path}")
    else:
        print(f"File WAV tersimpan di: {wav_path}")
        print("Untuk konversi otomatis ke .mp3, install ffmpeg atau lameenc.")


if __name__ == "__main__":
    main()
