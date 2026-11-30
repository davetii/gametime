package software.daveturner.gametime.entity;

/** Lifecycle of a single game (decisions.md #020). Minimal on purpose. */
public enum GameStatus {
  SCHEDULED,
  IN_PROGRESS,
  FINAL
}
