# Návrh popisu pro Planet Minecraft

**Dejvax Structure Builder — 0.3.1 BETA**

**Easy Building Mode + Visual Structure Editor**

Minecraft Java 26.3 · Fabric · Java 25

Postav jednou. Ulož do katalogu. Připrav další umístění s průhledným 3D náhledem a potvrď ho, až bude vše sedět.

## Co mod umí

- Vytváření vlastních budov: rodinné a bytové domy, supermarkety, obchody, sklady a průmyslové haly.
- Jednoduché menu: Postavit budovu, Moje šablony, Historie staveb a Nastavení.
- Průvodce s vizuálními kartami, třemi velikostmi, stylem a barvami; ostatní volby v rozbalitelném nastavení.
- Nastavení rozměrů, pater, střechy, oken, palety, vstupu, garáže, fasády a stylu.
- Tři varianty každé budovy a uložení vybrané do katalogu.
- Kontrola průchodného vchodu, dostupnosti pater a spojení konstrukce se základy.

- Ukládání vlastních budov výběrem dvou rohů.
- Katalog s kategoriemi, vyhledáváním, rozměry a materiály.
- Import standardních Minecraft NBT struktur.
- Texturovaný průhledný náhled bloků a barevné označení kolizí.
- Rotace po 90°, posun po blocích a změna výšky.
- Kontrola kolizí, rozměrů, hranic světa a chráněných oblastí.
- Potvrzení před umístěním, Undo a Redo.
- Dávkové pokládání a záznam pro obnovu přerušené operace.
- České i anglické klientské rozhraní.

## Jak začít

Vezmi Structure Builder Tool z vlastní kreativní kategorie → pravý klik → Postavit budovu → typ → velikost → volitelný styl a barvy → označit pozici ve světě → prohlédnout náhled → potvrdit. Instrukce pro posun, výšku, otáčení, potvrzení a zrušení jsou přímo nad hotbarem. Běžné ovládání nepotřebuje commandy.

## Požadavky a stav BETA

Mod vyžaduje Fabric Loader 0.20.1+, Fabric API 0.170.0+26.3, Java 25+ a Creative s operátorskými právy úrovně 2. Na multiplayeru je potřeba serverová i klientská instalace. Limit struktury je 32 768 bloků v objemu a 128 bloků na osu. Speciální animované renderery blokových entit a kapalin nejsou součástí modelového náhledu. Import nepřenáší běžné entity a nepodporuje `.schem`. Materiály se v Creative neodebírají z inventáře.

Generátor má půdorys 9–32 bloků včetně chodníku; větší dispozice spojuje průchozí schodiště, nejmenší zachovávají žebřík. Garáž je otevřený vjezd. Dispoziční validace nenahrazuje doladění napojení budovy na okolní terén. Generování je offline, bez AI.

Skutečně provedené kontroly a jejich limity jsou v EASY-BUILDING-TESTING.md. Tento soubor je návrh textu; na Planet Minecraft nebylo v rámci této aktualizace nic publikováno.
