# Roundshift — rounds and stats

Roundshift 0.7.6 · 201 round items · generated from the mod's data by `tools/make_rounds_doc.py`.

**How to read the numbers**
- Every number is **relative to the base round of the same caliber** (TaCZ damage comes from the gun, so a variant changes the base value, it does not set it). `×1.25` = 25% more, `+1` = one more, `fixed` = always that value.
- **Armor pen.** adds to (or multiplies) the share of armor the round ignores. `+30%p` = 30 percentage points more ignored.
- **Pierce**: how many extra mobs the round can go through.
- **Beta numbers.** Balance is not final and will change before 1.0.0.
- Hold **R** to open the wheel. Page 1 = the caliber's rounds, the **Special** slot opens page 2.
- **Bosses** (`c:bosses`) are not immune: they take effects scaled down (config `boss_effect_scale`, default 0.4: shorter durations, smaller bonuses, smaller max-health damage). Full immunity only for pairs listed in `boss_immune` (default: Wither and Wither Skeleton ↔ Venom).
- Rounds for a caliber that no installed gun pack uses are hidden.

## Page 1 — standard rounds

| Round | Pick it for | Calibers |
|---|---|---|
| **Hollow Point** | Soft targets. A little more damage, a small flinch, but armor hurts it and it never pierces. | 9mm, .45 ACP, 10mm Auto, 7.62x25mm Tokarev, .22 Winchester Magnum, .357 Magnum, .50 AE, .500 Magnum, 5.7x28mm, 4.6mm, Etched Quartz, 5.56x45mm, 5.45x39mm, 5.8mm DBP87, .300BLK, 7.62x39mm, 9x39mm, 6.8×51mm Fury, 6.5 Creedmoor, .308 Winchester, 7.62x54mm, 8mm Mauser, .30-06 Springfield, .45-70 |
| **AP** | Armored targets and lines of mobs. Ignores a big part of armor and pierces. | 9mm, .45 ACP, 10mm Auto, 7.62x25mm Tokarev, .357 Magnum, .50 AE, .500 Magnum, Etched Quartz, 5.56x45mm, 5.45x39mm, 5.8mm DBP87, 9x39mm, Hard Core Quartz, .338 Lapua, .416 Barrett, .50 BMG |
| **API** | AP and incendiary in one round, each a bit weaker than on its own. | .300BLK, 7.62x39mm, 6.8×51mm Fury, 6.5 Creedmoor, .308 Winchester, 7.62x54mm, 8mm Mauser, .30-06 Springfield, .45-70, .338 Lapua, .416 Barrett, .50 BMG |
| **Fragmenting** | Packs. Fragments spray out behind the mob you hit. | 9mm, .45 ACP, 10mm Auto, 7.62x25mm Tokarev, .22 Winchester Magnum, .357 Magnum, 5.7x28mm, 4.6mm, Etched Quartz, 5.45x39mm, .300BLK, 7.62x54mm, 8mm Mauser |
| **+P** | Raw damage. Hits much harder and flies faster, but it is loud. | 9mm, .45 ACP, 10mm Auto, 7.62x25mm Tokarev, .357 Magnum, .50 AE, .500 Magnum, Etched Quartz, 5.56x45mm, 5.8mm DBP87, 7.62x39mm, 6.8×51mm Fury, 6.5 Creedmoor, 7.62x54mm, .30-06 Springfield, Fluix Battery |
| **Match** | Headshots. Tighter spread, faster round, bigger headshot bonus. | 5.8mm DBP87, .300BLK, 9x39mm, 6.8×51mm Fury, 6.5 Creedmoor, .308 Winchester, 8mm Mauser, .30-06 Springfield, .338 Lapua, .416 Barrett |
| **Hard Cast** | Stopping power. Shoves mobs back hard, even knockback-resistant ones. | 10mm Auto, .357 Magnum, .50 AE, .500 Magnum, .45-70, 12 Gauge, Cluster Quartz |
| **Lightweight** | Control. Half the recoil for a little less damage. | 4.6mm |
| **Penetrator** | Lines of mobs. Pierces three more targets with no damage loss. | 4.6mm, 9x39mm |
| **Depleted Uranium** | Armored mobs in a line. Ignores almost all armor and goes through several mobs, but each hit is weak. | .308 Winchester, 7.62x54mm, .338 Lapua, .416 Barrett, .50 BMG |
| **Stacking** | Bursting one target. Each quick follow-up hit deals more. | 5.7x28mm |
| **Swift** | Moving fights. A kill gives you a short burst of speed. | 7.62x25mm Tokarev, 5.7x28mm |
| **Duplex** | Crowds at short to mid range. Two projectiles per shot with a little spread. | 5.56x45mm, 5.45x39mm, 5.8mm DBP87, 7.62x39mm, 7.62x54mm, Hard Core Quartz |
| **Smart** | Easy headshots at range. The round bends toward the nearest mob's head. | 6.8×51mm Fury, 6.5 Creedmoor, .308 Winchester, .30-06 Springfield, .50 BMG |
| **Incendiary** | Damage over time. Sets mobs on fire (grenades: a fire burst, 40mm also burning ground). | Etched Quartz, 5.56x45mm, Hard Core Quartz, 12 Gauge, Cluster Quartz, 40mm, Fluix Infused |
| **Snake Shot** | Close range with a revolver. Turns the round into a small shotgun blast. | .357 Magnum, .500 Magnum |
| **Slug** | Range with a shotgun. One heavy, accurate projectile. | 12 Gauge, Cluster Quartz |
| **Flechette** | Armored targets with a shotgun. Darts that ignore armor and pierce. | 12 Gauge, Cluster Quartz |
| **HE** | Big area damage. Stronger direct hit and blast than the base grenade. | 40mm |
| **Multipurpose** | Everything at once (Raufoss style): pierce, fire and a small blast. Expensive. | .50 BMG |
| **Explosive** | A small explosion where it hits. Smaller than a grenade. | .500 Magnum, 12 Gauge, Cluster Quartz |
| **Tear Gas** | Crowd control. A gas cloud that slows, blinds and weakens (players too). | 40mm, Fluix Infused |
| **Smoke** | Breaking line of sight. A large smoke cloud. | 40mm, Fluix Infused |
| **Decoy** | Pulling mobs away. A beeping stick that hostile mobs walk to. | 40mm |
| **Illumination** | Lighting the night. Fire it up: it bursts in the air and lights a wide area. | 40mm |
| **Airburst** | Mobs behind cover. Explodes when it passes close to a mob. | 40mm |
| **Overload** | Top-tier damage. Huge damage, pierce and speed, with massive recoil. | .50 AE, 6.8×51mm Fury, .308 Winchester, .45-70, .50 BMG |

### Stats

| Round | Damage | Armor pen. | Pierce | Handling | Special effect |
|---|---|---|---|---|---|
| **Hollow Point** | ×1.1 | ×0.5 | none | knockback +0.25 | — |
| **AP** | ×1.08 | +30%p | +1 (.338 Lapua, .416 Barrett, .50 BMG: +2), −30% per mob pierced | — | — |
| **API** | ×1.04 | +22%p | +1 (.338 Lapua, .416 Barrett, .50 BMG: +2), −30% per mob pierced | — | sets on fire 4s |
| **Fragmenting** | ×0.9 | — | none | — | 7 fragments in a 35° cone behind the target, 4 blocks, each ×0.5 of the hit (blocked by walls) |
| **+P** | ×1.25 | — | — | velocity ×1.1<br>loud (counts as an explosion for Mob Senses) | — |
| **Match** | ×1 | +15%p | — | headshot ×1.5<br>spread ×0.6<br>ADS spread ×0.5<br>velocity ×1.1 | — |
| **Hard Cast** | ×1.05 | — | +1 | knockback +1.5 | push 0.9 (also knockback-resistant mobs); bosses ×0.5, at most once per 1s |
| **Lightweight** | ×0.9 | — | — | recoil ×0.5 | — |
| **Penetrator** | ×0.85 | — | +3, no loss when piercing | — | — |
| **Depleted Uranium** | ×0.7 | +45%p | +3, no loss when piercing | — | — |
| **Stacking** | ×0.95 | — | — | — | +10% per hit on the same mob within 1s, up to +50% (shown over its head) |
| **Swift** | ×1 | — | — | — | kill → Speed II for 2s |
| **Duplex** | ×1.2 | — | — | spread +0.8<br>ADS spread +0.6 | 2 projectiles, each ×0.6 (total ×1.2); worse at long range |
| **Smart** | ×0.9 | — | — | headshot ×0.85 | locks the nearest mob in a 10° cone within 64 blocks (not behind walls), turns up to 3° per tick toward its head |
| **Incendiary** | ×0.9 (40mm: ×1) | — | — | — | sets on fire 6s; 40mm, Fluix Infused: fire burst, radius 4; 40mm also leaves burning ground, radius 4, 8s: 2 + 1% max health per second (up to 20) to mobs inside; does not stack, does not hurt players, places no fire blocks |
| **Snake Shot** | ×1.2 | — | — | spread ×3<br>ADS spread ×6 | 6 pellets (total ×1.2) |
| **Slug** | ×1.15 | — | — | spread ×0.3<br>ADS spread ×0.2 | 1 projectile |
| **Flechette** | ×0.8 | +30%p | +1 | — | — |
| **HE** | ×1.3 | — | — | — | blast ×1.5, radius ×1.2 |
| **Multipurpose** | ×1.1 | +30%p | +1, −30% per mob pierced | — | sets on fire 4s; blast 15 (fixed), radius 2 (fixed) |
| **Explosive** | ×1 (12 Gauge, Cluster Quartz: ×0.15) | — | — | — | blast 12 (fixed), radius 2 (fixed); 12 Gauge, Cluster Quartz: one projectile, hit ×0.15, blast 35 (fixed), radius 2 (fixed) |
| **Tear Gas** | 1 (fixed) | — | — | — | gas cloud radius 4.5, 12s: Slowness II, Blindness, Weakness (3s each pulse); affects players too |
| **Smoke** | 1 (fixed) | — | — | — | smoke radius 6, 20s; Blindness inside |
| **Decoy** | 1 (fixed) | — | — | — | beeping stick for 30s; hostile mobs within 48 blocks walk to it; no explosion |
| **Illumination** | 1 (fixed) | — | — | — | bursts in the air after 15 blocks (or at the top of its arc); lights a 15-block radius for 30s; no explosion |
| **Airburst** | ×0.9 | — | — | — | blast ×1, radius ×1.2; proximity fuse 3 blocks (checks its whole path each tick), safe for the first 4 blocks |
| **Overload** | ×1.6 | +20%p | +2, −15% per mob pierced | velocity ×1.3<br>recoil ×2<br>loud (counts as an explosion for Mob Senses) | gold border |

## Page 2 — special rounds (lilac border)

| Round | Pick it for | Damage | Special effect | Calibers |
|---|---|---|---|---|
| **Bleeding** | Long fights. Bleeding stacks with each hit and bursts at the top stack. | ×0.9 | Bleeding 8s; each hit adds a stack (timer resets); 0.8 damage/s per stack; at stack 5 it bursts: 10 + 3% max health (up to 70), and 30% of that to enemies within 2.5 blocks | 9mm, .45 ACP, 10mm Auto, 7.62x25mm Tokarev, .22 Winchester Magnum, .357 Magnum, .500 Magnum, 5.56x45mm, 5.45x39mm, .300BLK, 7.62x39mm, 9x39mm, 6.5 Creedmoor, .308 Winchester, 7.62x54mm, .45-70 |
| **Venom** | Undead and tough mobs. Strong poison damage that also works on undead. | ×0.9 | Venom 8s: 1.5 + 1.5% max health per second (up to 30), direct damage (works on undead) | 9mm, .22 Winchester Magnum, 5.56x45mm, .300BLK, 7.62x39mm, 9x39mm, .308 Winchester, 8mm Mauser, 12 Gauge |
| **Exposing** | Team or follow-up damage. The target takes more damage from everything. | ×0.9 | Exposed 20s: takes +30% damage from everything | .45 ACP, 5.56x45mm, 7.62x39mm, 6.5 Creedmoor, .308 Winchester, 7.62x54mm, .30-06 Springfield, .338 Lapua, .50 BMG |
| **Slowing** | Kiting. Slows movement and attack speed. | ×0.9 (40mm, Fluix Infused: ×0.5) | Slowed 8s: movement −35%, attack speed −15%; 40mm, Fluix Infused: hit ×0.5, blast 5 (fixed), radius 3 (fixed), slows everything within 4 blocks | 9mm, .45 ACP, 10mm Auto, .22 Winchester Magnum, .357 Magnum, 5.56x45mm, 8mm Mauser, 12 Gauge, 40mm, Fluix Infused |
| **Shock** | Crowds. Chains to nearby mobs and locks them in place. | ×0.8 | chains to up to 4 more mobs (each jump ≤ 6 blocks, in sight, 1 damage); every mob hit is locked in place 7s (can't move or attack), then immune 3s; minibosses 2s | 9mm, .45 ACP |
| **Execution** | Finishing. Instantly kills a mob left at low health. | ×0.95 | if the mob is at or below 25% health after the hit, it is executed; bosses and players are not executed but take +150% damage below that line | .50 AE, .500 Magnum, .45-70, .338 Lapua, .416 Barrett |

## Rounds by caliber

| Caliber | Group | Wheel page 1 | Page 2 (special) | Needs |
|---|---|---|---|---|
| **9mm** | Pistol / PDW | Hollow Point, AP, Fragmenting, +P | Bleeding, Venom, Slowing, Shock | TaCZ default pack |
| **.45 ACP** | Pistol / PDW | Hollow Point, AP, Fragmenting, +P | Bleeding, Exposing, Slowing, Shock | TaCZ default pack |
| **10mm Auto** | Pistol / PDW | Hollow Point, AP, Fragmenting, +P, Hard Cast | Bleeding, Slowing | TaCZ default pack |
| **7.62x25mm Tokarev** | Pistol / PDW | Hollow Point, AP, Fragmenting, +P, Swift | Bleeding | TaCZ default pack |
| **.22 Winchester Magnum** | Pistol / PDW | Hollow Point, Fragmenting | Bleeding, Venom, Slowing | TaCZ default pack |
| **.357 Magnum** | Pistol / PDW | Hollow Point, AP, Fragmenting, +P, Hard Cast, Snake Shot | Bleeding, Slowing | TaCZ default pack |
| **.50 AE** | Pistol / PDW | Hollow Point, AP, +P, Hard Cast, Overload | Execution | TaCZ default pack |
| **.500 Magnum** | Pistol / PDW | Hollow Point, AP, +P, Hard Cast, Snake Shot, Explosive | Bleeding, Execution | TaCZ default pack |
| **5.7x28mm** | Pistol / PDW | Hollow Point, Fragmenting, Stacking, Swift | — | TaCZ default pack |
| **4.6mm** | Pistol / PDW | Hollow Point, Fragmenting, Lightweight, Penetrator | — | TaCZ default pack |
| **Etched Quartz** | Pistol / PDW | Hollow Point, AP, Fragmenting, +P, Incendiary | — | Applied Armorer gun pack |
| **5.56x45mm** | Rifle | Hollow Point, AP, +P, Duplex, Incendiary | Bleeding, Venom, Exposing, Slowing | TaCZ default pack |
| **5.45x39mm** | Rifle | Hollow Point, AP, Fragmenting, Duplex | Bleeding | TaCZ default pack |
| **5.8mm DBP87** | Rifle | Hollow Point, AP, +P, Match, Duplex | — | TaCZ default pack |
| **.300BLK** | Rifle | Hollow Point, API, Fragmenting, Match | Bleeding, Venom | TaCZ default pack |
| **7.62x39mm** | Rifle | Hollow Point, API, +P, Duplex | Bleeding, Venom, Exposing | TaCZ default pack |
| **9x39mm** | Rifle | Hollow Point, AP, Match, Penetrator | Bleeding, Venom | TaCZ default pack |
| **6.8×51mm Fury** | Rifle | Hollow Point, API, +P, Match, Smart, Overload | — | TaCZ default pack |
| **6.5 Creedmoor** | Rifle | Hollow Point, API, +P, Match, Smart | Bleeding, Exposing | TaCZ default pack |
| **.308 Winchester** | Rifle | Hollow Point, API, Match, Depleted Uranium, Smart, Overload | Bleeding, Venom, Exposing | TaCZ default pack |
| **7.62x54mm** | Rifle | Hollow Point, API, Fragmenting, +P, Depleted Uranium, Duplex | Bleeding, Exposing | TaCZ default pack |
| **8mm Mauser** | Rifle | Hollow Point, API, Fragmenting, Match | Venom, Slowing | TaCZ default pack |
| **.30-06 Springfield** | Rifle | Hollow Point, API, +P, Match, Smart | Exposing | TaCZ default pack |
| **.45-70** | Rifle | Hollow Point, API, Hard Cast, Overload | Bleeding, Execution | TaCZ default pack |
| **Hard Core Quartz** | Rifle | AP, Duplex, Incendiary | — | Applied Armorer gun pack |
| **Fluix Battery** | Grenade | +P | — | Applied Armorer gun pack |
| **.338 Lapua** | Large caliber | AP, API, Match, Depleted Uranium | Exposing, Execution | TaCZ default pack |
| **.416 Barrett** | Large caliber | AP, API, Match, Depleted Uranium | Execution | a gun pack with .416 Barrett |
| **.50 BMG** | Large caliber | AP, API, Depleted Uranium, Smart, Multipurpose, Overload | Exposing | TaCZ default pack |
| **12 Gauge** | Shotgun | Hard Cast, Incendiary, Slug, Flechette, Explosive | Venom, Slowing | TaCZ default pack |
| **Cluster Quartz** | Shotgun | Hard Cast, Incendiary, Slug, Flechette, Explosive | — | Applied Armorer gun pack |
| **40mm** | Grenade | Incendiary, HE, Tear Gas, Smoke, Decoy, Illumination, Airburst | Slowing | TaCZ default pack |
| **Fluix Infused** | Grenade | Incendiary, Tear Gas, Smoke | Slowing | Applied Armorer gun pack |
