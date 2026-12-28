# Dejvax Structure Builder 0.3.1 BETA — Easy Building Mode

Minecraft Java **26.3**, **Fabric**, **Java 25**.

Toto vydání zjednodušuje plánování a výstavbu. Zachovává původní generátor šesti typů budov, náhledy, kreativní kategorii, oprávnění, ochrany, dávkové změny, archivy, Undo/Redo a Update Checker.

- Hlavní menu: **Postavit budovu**, **Moje šablony**, **Historie staveb**, **Nastavení**.
- Průvodce s vizuálními kartami: typ → malá/střední/velká velikost s rozměry → volitelný styl a barvy → pozice ve světě → texturovaný náhled → potvrzení výstavby.
- Přesné rozměry, seed, fasáda, okna, orientace vchodu, garáž a střecha jsou ve sbalitelném pokročilém nastavení. Interní hodnoty nahrazují lokalizovaná tlačítka.
- Zpět vrací předchozí krok a zachovává rozpracované nastavení.
- Instrukce nad hotbarem: šipky posouvají náhled, Page Up/Down mění výšku, R otáčí, Enter otevře potvrzení, Backspace zruší plán a B otevře ovládání / vrátí nastavení při výběru pozice.
- Stavba se spustí až po výslovném souhlasu. Žádná AI ani povinné commandy.

## Instalace

Fabric Loader **0.20.1+**, Fabric API **0.170.0+26.3**, Java **25+**. Nahraď starý JAR a ponech pouze jednu verzi. V multiplayeru aktualizuj server i klienty. Editor vyžaduje Creative a operátorské oprávnění úrovně 2.

V kreativním inventáři otevři **Dejvax Structure Builder**, vezmi **Structure Builder Tool** a klikni pravým tlačítkem.

## Ověření a limity

Podrobný rozsah skutečně provedených kontrol je v [EASY-BUILDING-TESTING.md](EASY-BUILDING-TESTING.md). Testy klienta používají skutečné vykreslování a integrovaný server; nejde o dlouhodobý multiplayer test. Neověřují všechny cizí shadery, resource packy a modifikované blokové entity.

- Úspěšný Gradle build, **51 JUnit testů**, **12 povinných serverových GameTests**.
- Tři úspěšné scénáře skutečného klienta: nový průvodce **CZ/EN × GUI scale 2/3**, zachovaný Visual Editor a updater. Po poslední opravě pokročilého Zobrazit svět navíc úspěšně opakován celý dotčený Visual Editor scénář.
- Nový průvodce získává item kliknutím v kreativním inventáři a dokončí potvrzenou stavbu bez commandů; porovnává všechny výsledné blokové stavy s modelem.
- Ověřené návraty a zachování nastavení, texturovaný náhled, kolize, archivované struktury, schodiště, Undo/Redo a updater. Oficiální API s hlavičkami modu vrátilo HTTP 200.

Distribuce obsahuje `dejvax-structure-builder-0.3.1-beta.jar` a `SHA256SUMS.txt`. Zachované technické limity BETA jsou popsány v README.
