# Lexyz data

`words.txt` holds the 28,797 words that score, one to a line, each of 2 to 6 letters. It is a copy of `src/data/words.txt`
from the Griddle project (the Lexyz website), taken on 2026-12-23. The list is based on the public-domain ENABLE lexicon,
with Griddle's own additions and blocklist. To update it, run `npm run build:words` in Griddle and copy the file here.
`LexyzParameters.dictionaryFile` selects a different file.

`ruleSummary.txt` is the summary of the rules used by the LLM tools.

## Deals

The game's random seed gives the same letters as the numbered deal on the website, for each board size. Seed 42 on a 5 by 5
board gives `LTBORNOEILACFUMITLDDSGDUP`. The website's seeds have 32 bits, so only the low 32 bits of a TAG seed are used.
The deals match only while the vowel and repeat limits in `LexyzParameters` have their default values.

## Experiments

- A solo player is always given a win, so compare agents by their final scores on the same seeds, not by wins or position.
- The board and the deal are arrays rather than Components, so metrics that count hidden Components report none.
- Disqualifying players for illegal or late actions is not supported. The default, which plays a random action instead, is.
