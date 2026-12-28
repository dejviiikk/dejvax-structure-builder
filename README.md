# Dejvax Structure Builder — 0.3.1 BETA

**Easy Building Mode + Visual Structure Editor** pro **Minecraft Java 26.3 / Fabric**.

Postav budovu, vyber její oblast, ulož ji do vlastního katalogu a připrav její kopii na jiném místě. Před potvrzením uvidíš průhledný prostorový náhled jednotlivých změn, kolize a ochranu staveb.

## Instalace

- Minecraft Java **26.3**.
- **Java 25** nebo novější.
- Fabric Loader **0.20.1** nebo novější.
- Fabric API **0.170.0+26.3** pro odpovídající verzi hry.
- `dejvax-structure-builder-0.3.1-beta.jar` vlož do složky `mods`.

Pro singleplayer stačí instalace do klienta. Na multiplayeru instaluj mod i Fabric API na **server a všechny klienty, kteří mají používat katalog a náhled**. Operace měnící svět kontroluje server. BETA vyžaduje **Creative a oprávnění operátora úrovně 2**; v singleplayeru zapni příkazy.

## Easy Building Mode 0.3.1 BETA — bez commandů

V kreativním inventáři otevři vlastní kategorii **Dejvax Structure Builder** a vezmi **Structure Builder Tool**. Item je pouze ve vlastní kategorii a globálním vyhledávání.

**Pravý klik nástrojem** otevře čtyři možnosti: **Postavit budovu**, **Moje šablony**, **Historie staveb**, **Nastavení**. Klávesa B otevře menu; během plánování vrací nastavení nebo ovládání aktuálního náhledu.

1. **Postavit budovu:** vyber jednu ze šesti vizuálních karet existujících typů.
2. Vyber **malou (11 × 12)**, **střední (15 × 17)** nebo **velkou (21 × 23)** variantu. Karty ukazují také skutečnou výšku a počet pater. Sklad/hala mají jedno vysoké podlaží, obchod/supermarket nejvýše dvě.
3. Volitelně změň styl a barvy. **Pokročilé nastavení** rozbalí přesné rozměry, patra, střechu, okna, fasádu, vchod, garáž a seed. Výběry mají české/anglické názvy; interní hodnoty se nezapisují.
4. **Vybrat pozici ve světě:** pravým klikem nástroje označ blok. Počátek stavby bude v sousedním bloku na označené straně. B vrací předchozí krok se zachovaným nastavením.
5. Prohlédni **texturovaný náhled** a kolize. **Zobrazit svět** umožní pohyb hráče a doladění náhledu. Výchozí klávesy: **šipky** posun po bloku v osách světa, **Page Up / Page Down** výška, **R** otočení, **Enter** potvrzovací dialog, **Backspace** zrušení, **B** panel náhledu. HUD nad hotbarem vždy ukazuje aktuálně přiřazené klávesy. V panelu můžeš vybrat novou pozici nebo další variantu.
6. **Umístit…** a samostatný souhlas spustí serverové dávky. Bez souhlasu se svět nemění. Zpět v panelu náhledu vrací výběr pozice; z něj B vrací styl a nastavení. Zpět v průvodci vrací vždy předchozí krok.

**Moje šablony** obsahují katalog, uložení/import a výběr rohů oblasti. Katalog zachovává hledání, kategorie, rozměry a materiály. Vybraná šablona používá stejný výběr pozice a potvrzení. Archivy 0.1/0.2/0.3 zůstávají čitelné.

**Historie staveb** zpřístupňuje Undo/Redo a obnovu přerušené operace. **Nastavení** obsahuje updater, původní pokročilý generátor, rozšířené ovládání aktivního náhledu a omezení stavební oblasti. Původní generátor, ochrany, oprávnění a dávky zůstávají zachovány. Žádná AI ani povinné commandy.

## Kontrola aktualizací

Otevři **Nastavení → Aktualizace**. Kontrola používá oficiální endpoint `https://dejvax-city-building.dejvax.workers.dev/api/updates`, schemaVersion 1, přesné Fabric ID `dejvax_structure_builder`, skutečnou nainstalovanou verzi a Fabric version predicates pro Minecraft i loader. Síť běží na pozadí a chyby se zobrazí jako nedostupná kontrola, nikoli jako „žádné aktualizace“.

Při vstupu do světa může nejvýše jednou za spuštění oznámit novou kompatibilní verzi s klikacími odkazy **Download update** a **Changelog** (`OPEN_URL`). Automatickou kontrolu a oznámení lze vypnout; ruční kontrola je v témže panelu. Dotazy mají interval alespoň 15 minut s jitterem, po chybě 30 minut. Panel po dobu intervalu ukazuje poslední výsledek.

Kanály jsou `ALPHA`, `BETA`, `RC`, `PRERELEASE`, `STABLE`. Výchozí režim `RECOMMENDED` nevede z BETA do ALPHA; volby `ALL` a `STABLE` nabídnou všechny kanály nebo pouze stabilní vydání. Verze se porovnávají podle Fabric semver, nikoli podle pořadí publikace. Mod nestahuje ani nepřepisuje JAR. Nastavení se ukládá do `config/dejvax-structure-builder-client.json`.

## Procedurální generátor

Běžný postup používá **Postavit budovu**. Původní úplný formulář je v **Nastavení → Pokročilý generátor**; jeho výběrové hodnoty jsou také lokalizované. Příkazy níže jsou volitelnou alternativou pro pokročilé použití. Varianty zachovávají existující generátor a validaci.

| Typ | Identifikátor | Základní dispozice |
| --- | --- | --- |
| Rodinný dům | `house` | Obytné podlaží se základními dekoracemi |
| Bytový dům | `apartments` | Místnosti kolem průchozí haly; u nejmenších rozměrů zjednodušená dispozice |
| Supermarket | `supermarket` | Více řad regálů a pokladní pult |
| Menší obchod | `shop` | Řidší regály a pracovní pult |
| Sklad | `warehouse` | Vysoký prostor s dřevěnými skladovými bloky |
| Průmyslová hala | `hall` | Vysoký prostor s kovovými sloupy |

Budovy vznikají postupným skládáním základů, podlah, obvodových stěn, oken, fasádních prvků, vybavení, přístupu do pater, střechy a vstupů. Generátor nevkládá předem uložené domy. Každá varianta se kontroluje před zobrazením: úplnost objemu, základy, dvojice bloků dveří, dvě volné výškové pozice na trase od vchodu, dostupnost podlaží a místností a spojení všech stavebních prvků se základy. Dveře se pro kontrolu cesty považují za otevíratelné.

| Parametr | Hodnoty |
| --- | --- |
| `width`, `length` | 9–32 bloků, včetně jednoho bloku chodníku po obvodu |
| `floors` | 1–5; sklad/hala právě 1 vysoké podlaží, obchod/supermarket nejvýše 2 |
| `roof` | `flat` plochá, `gable` sedlová, `hip` valbová |
| `windows` | Šířka okna 1–3 bloky; výška je určena typem budovy |
| `palette` | `light`, `warm`, `dark`, `brick` |
| `entrance` | `front`, `back`, `left`, `right` |
| `garage` | `none`, `left`, `right`; vyžaduje šířku alespoň 13 a přední/zadní vchod |
| `facade` | `plain` hladká, `bands` pásy, `pillars` pilíře |
| `style` | `modern`, `traditional` |
| `seed` | Celé číslo se znaménkem v rozsahu 64 bitů; stejné nastavení a varianta opakují výsledek |

Celkový objem včetně střechy se musí vejít do 32 768 bloků. Některé kombinace maximální šířky, délky, počtu pater a vysoké střechy se proto odmítnou. Varianty mění rytmus oken, polohu vchodu/dekorací a střešní nebo světelné prvky; zachovávají zadané rozměry a styl.

Příklad plného příkazu (seed 18):

```text
/dsb generate house 15 17 2 gable 2 warm front left bands traditional 18
/dsb variant 2
/dsb keep muj_generovany_dum vesnice
```

Nastavení lze měnit i pomocí `/dsb setting <parametr> <hodnota>` a následně `/dsb generate`. Změna nastavení zahodí předchozí nabídku variant. Typ s omezením počtu pater nastavuj až po vhodném `floors`, nebo použij celý příkaz/formulář.

Pro umístění do vybrané oblasti použij `/dsb pos1`, `/dsb pos2`, **`/dsb limit selection`** a pak generuj. Počátek budovy se nastaví do minimálního rohu této oblasti; kontroluje se celý objem včetně střechy, i po otočení. Bez omezení se první náhled objeví u nohou hráče. Přepínání variant zachová pozici a rotaci. Rozměry se automaticky nezmenšují a terén se automaticky nezarovnává.

Generovaný prázdný prostor má přísnější kontrolu než vzduch v běžném katalogu: překážka uvnitř budovy nebo před dveřmi zablokuje režimy `safe` i `replace`. Výslovný režim `carve` dovolí zobrazit a potvrdit jejich odstranění při zachování ochran cenných staveb. Volný prostor se znovu kontroluje při potvrzení, průběžně při dávce a celý znovu před dokončením. Nová překážka zastaví dávku a ponechá obnovovací záznam. Tato vlastnost zůstane zachovaná i po uložení a opětovném načtení vygenerované budovy z katalogu.

Parametry, seed, číslo varianty a verze generátoru se ukládají do NBT vlastností struktury. Starší katalog z 0.1.0 zůstává čitelný.

**Rozsah této BETA:** dispoziční kontrola platí pro vytvořený model, nikoli pro globální dosažitelnost okolní krajiny. Výšku základů a napojení na terén doladíš v náhledu. Budovy s půdorysem alespoň 11 × 12 mají dvoublokové schodiště s podestami; u menších budov zůstává žebříkové jádro. Garáž je otevřený vjezd s překladem, bez pohyblivých vrat. Regály a skladové prvky jsou jednoduché dekorativní bloky. Generování a validace modelu probíhají synchronně, mají omezený objem a nejvýše jednu novou sadu za sekundu na hráče.

## Uložení vlastní postavené budovy

1. Otevři **Moje šablony**, zvol první roh a označ blok nástrojem.
2. Stejně označ protilehlý roh včetně výšky střechy. Oba krajní bloky patří do výběru.
3. V **Uložení / import** vyplň název a kategorii a ulož výběr. Aktivní generovanou budovu můžeš uložit příslušným tlačítkem bez výběru rohů.
4. V katalogu vyber šablonu, označ pozici ve světě, zkontroluj náhled a potvrď výstavbu.
5. **Historie staveb → Undo / Redo** vrací a opakuje dokončené změny.

Názvy a kategorie používají 1–64 malých písmen bez diakritiky, číslic, podtržítek a pomlček. Existující ID se nepřepisuje. Katalog nabízí hledání podle názvu, filtrování kategorie, rozměry a seznam materiálů. Rozhraní má české i anglické překlady.

## Náhled a bezpečnost

Náhled vykresluje **skutečné texturované modely bloků** včetně orientace schodů, dveří a oken. Je průhledný a nepřepisuje klientský svět. Barevné značky doplňují modely tam, kde dochází ke kolizi nebo mazání. Každý změněný blok má vlastní značku:

| Barva | Význam |
| --- | --- |
| Zelená | Položení bloku do volného místa |
| Oranžová | Přepsání existujícího bloku v režimu `replace` nebo `carve` |
| Červená | Kolize, chráněný blok, nenačtený chunk nebo nevyhovující rozměry/hranice |
| Azurová | Odstranění bloku pomocí uloženého vzduchu v režimu `carve` |

Výchozí režim `safe` ponechá uložený vzduch bez účinku a odmítne přepsání pevných bloků. `/dsb mode replace` povolí přepis běžných nechráněných bloků; vzduch nadále ignoruje. `/dsb mode carve` navíc uplatní uložený vzduch a může mazat bloky. Změnu režimu si prohlédni před potvrzením.

Truhly a další existující blokové entity, nezničitelné bloky, diamantové, smaragdové, netheritové a zlaté bloky, ancient debris a beacony jsou při umisťování chráněné i v režimu přepisu. Vlastní cenné budovy chraň celou oblastí:

```text
/dsb pos1
/dsb pos2
/dsb protect radnice
/dsb protections
/dsb unprotect radnice
```

Ochrany platí pro změny prováděné tímto modem. Nezabraňují běžnému těžení, explozím ani jiným modům. Integrace s cizími claim/protection mody zatím není součástí BETA.

Pro omezení celé stavby do konkrétního prostoru vyber oblast a použij `/dsb limit selection`. `/dsb limit clear` omezení zruší. Kontrolují se i rozměry po otočení, výškové hranice světa, world border a načtené chunky. Kontrola nepřivolává chunky ze vzdálených částí světa.

Náhled platí 60 sekund. Každá změna polohy, rotace nebo režimu vytvoří nový potvrzovací token. Před stavbou se kontroluje, zda se cílové bloky nezměnily; stejná kontrola probíhá během dávky. Konflikt zastaví operaci a ponechá obnovovací záznam.

## Import Minecraft NBT

1. Vlož gzip `.nbt` soubor ze structure blocku do `<složka-světa>/dejvax-structures/imports/`.
2. V **Moje šablony → Uložení / import** vyplň soubor, název a kategorii a zvol import.
3. Otevři **Moje šablony → Katalog**.

Import podporuje standardní struktury s paletou blokových stavů, pozicemi a daty blokových entit. Starší datované struktury procházejí Minecraft DataFixerem. Neznámé bloky, chybné rozměry, duplicitní souřadnice a neplatné indexy palety se odmítnou. U více palet se použije první. `structure_void` se při umísťování přeskočí. Soubory s entitami (například moby nebo item frames) se v BETA výslovně odmítají, aby import tiše neztrácel jejich obsah. Formáty `.schem` a `.schematic` nejsou podporované.

Katalog a ochrany patří ke konkrétnímu světu. Struktury jsou uložené v `<složka-světa>/dejvax-structures/<id>.nbt`; soubor obsahuje i rozměry, kategorii, materiály, stavy bloků a přítomnost blokových entit.

## Přehled příkazů

| Příkaz | Účel |
| --- | --- |
| `/dsb` nebo `/dsb help` | Nápověda |
| `/dsb generator` | Formulář generátoru |
| `/dsb generate [typ šířka délka patra střecha okna paleta vchod garáž fasáda styl seed]` | Tři validované varianty a první náhled |
| `/dsb setting <parametr> <hodnota>` | Upravit nastavení generátoru |
| `/dsb variant <1–3>` | Náhled jiné varianty ve stejné pozici |
| `/dsb keep <id> <kategorie>` | Uložit aktivní generovanou budovu |
| `/dsb pos1`, `/dsb pos2` | Rohy výběru |
| `/dsb save <id> <kategorie>` | Uložit budovu |
| `/dsb import <soubor.nbt> <id> <kategorie>` | Importovat NBT |
| `/dsb catalog [hledání]` | Otevřít katalog |
| `/dsb category <kategorie>` | Otevřít katalog dané kategorie |
| `/dsb materials <id>` | Seznam blokových materiálů |
| `/dsb preview <id>` | Připravit náhled |
| `/dsb controls` | Ovládání náhledu |
| `/dsb move <x> <y> <z>` | Relativní posun; každá osa −128 až 128 |
| `/dsb height <změna>` | Relativní změna výšky |
| `/dsb rotate` | Otočit o 90° ve směru hodinových ručiček |
| `/dsb mode safe\|replace\|carve` | Režim přepisu |
| `/dsb limit selection`, `/dsb limit clear` | Hranice povolené stavební oblasti |
| `/dsb refresh` | Přepočítat náhled a token |
| `/dsb confirm <token>` | Potvrdit konkrétní náhled |
| `/dsb cancel` | Zrušit náhled / zastavit vlastní dávku |
| `/dsb undo`, `/dsb redo` | Historie změn |
| `/dsb recover` | Obnovit přerušenou nebo poslední zaznamenanou operaci |
| `/dsb protect <id>`, `/dsb unprotect <id>` | Správa chráněné oblasti |
| `/dsb protections` | Vypsat chráněné oblasti |

## Limity BETA

- Nejvýše **32 768 bloků v objemu** a **128 bloků na osu** jedné struktury.
- Nejvýše **256 struktur** a **128 chráněných oblastí** na svět.
- Dávka položí nejvýše **256 bloků za tick** a používá přibližný **4ms rozpočet**. Jedna operace může trvat více ticků. V daném serveru běží vždy jedna dávka.
- Načtení/snímání omezené oblasti, kontrola náhledu a zápis NBT zatím běží synchronně. 4ms rozpočet se vztahuje na smyčku pokládání, není zárukou maximální délky celého ticku.
- Historie Undo/Redo uchovává až **4 dokončené operace na hráče** a nejvýše **16 hráčských historií**. Historie se po restartu neobnovuje.
- Před dávkou se na disk uloží obnovovací záznam. Přerušená dávka se automaticky nedokončuje. Příkaz `/dsb recover` kontroluje skutečné bloky a obnovuje pouze odpovídající změny; při konfliktu odmítne přepis. Zůstává i záznam poslední dokončené operace. Obnovovací záznam nenahrazuje zálohu světa a nezaručuje atomickou obnovu po chybě disku.
- Během hromadné změny jsou potlačeny sousedské a blokové vedlejší efekty, aby nedocházelo k vysypání inventářů nebo řetězovým změnám. Redstone, kapaliny a nestabilní bloky mohou po následné běžné aktualizaci změnit stav; taková změna může zablokovat přesné Undo.
- Materiály jsou počty bloků, ne přesný nákupní/crafting seznam. Survival odebírání materiálů není součástí BETA.
- Běžné entity se nekopírují. Specifické chování blokových entit jiných modů vyžaduje samostatné ověření.
- Texturovaný náhled používá modely bloků ze zdrojů klienta. Speciální animované renderery blokových entit a kapalin zatím nejsou součástí modelového rendereru.

## Vývoj a ověření

Nastav `JAVA_HOME` na **JDK 25** a spusť v PowerShellu:

```powershell
.\gradlew.bat build
```

Build provede kompilaci obou prostředí, JUnit testy a Fabric server GameTests. Výsledný mod je v `build/libs/dejvax-structure-builder-0.3.1-beta.jar`; testovací mod se do něj nepřibaluje. Samostatně lze spustit `test`, `runGameTest`, `runClient` nebo `runServer`.

Testy pokrývají rotace nesymetrických struktur, NBT včetně stavů a blokových entit, neplatná data a ochranu cest, přetrvání chráněných oblastí a operace ve skutečném Minecraft serveru. Ruční kontrolní scénáře jsou v [docs/TESTING.md](docs/TESTING.md).

Zdrojový repozitář: https://github.com/dejviiikk/dejvax-structure-builder.

Copyright © 2026 Dejvax. Všechna práva vyhrazena.
