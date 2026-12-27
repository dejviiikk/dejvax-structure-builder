# Dejvax Structure Builder 0.2.0 ALPHA

**Procedural Building Generator** pro **Minecraft Java 26.3 / Fabric / Java 25**.

Mod nově vytváří vlastní budovy z logických částí: základy, podlahy, stěny, okna, fasáda, střecha, dveře, vybavení a přístup do pater.

## Novinky

- Šest typů: rodinné domy, bytové domy, supermarkety, menší obchody, sklady a průmyslové haly.
- Nastavitelná šířka/délka, patra, plochá/sedlová/valbová střecha, šířka oken, paleta, strana vchodu, levá/pravá garáž, fasáda, moderní/tradiční styl a seed.
- Tři opakovatelné varianty k porovnání ve stávajícím prostorovém náhledu.
- Český/anglický formulář generátoru v katalogu a příkazy `/dsb generator`, `/dsb generate`, `/dsb setting`, `/dsb variant` a `/dsb keep`.
- Validace úplnosti modelu, základů, dveří, průchodné trasy od vchodu, dostupnosti pater/místností a spojení stavebních prvků se základy.
- Kontrola vybrané oblasti včetně střechy a rotace přes `/dsb limit selection`.
- Kontrola prázdného prostoru uvnitř budovy a před dveřmi před potvrzením, průběžně při dávce i před dokončením. Konflikt ponechá obnovovací záznam.
- Uložení vybrané varianty včetně parametrů a seedu do katalogu; zachovaná kompatibilita katalogu 0.1.0.
- Stávající kolize, ochrany, potvrzení, dávky, Undo/Redo a obnova přerušené operace.

## Instalace a použití

Java 25+, Fabric Loader 0.20.1+ a Fabric API 0.170.0+26.3. Nahraď starý JAR novým; nenechávej v `mods` obě verze. Na multiplayeru instaluj mod na server i klienta. ALPHA vyžaduje Creative a operátorské oprávnění úrovně 2.

**B → Generátor budov → nastavení → Vytvořit 3 varianty → B → Varianty / uložit budovu.**

Příklad:

```text
/dsb generate house 15 17 2 gable 2 warm front left bands traditional 18
/dsb variant 2
/dsb keep muj_dum vesnice
```

## Ověření a limity

Build ověřuje klientskou i serverovou kompilaci, 33 JUnit testů a 12 serverových GameTests (11 projektových a kontrolní test Fabric). Testy zahrnují stovky generovaných modelů, skutečné položení vybrané varianty, uložení parametrů, Undo/Redo a konflikty průchodnosti.

**Vizuální klientská kontrola ještě neproběhla.** Náhled používá barevné průhledné krychle. Generované budovy jsou základní ALPHA dispozice; patra spojuje žebříkové jádro, garáž má otevřený vjezd bez pohyblivých vrat. Generátor kontroluje průchodnost uvnitř modelu, nikoli globální dostupnost okolní krajiny. Napojení na terén a výšku dolaď v náhledu.

Půdorys je 9–32 bloků na osu včetně chodníku, celkový objem se střechou nejvýše 32 768 bloků. Sklad/hala mají jedno vysoké podlaží, obchod/supermarket 1–2, obytné typy 1–5. Některé velké kombinace se kvůli limitu objemu odmítnou. Generování a validace modelu zatím probíhají synchronně. Další limity popisuje README a docs/TESTING.md.
