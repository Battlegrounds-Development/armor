# BGSArmor (armor)

Paper 1.21.8 plugin (Java 21) for Battlegrounds: 14 custom leather armor sets. Wearing all four pieces of one
set turns on its passive (attributes, combat mods, listeners); pressing **F** (swap hands) fires the set's
ability, often with Shift/Ctrl variants. Also: custom durability, repair kits, cosmetic player-head helmets,
and a generator for "friendly" MythicMobs used by the Necromancer. Admin command: `/customarmorsets` and
`/bgs armor` (permission `customarmorsets.give`, ops only). Hard dependencies: BGSCore, MythicMobs,
LibsDisguises, Citizens, packetevents.

## Build and test
```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export GITHUB_ACTOR=<github-user> GITHUB_TOKEN=$(gh auth token)   # core-api comes from GitHub Packages
./gradlew build    # compile, JUnit 5 + MockBukkit tests, Checkstyle, plugin.yml checks
```

## Knowledge files
- `.claude/knowledge/architecture.md` — classes, sets and abilities, cooldowns, MythicMobs generator, lifecycle
- `.claude/knowledge/decisions.md` — owner decisions and confirmed behaviours
- `.claude/knowledge/gotchas.md` — pitfalls with file:line
- `.claude/knowledge/conventions.md` — org-wide conventions (same in every repo)
