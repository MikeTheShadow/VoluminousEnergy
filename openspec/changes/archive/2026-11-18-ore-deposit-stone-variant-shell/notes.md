# Notes

## Placement benchmark (tasks 1.1 and 5.1)

Dedicated dev server, seed `8675309`, fresh world per run, `/neoforge generate start 0 64 0 48`
(9409 chunks). Temporary timing around `VEOreDepositFeature.place`, not committed. Every run makes
the same 3180 placement attempts.

| Run | Accepted | Total | Per accepted deposit | Per rejected attempt |
|---|---|---|---|---|
| Old feature, run 1 | 1376 | 161.3 ms | 107.7 µs | 7.3 µs |
| Old feature, run 2 | 1321 | 161.5 ms | 112.6 µs | 6.9 µs |
| Rewrite, per-column `WorldGenRegion.getHeight` | 1622 | 208.9 ms | 116.8 µs | 12.5 µs |
| Rewrite, one chunk fetch per chunk (final) | 1623 | 192.8 ms | 107.6 µs | 11.2 µs |

The exposure check costs 4.4 µs per attempt in the final version. Per accepted deposit the rewrite
is within the old feature's run-to-run range, and it no longer does the grass pass's block and sky
light reads.

Total time rose because about 18% more deposits generated at the old rarity values; task 3.3
brings the count back down. The old `canSeeSky(origin)` guard read sky
light before the light step had run, and on the same seed it returned true for 271 to 309 of the
deposits the new rule accepts (63 to 73 of them with their origin between y -48 and -33). Its answer
also changed between runs of the same seed, which is why the old feature accepted 1376 deposits one
run and 1321 the next.

## Rarity estimation (task 3.3)

Temporary per-deposit counters on the rewritten feature, each attempt classified by the old
`canSeeSky(origin)` check, the new exposure rule, and `canPlace`, with no early exit. Overworld seeds
`8675309`, `12345`, and `424242` at `/neoforge generate start 0 64 0 48`; the End at
`execute in minecraft:the_end run neoforge generate start 1600 64 0 48` on seed `8675309`. Counts are
summed over the three overworld seeds.

| Deposit | Attempts | New rule accepts | Old check accepted | Old accepted, not exposed | Factor | Per seed |
|---|---|---|---|---|---|---|
| Bauxite | 1404 | 753 | 609 | 609 | 1.236 | 1.30, 1.18, 1.25 |
| Cinnabar | 1572 | 296 | 254 | 247 | 1.198 | 1.14, 1.21, 1.24 |
| Copper | 3369 | 1545 | 1300 | 1276 | 1.211 | 1.20, 1.21, 1.22 |
| Galena | 1129 | 711 | 574 | 574 | 1.239 | 1.22, 1.26, 1.23 |
| Gold | 773 | 605 | 485 | 485 | 1.247 | 1.25, 1.26, 1.23 |
| Iron | 1581 | 935 | 769 | 769 | 1.216 | 1.21, 1.23, 1.21 |
| Rutile | 682 | 534 | 430 | 430 | 1.242 | 1.20, 1.36, 1.17 |
| Eighzo (End) | 93 | 21 | 23 | 21 | 1.000 | |

New rarity is the old rarity times the factor, rounded: 79, 67, 31, 97, 140, 68, 159, and 192.

## Worldgen verification (tasks 6.3 and 6.4)

Throwaway dev-server worlds on seed `9705`, overworld `/neoforge generate start 0 64 0 48` and End
`execute in minecraft:the_end run neoforge generate start 1600 64 0 48`. A temporary probe recorded
each accepted deposit; a second server start checked them in the saved, lit terrain. Deposits whose
footprint reaches the outer two chunk rings were skipped so every checked block was fully generated.
"Open" means no motion-blocking block anywhere above the position.

| Deposit | Generated | Core or lower shell open | Upper shell open (allowed) | Side exposed (allowed) | Shell stone ore | Shell deepslate ore |
|---|---|---|---|---|---|---|
| Bauxite | 143 | 0 | 0 | 11 | 23733 | 0 |
| Cinnabar | 46 | 0 | 0 | 3 | 5120 | 1858 |
| Copper | 223 | 0 | 1 | 14 | 30593 | 2746 |
| Galena | 123 | 1 | 1 | 19 | 849 | 21558 |
| Gold | 106 | 0 | 0 | 2 | 0 | 17087 |
| Iron | 158 | 0 | 0 | 18 | 10837 | 16264 |
| Rutile | 95 | 0 | 0 | 4 | 0 | 15897 |
| Eighzo (End) | 19 | 0 | 0 | 1 | 3521 (Eighzo Ore) | |

The one open Galena deposit (corner 524, -11, 144, stony shore) was covered when placed; an oil
geyser later bored a crude oil column 95 to 135 blocks tall through it.

Replaced-block to shell pairs over all deposits: stone, granite, diorite, and andesite only ever
became the stone ore; deepslate and tuff only ever became the deepslate ore; end stone became Eighzo
Ore. Everything else was kept, including bedrock under Gold and Rutile deposits (2254 and 1393
positions), sandstone and terracotta in deserts and badlands, and other ores.

With "Disallow surface ore deposits" off on the same seed, 9 deposits (1 Cinnabar, 7 Copper, 1 Iron)
were exposed from above, all generated, and all had raw blocks open to the sky in the finished world.
