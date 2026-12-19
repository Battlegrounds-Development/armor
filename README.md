# BGSArmor

[![CI](https://github.com/Battlegrounds-Development/armor/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Battlegrounds-Development/armor/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/Battlegrounds-Development/armor?sort=semver&display_name=tag)](https://github.com/Battlegrounds-Development/armor/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Battlegrounds-Development/armor/total)](https://github.com/Battlegrounds-Development/armor/releases)
![Paper](https://img.shields.io/badge/Paper-1.21.8-blue)
![Java](https://img.shields.io/badge/Java-21-orange)

Custom armor sets for the Battlegrounds server: 14 sets (Archer, Bandit, Devoid, Fister, Golem Buster, Iceman, Infernus, Last Spartan, Necromancer, Royal Knight, Snowman, Vampire, Viking Captain, World Guardian), each with passive and active abilities, plus repair kits.

## Download

**[⬇ Download the latest release](https://github.com/Battlegrounds-Development/armor/releases/latest)**: grab `BGSArmor-<version>.jar` from the release's Assets.

- Release candidates (`-rc.N`) are listed on the [Releases page](https://github.com/Battlegrounds-Development/armor/releases) as pre-releases.
- Every pull request's CI run also attaches a test jar; the link is in the PR's "BGS CI" comment.
- Release jars carry [build provenance](https://github.com/Battlegrounds-Development/armor/attestations). Verify with `gh attestation verify <jar> -R Battlegrounds-Development/armor`.

## Requirements

| | Version |
|---|---|
| Server | Paper 1.21.8 |
| Java | 21 |
| [BGSCore](https://github.com/Battlegrounds-Development/core/releases/latest) | 1.0.0+ |
| [MythicMobs](https://mythiccraft.io/) | 5.11.2+ |
| [LibsDisguises](https://www.spigotmc.org/resources/libs-disguises-free.81/) | 11.0.14+ |
| [Citizens](https://citizensnpcs.co/) | 2.0.39+ |
| [PacketEvents](https://github.com/retrooper/packetevents) | 2.11.2+ (also required by LibsDisguises) |

## Installation

1. Install the plugins listed under Requirements.
2. Drop `BGSArmor-<version>.jar` into `plugins/` and restart the server.
3. On startup the plugin reads MythicMobs' mob and skill files and writes "friendly" copies to `plugins/BGSArmor/generated_mobs/` and `plugins/BGSArmor/generated_skills/` (used by the Necromancer set). Nothing needs editing.

## Commands & permissions

`/customarmorsets` is also available as `/bgs armor` (registered through BGSCore).

| Command | Permission | Description |
|---|---|---|
| `/customarmorsets give [player] <set> [-e <enchant> <level> ...]` | `customarmorsets.give` (default: op) | Give a full armor set, optionally with extra enchantments |
| `/customarmorsets givepiece <helmet\|chestplate\|leggings\|boots> <player> <set> [-e ...]` | `customarmorsets.give` | Give a single armor piece |
| `/customarmorsets getrepairkit <amount> <tier> [player]` | `customarmorsets.give` | Give repair kits |

## Building from source

```bash
export GITHUB_TOKEN=$(gh auth token)   # GitHub Packages needs a token with read:packages, even for public packages
./gradlew build                        # jar in build/libs/
```

The build uses the shared [BGS Gradle conventions](https://github.com/Battlegrounds-Development/build-logic/blob/main/docs/gradle-conventions.md).

## Releasing

Versions come only from git tags (SemVer). On `main`:

```bash
git tag v1.3.0 && git push origin v1.3.0        # or v1.3.0-rc.1 for a release candidate
```

CI builds, tests, attaches the jar to a GitHub Release, and attests its provenance.
