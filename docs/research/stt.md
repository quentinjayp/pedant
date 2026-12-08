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
