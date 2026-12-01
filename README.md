# Thaumaturge OPAC Compat (was Claim Ward)

A NeoForge 1.21.1 mod, made for the Create: Mint & Machine modpack. Mod ID: `claimward`.

- Land claimed with Open Parties and Claims is safe from Thaumaturge's taint. In a claimed chunk taint fibres can't grow and blocks can't be converted, no taint seed is planted (by budding, flux goo or flux outbreaks), tainted animals don't spread taint where they graze, taint bursts skip it, and the biome doesn't turn into Tainted Lands. Any claim counts, the server's included.
- Hungry nodes can't eat blocks in claimed chunks. They still pull and hurt.
- Each protection can be switched off in `claimward-server.toml`.
- Server side (also needed in the client pack for single player). Written against Thaumaturge 1.1.1 and Open Parties and Claims 0.33.0. Every hook is optional: if a Thaumaturge update renames one, the game starts anyway and the log names the missing hook (`[claimward] Only 6 of 7 Thaumaturge hooks are in place (missing: ...)`). Without OPAC nothing counts as claimed.

**Settings:** `claimward-server.toml`

## Reporting a problem

Open an issue at [TheSkyFell/claimward/issues](https://github.com/TheSkyFell/claimward/issues/new/choose). The form asks for the mod and NeoForge versions and a link to the game log (`logs/latest.log`) or crash report.

## Building

```
./gradlew build
```

The jar lands in `build/libs/`. GitHub Actions builds every push; the latest jar and build log are pushed to the `ci-output` branch and attached to each run as an artifact.

The plain-Java rules have unit tests (`./gradlew test`, also run by `build`).

Other mods' classes come from `stubs/`: compile-only stand-ins whose signatures are copied from the exact versions in the modpack. They are never packaged, and CI fails if a stub class ends up in the jar. If a mod this depends on changes its API, update the matching stub.

MIT-licensed (`LICENSE`). Moved here from [TheSkyFell/mint-machine-mods](https://github.com/TheSkyFell/mint-machine-mods), with its history.
