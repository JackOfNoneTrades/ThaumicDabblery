# Obfuscated production tests

These are disposable Forge test mods, **not** ordinary deobfuscated JUnit tests.
The probes assert that `fml.deobfuscatedEnvironment` is false. Do not install them in a player's instance:
server probes alter scripts/config temporarily, and probes stop their instance when finished.

Stop an instance and wait for its JVM to exit before replacing any installed jar, including during
manual demos. Replacing a jar beneath a running classloader can cause delayed class-loading crashes
when a feature first accesses a class. Restart every instance whose jars were changed.

Include the production `fentlib-04136bd-snapshot.jar` and GTNHLib 0.11.37 in automated instances.
Leave FentLib's `terminalDepLoaderProgress` enabled (the default) to send dependency-loader progress to
the terminal instead of opening popups. Never install its `-dev` artifact in these obfuscated runtimes.

## Thaumic Horizons creature infusions

Compile `CreatureInfusionChecks.java` with `CreatureInfusionServerProbe.java` or
`CreatureInfusionClientProbe.java`, adding the production Thaumic Horizons 1.8.24 jar to the SRG-first
classpath below. Client compilation also needs the normal client libraries. Use disposable instances only;
probes write `scripts/zz-creature-test.zs`, reload scripts, alter a test world and stop the game on completion.
Do not install both probes together. No separate script fixture is needed.

Run GTNH ModTweaker 0.14.0 and CurseForge ModTweaker 0.9.6, each with and without TC4Tweaks 1.5.47 and
Salis Arcana 1.1.71-GTNH. Require `TD_CREATURE_SERVER_PASS` or `TD_CREATURE_CLIENT_PASS` and no probe or
mixin failures. Invalid-script errors are intentional in validation cases. Process exit status alone is insufficient.

Coverage includes all 30 native recipe keys and their pages; preserved creature inputs, effect IDs and NBT;
research gating; per-pedestal stack normalization; repeated aspect costs; removal and redefinition;
exact recipe priority and page-array restoration; invalid-key/cost rejection; research/page removal ordering;
and the recipe-list command. Real vats start edited Diamond Skin and Chocolate Cow recipes, retain captured
costs through a script reload, and complete with their original native results. Completion is invoked directly
after recipe selection; this does not simulate the entire essentia-delivery and instability tick sequence.
The native Mooshroom recipe is checked for editing and page updates, not full vat completion.

Clients additionally render edited upgrade, transformation, both Sheeder and Nightmare pages, then removed
and restored pages. Screenshots are saved as `creature-page-*.png`. Common checks run on the integrated
server; this is not a remote dedicated-server networking test. A remapped MCP copy of the server probe can
also run in development, with its environment assertion inverted.

Verified on 2026-09-30 with Forge 1614, Java 8, Thaumcraft 4.2.3.5, CraftTweaker 3.4.8,
Thaumic Horizons 1.8.24 and GTNHLib 0.11.52:

| Runtime | ModTweaker | TC4Tweaks + Salis | Assertions |
| --- | --- | --- | --- |
| Production server | 0.14.0 / 0.9.6 | absent | 13,432 each |
| Production server | 0.14.0 / 0.9.6 | present | 13,628 each |
| Production client | 0.14.0 / 0.9.6 | absent | 13,712 each |
| Production client | 0.14.0 / 0.9.6 | present | 13,912 each |
| Development server | 0.14.0 | absent | 13,432 |

Separate startup probes also passed without Horizons, without MineTweaker/ModTweaker, and without either.
Raw logs and screenshots from this run are in `/tmp/td-creature-test/` on the development machine.

## Custom creature transformations

Compile `CreatureInfusionChecks.java`, `CustomCreatureChecks.java`, `CreatureBreachChecks.java` and `CreatureTargetChecks.java` with either
`CustomCreatureServerProbe.java` or `CustomCreatureClientProbe.java`. Use the same production classpath,
Horizons jar and four ModTweaker/addon combinations described above. These probes include the native
recipe-editing regression checks. Their optional `after:tc4tweak` dependency ensures TC4Tweaks has initialized
its networked infusion-matching configuration before tests run in `FMLServerStartedEvent`.

Require `TD_CUSTOM_CREATURE_SERVER_PASS` / `TD_CUSTOM_CREATURE_CLIENT_PASS`, with no probe or mixin
failures. Deliberately invalid recipes and one unavailable saved output generate expected errors. The
common probe writes `pending-custom-vat.dat` and temporarily changes scripts and the disposable world.

Custom checks cover registration, duplicate keys, multiple recipes for one mob pair, exact entity matching,
research gates, linked display metadata/NBT names, multiple linked pages, edits/removals and exact undo,
priority relative to native recipes, validation and missing-output recovery. They start recipes through
the real wand activation method, pay essentia through the vat's container API, consume pedestal items
through native crafting cycles, and verify vanilla/modded transformations and output attributes/name/costs.
Instability is set to zero for deterministic cycle checks; essentia transport from external jars is not simulated.
Undead inputs work only for matching custom transformations, and native upgrades stay blocked on undead.
A native upgrade is also completed in the same vat after a custom transformation to check output-label cleanup.

The client additionally places a real vat near its player and checks that the transformed mob and custom
name arrive through the normal tile update packets. It renders the chosen book icons, edited page and
removed page, saving `custom-creature-*.png`. This uses a real client/integrated-server connection, not a
remote dedicated-server connection.

For restart coverage, compile `CustomCreatureSavedVatProbe.java` alone. Copy `pending-custom-vat.dat` from
the server probe into another disposable production server, remove MineTweaker and ModTweaker, and
install only this probe. It must print `TD_CUSTOM_CREATURE_RESTART_PASS`: the saved transformation must
finish with the original output, consume its ingredient, retain the custom name and use the output's own
attributes. Both Horizons and Dabblery remain installed. The probe stops the server when finished.

Verified on 2026-09-30 with the same Forge/Thaumcraft/Horizons versions listed above:

| Runtime | ModTweaker | TC4Tweaks + Salis | Assertions |
| --- | --- | --- | --- |
| Production server | 0.14.0 / 0.9.6 | absent | 13,512 each |
| Production server | 0.14.0 / 0.9.6 | present | 13,708 each |
| Production client | 0.14.0 / 0.9.6 | absent | 13,519 each |
| Production client | 0.14.0 / 0.9.6 | present | 13,715 each |
| Development server | 0.14.0 | absent | 13,512 |

The separate restart without scripting mods and all three optional-dependency startup combinations also passed.
Raw logs, saved vat NBT and screenshots are in `/tmp/td-custom-creature-test/` on the development machine.

## Creature NBT, breaches and blacklists

The custom-creature probes above also run `CreatureBreachChecks.java`. They verify input NBT subset matching,
nested tags, output compound/list/byte data, fresh UUID/species defaults, matching fallback, immutable captured
outputs, and preservation of NBT/breach settings through recipe edits and removal/redefinition. Invalid tags
and explosion strengths intentionally log script errors without replacing the existing recipe.

Blacklist checks cover duplicate declarations, exact species versus subclasses, native upgrades (including
Loyalty), native/custom transformations, next-match selection, recipe replacement/restoration, and reload undo.
A rejected recipe must leave its pedestal ingredient untouched.

`CreatureTargetChecks.java` covers Horizons' native target rules, including its reversed class-ban test (Slimes
excluded through Magma Cubes, a registered Ghast subclass accepted), script validation matching them, and
`allowTarget`: exact species only, vat and Infusion Cheat item, native upgrades on allowed Ghasts and Zombies,
scripted transformations of allowed inputs, invalid IDs, and reload undo. Production IC2 2.2.828 is required for
CraftTweaker 3.4.8 item brackets in these scripts.

Breach checks assemble the actual multiblock through Horizons' construction code and complete native crafting
cycles. Forge explosion and entity-spawn events assert that the controller/slaves and both water blocks are gone
before one explosion, and that one fresh, undamaged result spawns afterward at the lower water position.
World sound observers check one glass and one water sound before the blast; the matrix must be removed
before the explosion and drop exactly one item afterward. They also check Giant output, no contained duplicate
or failure-generated flux, disabled breaches, and retaining
the assembled vat/source when a saved output cannot be created. The test saves `pending-breach-vat.dat` before
completion and finishes after its recipe has been removed by a script reload.

The client additionally completes a breach beside its real player and verifies normal network delivery of the
released entity's name/baby state and removal of the controller, matrix and water. Client sound events must
receive both glass and water sounds, and one matrix item must arrive after the breach. The automation observes
then suppresses audio playback. This is an integrated-server connection.

Compile `CreatureBreachRestartProbe.java` alone into another probe jar for a separate production JVM without
MineTweaker or ModTweaker. Copy `pending-breach-vat.dat` from a server run into that disposable instance.
Require `TD_BREACH_RESTART_PASS scriptingMods=false`: saved output NBT, cost and explosion order must survive.
Do not install it together with other probes. Fixtures created with both ModTweaker forks passed this restart test.

Verified on 2026-10-08 with Forge 1614, Java 8, Thaumcraft 4.2.3.5, Thaumic Horizons 1.8.24,
CraftTweaker 3.4.8 and GTNHLib 0.11.52, with TC4Tweaks 1.5.47 / Salis Arcana 1.1.71 in addon runs:

| Runtime | ModTweaker | TC4Tweaks + Salis | Assertions |
| --- | --- | --- | --- |
| Production server | 0.14.0 / 0.9.6 | absent | 14,130 each |
| Production server | 0.14.0 / 0.9.6 | present | 14,326 each |
| Production client | 0.14.0 / 0.9.6 | absent | 14,144 each |
| Production client | 0.14.0 / 0.9.6 | present | 14,340 each |

These totals include the original creature-recipe regression suite. Logs and saved NBT are in
`/tmp/td-vat-breach/` on the development machine. All tests require disposable worlds and scripts.

## Aura node generation

Compile `AuraNodeGenerationChecks.java` on the SRG-first classpath below. From a disposable server
probe's `FMLServerStartedEvent` handler, call `new tdtest.AuraNodeGenerationChecks().run(server)`
with the running `MinecraftServer`, then stop the server in a finally block. Use a new flat world
with the Nether enabled and default Dabblery settings for each run. The checks change terrain
and in-memory Thaumcraft generation settings. Require `TD_AURA_PASS` and no injection failures.

Run both ModTweaker versions with and without TC4Tweaks and Salis Arcana. Forced rolls exercise
Overworld and Nether generation and regeneration, native exclusions, direct node placement,
both totem caps, hilltop stones, and natural versus sapling-grown Silverwoods. Check both
metadata and tile entities to catch uninitialized nodes left inside blocks.

## Champion mobs

Compile `ChampionChecks.java` with either `ChampionServerProbe.java` or `ChampionClientProbe.java` using
the SRG-first production compilation classpath below (include LWJGL for the client). Install only the
matching probe in an isolated production instance. Do not install these probes in a player's world.
Leave `features.championmobs.applyCustomRules=false` (the default); the probe changes policy temporarily during its assertions.
No ZenScript fixtures are required. Both probes stop their instance when done.

Run both ModTweaker 0.14.0 and 0.9.6 with and without TC4Tweaks 1.5.47, on dedicated servers and clients.
Require `TD_CHAMPION_SERVER_PASS` / `TD_CHAMPION_CLIENT_PASS` and no failed assertions or mixin injection
failures. The intentional invalid-mode/ID and unsupported-entity warnings are expected. The client runs
the common checks on its integrated server thread and verifies champion name/health/modifier synchronization
over the actual local connection; this is not a remote dedicated-server multiplayer test.

Coverage: native disabled passthrough; exact IDs versus inherited native eligibility; whitelist/blacklist and
guaranteed precedence; fractional and 0/100 boundaries; difficulty, biome, Outer Lands and dangerous-room
bonuses; native reduced-chance switch; addon weights; minimum base health; native creeper restriction;
withers and a registered probe mob; missing-attribute rejection; disk NBT roundtrip and ordinary-mob NBT
reload without rerolls; feature disable; real Forge world insertion; and no client-side conversion.
The disk roundtrip is entity serialization, not a full world/server restart test.

For manual testing, copy `champions-manual.cfg`'s champion section into the instance's existing config and
restart. Spawn fresh zombies, creepers, silverfish and skeletons: the first three must be champions, while
skeletons must remain ordinary. Existing mobs are not retroactively changed. Creepers must be Bold.

## Salis Arcana bracelet replacements

Compile `BraceletReplacementChecks.java` with either `BraceletReplacementServerProbe.java` or
`BraceletReplacementClientProbe.java`, using the SRG-first production classpath below. Install the resulting
probe only in a disposable production instance; each probe stops its instance after finishing. Do not install
both probes together. Add `bracelet-replacement.zs` to `scripts/` when both bracelet mods are installed.

Cover Salis 1.1.71-GTNH with GTNH ModTweaker and Salis v2.6.0 with CurseForge ModTweaker, including GTNH and
original Thaumic Bases, Thaumic Concilium, and runs with and without TC4Tweaks. NEI checks additionally need
production NEI and Aspect Recipe Index (which requires TC4Tweaks' API); omit Aspect Recipe Index in clients
without TC4Tweaks to exercise the optional integration guard. Require `TD_BRACELET_SERVER_PASS` / `TD_BRACELET_CLIENT_PASS`,
no failed assertions, no script errors and no mixin application/injection failures; process exit status alone
is not sufficient. Probes require an obfuscated runtime.

Checks cover every registered bracelet variant in all nine recipe-input positions, direct recipe output/cost and
research queries, unchanged rejected-item metadata/NBT, regular wand/staff/sceptre replacement, bracelet power
slots, casting-item recognition, Vis storage/consumption, scripted capacity, and script reloads. Client checks
also exercise both actual NEI handlers, ensuring bracelet recipes disappear while ordinary replacements remain.

## Baubles Expanded slots

Legacy Witching Gadgets coverage includes original 1.1.10 and KryptonCaptain 1.2.9 with Traveller's Gear 1.16.6.
Also compile `WitchingBaubleScriptChecks.java` and `WitchingBaubleLegacyServerChecks.java` / `WitchingBaubleLegacyClientChecks.java` for the corresponding
probe, with the production Traveller's Gear jar on the compilation classpath. Those helpers are not invoked
in GTNH-only instances. Install `legacy-wg-Baubles.cfg` as `config/Baubles.cfg` in legacy test instances to
explicitly enable expanded slots, which those WG versions do not create themselves. Keep GTNH regression runs
without Traveller's Gear to check optional linkage. Use both ModTweaker forks, with and without TC4Tweaks.

Legacy checks additionally cover native Traveller's Gear jump/haste and cloak discovery/storage, same-metadata
native and moved cloaks, closing a moved bag after unequip, exact-item GUI selection and invalid slot rejection,
wolf-event dispatch and cloak tick/unequip callbacks, raven glide, expanded-slot Vis amulets, the native ability
wheel's IDs and packet serialization, and server-side activation including disabled/out-of-range cases.
No real remote-client packet delivery is claimed; the native packet and receiver paths are exercised separately.

Compile `BaubleSlotChecks.java` with `BaubleSlotServerProbe.java` and `WitchingBaubleSlotChecks.java` for
the dedicated server, or with `BaubleSlotClientProbe.java` and `WitchingBaubleClientChecks.java` for the client.
Use the SRG-first compilation classpath below, plus the production Witching Gadgets jar. Client compilation
also needs LWJGL, Botania's API and NEI's API; these compilation inputs are not installed as runtime mods.
The optional Witching Gadgets test classes are deliberately separate so the common probe can load without WG.
Never install both probes together, or either probe in a normal player's instance.

Install `bauble-slots.zs` in `scripts/`, plus `bauble-slots-wg.zs` only when WG is installed.
Use `bauble-slots-wg-krypton.zs` instead of the WG script for KryptonCaptain 1.2.9: its sniper ring
uses metadata 5, while original/GTNH WG use 6. Do not install both WG scripts. Run the production
jar against ModTweaker 0.14.0 and 0.9.6, each with and without TC4Tweaks. Test both dedicated server and
`runObfClient`; include a no-WG control and an older Baubles Expanded control. The probes require an
obfuscated runtime. Clients automatically create/join a disposable creative world and stop after checking it.

Require `TD_BAUBLE_SERVER_ALL_PASS` / `TD_BAUBLE_CLIENT_ALL_PASS`, and no failed assertions, script errors,
or mixin application/injection failures. Exit status alone is insufficient. The server exercises actual slots,
normal clicks, shift-click transfers, stack limits and count conservation, NBT, native callbacks/restrictions,
repeated reloads, script removal and full-inventory recovery. WG checks exercise moved haste/sniper effects,
cloak/kama discovery, storage GUI selection, and focus-pouch contents without overwriting other copies.
The client checks GUI hover and item tooltips, double jump, sniper zoom, cloak GUI creation and the actual
raven-kama tick method's outgoing glide message slot. That message is captured by the test, not sent over
a dedicated-server connection; manual multiplayer testing remains useful.

For manual testing, use `manual-bauble-slots.zs` with WG installed. It needs no test probe and deliberately
uses the same rules as the automated fixtures, plus a moved raven kama. Bind WG's activate key to test
storage/glide controls. Verify items retain their contents across unequip/re-equip and save/rejoin.

For original WG use `manual-legacy-witching-baubles.zs` and Traveller's Gear's active-abilities wheel.
For KryptonCaptain 1.2.9 change the sniper-ring metadata in that manual script from 6 to 5.

## Custom aspects

Compile `CustomAspectChecks.java` alongside `CustomAspectServerProbe.java` or `CustomAspectClientProbe.java`,
using the SRG-first production compilation classpath described below. Also include the production Minecraft
server jar (for Netty), and LWJGL for the client. Package the client translation fixture
`custom-aspect-client-en_US.lang` as `assets/tdaspectclientprobe/lang/en_US.lang` in its probe jar.
Never install both probes together.

Copy `custom-aspects/*.zs` to the instance's `config/thaumicdabblery/aspects/` and `custom-aspects-usage.zs` to
`scripts/`. The early files deliberately contain forward references, mixed-case IDs, a repeated-component aspect,
and black/hex RGB colors. The ordinary script uses a new aspect bracket on the first compilation, assigns clock
aspects, adds research and a crucible recipe, and overrides a description through localization.

Run both ModTweaker 0.14.0 and 0.9.6, with and without TC4Tweaks 1.5.47, on separate dedicated servers and clients.
The current fixtures include production IC2 2.2.828: CraftTweaker 3.4.8's generated class registry references
`CropCard` while loading its core bracket handlers, so without IC2 it can skip item brackets entirely. This is a
test-environment dependency, not a new dependency of Thaumic Dabblery or its aspect feature.

Also cover ContentTweaker 1.0.5 with FluxedCore 1.0.9, without IC2: copy `custom-aspects-content.zs` to
`contentScripts/`. Require its `tdaspecttoken` item registration before the custom-aspect pass, then all normal
client assertions. This checks that the isolated compiler leaves ContentTweaker and ordinary scripts intact.

Require `TD_ASPECT_EARLY_PASS` / `TD_ASPECT_CLIENT_EARLY_PASS`, then `TD_ASPECT_SERVER_ALL_PASS` /
`TD_ASPECT_CLIENT_ALL_PASS`, with no failed checks, script errors or mixin injection errors. The client probe
creates/joins a disposable creative world and checks resource loading, fallback descriptions, language overrides,
and resource/script reloads. The server checks research combinations, actual crucible matching, jar input/output,
label and aspect-list NBT, centrifuge decomposition, saved player knowledge, and TC's packet serialization.
Both validate bad definitions without mutating the registry. The server also parks a definition and the ordinary
script during `/mt reload`: aspects must retain identity while ordinary research is undone. Launch the same
server again and require `TD_ASPECT_DISK_RESTART_PASS` for its saved jar.

For a real dedicated-server connection, start the server probe with `-Dtd.aspects.network=true` on a free
loopback-only port, then run the client probe with `-Dtd.aspects.server=127.0.0.1:PORT`. Require
`TD_ASPECT_NETWORK_SENT` and `TD_ASPECT_NETWORK_RECEIVED`, plus the ordinary pass markers. The client must
receive a pool of 23 custom research points and a jar containing 17 custom essentia with its matching label.
The server stops after the client disconnects; use a timeout as a fallback.

Negative startup controls: add a bad `.zs` after otherwise valid definitions, separately testing syntax errors,
missing components, duplicate IDs, an existing/reversed component pair, and a dependency cycle. Each must report
`Could not load custom aspects`, identify the problem, and stop before creating/loading a world. Do not treat
Forge's process exit status alone as proof of success.

## Wand component server probe

`WandComponentStatsProbe.java` checks actual arcane recipe costs, capacity and charging, native and scripted
regeneration, independent aspect timing, fractional amounts, ceilings, Potency stacking, individual bracelet
variants, wildcard precedence, validation, feature toggling, and repeated MineTweaker rollback/replay.
Cap checks cover Potency bonuses with and without a focus, per-core rules replacing general ones, cap
regeneration alongside core programs, intervals and ceilings, per-core disable, capless casting items,
`WandCapHooks` handlers (only for their cap, removable), removal with scripts and feature disable.
Both probes also use `WandCraftingCostChecks.java`: compile that source alongside each probe. It checks costs
22/24/32, independent cap/core edits with Forbidden Magic's creative components unchanged, wand/staff versus
sceptre limits, unsafe recipe rejection, zero costs, external integer overflow, and item metadata save/load.
The server additionally checks the actual recipe `matches` methods with a researched fake player.

Prepare an isolated production Forge 1.7.10 server with the built **reobfuscated** Thaumic Dabblery jar,
CraftTweaker, one ModTweaker version, Thaumcraft, UniMixins, and their production dependencies.
Use a fresh superflat world, an ephemeral port (`server-port=0`), and `online-mode=false`.
Copy these scripts into that instance's `scripts/`:

- `wand-components.zs` in every run.
- `bracelets.zs` only when Thaumic Bases is installed.
- `concilium.zs` only when Thaumic Concilium and its bracelet integration are installed.

Compile with Java 8 bytecode and annotation processing disabled. Put SRG-named Minecraft classes **first**
on the compilation classpath, then Forge API classes, the built production mod, installed production mods,
and Forge's library jars. For this project's RetroFuturaGradle setup, the Minecraft input is
`build/rfg/srg_merged_minecraft.jar`; the cached `forgeSrc-1.7.10-10.13.4.1614-1.7.10.jar` supplies Forge APIs.
These compilation inputs are not the runtime: launch the normal production Forge universal server jar.

```sh
javac --release 8 -proc:none -cp "$probe_classpath" -d "$probe_classes" tests/obfuscated/WandComponentStatsProbe.java tests/obfuscated/WandCraftingCostChecks.java
jar cf "$probe_jar" -C "$probe_classes" .
# Install probe_jar in the isolated server's mods directory, then launch from that directory using Java 8:
java -Xmx1536m -Dmixin.debug.verbose=true -Dmixin.debug.export=true -jar forge-1.7.10-10.13.4.1614-1.7.10-universal.jar nogui
```

Require `TD_WAND_STATS_ALL_PASS` in the log, no `TD_WAND_STATS_FAILED`, no script errors, and no mixin
application/injection errors. Forge may exit successfully even after a failed assertion, so its exit code alone
is not sufficient. Never put development jars or the compilation classpath into the runtime mods directory.

Test matrix: ModTweaker 0.14.0 and 0.9.6, each without optional addons, with Thaumic Bases, and with both
Thaumic Bases and Concilium. Include TC4Tweaks and the corresponding Salis build in the addon-enabled runs.
The original and GTNH Thaumic Bases layouts must both be covered.

## Wand component client probe

`WandComponentClientProbe.java` is client-only. Compile it similarly, also including LWJGL 2 in the compilation
classpath. Use a separate jar/instance from the server probe. It waits for client ticks, forces expanded Salis
tooltips, and checks the actual Forge tooltip event pipeline, including baseline descriptions, scripted numeric
values, removal of obsolete descriptions, disabled regeneration, and assembled-item Potency. Zero Potency must
hide both our `+0` line and Salis's obsolete native `+1` description; undo must restore the positive custom
description on cores and assembled wands. Loose caps must list general and per-core cap rules, and assembled
wands their combined innate Potency and cap regeneration. The probe forces Ctrl through LWJGL 2's keyboard
buffer, so it needs a Java 8 client; it fails under lwjgl3ify.
Disabled regeneration must remove obsolete Salis descriptions without adding a status line or changing other
tooltip information. Cover native and custom regeneration, core and casting-only rules, repeated undo, and
feature disable/re-enable; active custom regeneration must remain visible.

Run with production jars through `runObfClient`, in an isolated working directory. Require
`TD_WAND_CLIENT_ALL_PASS` and no `TD_WAND_CLIENT_FAILED`. Cover Salis Arcana 1.1.71-GTNH and v2.6.0,
plus a client startup with Concilium installed.

## Gadomancy Aura Pylon

Compile `AuraPylonChecks.java`, `AuraPylonNetwork.java`, and `AuraPylonServerProbe.java`
using the SRG-first production classpath described above, including original Gadomancy
1.0.7.3. The same probe runs on GTNH Gadomancy. For clients substitute
`AuraPylonClientProbe.java` for the server entry point and include LWJGL. Package
`aura-pylon-client-en_US.lang` as `assets/tdpylonclientprobe/lang/en_US.lang` in the client
probe jar. Never install both entry points together or use these probes in player worlds.

Copy `aura-pylon-aspect.zs` into `config/thaumicdabblery/aspects/` and `aura-pylon.zs`
into `scripts/`. Use only these fixtures in the disposable instance. For the no-Gadomancy
server control omit both scripts; it checks normal startup and the explicit missing-mod
error. Both entry points reject a deobfuscated runtime.

Run ModTweaker 0.14.0 and 0.9.6 crossed with Gadomancy 1.0.7.3 and 1.5.16, on dedicated
servers and clients. Cover TC4Tweaks 1.5.47 and its absence. Require
`TD_PYLON_SERVER_PASS`, `TD_PYLON_CLIENT_PASS`, or `TD_PYLON_ABSENT_PASS`, as applicable,
with no `TD_PYLON_*_FAILED`, pylon script errors, or mixin injection/application failures.
Launch a successful server again against the same world and additionally require
`TD_PYLON_DISK_RESTART_PASS`. Client probes create/join their own integrated world and exit.

Coverage includes real fueled and unfueled pylon tile updates; players/living/undead/exact
entity selectors; exclusions and range; potion duration accumulation, cap, amplifier,
immunity and overlapping rules; duplicate definitions; independent native/custom intervals
and ranges; native entity and block callbacks; wipe/redefine and selective custom removal;
validation; reverse-order/idempotent undo; third-party replacement detection; configuration
toggle; research ownership and TC4Tweaks caches; repeated script reload/removal; actual saved
world restart; and client potion/research synchronization and localization. Fake players in
common checks capture outgoing packets; live connection checks below exercise actual delivery.

For dedicated multiplayer, start the server with `-Dtd.pylon.network=true` and a free
loopback-only port. It stays alive after its checks and creates a fueled pylon when a player
joins. Start the client with `-Dtd.pylon.server=127.0.0.1:PORT`; require
`TD_PYLON_NETWORK_READY` on the server and `TD_PYLON_CLIENT_PASS ... remote=true` on the
client. The server stops when the client disconnects. Give both processes an external timeout.
The fixture holds the pylon's crystal heartbeat and delays granting research prerequisites
until initial player-data synchronization is complete; effect application uses normal world ticks.

For manual use, copy `manual-aura-pylon.zs` to an instance's ordinary scripts directory.
Supply Aqua, Exanimis, and Aer to assembled pylons; verify player/undead/cow targeting.
Remove the script and `/mt reload` to restore native behavior. Previously applied potions
expire normally; wiping does not undo past world changes.

## Primal aspects, scan-gated compounds and component edits

Compile `PrimalAspectChecks.java`, `PrimalAspectNetwork.java` and either `PrimalAspectServerProbe.java` or
`PrimalAspectClientProbe.java` with the production SRG-first classpath described above. Client compilation also
needs LWJGL. Install only one probe in an isolated instance; probes modify knowledge and stop the game when done.
Copy `primal-aspects/*.zs` into `config/thaumicdabblery/aspects/` and `primal-aspects-usage.zs` into `scripts/`.
The fixtures intentionally change Vacuos, add two primals and a scan-gated compound with a descendant. Do not use them in a player's world.

Compound checks execute the real combination packet handler in both component orders before discovery, verify
personal and table bonus points are preserved, and check normal point consumption after scanning. They also cover
legacy/false registration, unchanged decomposition, generic grant rejection, failed mixed scans, item/dropped-item
scans, descendant discovery, per-player isolation, zero-point saved discovery, recovery scans and reload.

Run both GTNH ModTweaker 0.14.0 and CurseForge ModTweaker 0.9.6, with and without TC4Tweaks/Salis Arcana.
Require `TD_PRIMAL_SERVER_PASS` / `TD_PRIMAL_CLIENT_PASS`, no probe failures and no mixin errors. Server restarts
read `primal-saved.dat` and require `TD_PRIMAL_RESTART_PASS`. The client creates a fresh test world for each run,
checks hidden primal/compound state before the server scans a clock and paper, and verifies discovered knowledge afterwards. It clicks
through the actual arcane-workbench cost pages and saves screenshots of unknown/known costs in `screenshots/`.

For separate multiplayer checks, launch the server with `-Dtd.primal.network=true` and its matching client with
`-Dtd.primal.server=127.0.0.1:PORT`. Use a fresh player identity to check initial concealment; the server scans the
seed items after 180 ticks. Require `TD_PRIMAL_NETWORK_SCAN` on the server and `TD_PRIMAL_CLIENT_PASS ... remote=true`
on the client. The server stops on disconnect. Never expose this test server publicly.

Coverage includes early registration/forward references, preserved existing-aspect identity, final-batch pair reuse,
cycle rejection through existing aspects, failed-validation atomicity, edited combination/decomposition/centrifuge
behavior, hidden/visible knowledge, blocked generic grants and fragments, failed scans, item/dropped-item scans,
already-scanned-item recovery, per-player isolation, zero-point saved knowledge, wand storage and costs, native
wand cost preservation, energized nodes, repeated script reloads, and client vis-amulet tooltip concealment.
Also rerun the original compound-only probes to check existing behavior without any new primals.

## Furnace research pages

Use `FurnacePageChecks.java` with `FurnacePageServerProbe.java` for the dedicated-server probe, or with
`FurnacePageClientProbe.java` for the integrated/remote client probe. Put `manual-furnace-pages.zs` in the disposable
instance's `scripts/` directory using that exact filename. These tests rewrite a second fixture script, temporarily
remove/restore the demo script, and repeatedly reload scripts. Do not run the probes in a player's instance.

Compile against the SRG Minecraft jar first, followed by the production mod/dependency jars as described above.
The common checks require an obfuscated environment and exercise the actual ZenScript method, furnace output,
page arrays, invalid inputs, final recipe replacement/removal, page/research edits and rollback. Successful dedicated
runs print `TD_FURNACE_SERVER_PASS`; client runs print `TD_FURNACE_CLIENT_PASS` and save
`screenshots/furnace-page.png` after rendering the native Thaumonomicon page. A client also checks automatic unlock
and recipe click-through lookup using its real player.

For a separate connection, start the dedicated probe with `-Dtd.furnace.network=true` to keep it running, then start
the client with `-Dtd.furnace.server=127.0.0.1:PORT`. The remote client may start with an empty scripts directory to
verify normal MineTweaker script synchronization. Stop the dedicated server after the client finishes.

For manual inspection, install **only** `manual-furnace-pages.zs`, without a probe jar. The dev copy is
`run/client/scripts/thaumicdabblery_furnace_demo.zs`. Open the Thaumonomicon's **Furnace Demo** tab and its automatically
unlocked **Baked Treats** research: one wooden bowl smelts into two cookies. This is a demonstration recipe;
remove the script and reload to restore normal recipes/research. The tracked fixture and dev copy should match.

## Scan-all debug command

Use `ScanAllChecks.java`, `ScanAllNetwork.java` and `ScanAllServerProbe.java` for a dedicated-server probe.
For a client probe, replace `ScanAllServerProbe.java` with `ScanAllClientProbe.java`. Compile against SRG
Minecraft first and the production mod/dependency jars, as above. Install `scan-all.zs` under `scripts/`
and copy `scan-all-aspects/definitions.zs` to `config/thaumicdabblery/aspects/definitions.zs`.
Use disposable instances: the tests change player knowledge and create test research.

The server probe runs `/td scanall`, checks preservation of every existing aspect balance, discovery at zero
points, native scan-triggered clues and scripted scan gates, item/entity variants, direct scan rejection,
player isolation, node exclusion, compact packet encoding, repeat calls and native NBT persistence. It also
checks a player whose research list was cleared separately, preventing Thaumcraft's lazy data load from
replacing live balances. Reusing the same instance tests the saved `scanall-saved.dat` across processes.
Success prints `TD_SCANALL_SERVER_PASS`, plus `TD_SCANALL_RESTART_PASS` on subsequent runs.

The client creates a creative test world, runs the common checks, then applies the command to its real player
through the server console. It verifies synced discoveries, unchanged points and scan flags, renders the native
Thaumonomicon aspect pages, and checks that the scripted clock appears as a source with the right amount.
A script reload must invalidate and rebuild the catalog while the page is open. Success prints
`TD_SCANALL_CLIENT_PASS` and saves `screenshots/scan-all-aspects.png`.

For a dedicated connection, start the server probe with `-Dtd.scanall.network=true` and the client with
`-Dtd.scanall.server=127.0.0.1:PORT`. The client can start with no ordinary scripts to test script sync.
Launch it again with the same username to verify reconnect persistence without rerunning the command;
the server prints `TD_SCANALL_NETWORK_REJOIN`. Stop the server when finished.

Run both CurseForge ModTweaker 0.9.6 and GTNH ModTweaker 0.14.0, with and without TC4Tweaks/Salis Arcana.
For the optional-dependency control, remove MineTweaker, ModTweaker, the script and the aspect definitions;
the probe supplies equivalent native fixtures using a compound aspect instead of a concealed primal.
For development runs, remap the probe's SRG identifiers to MCP and invert its environment assertion.
Also rerun the primal-aspect probes to verify ordinary scanning for players without the completion marker.

## Research and tab removal

Compile `ResearchRemovalChecks.java` with `ResearchRemovalServerProbe.java` for dedicated-server checks, or
with `ResearchRemovalClientProbe.java` for client checks, using the SRG Minecraft jar and production dependencies
as above. Install the resulting probe jar only in a disposable instance with MineTweaker and ModTweaker.
The probe creates research fixtures and rewrites `scripts/zz-research-removal-test.zs`; no separate script is needed.

The common checks exercise the actual `removeTab`, `removeResearch` and `orphanResearch` ZenScript operations
through repeated MineTweaker reloads. They cover duplicate ordinary/hidden parents and siblings, links within and
between tabs, multiple removed tabs, unrelated references, null/empty arrays, exact undo order and multiplicity,
empty/missing tabs, later removal/movement of a dependent research, snapshot isolation and action reuse.
Research subclasses whose link setters throw verify that cleanup and undo operate on stored arrays, including
untouched null lists. The reported `orphanResearch("TKFAKECRUCIBLE")` call must allow a following move to execute.
Require 582 checks in the base matrix. With Witching Gadgets 1.2.9 and Traveller's Gear 1.16.6 installed,
the fixture also creates actual `WGResearchItem` instances with null and populated hidden-parent lists;
require 744 checks with each ModTweaker fork. This covers the null-array script crash and exact restoration
without invoking Witching Gadgets' prerequisite validation during undo.
Success prints `TD_REMOVAL_SERVER_PASS`. Missing-dependent restoration intentionally logs a warning.

The client also renders the surviving Thaumonomicon tab after deletion, after undo, and after deleting multiple
tabs, exercising the native browser's parent/sibling lookups. Success prints `TD_REMOVAL_CLIENT_PASS` and saves
`screenshots/research-tab-removed.png`. Run with GTNH ModTweaker 0.14.0 and CurseForge ModTweaker 0.9.6, both with
and without TC4Tweaks/Salis Arcana. The real reload lifecycle handles TC4Tweaks cache invalidation.
For development runs, remap SRG names to MCP and invert the common probe's environment assertion.

## Individual research prerequisites

Compile `ResearchPrerequisiteChecks` and `ResearchPrerequisiteServerProbe` into a disposable probe mod.
Run actual ZenScript reloads on production servers with CurseForge ModTweaker 0.9.6 and GTNH ModTweaker
0.14.0, each with and without TC4Tweaks 1.5.47 and Salis Arcana 1.1.71. Require
`TD_PREREQUISITE_PASS` (102 checks per combination). Run the same fixture in development with SRG names
remapped to MCP names and the environment assertion inverted.

The checks cover visible/hidden replacement in both directions, duplicate cleanup, repeated calls/reloads,
single-link removal from both lists, missing links and targets, unchanged siblings and unrelated duplicates,
last-call ordering, null versus empty arrays, tab moves, later research deletion, composition with
`clearPrereqs`, and exact rollback after removing scripts. Missing children during undo must not crash.
All tests use temporary scripts and research categories in disposable instances.

## Thaumonomicon editor

Compile `ResearchEditorChecks` and `ResearchEditorServerProbe` into a small probe mod for a disposable
production server. Run CurseForge ModTweaker 0.9.6 and GTNH ModTweaker 0.14.0, each with and without
TC4Tweaks 1.5.47 and Salis Arcana 1.1.71. Require `TD_EDITOR_SERVER_PASS` (226 checks per combination).
The fixtures exercise compact script output, swaps within and between tabs, nearest-free placement,
all eight true/false flags, hidden prerequisites, cycle/duplicate/self rejection, exact deletion undo,
TC4Tweaks lookup caches, ordinary-script ordering, multiple reloads, external-file conflicts and atomic
file replacement. A research subclass whose seven flag getters throw verifies that capture, script replay and
rollback use stored flags without invoking player-dependent addon code. Dedicated servers must refuse editor
activation while applying generated scripts normally.
Export checks move generated batches into regular scripts, clear the managed file and reload. New saves must
exclude the exported moves, flags, warp, parents and deletions. Cover atomic swaps, repeated batches, overrides,
returning to baseline, undo/redo, unchanged regular files, removing exports, helper functions/import aliases,
a same-named source in a different script module, and independent rejection of invalid baseline/managed batches.
Deferred tab-removal checks use ordinary `Research.removeTab` in regular and managed scripts, retain the
`ResearchEditor.removeTab` alias, and verify that saves normalize it to the ordinary command. They cover moves out of and into removed tabs,
compact saves, exported batches, multiple/empty tabs, duplicate link cleanup, category identity/order restoration,
undo/redo, invalid batches and repeated reloads. Remove/recreate cases cover replacement category identity,
new research at old coordinates, rescued old entries, explicit moves to the replacement itself, reused keys,
multiple generations, later removals, invalid batches, retired-entry link cleanup and exact reload restoration.
Ordinary `Research.removeResearch` deletions skip obsolete editor declarations
and parent references without discarding unrelated edits; unknown keys still fail, recreated keys receive their
edits, and deletion tracking resets on each reload.
The fixture can also run in a development server with SRG calls remapped to MCP names.
Script-sync checks retain the input streams and verify immediate closure for normal, empty and failed reads,
including an actual file stream that cannot be garbage-collected during the assertion. Repeated reloads followed
by the first prerequisite edit must save successfully. These checks reproduce the handle leak on non-Windows
systems; native Windows sharing-lock behavior still needs a Windows runtime.
Concealed checks cover enabling and clearing the native flag independently of Hidden, script reloads,
restoring an originally concealed entry, addon getter safety, and the Properties checkbox with undo/redo.
Virtual tests cover overlapping placement, final-state collision checks before applying flag changes,
clearing an original virtual flag, automatic relocation when clearing Virtual, compact script output,
reload, undo and redo. Forbidden knowledge checks cover setting and clearing warp, compact output,
ordinary-script ordering, deletion, negative-value rejection and exact rollback. Occupied destinations at both coordinate boundaries must find valid free positions.

AutoUnlock tests cover enabling and clearing both default states, compact output, undo/redo, script reload,
exported baselines, and unchanged player completion/warp while editing. A fake player runs through Thaumcraft's
actual load/save handlers: automatic completion bypasses unmet prerequisites, applies attached warp, is omitted
from saved research, and is granted (including warp) again on load. Disabling the flag leaves current knowledge
intact but prevents that grant when loading a save made while AutoUnlock was enabled. Use disposable player files.

`ResearchEditorClientProbe` runs in real production clients with the same four dependency combinations.
Require `TD_EDITOR_CLIENT_PASS` (77 checks without addons, 81 with addons). Mouse and keyboard events are supplied through
LWJGL's event fields and the actual stock screen's input methods, exercising the input mixin before native
and Salis Arcana handlers. The screen must remain exactly `GuiResearchBrowser`, including when toggled
with the same book instance open. Checks include drag/pan separation, native rendering, menu properties,
parent picking, moving into an occupied destination tab, cross-tab swaps, deletion, undo/redo buttons and shortcuts,
point/knowledge preservation, key and mouse bindings, recipe-page entry, Salis saved-page preservation, tab pagination, script reload and
minimum-size geometry, tab clicks beside the toolbar, and forbidden-knowledge input validation and cancellation.
Parent/swap selection checks drag empty space after switching tabs, including navigating to an off-screen parent.
Panning must retain the pending selection, stop on release, leave scripts/history untouched and allow the target
to be picked afterward. The old build fails this test because target selection blocks empty-space dragging.
Client tab-removal checks reload with the removed tab selected, preserve a managed move out of that tab,
then edit, save, undo, redo and reload the rescued research. Removing the deletion script restores the tab
and its entries without changing player knowledge or warp.
The UI also exports its saved batch to a regular script, reloads, edits an exported value and undoes it; only
the new override may be written, and the exported script must remain unchanged. A simulated filesystem failure must show a concise notice without temporary-file paths; `logs/fml-client-latest.log` must contain
`TD_TEST_SHARING_VIOLATION`, both paths and the full exception. Cursor checks ensure frame/input preparation never advances the blink counter
and only the end of each client tick advances it once. Pixel comparisons check that TC4Tweaks' completion counter and search box draw nothing over
the editor header and render again after Done. Enable Salis' **Save Thaumonomicon Page** option for the addon runs. Screenshots are
written under the instance's `screenshots/` folder for the stock book, properties menu, drag preview,
tab/parent selection, forbidden-knowledge input and narrow layout.

Also run the client matrix with Gadomancy 1.0.7.3 in the base runs and Gadomancy 1.5.15 in the addon runs.
World startup must complete before a client player exists: Gadomancy's `IfAnyParentResearchItem.isHidden()`
dereferences that player, so snapshots must never invoke it. Continue through the full editor checks and reload.

`ResearchEditorOptionalClientProbe` checks client and integrated-server startup with both MineTweaker and
ModTweaker absent, command refusal, and normal stock book rendering. Require
`TD_EDITOR_OPTIONAL_CLIENT_PASS`. All instances must be disposable: the fixtures create research tabs,
change scripts, and generate temporary worlds. Never run them in a user's pack or existing save.

## Corpse Effigy skins

Compile `EffigySkinChecks` and `EffigySkinServerProbe` as a disposable probe mod against SRG Minecraft,
the production Dabblery jar, Forge and Thaumic Horizons 1.8.24. Require `TD_EFFIGY_SERVER_PASS`.
Run both ModTweaker forks, each with and without TC4Tweaks/Salis Arcana. Checks exercise the actual beacon
activation and transformed vat: shared viewers, last binder, rebinding, dimension isolation, packet round trips,
vat/beacon disk and description NBT, malformed profiles, retained signed texture properties, self-infusion,
body consumption/destruction and binding before vat construction. Rebinding checks also cover clearing
the former last-binder fallback from both tiles, keeping another shared user's personal skin, rejecting
stale identities loaded later, and reading an offline player's native saved binding.

`EffigySkinClientProbe` creates a disposable integrated world and sends binding and tile updates through
real connections. It renders the actual vat TESR into a framebuffer using deterministic legacy and modern
textures. Pixel checks require the original texture before revival and player skins after revival and during self-infusion, plus clothing proportions, classic/slim models,
and native fallback. With `adultEffigyProportions` disabled, the native vat effigy, a player skin and the
`ItemCorpseEffigyRender` item must each grow by the child head (about 10 pixels in the vat, 6 for the item).
A loopback HTTP fixture exercises asynchronous texture downloads and model metadata
through the native skin loader; its domain is temporarily allowed only inside the disposable probe process.
It also closes and reopens the world to check saved identities and login synchronization, then rebinds
the last binder elsewhere and requires the old client vat to lose its skin through real tile updates.
Require `TD_EFFIGY_CLIENT_PASS`; inspect `effigy-*.png` in the instance directory. These fixtures test
rendering independently of Mojang availability; live skin-service availability is not part of their assertions.
Also run without MineTweaker/ModTweaker, and check ordinary startup without Horizons. Never use an existing save.

`EffigyRevivalServerProbe` (compile with `VatFacingChecks`) and `EffigyRevivalClientProbe` run on
separate disposable server/client JVMs. The server assembles a native vat and places two native essentia
jars below its connectors. The client starts revival without essentia, confirms the original texture
and no particles while starved, then requests eight Victus and eight Sano in the jars. Native vat ticks
consume the essentia and finish revival. Count the actual client particle instances: 160 native bubbles
and two native completion sparkle bursts, scaled by the client's particle setting, with no repeats.
The server verifies drained jars, consumed effigy and revived health. Require `TD_REVIVAL_SERVER_PASS`
and `TD_REVIVAL_CLIENT_PASS` on both forks with and without the addons. Frame screenshots are saved
as `screenshots/revival-bubbles.png` and `screenshots/revival-sparkles.png`.

## Vat tracking and frame controls

`VatFacingChecks` / `VatFacingServerProbe` run against a production dedicated server with Horizons 1.8.24.
Require `TD_VAT_FACING_SERVER_PASS`: scripts and reload undo, validation, all four frame rotations,
latest-frame selection and saved identity, removal, body override/head coexistence, nearest-player tracking,
head limits through a full circle, pitch, speed, range and unchanged contained-entity orientation.
Run CurseForge 0.9.6 and GTNH 0.14.0, both with and without TC4Tweaks 1.5.47 / Salis Arcana 1.1.71.

`VatFacingDemo` is a disposable server-only fixture which constructs three vats, binds the middle effigy
on login, and supplies diamonds/item frames in creative mode. It grants operator permissions and replaces
terrain near the origin, so use only a fresh disposable server. `VatFacingRemoteProbe` connects a separate
production client through Forge's normal connection entry point, sends actual entity-interaction packets
to rotate the diamond frame, teleports the player to check tracking, checks render-time restoration,
and records `screenshots/vat-facing-demo.png`. Require `TD_VAT_FACING_REMOTE_PASS`. The client closes
and stops the test server when complete. This specifically catches missing client update hooks when the
native vat method returns early: the frame's goal changes but the rendered pose otherwise never advances.


## Planar Vortex recipes

Compile `PlanarVortexChecks` and `PlanarVortexServerProbe` against the production jar and SRG Minecraft.
Require `TD_PLANAR_SERVER_PASS` on GTNH 0.14.0 and CurseForge 0.9.6, each with and without
TC4Tweaks 1.5.47 / Salis Arcana 1.1.71. The fixture exercises the transformed native crafting method,
real dropped items through tile ticks, partial stacks, item/entity NBT, wildcard metadata, overlapping
recipes, rejected entity spawns, output stack limits, saved outputs and native wand extraction.
It removes and restores all four original conversions, checks portal/stabilization restrictions,
and repeatedly reloads the actual ZenScript overloads.

`PlanarVortexDemo` builds a disposable creative vortex near the origin and equips the joining operator
with empty and charged wands. The player uses survival mode with damage immunity so Salis Arcana's
creative vis bypass does not invalidate payment assertions. `PlanarVortexRemoteProbe` connects a separate production client, creates dropped inputs
through server commands, sends a native wand-use packet, and verifies replicated input remainders,
retrieved item NBT and a single named creature. Require `TD_PLANAR_REMOTE_PASS`.
These fixtures alter terrain and scripts, grant operator status, and stop their server when finished;
use disposable instances only.

`VatAppearanceChecks` / `VatAppearanceServerProbe` extend vat coverage to global/per-species bobbing,
Y offsets and scale. Compile with `VatFacingChecks`; require `TD_VAT_APPEARANCE_SERVER_PASS`.
Checks cover script overloads, priority independent of definition order, species changes, zero amplitude,
sinusoid extrema/partial ticks/long world clocks, saved and packet NBT, legacy defaults, validation and reload undo.
`VatAppearanceRemoteProbe` uses the same three-vat demo and additional `VatAppearanceChecks.SCRIPT` settings.
Require `TD_VAT_APPEARANCE_REMOTE_PASS`: server settings must reach a separate client, the native bob must
be replaced, and OpenGL scaling/offset matrices must restore on both normal return and a thrown renderer error.
Physical entity position and hitbox must remain unchanged. The usual facing/frame assertions also run.

`PlanarVortexCompletionChecks` adds instant item release, protected output merging and save/load,
free/paid wand batches for both output types, native crafting discounts, insufficient-vis atomicity,
spawn cancellation refunds, queue save/reload snapshots, stabilization and completion validation.
The early item-merge mixin must also load without Horizons. Remote tests additionally verify instant
item synchronization, an empty wand being refused, and a charged wand releasing one pig with its
vis debit synchronized back to the client. The feedback checks verify server-calculated costs with
wand-cap modifiers, per-aspect affordability, no vis spent by previews, native queue priority,
look-away/held-item guards, exact decimal formatting, missing-only pulsing, and overlay removal after
completion. Remote clients capture `vortex-cost-missing.png` and `vortex-cost-ready.png`, check the
native failure sound event, and reject routine failure chat. Keep the client master sound volume above
zero for that event check.

`VortexOptionalServerProbe` runs without Horizons or either scripting mod and verifies ordinary item merging with the early output-protection mixin installed. Require `TD_VORTEX_OPTIONAL_SERVER_PASS`.

`PlanarVortexAnimationChecks` verifies the windup and release beat, repeated input/click suppression,
exactly-once output and payment, disconnected/missing-wand cancellation, stabilization loss, and
save/reload interruption without losing the queued recipe. It also checks that rays reach zero before
expansion begins. Suction checks exercise real item physics, pickup/merge protection, neighboring
vortex ownership, and cancellation restoring visibility and gravity. The remote client checks the
same flight and absorption from synchronized input data. Compile it alongside the other Planar Vortex server fixtures. The updated remote
probe captures `vortex-animation-contract.png`, `vortex-animation-rays.png`,
`vortex-animation-clear.png`, and `vortex-animation-release.png` from actual server-driven animation
packets. A delegating renderer verifies that the native renderer actually ran at each captured phase.
The test camera pans gently off-axis to avoid the native renderer's fixed-axis visibility issue;
the remote fixture uses a stationary baby zombie to keep the HUD raycast unobstructed.
Run with `-Dtd.vortex.rays=false` and the matching client config to check the rays-disabled path.
A world sound listener checks opening at the start, closing once at tick 22, cancellation before
expansion, and removal of the old crafting sounds for custom recipes, native item retrieval and
native golem conversion. The remote probe verifies both sound registrations and received playback
events. The mono Vorbis opening clip lasts 1.1 seconds, with a baked fade from 0.7 to 1.1 seconds;
the closing clip plays in full (1.74125 seconds).
Use fresh disposable test
worlds; an interrupted previous fixture can leave old queues at its fixed coordinates.


`OsmoticChecks` / `OsmoticServerProbe` verify actual MineTweaker scripts against original Thaumic
Tinkerer 2.5-164, GTNH 2.12.33 and GTNH 2.13.6, each with CurseForge ModTweaker 0.9.6 and GTNH 0.14.0.
GTNH 2.13.1 removed `PacketTile`: its enchanter packets carry no position and act on the open container,
so 2.13.x covers the second packet layout. The log names the detected layout.
Compile the fixtures against the original Tinkerer jar and the obfuscated runtime classpath; register
the synthetic enchantments/research in post-init before loading scripts. Require
`TD_OSMOTIC_SERVER_PASS`. Coverage includes native level scaling, exact overrides, research checks,
normal and late-registered incompatibilities, invalid definitions, removed/malformed selections,
real pillar/vis crafting, running-job save/reload snapshots, free recipes, and registry undo.
Wand checks exercise full discounted affordability, exact payment below one whole vis, normal
pickup/reinsertion, shift-click, hotbar swaps, dropping and direct inventory removal/replacement.
A world sound listener counts cancellation sounds. Checks also cover removal/replacement of the
target item, no refund, preserved retry selections across save/load, and closing the GUI without
cancelling a running job.

`OsmoticDemo` hosts a separate server fixture; `OsmoticRemoteProbe` connects using
`-Dtd.osmotic.port=<port>`. Require `TD_OSMOTIC_REMOTE_PASS`. It exercises the stock GUI's first
and second pages, real selection/start packets, malformed and research-locked selections, recipe
removal while the GUI remains open, native crafting completion and synchronized wand payment.
It also empties/refills the inserted wand to check Start availability, the missing-vis tooltip,
and rejection of a direct unaffordable start packet. It builds packets with whichever constructor the
installed Tinkerer has.
Screenshots: `osmotic-page-1.png`, `osmotic-page-2.png`, and `osmotic-selected.png`.
Use fresh disposable worlds. The remote fixture counts server player-tick events to open the GUI;
matching an exact `ticksExisted` value can miss the event on these runtimes.

### Planar Vortex book pages

Compile `PlanarVortexPageChecks` with the other server probes. It checks both ZenScript overloads,
all four builtin conversions, live completion/cost changes, real item-output references, creature
icons and NBT, attaching the same recipe to multiple research entries, removal, redefinition,
three reloads, `clearPages` ordering, validation and restoration of the original page arrays.

Compile `PlanarVortexPageClientChecks` alongside `PlanarVortexRemoteProbe`. The demo script builds
eight pages in `planarRift`, covering item outputs, creature models, automatic and paid completion,
and native conversions. A separate draw checks explicit item-icon overrides. After crafting checks the remote probe
opens the stock Thaumonomicon GUI, turns through four spreads with its native mouse handler,
captures `vortex-pages-{0,2,4,6}.png`, and verifies tooltips and GL state/stack restoration.
Creature checks cover pig, baby zombie, wisp and void golem previews, appearance NBT, model reuse,
absence from the world, and restoration of lightmap, camera and billboard state. A framebuffer
comparison checks dirt against vanilla inventory lighting with normal rescaling initially off,
then repeats the comparison after each creature preview.

### Mystical Construct pages

Compile `ConstructPageChecks` and `ConstructPageServerProbe` into a disposable server probe.
Install `construct-pages.zs` in its scripts folder. It verifies the three portal demos, all API
arities, dimension/order validation, empty cells, NBT and wildcard metadata, optional activation
and costs, rejection without mutation, reload stability, null page arrays, both `clearPages`
orders, research removal/replacement and preservation of unrelated pages during undo.

Compile `ConstructPageChecks` and `ConstructPageClientProbe` into a separate client probe.
Launch the server with `-Dtd.construct.network=true`, and the client with
`-Dtd.construct.server=127.0.0.1:PORT` and username `Developer` (give that user operator rights
in the disposable server so the probe can stop it). The client verifies synchronized pages and
automatic unlock, opens the stock book, checks native page navigation, activation/cost tooltips,
wildcard resolution, GL state and stack restoration. A framebuffer check verifies water and lava
remain visible with model culling enabled and restore that state afterward. Captures `construct-pages-{0,1,2}.png`
cover both frames, the water/flower pool, and a 16-layer structure alongside liquid cells and
six displayed vis costs. Use GTNH and CurseForge ModTweaker, with/without TC4Tweaks/Salis Arcana;
also run a pair without Thaumic Horizons to verify this feature's independent loading.

### Cycling recipe pages

Compile `CyclingPageChecks` with `CyclingPageServerProbe` for a disposable dedicated server, or with
`CyclingPageClientProbe` for a client. Install `cycling-pages.zs` as `scripts/cycling-pages.zs` (exact
filename: the probe removes and restores it). Probes rewrite `scripts/zz-cycling-validation.zs`, reload
scripts repeatedly and stop their instance. The Forge universal jar references Minecraft classes by
obfuscated names, so these probes avoid Forge helpers that return Minecraft types.

Require `TD_CYCLING_SERVER_PASS` / `TD_CYCLING_CLIENT_PASS`, no matching failure and no mixin injection
errors. Intentional validation errors and warnings are captured through MineTweaker's logger and asserted.
Cover GTNH CraftTweaker 3.4.8 + ModTweaker 0.14.0 and CurseForge MineTweaker 3.1.0 + ModTweaker2 0.9.6,
each with and without TC4Tweaks and Salis Arcana (1.1.71-GTNH for GTNH, v2.10.0 for CurseForge).
Salis adds an order-independent Primal Charm recipe the book cannot draw; with Salis the probe requires
the corresponding skip warning instead of a silent fixture.

The server suite compares every page with an independent recipe-selection oracle and covers all four page
types and native array classes, listed-output order, wildcards, exact NBT, duplicates, unmatched outputs,
undrawable recipes, invalid calls without mutation, page calls before their recipes (GTNH CraftTweaker
adds crafting recipes after scripts finish), later removals, retained page order, reload stability, exact
undo, null page arrays, `clearPages`, `refreshResearchRecipe`, moves, removal, replacement research and
removing the demo. Recipe links use a constructed player with injected research: exact-NBT preference,
native priority, locked research and fallbacks for every page type.

The client probe runs that suite on its integrated server, or joins `-Dtd.cycling.server=127.0.0.1:PORT`
with an empty scripts directory while the server runs with `-Dtd.cycling.network=true`. Use username
`Developer` with operator rights so the client can stop the server. It checks real-player links, then
draws recording recipe subclasses on facing pages of different lengths for every page type and verifies
each page shows its own index while the shared counter is preserved. Screenshots `cycling-rings-0.png`,
`cycling-rings-3.png`, `cycling-spread-4.png` and `cycling-charms-1.png` show the demo; native timing
must still advance about once per second.

For manual inspection, install only `cycling-pages.zs`. The dev copy is
`run/client/scripts/thaumicdabblery_cycling_demo.zs`; keep both identical. Open **Cycling Demo**.

### Custom warp events

Compile `WarpEventChecks` and `WarpEventServerProbe` into a disposable server probe and install
`warp-events.zs`. Standalone startup checks real script compilation, unique names, invalid
arguments without aborting later definitions, repeated reload/removal, inclusive ranges,
configuration, selection probability and preservation of RNG when no custom event can run.

For gameplay checks, start that server with `-Dtd.warp.network=true`. Install
`WarpEventClientProbe` in the client and launch with `-Dtd.warp.server=127.0.0.1:PORT`, username
`Developer`. Leave Developer **without operator permissions** and enable ordinary survival mode.
The server runs the checks after login and shuts itself down afterward. The client checks that
explicit tellraw arrives, routine effect/sound/research feedback stays silent, and the server
completes its runtime assertions. A second player with a recording connection verifies that
`@w` leaves bystanders unaffected and that operator feedback is suppressed too.

Runtime checks execute real effect, sound, teleport, summon and research commands; verify
command-block permissions, failure logging/continuation and recursive-trigger rejection; and
exercise transformed native warp code, gear contributions, total warp above the severity cap,
activity/probability gates, normal tick cadence, Warp Ward, disabled warp, counter decay and
Bath Salts/Eldritch progression. Tests also cover the force command's permissions, argument
completion, bypass behavior and preservation of warp values. Addon runs verify Salis Arcana's
creative-mode suppression. Run GTNH/CurseForge ModTweaker with and without TC4Tweaks/Salis Arcana.
Expected error logs deliberately test invalid definitions, unknown commands, permission denial,
recursive triggers and unknown entity IDs. These probes modify scripts/worlds and are only for
disposable instances.

Warp message checks exercise both registration arities, empty/null messages and reloads. The
connected client asserts exactly one dark-purple italic message for a multi-command event,
while the bystander receives none and omitted messages remain silent. Vortex page checks use
the wand marker's hover area on the right side of the diagram.

## Witchery rite requirements

Compile `WitcheryRitesChecks.java` and `WitcheryRitesServerProbe.java` against the SRG-first production
classpath plus Witchery 0.24.1. Put `witchery-rites.zs` in the disposable server's scripts directory.
The server probe snapshots the original rite registry before scripts run, checks the edited fixture,
rewrites a temporary script for validation and undo tests, executes native rituals and stops the server.
Require `TD_RITES_SERVER_PASS` with no `TD_RITES_SERVER_FAILED`.

For a remote test, start that server with `-Dtd.rites.network=true` and compile/install
`WitcheryRitesClientProbe.java` in a separate client with Witchery. Start the client as `Developer` with
`-Dtd.rites.server=127.0.0.1:PORT` and an empty local scripts directory. Require
`TD_RITES_NETWORK_PASS` and `TD_RITES_CLIENT_PASS`, with no corresponding failures. The client opens
the native Circle Magic book, verifies its edited page data, saves `screenshots/witchery-rites.png`,
and exits. The server stops shortly afterward. These are destructive probes for disposable instances.

Coverage includes stable identities/IDs for every native rite; exact undo of original sacrifices,
circles and traits; repeated reloads; last setter wins; invalid inputs; disabled integration; nested
requirements and unknown subclasses; optional versus mandatory offerings; repeated living sacrifice
definitions; initial power timing; all native ring sizes and chalk types; native matching of time,
weather, dimension and offerings; missing altar power/living sacrifices; optional item consumption;
unchanged native output; removing power and mob requirements; and actual heart-glyph activation
through Witchery's chalk scanner. Native tile steps are ticked directly to avoid waiting for animations.
A controlled `IPowerSource` tests the native power debit path; this does not test altar generation or upkeep.
The remote test repeats execution with a connected player and checks server-to-client script synchronization.

Both ModTweaker forks are tested with Witchery 0.24.1 and CraftTweaker 3.4.8. WitcheryExtras is not installed
in this matrix. Separate startup regressions without Witchery confirm the optional integration stays dormant.

## Witches' Oven recipes

Compile `WitcheryOvenChecks.java` with `WitcheryOvenServerProbe.java` against the SRG-first production
classpath plus Witchery 0.24.1. Install `witchery-oven.zs` in a disposable server's scripts directory.
Require `TD_OVEN_SERVER_PASS` and no corresponding failure. Run both ModTweaker forks, optionally
with TC4Tweaks and Salis Arcana. Validation errors in the temporary script are intentional.

For remote tests, start the server with `-Dtd.oven.network=true`. Compile/install
`WitcheryOvenClientProbe.java` in a separate client with NEI and Witchery, no local scripts, username
`Developer`, and `-Dtd.oven.server=127.0.0.1:PORT`. Require `TD_OVEN_NETWORK_PASS` and
`TD_OVEN_CLIENT_PASS`, with no corresponding failures. The client opens the native oven NEI category,
writes `screenshots/witchery-oven.png`, and exits; the server then stops.

Checks cover script validation and undo, defaults, ore/wildcard/tagged inputs, priority, blocked
fallback, native furnace preservation, exact stack limits, required/optional/zero-cost jars,
guaranteed/zero/probabilistic byproducts, native fuel and cook timing, funnel speed and chance,
no RNG during readiness checks, automation slot permissions, reload/input-change progress reset,
shift-click routing, client script sync, NEI filtering/search/counts/tooltips, and GUI rendering.
Tile updates are advanced directly; automation checks exercise sided-inventory permissions rather
than a complete hopper setup. A controlled random seed tests the ordinary side-funnel bonus;
filtered-funnel arithmetic is delegated to Witchery and not separately simulated.

## Witches' Cauldron recipes

Compile `WitcheryCauldronChecks.java` with `WitcheryCauldronServerProbe.java` against the SRG-first
production classpath and Witchery 0.24.1. Install `witchery-cauldron.zs` in a disposable server.
The probe snapshots native brewing actions before scripts, then tests validation, edits, undo and
real cauldron execution. Require `TD_CAULDRON_SERVER_PASS` with no corresponding failure.
Invalid-definition errors are intentional. The probe rewrites scripts and clears test-world items.

For remote testing, start that server with `-Dtd.cauldron.network=true`. Compile/install
`WitcheryCauldronClientProbe.java` in a separate client with Witchery and NEI, no local scripts,
username `Developer`, and `-Dtd.cauldron.server=127.0.0.1:PORT`. Require
`TD_CAULDRON_NETWORK_PASS` and `TD_CAULDRON_CLIENT_PASS`. The client saves
`screenshots/witchery-cauldron.png` and exits; the server stops shortly afterward.

Coverage includes native action identities, individual native alternative removal/output/power edits,
shared-trigger cost isolation, optional power, new neutral ingredients, trigger conflicts, invalid
counts/NBT/wildcards/duplicates, output NBT, temporary-action cleanup and full undo, disabled integration,
native boiling/full-water gates, actual dropped-item collision, per-recipe power and the native 1.4
multiplier, insufficient altar power, the native small white circle and its discount, container returns,
trigger-only crafting, native bulk-stack consumption, one-time output and water drain, serialized
pending crafts completing after definitions are removed, normal potion costs, native fallback,
custom priority, client synchronization, NEI lookup/filter/count/order/tooltip data and rendering.

A controlled `IPowerSource` supplies altar power. The native cauldron update method performs real
heating, timing, debit, completion and drain logic, but ticks are advanced directly rather than waiting
in real time. Save/load is exercised through tile NBT serialization, not a complete JVM restart.
Infernal/medium-circle combinations and random misfortune outcomes are delegated to Witchery and
not separately asserted. Run both ModTweaker forks; also check startup without Witchery.

## Witches' Kettle recipes

Compile `WitcheryKettleChecks.java` and `WitcheryKettleServerProbe.java` against the SRG-first
production classpath and Witchery 0.24.1. Install `witchery-kettle.zs` in a disposable server.
Require `TD_KETTLE_SERVER_PASS` without a matching failure. The probe rewrites scripts, reloads
MineTweaker and replaces a test kettle; do not install it in a real world.

For a remote pair, start the server with `-Dtd.kettle.network=true`. Compile/install
`WitcheryKettleClientProbe.java` in a client with Witchery and NEI, no local scripts, username
`Developer` and `-Dtd.kettle.server=127.0.0.1:PORT`. Require `TD_KETTLE_NETWORK_PASS` and
`TD_KETTLE_CLIENT_PASS`. Screenshots are `witchery-kettle-nei.png` and `witchery-kettle-book.png`
in the client's screenshots directory. Both processes stop after the checks.

Coverage includes optional power, all setters, stable native alternatives, exact native identity/order
restoration, repeated reload, disabled integration, unsupported input/count/NBT/wildcard/bottle rejection,
output/bonus/color/familiar validation, custom precedence, six-slot multiplicity, whole dropped-stack
handling, water/fire/invalid ingredient gates, partial and insufficient power, one-time debit, output
quantity/NBT, bottle consumption, and actual manual/automated collection. Shared-output recipes retain
separate familiar/bonus rules. A matching native active-familiar flag permits collection; a missing
familiar and automated extraction do not. Serialized completed batches remain collectable with their
bonus after their scripts are removed; old NBT falls back to native rules. The final-item collection
check exercises the bonus after native kettle reset. Dimension zero means Overworld, clearing the
restriction permits Nether, and RGB black remains a valid partial brew.

Remote clients verify server synchronization, native-book visibility and requirements, all NEI output
alternatives, ingredient usages including unchanged native recipes, tooltips and actual rendering.
Use both ModTweaker forks and check startup without Witchery.

The runtime probe advances real native tile ticks with a controlled `IPowerSource`, rather than
constructing an altar or waiting in real time. Save/load reconstructs tile NBT without restarting the
JVM. A fake player suppresses network inventory packets for manual collection; its familiar state is
set through Witchery's native persisted flags. The bonus test seeds one successful native hat roll;
all clothing combinations and the second random bonus roll are not separately exercised.

## Witches' Distillery recipes

Compile `WitcheryDistilleryChecks.java` and `WitcheryDistilleryServerProbe.java` against the
SRG-first production classpath and Witchery 0.24.1. Install `witchery-distillery.zs` in a
fresh disposable server. Require `TD_DISTILLERY_SERVER_PASS` without a matching failure.
The probe rewrites/reloads scripts and replaces a test distillery; do not use a real world.

For a remote pair, start the server with `-Dtd.distillery.network=true`. Install the separately
compiled `WitcheryDistilleryClientProbe.java` in a Witchery/NEI client, username `Developer`,
with empty local scripts and `-Dtd.distillery.server=127.0.0.1:PORT`. Require
`TD_DISTILLERY_NETWORK_PASS` and `TD_DISTILLERY_CLIENT_PASS`. Screenshots are
`witchery-distillery-nei.png` and `witchery-distillery-book.png`. Both processes exit afterward.

Coverage includes nine native recipes and identity/order restoration, native ID edits/removal,
optional jars, one/two inputs and duplicates, four counted/NBT outputs, input/output/jar validation,
reload/disabled integration, exact metadata, swapped inputs, real native 800-tick processing and
0.6-per-working-tick power debit, insufficient/wrong jars, blocked/full/differently tagged outputs,
atomic output placement and ingredient/jar consumption, power interruption, saved progress,
unchanged reload versus changed/removed recipes, custom precedence without cheaper fallback,
registered-input/jar shift-click, output insertion rejection and actual native recipe completion.
Clients test synchronized definitions, every output and ingredient lookup including secondary
outputs, jar usage filtering, tooltip costs/time, native book quantities and rendering.

Tests use a controlled `IPowerSource` and directly advance native tile ticks. Save/load reconstructs
tile NBT rather than restarting the JVM. Inventory shift-click uses a fake player's real container;
external hopper/pipe mods are not simulated. Test both ModTweaker forks, addon fixtures and startup
without Witchery. Intentional invalid-script errors are expected.


## Witchery Spinning Wheel and Brazier

Compile `WitcherySpinningBrazierChecks` and `WitcherySpinningBrazierServerProbe` as a disposable
probe against SRG Minecraft, the reobfuscated production jar, Forge and Witchery 0.24.1. Install
`witchery-spinning-brazier.zs` in the disposable server's scripts directory. Require
`TD_SPINNING_BRAZIER_SERVER_PASS` on CurseForge and GTNH ModTweaker, each with and without
TC4Tweaks/Salis Arcana. The probe rewrites scripts and places blocks, so never use a real save.

Registry checks exercise built-in IDs, independent copies, setters, removals, atomic invalid actions,
undo, disabled integration and exact native identity/order restoration. Spinning checks use the actual
native tile loop, a controlled altar-power source, input counts, unordered/duplicate modifiers, output
capacity/NBT, deferred consumption, power pauses, reload/save progress, priority, shift-click and native
recipes. Brazier checks use ignition and the native tile loop for fractional/zero power, delayed summons,
entity NBT and collision checks, copied auras, crop-draining/healing wilting, edited native spectre summons,
extinguishing, recipe changes, removal, optional NBT and progress beyond the native short-integer limit.

For separate-process multiplayer, launch that server probe with `-Dtd.spinningbrazier.network=true`
and a production client containing `WitcherySpinningBrazierClientProbe` with
`-Dtd.spinningbrazier.server=127.0.0.1:PORT`. Use the Developer test profile and no client scripts.
Require `TD_SPINNING_BRAZIER_NETWORK_PASS` and `TD_SPINNING_BRAZIER_CLIENT_PASS`. Client assertions
check synchronized recipe IDs/data, every NEI ingredient usage, counted/NBT outputs, ingredient/result
separation, tooltip timing/power, and native book pages. Review screenshots
`witchery-spinning-nei.png` and `witchery-brazier-book.png`. Repeat without Thaumic Horizons to catch
accidental dependencies, and verify startup without Witchery using the unrelated warp-event probe.
