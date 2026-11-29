# Risks & Concerns

Active risks and concerns only. Delete an item when it is resolved; git history records
when and why. Keep every line here a live concern.

---

### Simulation performance at scale
**Severity**: Medium
**Description**: A full season is potentially 40 teams × 40+ games = 800+ games. Each game is
~200 possessions producing ~520 persisted `GameEvent` rows, about a quarter of them the
`CHECK_IN`/`CHECK_OUT` pairs of ~61 substitutions, so a season is 160,000+ possessions to
compute and over 400,000 event rows to write. The live concern is
season-scale batch throughput, arriving with Phase 5. The single-game read path is not a
concern: `GET /{gameId}/play-by-play` is unpaginated by design at current volume.
**Mitigation**: Benchmark the season batch when Phase 5 runs many games. Keep the pure
simulation side-effect-free so batch runs can persist efficiently (bulk inserts, streamed
writes). Pagination plus a `period` filter remains an additive option if a multi-game read
ever needs it.

### Skill formula balance
**Severity**: Low
**Description**: The skill calculators have hand-tuned thresholds. Team-level aggregates land
on the sourced targets, so the formulas produce coherent team numbers. What is unvalidated is
**individual-player edge cases**: a maxed `shotSkill` + `shotSelection` player could be
unrealistically dominant while the aggregate mean stays right.
**Mitigation**: Re-run the harness after any `SimConfig` or formula change. When Phase 4 makes
individual lines easy to review, add a per-player distribution check (min/max/outlier box
scores). Consider a normalization step only if a real outlier appears.

### Calibration drift is unguarded (the harness reports, it does not gate)
**Severity**: Medium–High
**Description**: `CalibrationHarness` is disabled by default (`-Dcalibration=true`) and
reports the aggregates; it does not fail the build. Any change to `SimConfig` base rates, a
skill formula or the possession flow can silently skew the engine away from the targets in
[calibration.md](calibration.md), and nothing in CI catches it. The ways a number can move or
stay put without the engine being right:
- **A constant is priced by another number.** `sim.non-shooting-foul-share` sets how many
  fouls award no free throws, but a converted foul awards 2 bonus FTs inside the penalty and
  none outside it, so its effect depends on the penalty rate. A pass that moves the foul or
  shot rate silently mispriced it without touching it. When a phase changes the conditions a
  constant was solved under, re-solving is part of that phase.
- **A mechanic change breaks an instrument.** The harness once inferred "stopped three" from
  a 3-FT count, which stopped working when a foul kind awarded 0 or 2 FTs. The engine was
  unaffected; the measurement lost its signal. No test asserts an instrument's meaning, and
  fixing an instrument moves its numbers (a falling number can look like it doubled). Never
  compare a corrected number to an uncorrected one.
- **A clamp does what a constant appears to do.** `PROB_FLOOR` (0.02) once sat above
  `base-block-three` (#046) and just under `base-turnover` (#048), flooring those rolls until
  both were rerouted to `clampRareProbability`. The
  tell is a number that does not move. A green row is not evidence a mechanism is right: check
  that the number is produced by what you think produces it.
- **A sourced target can be unreachable.** A verified benchmark can land outside what any
  existing knob delivers (the foul-trouble sit curve is saturated). The response is a new
  sub-phase, not a harder tune.
- **Rare-event rows cannot be read from one seed.** Technicals and flagrants need 5 seeds;
  flagrants at 5 seeds still carry a relative sd near 8%. Absence of aggregate movement cannot
  distinguish "the mechanic works" from "the mechanic never fires", so each such pass needs a
  dedicated count line and tests pinning its named bug signatures.

**Mitigation**: Re-run the harness after every scoring-affecting change and agree the
aggregates before moving on. Use `-DcalibrationSeed=NNNN` and tune to the mean of several
seeds, since a single run carries about ±1.5 points of per-seed noise. Each pass should write
down what it expects to move and by how much, so intended movement is distinguishable from
drift. A lightweight always-on test that fails if a fixed-seed batch leaves a tolerance band
around the targets would turn the report into a gate; targets are now sourced and the shape is
final, so it is viable but not built.

### H2/Postgres divergence
**Severity**: Low
**Description**: Tests run on H2, production on Postgres. As the schema grows (events, stats
tables, possibly JSON columns), behavior gaps could cause tests that pass and production that
fails.
**Mitigation**: `ddl-auto=validate` in the local and test profiles, so entity↔schema drift
fails the boot on both databases instead of being patched by Hibernate. That covers the
schema only; SQL and behavior gaps remain. Consider Testcontainers if the divergence bites
(`gametime-5v2`). Keep Liquibase changesets simple.

### Seed data realism
**Severity**: Low
**Description**: The ~420 pre-loaded players have manually assigned attributes. Aggregate
team outcomes are realistic. Still open: whether the attribute distributions themselves are
realistic at the individual level, which is hard to separate from formula balance until
Phase 4 surfaces per-player season lines.
**Mitigation**: Compare per-player stat distributions to real benchmarks once Phase 4 stats
exist; adjust seed data or formulas then. Related chore in beads: `gametime-9up` (hand-tune
marquee players to 18–20).

---

## Stats still have two write paths; a disagreement now stops the game

The engine keeps per-player counters (`PlayerGameState.record*()`) because foul-outs, foul
trouble and ejections read them mid-game, and it emits a `GameEvent` for the same play. The
box score is built from the events and compared with the counters before saving, so a
disagreement can no longer persist (see [game.md](game.md), `BoxScore`).

**What could go wrong:** an engine change that records a counter without its event, or the
reverse, now makes every simulation throw rather than drift. Loud, but it blocks all games
until fixed. **Mitigation:** run the sim tests after any engine change; the guard fires on the
first seeded game.

---

## Skill sensitivity is ~10× too steep, and every calibration pass so far was blind to it

*(Measured 2026-08 by a throwaway probe, since deleted.)*

**The risk.** The engine's contests respond to player skill roughly an order of magnitude more
steeply than real basketball. Holding an average offense fixed and varying only the defense's
skill from 4 to 16, opponent FG% swings **79.8% → 16.2%**, a 63-point spread against a real
NBA team-defense spread of about 5 points. Forced turnovers swing 2.3 → 36.9 over the same
range.

**Why it has never been caught is structural, and it is the actual risk:** every target in
`calibration.md` is a league-wide mean, read at the middle of the response curve where the
numbers are correct. Every calibration pass has tuned the intercept and none has tested the
slope. A green harness says nothing about it.

**It is no longer latent.** The harness plays the seeded league, not identical rosters, and
its late games are lopsided: only about 9.5% of closing-window possessions have the score within
5 points (16.5% within 10). A close-game rule therefore fires at a fraction of its real rate.
**Phase 5 makes it worse**: standings put real skill spread against real spread, good teams beat
bad teams by impossible margins, and the symptom looks like a standings or scheduling bug that
does not point back here.

**Mitigation.** It is a tuning problem, not a rebuild: the suspects are the global
`SimConfig.SENSITIVITY` (0.5) and the per-contest sensitivities. It needs an **instrument
first**, a harness mode that runs a skill ladder and reports the response curve, because the
current report cannot display a slope. Do not re-tune against the average-vs-average rows:
they are landed and flattening the slope would not move them.

**Status**: an engine sub-phase candidate, `gametime-nj4`. It **should** be a gate on Phase 5;
`roadmap.md`'s Phase 5 carries a pointer so its design pass sees this before standings exist
to be confused by.
