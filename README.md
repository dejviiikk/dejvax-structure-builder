# Dejvax Structure Builder — 0.3.0 BETA

**Visual Structure Editor + Procedural Building Generator** pro **Minecraft Java 26.3 / Fabric**.

Postav budovu, vyber její oblast, ulož ji do vlastního katalogu a připrav její kopii na jiném místě. Před potvrzením uvidíš průhledný prostorový náhled jednotlivých změn, kolize a ochranu staveb.

## Instalace

- Minecraft Java **26.3**.
- **Java 25** nebo novější.
- Fabric Loader **0.20.1** nebo novější.
- Fabric API **0.170.0+26.3** pro odpovídající verzi hry.
- `dejvax-structure-builder-0.3.0-beta.jar` vlož do složky `mods`.

Pro singleplayer stačí instalace do klienta. Na multiplayeru instaluj mod i Fabric API na **server a všechny klienty, kteří mají používat katalog a náhled**. Operace měnící svět kontroluje server. BETA vyžaduje **Creative a oprávnění operátora úrovně 2**; v singleplayeru zapni příkazy.

## Visual Structure Editor 0.3.0 BETA — bez commandů

V kreativním inventáři otevři vlastní kategorii **Dejvax Structure Builder** a vezmi **Structure Builder Tool**. Item má originální pixelart ikonu; je pouze ve vlastní kategorii a globálním vyhledávání, nikoli ve vanilla Tools & Utilities nebo Building Blocks.

**Pravý klik nástrojem** otevře hlavní menu. Jeho tlačítka zpřístupňují katalog, generátor, náhled, varianty, výběr pozice, rohy oblasti, šablony, historii, Undo/Redo, obnovu přerušené operace a nastavení aktualizací. Klávesa B otevře stejné menu. Příkazy zůstávají volitelnou pokročilou alternativou; GUI používá vlastní síťové zprávy se serverovou kontrolou oprávnění.

1. Otevři **Generátor budov**, nastav parametry na obou stránkách a vytvoř tři varianty. Vedle výběrových hodnot lze listovat šipkou; číselné hodnoty se zadávají do polí.
2. Otevři **Náhled umístění**. Vyber **Přesné souřadnice** nebo **Vybrat pozici ve světě**. V druhém případě pravým klikem nástroje označ blok; počátek náhledu bude v sousedním bloku na označené straně. Shift + pravý klik vrátí menu.
3. Doladíš rotaci o 90°, posun po jednom bloku, výšku základů, režim kolizí a jinou variantu. Dokud stavbu nepotvrdíš, svět se nemění.
4. Prohlédni texturovaný náhled a červené kolize. **Umístit…** otevře samostatný potvrzovací dialog. Teprve souhlas spustí serverové dávky.
5. **Historie / Undo / Redo** vrací a opakuje dokončené stavby; **Obnovit přerušenou stavbu** využívá obnovovací záznam. Během dávky obnov seznam po dokončení.
6. V **Šablony / uložení / import** uložíš označenou oblast nebo vybranou generovanou budovu a importuješ NBT. Rohy oblasti vybírej příslušnými tlačítky hlavního menu a kliknutím nástrojem na bloky. Tlačítko stavební oblasti zapne/vypne omezení do tohoto výběru.

Katalog zachovává vyhledávání a kategorie a u generovaných šablon ukazuje také typ, rozměry a variantu. Uložené struktury 0.1/0.2 zůstávají čitelné. Generátor je původní offline generátor rozšířený o schodiště a vybavení; žádná AI integrace není součástí modu.

## Kontrola aktualizací

V hlavním menu otevři **Aktualizace**. Kontrola používá oficiální endpoint `https://dejvax-city-building.dejvax.workers.dev/api/updates`, schemaVersion 1, přesné Fabric ID `dejvax_structure_builder`, skutečnou nainstalovanou verzi a Fabric version predicates pro Minecraft i loader. Síť běží na pozadí a chyby se zobrazí jako nedostupná kontrola, nikoli jako „žádné aktualizace“.

Při vstupu do světa může nejvýše jednou za spuštění oznámit novou kompatibilní verzi s klikacími odkazy **Download update** a **Changelog** (`OPEN_URL`). Automatickou kontrolu a oznámení lze vypnout; ruční kontrola je v témže panelu. Dotazy mají interval alespoň 15 minut s jitterem, po chybě 30 minut. Panel po dobu intervalu ukazuje poslední výsledek.

Kanály jsou `ALPHA`, `BETA`, `RC`, `PRERELEASE`, `STABLE`. Výchozí režim `RECOMMENDED` nevede z BETA do ALPHA; volby `ALL` a `STABLE` nabídnou všechny kanály nebo pouze stabilní vydání. Verze se porovnávají podle Fabric semver, nikoli podle pořadí publikace. Mod nestahuje ani nepřepisuje JAR. Nastavení se ukládá do `config/dejvax-structure-builder-client.json`.

## Procedurální generátor

Z katalogu otevři **Generátor budov**, případně napiš `/dsb generator`. Formulář má dvě stránky nastavení; po najetí na pole ukáže povolené hodnoty. Tlačítko **Vytvořit 3 varianty** sestaví tři budovy bez změny světa a zobrazí první v náhledu. Klávesou **B** otevřeš hlavní menu, pak **Náhled umístění** a volbou **Varianty / uložit budovu** přepneš variantu nebo uložíš vybranou budovu do katalogu.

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

1. Postav se do prvního rohu oblasti a napiš `/dsb pos1`. Souřadnice se berou z bloku u nohou.
2. Přesuň se do protilehlého rohu včetně výšky střechy a napiš `/dsb pos2`. Oba krajní bloky patří do výběru.
3. Ulož budovu: `/dsb save muj_dum vesnice`.
4. Přesuň se na nové místo a stiskni **B**. Kliknutí na budovu v katalogu vytvoří náhled s počátkem u tvých nohou.
5. Znovu stiskni **B** a otevři **Náhled umístění**. Posouvej po blocích, měň výšku a otáčej o 90°.
6. Volbou **Zobrazit svět** zavři panel a prohlédni si náhled. Klávesou B se vrátíš k ovládání.
7. Pokud náhled nemá překážky, použij **Umístit…** a potvrď dialog. Příkazová alternativa je `/dsb confirm <token-z-chatu>`.
8. Poslední operaci vrátíš pomocí `/dsb undo`; `/dsb redo` ji zopakuje.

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
2. Použij `/dsb import stavba.nbt moje_stavba importy`.
3. Otevři katalog klávesou B nebo `/dsb catalog`.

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

Build provede kompilaci obou prostředí, JUnit testy a Fabric server GameTests. Výsledný mod je v `build/libs/dejvax-structure-builder-0.3.0-beta.jar`; testovací mod se do něj nepřibaluje. Samostatně lze spustit `test`, `runGameTest`, `runClient` nebo `runServer`.

Testy pokrývají rotace nesymetrických struktur, NBT včetně stavů a blokových entit, neplatná data a ochranu cest, přetrvání chráněných oblastí a operace ve skutečném Minecraft serveru. Ruční kontrolní scénáře jsou v [docs/TESTING.md](docs/TESTING.md).

Zdrojový repozitář: https://github.com/dejviiikk/dejvax-structure-builder.

Copyright © 2026 Dejvax. Všechna práva vyhrazena.
