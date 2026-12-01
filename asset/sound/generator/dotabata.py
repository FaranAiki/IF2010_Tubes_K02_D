import math
import os
import random
import shutil
import struct
import subprocess
import wave

SAMPLE_RATE = 44100
BPM = 152  # Cepat, lincah, dan playful khas BGM komedi/chaos anime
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
# OSCILLATOR 8-BIT (BRIGHT & BOUNCY)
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
    decay: float = 5.5,
    pitch_slide: float = 1.0,
) -> None:
    if freq <= 0.0:
        return
    num_samples = int(duration_sec * SAMPLE_RATE)
    end_sample = min(len(buffer), start_sample + num_samples)
    phase = 0.0

    for idx, i in enumerate(range(start_sample, end_sample)):
        t = idx / SAMPLE_RATE
        prog = idx / max(1, num_samples)
        env = math.exp(-decay * t)
        if t < 0.003:
            env *= t / 0.003

        # Pitch slide halus untuk efek "chirp/boing" lucu
        inst_freq = freq * (1.0 + (pitch_slide - 1.0) * prog)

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
        dur = 0.09
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        phase = 0.0
        for i in range(start_sample, end):
            t = (i - start_sample) / SAMPLE_RATE
            freq = 165.0 * math.exp(-30.0 * t) + 46.0
            env = math.exp(-22.0 * t)
            buffer[i] += triangle_wave(phase) * 0.42 * env
            phase += freq / SAMPLE_RATE
    elif drum_type == "snare":
        dur = 0.085
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        hold = 0.0
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            if idx % 3 == 0:
                hold = rng.uniform(-1.0, 1.0)
            env = math.exp(-28.0 * t)
            buffer[i] += hold * 0.25 * env
    elif drum_type == "hihat":
        dur = 0.028
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        for idx, i in enumerate(range(start_sample, end)):
            t = idx / SAMPLE_RATE
            env = math.exp(-85.0 * t)
            buffer[i] += rng.uniform(-1.0, 1.0) * 0.09 * env
    elif drum_type == "pop":
        # Perkusi "bloop/tom" lucu khas musik dotabata
        dur = 0.075
        n = int(dur * SAMPLE_RATE)
        end = min(len(buffer), start_sample + n)
        phase = 0.0
        for i in range(start_sample, end):
            t = (i - start_sample) / SAMPLE_RATE
            freq = 520.0 * math.exp(-18.0 * t) + 180.0
            env = math.exp(-24.0 * t)
            buffer[i] += pulse_wave(phase, 0.50) * 0.20 * env
            phase += freq / SAMPLE_RATE


# ==========================================
# KOMPOSISI: DOTABATA-STYLE CATCHY 8-BIT (C Mayor @ 152 BPM)
# Progresi ceria ala anime/kawaii-funk:
# Bar 1-4: F -> G -> Em -> A7 -> Dm -> G -> C -> G7
# Bar 5-8: F -> Fm (quirky minor iv!) -> Em -> A7 -> Dm -> G -> C -> G7
# ==========================================

# Tiap entri = 8 step (setengah bar / 2 ketuk): (Chord notes, Bass root, Bass passing)
HALF_BAR_CHORDS = [
    # Bar 1: F -> G
    (["F4", "A4", "C5"],  "F2", "F#2"),
    (["G4", "B4", "D5"],  "G2", "F2"),
    # Bar 2: Em -> A7
    (["E4", "G4", "B4"],  "E2", "G#2"),
    (["A4", "C#5", "E5"], "A2", "G2"),
    # Bar 3: Dm -> G7
    (["D4", "F4", "A4"],  "D2", "F2"),
    (["G4", "B4", "F5"],  "G2", "B2"),
    # Bar 4: C -> C7/G
    (["C4", "E4", "G4"],  "C2", "E2"),
    (["G4", "B4", "D5"],  "G2", "G#2"),
    # Bar 5: F -> Fm (sentuhan playful & quirky)
    (["F4", "A4", "C5"],  "F2", "A2"),
    (["F4", "Ab4", "C5"], "F2", "Ab2"),
    # Bar 6: Em -> A7
    (["E4", "G4", "B4"],  "E2", "G#2"),
    (["A4", "C#5", "G5"], "A2", "E2"),
    # Bar 7: Dm7 -> G7
    (["D4", "F4", "C5"],  "D2", "F#2"),
    (["G4", "B4", "D5"],  "G2", "B2"),
    # Bar 8: C -> turnaround cepat
    (["C4", "E4", "G4"],  "C2", "G2"),
    (["G4", "B4", "F5"],  "G2", "D2"),
]

# Section A: Melodi staccato super catchy, lompat-lompat & sinkopasi (8 bar = 128 step)
MELODY_A = [
    # Bar 1 (F -> G)
    "A5", None, "G5", "A5", "C6", None, "A5", None,
    "B5", None, "A5", "G5", "D5", None, "G5", None,
    # Bar 2 (Em -> A7)
    "G5", None, "F#5", "G5", "B5", None, "G5", None,
    "A5", None, "G5", "E5", "C#5", None, "E5", None,
    # Bar 3 (Dm -> G7)
    "F5", None, "E5", "F5", "A5", None, "F5", None,
    "G5", None, "A5", "B5", "D6", None, "B5", None,
    # Bar 4 (C -> turnaround)
    "C6", None, "G5", None, "E5", None, "C5", None,
    "D5", "D#5", "E5", None, "G5", None, "A5", None,
    # Bar 5 (F -> Fm: aksen Ab5 bikin vibe "dotabata" kocak!)
    "A5", None, "C6", None, "A5", "G5", "F5", None,
    "Ab5", None, "C6", None, "Ab5", "G5", "F5", None,
    # Bar 6 (Em -> A7)
    "G5", None, "B5", None, "E6", None, "B5", None,
    "C#6", None, "A5", None, "G5", "F#5", "E5", None,
    # Bar 7 (Dm7 -> G7)
    "F5", None, "A5", None, "C6", None, "A5", "G5",
    "B5", None, "G5", None, "D6", None, "B5", None,
    # Bar 8 (C -> pickup ceria ke awal)
    "C6", None, None, "G5", "C6", None, None, None,
    "G5", "A5", "B5", "C6", "D6", None, "G5", None,
]

# Section B: Bagian "chaotic run" yang makin heboh & playful (8 bar = 128 step)
MELODY_B = [
    # Bar 9 (F -> G)
    "C6", "A5", "F5", "A5", "C6", None, "A5", None,
    "D6", "B5", "G5", "B5", "D6", None, "B5", None,
    # Bar 10 (Em -> A7)
    "B5", "G5", "E5", "G5", "B5", None, "E6", None,
    "C#6", None, "A5", "G5", "E5", None, "A5", None,
    # Bar 11 (Dm -> G7)
    "A5", "G5", "F5", "E5", "D5", None, "F5", "A5",
    "B5", "A5", "G5", "F5", "G5", None, "B5", "D6",
    # Bar 12 (C -> chromatic bounce)
    "E6", None, "C6", None, "G5", None, "E5", None,
    "G5", "Ab5", "A5", "Bb5", "B5", None, "G5", None,
    # Bar 13 (F -> Fm)
    "F6", None, "E6", "D6", "C6", None, "A5", None,
    "F6", None, "Eb6", "D6", "C6", None, "Ab5", None,
    # Bar 14 (Em -> A7)
    "G5", "B5", "E6", None, "D6", "B5", "G5", None,
    "A5", "C#6", "E6", None, "G6", None, "E6", None,
    # Bar 15 (Dm7 -> G7)
    "F6", "E6", "D6", "C6", "A5", None, "F5", None,
    "G5", "A5", "B5", "C6", "D6", None, "B5", None,
    # Bar 16 (C -> final bouncy cadence)
    "C6", None, "E5", "G5", "C6", None, "G5", None,
    "C6", None, None, None, "G5", "A5", "B5", None,
]


def synthesize_dotabata_bgm(loops: int = 2) -> list[float]:
    melody = (MELODY_A + MELODY_B) * loops
    total_steps = len(melody)
    total_samples = int(total_steps * STEP_DURATION * SAMPLE_RATE) + SAMPLE_RATE // 4
    buffer = [0.0] * total_samples
    rng = random.Random(777)

    for step in range(total_steps):
        start_sample = int(step * STEP_DURATION * SAMPLE_RATE)
        half_bar_idx = (step // 8) % len(HALF_BAR_CHORDS)
        step_in_half = step % 8
        step_in_bar = step % 16
        chord_notes, bass_root, bass_pass = HALF_BAR_CHORDS[half_bar_idx]

        # 1. Lead Melody (Pulse 25% staccato ceria & lincah)
        lead_note = melody[step]
        if lead_note:
            dur_steps = 1
            while step + dur_steps < total_steps and melody[step + dur_steps] is None and dur_steps < 2:
                dur_steps += 1
            render_note(
                buffer,
                start_sample,
                dur_steps * STEP_DURATION * 0.78,  # Agak pendek/staccato biar bouncy
                note_freq(lead_note),
                volume=0.22,
                wave_type="pulse25",
                decay=6.5,
            )

        # 2. Funky Off-beat Chord Stabs / Toy Pluck (Pulse 12.5%)
        # Bunyi di off-beat (step 2, 6) khas musik komedi/funk Jepang
        if step_in_half in (2, 6):
            for cn in chord_notes:
                render_note(
                    buffer,
                    start_sample,
                    STEP_DURATION * 0.75,
                    note_freq(cn),
                    volume=0.065,
                    wave_type="pulse12",
                    decay=16.0,
                )
        elif step_in_half in (0, 4):
            # Sparkle arpeggio kecil di ketuk utama
            arp_note = chord_notes[(step_in_half // 2) % len(chord_notes)]
            render_note(
                buffer,
                start_sample,
                STEP_DURATION * 0.7,
                note_freq(arp_note),
                volume=0.075,
                wave_type="pulse12",
                decay=14.0,
            )

        # 3. Bouncy Octave-Jumping Bass (Triangle)
        # Pola: root (0) -> oktaf atas (2) -> root (4) -> oktaf atas (6) -> passing note (7)
        if step_in_half in (0, 2, 4, 6, 7):
            if step_in_half in (0, 4):
                bf = note_freq(bass_root)
                dur_b = STEP_DURATION * 1.4
            elif step_in_half in (2, 6):
                bf = note_freq(bass_root) * 2.0
                dur_b = STEP_DURATION * 1.1
            else:
                bf = note_freq(bass_pass)
                dur_b = STEP_DURATION * 0.85
            render_note(
                buffer,
                start_sample,
                dur_b,
                bf,
                volume=0.31,
                wave_type="triangle",
                decay=5.0,
            )

        # 4. Upbeat Playful Drums + "Pop" Fill di akhir tiap 4 bar
        if step_in_bar in (0, 4, 8, 12):  # Four-on-the-floor kick yang enerjik!
            render_drum(buffer, start_sample, "kick", rng)
        if step_in_bar in (4, 12):
            render_drum(buffer, start_sample, "snare", rng)
        if step_in_bar % 2 == 1:  # Off-beat hi-hat biar nge-groove
            render_drum(buffer, start_sample, "hihat", rng)

        # Fill lucu "pop-pop" di ujung bar ke-4 & ke-8
        if (step // 16) % 4 == 3 and step_in_bar in (12, 14, 15):
            render_drum(buffer, start_sample, "pop", rng)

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
    wav_path = "dotabata_8bit_bgm.wav"
    mp3_path = "dotabata_8bit_bgm.mp3"

    print(f"Synthesizing catchy Dotabata-style 8-bit BGM (C Major @ {BPM} BPM)...")
    audio_buffer = synthesize_dotabata_bgm(loops=2)
    save_wav(audio_buffer, wav_path)

    if convert_wav_to_mp3(wav_path, mp3_path):
        os.remove(wav_path)
        print(f"Berhasil membuat: {mp3_path}")
    else:
        print(f"File WAV tersimpan di: {wav_path}")
        print("Untuk konversi otomatis ke .mp3, install ffmpeg atau lameenc.")


if __name__ == "__main__":
    main()
