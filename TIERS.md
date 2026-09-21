# The ladder

> **Generated from `crafting/Tiers.java`.** Do not edit by hand — regenerate with
> `python tools/roster.py`. The roster lives in code so it cannot drift away from the
> recipes, and `TierTest` fails the build if anything is unplaced or if a rung needs
> something from a later one.

7 rungs. The ordinal is a real gate: **nothing on a rung may need an ingredient from
a rung above it**, and the build refuses it if one does.

## Why ore comes before survival

The design document talks in the order a castaway experiences panic: air first, then
rock. The roster was written that way and the guard threw it out on the first run, with
six inversions — and it was right. **A habitat is made of metal.** The hull plate, the
bulkhead door, the gas pipe and the airlock are all downstream of the crusher. You do
not survive and then mine; you mine in a suit and then build somewhere to take it off.

The chemistry machines split off for the same reason. The retort, the Mond refiner and
the fluidized bed are all *vessels*, and a vessel is plate and rod — so they sit above
the forge rather than beside the crusher, even though what they do is ore processing.

## Salvage

*What you woke up with, and what the rock gives up to bare hands.*

14 things.

- `asteroid_rock` · `regolith` · `tholin_clump`
- `water_ice` · `chlorate_ore` · `chlorate_powder`
- `hematite_ore` · `ilmenite_ore` · `metal_rich_ore`
- `pry_bar` · `eva_suit` · `hammer_stone`
- `mineral_salts` · `furnace`

## Ore

*Crushing and sorting: freeing the mineral, then separating it from the waste.*

7 things.

- `ore_crusher` · `crushed_ore` · `crushed_ilmenite`
- `magnetic_separator` · `iron_nickel_grains` · `tailings`
- `iron_ingot`

## Metal

*Forging, and the plate everything after this is built out of.*

24 things.

- `cold_forge` · `metal_billet` · `tool_head`
- `iron_rod` · `hull_plate` · `packed_tailings`
- `improvised_pickaxe` · `meteoric_pickaxe` · `meteoric_axe`
- `meteoric_shovel` · `wrench` · `grab_rail`
- `magnetic_boots` · `seismic_probe` · `striker`
- `glow_stick` · `crafting_table` · `torch`
- `unlit_torch` · `sealant_patch` · `latch_set`
- `calibrated_valve` · `insulation_weave` · `salvaged_circuit`

## Chemistry

*Retort, Mond process, fluidized bed: metal without a furnace.*

8 things.

- `solar_retort` · `baked_silicate` · `winnowing_table`
- `carbonyl_refiner` · `pure_nickel` · `fluidized_bed`
- `iron_powder` · `titania`

## Habitat

*Sealing a volume and keeping what is in it breathable.*

19 things.

- `insulated_hull_plate` · `bulkhead_door` · `cargo_crate`
- `oxygen_candle` · `oxygen_tank` · `oxygen_tank_empty`
- `gas_analyzer` · `gas_pipe` · `gas_port`
- `gas_pump` · `gas_tank` · `gas_valve`
- `purge_valve` · `scrubber` · `lithium_hydroxide_cartridge`
- `dehumidifier` · `pre_breathe_station` · `alarm`
- `airlock_controller`

## Power

*Making electricity, moving it, and not setting fire to the run.*

23 things.

- `solar_array` · `power_cell` · `combustion_generator`
- `fuel_cell` · `sludge` · `wire_coil`
- `wire_cutters` · `power_fuse` · `power_breaker`
- `diagnostic_goggles` · `circuit_plate` · `signal_switch`
- `signal_button` · `presence_sensor` · `vacuum_sensor`
- `oxygen_sensor` · `frost_sensor` · `gate_and`
- `gate_or` · `gate_xor` · `gate_nand`
- `gate_nor` · `gate_not`

## Medical

*Microbiology: culture it, identify it, treat the thing you found.*

6 things.

- `petri_dish` · `incubator` · `microscope`
- `synthesiser` · `dose` · `decon_station`
