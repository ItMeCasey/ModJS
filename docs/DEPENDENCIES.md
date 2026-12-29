# Dependencies

How ModJS's third-party dependencies are pinned, tracked and mirrored. This is a reference for maintainers; it is not shipped to players and has nothing to do with the CurseForge description.

## Rhino (the script engine)

ModJS embeds Mozilla Rhino as its JavaScript engine. It is **pinned**, never floated:

- `*/gradle.properties` — `rhino_version=1.9.3` (one copy per loader/version module).
- Each `<loader>-<mc>/build.gradle` consumes that property:
  - `implementation "org.mozilla:rhino:${rhino_version}"` (compile/runtime), and
  - the jar is shaded in (jar-in-jar) so players need no extra download.

### Upstream Rhino 1.9.3 limitation: `const` is not block-scoped

In Rhino 1.9.3 (the latest official release; no 1.9.4 or 2.0 release is published yet), `org.mozilla.javascript.Parser.defineSymbol` routes `Token.CONST` (170) to the enclosing function/script scope (`currentScriptOrFn`) — the same path as `var` and `function` — rather than to the block scope. Neither `Context.VERSION_ES6`, `Context.VERSION_ECMASCRIPT`, interpreted/compiled mode, nor `CompilerEnvirons` provides a switch to change this.

- Redeclaring `const t` in sibling `if` or `{ ... }` blocks throws `redeclaration of const t.`.
- Declaring `const` inside a `for` or `while` loop retains the first iteration's value.
- `let` (token 169) is properly block-scoped and works in both sibling blocks and loops.

Use `let` (or unique names) across sibling blocks and loops until an upstream Rhino release fixes `const` block scoping.

### The jarJar upper-bound caveat

The jar-in-jar range is **deliberately capped below the next major version** (historically `[1.7.15,1.8)`, now `[${rhino_version},2.0)` on NeoForge and Forge 1.20.1 / 1.21.1):

- NeoForge (all versions) and Forge 1.20.1 / 1.21.1:
  `jarJar("org.mozilla:rhino:[${rhino_version},2.0)")` / `jarJar.ranged(it, "[${rhino_version},2.0)")`.
- Forge 26.x and Fabric: the exact version is pinned (`jarJar("org.mozilla:rhino:${rhino_version}")` / `include "org.mozilla:rhino:${rhino_version}"`), no range.

The upper bound is there on purpose: a major Rhino bump can break ModJS's sandbox / wrap hooks. Do not widen it without first verifying those hooks against the new engine. Because Rhino ships ordinary releases (not snapshots), the no-snapshots rule never blocked upgrading — upgrades are simply done **deliberately**, not automatically.

## Gated release tracking (Renovate)

`renovate.json` (repo root) gives maintainers *awareness* of new Rhino releases without ever auto-adopting one.

- **Why Renovate, not Dependabot:** Renovate's Gradle manager understands the `rhino_version` property variable in `gradle.properties` and ties it to `org.mozilla:rhino`; Dependabot does not follow the property indirection.
- **Scope:** Renovate is restricted to `org.mozilla:rhino` only. Every other Gradle dependency is disabled, because loaders, mappings and our own `com.itmecasey` APIs are managed through the droplet Maven and `ItMeCasey/mod-ci`, not Renovate.
- **Schedule:** weekly (before 6am Monday). **Never auto-merges.** Proposes **pinned exact** versions (`rangeStrategy: pin`), never ranges.
- **Two kinds of PR** (note: `renovate.json` still carries the legacy `1.7.x` / `[1.7.15,1.8)` branch rules and needs updating to `1.9.x` / `[1.9.3,2.0)` if Renovate is enabled):
  - **Within the pinned minor line** (e.g. `1.9.3 -> 1.9.4`): a normal reviewable PR, label `rhino`. The jarJar range does not change.
  - **Out of the pinned minor line** (e.g. `2.x`): a **separate, lower-priority, clearly-labeled** PR (`rhino`, `major-review`, `do-not-automerge`) whose body spells out that it requires widening the `[${rhino_version},2.0)` range and a full script-engine test pass, and that it exists for awareness only. It is never grouped with patch PRs (distinct branch prefix).

### Enabling it

The `renovate.json` config lands with this repo and takes effect **once the Renovate GitHub App is enabled on `ItMeCasey/ModJS`**. That is an account-owner action (Casey) in the GitHub App settings; Claude sessions cannot enable GitHub Apps. Until then the config is inert but correct.

## The droplet-Maven mirror step

CI (`ItMeCasey/mod-ci`) resolves **everything** from the droplet Maven `https://itmecasey.com/maven` and **blocks Maven Central** on the runner (`gradle/mirror.init.gradle` + `scripts/block_central.sh`). A build that needs a library we have not mirrored **fails and names it**. So a Rhino version is only buildable in CI once it has been mirrored.

Rhino is an ordinary public-Maven library, mirrored at its own coordinates with `mirror.py --maven-deps` / `--maven` (Rhino is the documented example in `Mod-Playbook/maven/README.md`). This mirror is a **local maintainer step run before pushing**, exactly like the `curse.maven` scan; `mod-ci` does not (and should not) mirror — it only blocks Central and expects deps to be present.

**When a Rhino bump PR is opened (or before merging one):**

1. Resolve the new version into the Gradle cache (build one module once, or let the init script resolve it).
2. From `~/Desktop/Mod-Playbook/maven` (needs `IMC_MAVEN_USER` / `IMC_MAVEN_PASSWORD` in the environment):
   ```
   python mirror.py --maven org.mozilla:rhino:<newVersion> --dry-run
   python mirror.py --maven org.mozilla:rhino:<newVersion>
   ```
   `--maven` mirrors one artifact already in the Gradle cache; `--maven-deps <deps-file>` mirrors a resolved dependency list; add `--upstream` with `--maven-deps` to pull the complete module from Central instead of the cache.
3. Confirm it is present (`python mirror.py --list`), **then** merge the bump. If the new version is not mirrored, the release CI build fails because Central is blocked.

### Finding: no `mod-ci` change needed

The mirror mechanism already exists and already handles third-party deps like Rhino (`mirror.py --maven org.mozilla:rhino:...`). No change to `ItMeCasey/mod-ci` is required — mirroring is a pre-push maintainer step, not CI logic. The only moving part per bump is running `mirror.py` for the new version before the release.

> Note: `ssh itmecasey-droplet imc-maven-allow <artifact>` is for **our own** `com.itmecasey` upload artifacts (mods / `maven_api`), not for mirrored third-party libraries like Rhino. Do not run it for Rhino.
