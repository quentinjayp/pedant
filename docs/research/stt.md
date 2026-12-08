# Speech recognition

## CTC

Connectionist Temporal Classification (Graves et al., 2006), the way both of Pedant's recognizers are
trained: Omnilingual ASR writes letters this way, and ZIPA writes sounds.

- **Frames.** The audio is cut into frames (20 ms each in ZIPA). In each frame, the network scores
  every symbol it knows, plus a blank. Pedant takes the highest-scoring one in each frame. The scores
  come from the network's learned weights, from that frame and the audio around it; there are no
  rules, dictionary or word list.
- **Blank** means "no new symbol starts here". It's used for silence and pauses, for the rest of a
  sound already written (a held "a" is usually "a" in one frame and blank in the following ones), and
  between two of the same symbol in a row. A sound that isn't any of the network's symbols isn't
  blank: it gets the closest symbol, sometimes with a low score.
- **Reading the frames.** Repeats merge and blanks are dropped: "t t t" reads as "t", "t _ t" as
  "t t", and "b b _ i i _ _ t" as "b i t".
- **Doubled sounds.** Two of the same sound in a row ("hot tea", Italian "tutto") come out as two only
  if the network scores the symbol, then blank, then the symbol again. It judges that from the audio,
  mostly the length of the sound for the speaker's pace, as learned in training. A doubled sound,
  especially across two words, often comes out as one.
- **Peaks.** Each sound tends to get one or two frames with a high score, and most frames are blank.

What makes it CTC:

1. Every frame picks one symbol, blank included, and the reading rule turns the frames into text.
2. Each frame's choice doesn't depend on the symbols already written. The network hears the audio
   around the frame, but not what it wrote before.
3. Training sums over every path of frames that reads as the right answer, so the training audio
   needn't mark which frame holds which sound.

Recognizers such as Whisper instead write one symbol at a time, each depending on what they've
already written, the way a language model writes text. That lets them predict what should come next,
which is how they correct grammar. A CTC model writes closer to what it heard, which suits grading.

ZIPA is trained with CR-CTC (consistency-regularized CTC): CTC, plus a term that makes it give the same
answer for two slightly altered copies of a recording.

## Goodness of pronunciation

Goodness of pronunciation (GOP) scores how strongly the audio supports each expected sound, from the
recognizer's scores in every frame rather than from the symbols it picks. Three ways of using ZIPA,
with the word "beach" as the example (expected sounds b i ː t ʃ; ZIPA writes the length mark as its
own symbol). Only the second and third are GOP.

**1. Pedant's sound comparison (not GOP).**

1. ZIPA's highest-scoring symbol in each frame is read as the sounds it heard, for example "b i t ʃ".
2. These are lined up with the expected sounds "b i ː t ʃ", as a spelling checker lines up two words.
3. A word's score is the share of its expected sounds that are missing or different; a mark that
   differs costs less than a whole sound.

Only ZIPA's top choice in each frame is used: a second choice almost as likely is lost.

**2. Forced alignment (classic GOP).**

1. The expected sounds are forced through ZIPA's frames in order, with blanks between them, along the
   path with the highest total score (Viterbi). Each expected sound gets its frames.
2. Each sound is scored in its frames by how far ZIPA's score for it falls below ZIPA's best symbol
   there: 0 when it was ZIPA's top choice, a large gap when ZIPA heard something else.
3. A word's score is the average over its sounds, or its weakest sound.

With ZIPA's narrow peaks (see [CTC](#ctc)), each sound's score rests on one or two frames, and speech
not in the expected sounds (hesitations, false starts) is pushed into the neighbouring words. Room
between words for any sound, at a cost per frame, lets that speech go unassigned.

**3. Alignment-free GOP.**

1. The forced path from method 2 is used only to find the word's frames, plus 3 frames either side.
2. In those frames, ZIPA's likelihood of "b i ː t ʃ" is summed over every path that reads as it, not
   just the best one.
3. For each sound, the same is done with the sound swapped for each of the other symbols ("b e ː t ʃ",
   "b ɪ ː t ʃ"…) and with it dropped ("b ː t ʃ").
4. The sound's score is how much more likely the expected version is than the most likely
   alternative: a large margin when it was clearly said, near 0 or below when another sound fits as
   well.
5. A word's score is the average over its sounds.

Summing over every path is what makes it alignment-free: the score doesn't rest on one path, which
suits a CTC model's peaks.

All three need the expected sounds, so they need to know what the learner meant to say. In Repeat
word and Repeat phrase, that's the phrase. In Free talk, it would come from a transcript of what was
said, such as Gemma's.

sherpa-onnx returns only the symbols ZIPA picks, not its scores in every frame. Methods 2 and 3 need
ZIPA's model run with ONNX Runtime directly, with the audio features sherpa-onnx computes: 80 mel
filterbank values per 10 ms, without dither, from audio in the range −1 to 1.
