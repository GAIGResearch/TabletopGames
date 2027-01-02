# Lexyz data

`words.txt` holds the 28,797 words that score, one to a line, each of 2 to 6 letters. It is a copy of `src/data/words.txt`
from the Griddle project (the Lexyz website), taken on 2026-12-23. The list is based on the public-domain ENABLE lexicon,
with Griddle's own additions and blocklist. To update it, run `npm run build:words` in Griddle and copy the file here.
`LexyzParameters.dictionaryFile` selects a different file.

`ruleSummary.txt` is the summary of the rules used by the LLM tools.

## Experiments

- A solo player is always given a win, so compare agents by their final scores on the same seeds, not by wins or position.
- Disqualifying players for illegal or late actions is not supported. The default, which plays a random action instead, is.
