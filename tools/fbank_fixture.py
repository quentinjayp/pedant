"""
Writes app/src/test/resources/fbank-fixture.json: kaldi-native-fbank's features, with the settings
sherpa-onnx uses for ZIPA, for a made-up 1.3 s signal that FbankTest builds the same way. FbankTest
checks the app's own filterbank (Fbank.kt) against them.

    pip install kaldi-native-fbank==1.23.3 && python3 tools/fbank_fixture.py
"""
import json
import math
import os

import kaldi_native_fbank as knf


def signal(n=20_800, rate=16_000):
    """Two tones that rise and fall, and noise from a fixed linear congruential generator."""
    state, out = 12345, []
    for i in range(n):
        state = (state * 1103515245 + 12345) & 0x7FFFFFFF
        noise = state / 2147483648.0 - 0.5
        t = i / rate
        x = 0.3 * math.sin(2 * math.pi * 220 * t) * (0.5 + 0.5 * math.sin(2 * math.pi * 3 * t))
        x += 0.1 * math.sin(2 * math.pi * 1830 * t) + 0.05 * noise
        out.append(x)
    return out


o = knf.FbankOptions()
o.frame_opts.dither = 0
o.frame_opts.samp_freq = 16000
o.frame_opts.snip_edges = False
o.mel_opts.num_bins = 80
o.mel_opts.high_freq = -400
fb = knf.OnlineFbank(o)
fb.accept_waveform(16000, signal())
fb.input_finished()
frames = [fb.get_frame(i) for i in range(fb.num_frames_ready)]
path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app/src/test/resources/fbank-fixture.json")
os.makedirs(os.path.dirname(path), exist_ok=True)
json.dump({"samples": 20_800, "frames": len(frames),
           "rows": {str(i): [round(float(v), 7) for v in frames[i]] for i in (0, 1, 2, 64, 65, len(frames) - 1)}},
          open(path, "w"), separators=(",", ":"))
print(len(frames), "frames")
