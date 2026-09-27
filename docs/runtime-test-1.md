# Runtime test 1 — Better Arrows (mod id `betterarrows`)

Tested branch `multiversion`, HEAD `5c1d5dd` (port + review-1 + review-2 done, all 8 `dist\` jars
built). Rig: `E:\Prochee\Coding\MINECRAFT - TestRig\rig.ps1`. No mod source was changed during this
session. No emulator (ryujinx/yuzu/suyu/sudachi/citron/eden/cemu/dolphin/torzu) was ever running
during any rig run in this session; checked before every batch (and the driver scripts re-check
before every individual run, pausing/reporting if one ever appears).

Jars used (always from `dist\`, never `baseline\`):
`betterarrows-1.0+1.21-1.21.1.jar`, `+1.21.2-1.21.3`, `+1.21.4`, `+1.21.5`, `+1.21.6-1.21.8`,
`+1.21.9-1.21.10`, `+1.21.11`, `+26.2`.

## Task 1 — base scenario matrix (`scenarios\betterarrows.json`, join mode)

**13/13 PASS, 44/44 checks on every run.** No scenario changes were needed — the scenario already
passed cleanly on the 26.2 baseline jar per `reference-26.2.md` (44/44), and it passed unmodified,
byte-for-byte, on every ported jar too.

| MC version | Jar | Verdict | Checks | Results folder |
|---|---|---|---|---|
| 1.21 | `betterarrows-1.0+1.21-1.21.1.jar` | PASS | 44/44 | `results\1.21\betterarrows\20260927-205801-592\` |
| 1.21.1 | `betterarrows-1.0+1.21-1.21.1.jar` | PASS | 44/44 | `results\1.21.1\betterarrows\20260927-205852-001\` |
| 1.21.2 | `betterarrows-1.0+1.21.2-1.21.3.jar` | PASS | 44/44 | `results\1.21.2\betterarrows\20260927-205941-494\` |
| 1.21.3 | `betterarrows-1.0+1.21.2-1.21.3.jar` | PASS | 44/44 | `results\1.21.3\betterarrows\20260927-210032-024\` |
| 1.21.4 | `betterarrows-1.0+1.21.4.jar` | PASS | 44/44 | `results\1.21.4\betterarrows\20260927-210122-175\` |
| 1.21.5 | `betterarrows-1.0+1.21.5.jar` | PASS | 44/44 | `results\1.21.5\betterarrows\20260927-210213-537\` |
| 1.21.6 | `betterarrows-1.0+1.21.6-1.21.8.jar` | PASS | 44/44 | `results\1.21.6\betterarrows\20260927-210306-050\` |
| 1.21.7 | `betterarrows-1.0+1.21.6-1.21.8.jar` | PASS | 44/44 | `results\1.21.7\betterarrows\20260927-210357-162\` |
| 1.21.8 | `betterarrows-1.0+1.21.6-1.21.8.jar` | PASS | 44/44 | `results\1.21.8\betterarrows\20260927-210448-383\` |
| 1.21.9 | `betterarrows-1.0+1.21.9-1.21.10.jar` | PASS | 44/44 | `results\1.21.9\betterarrows\20260927-210538-853\` |
| 1.21.10 | `betterarrows-1.0+1.21.9-1.21.10.jar` | PASS | 44/44 | `results\1.21.10\betterarrows\20260927-210630-157\` |
| 1.21.11 | `betterarrows-1.0+1.21.11.jar` | PASS | 44/44 | `results\1.21.11\betterarrows\20260927-210722-786\` |
| 26.2 | `betterarrows-1.0+26.2.jar` (ported) | PASS | 44/44 | `results\26.2\betterarrows\20260927-210820-329\` |

No mod-side failures found in Task 1. All results are in `E:\Prochee\Coding\MINECRAFT - TestRig\results\`
(relative paths above are relative to that root). This confirms review-2's boot fix (finding R1 in
`port-notes.md`, the `AbstractArrow` target-string crash on every pre-1.21.11 version) holds on real
runs, and that review-2's finding 1 fix (pose-stack unwind on a render exception) does not regress
normal-play rendering anywhere.

## Task 2 — extra scenario (`scenarios\betterarrows-extra.json`, join mode)

*In progress — see below once complete.*
