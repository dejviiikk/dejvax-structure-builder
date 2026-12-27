# Návrh popisu pro Planet Minecraft

**Dejvax Structure Builder — 0.2.0 ALPHA**

**Procedural Building Generator + Smart Structure Placement**

Minecraft Java 26.3 · Fabric · Java 25

Postav jednou. Ulož do katalogu. Připrav další umístění s průhledným 3D náhledem a potvrď ho, až bude vše sedět.

## Co mod umí

- Vytváření vlastních budov: rodinné a bytové domy, supermarkety, obchody, sklady a průmyslové haly.
- Nastavení rozměrů, pater, střechy, oken, palety, vstupu, garáže, fasády a stylu.
- Tři varianty každé budovy a uložení vybrané do katalogu.
- Kontrola průchodného vchodu, dostupnosti pater a spojení konstrukce se základy.

- Ukládání vlastních budov výběrem dvou rohů.
- Katalog s kategoriemi, vyhledáváním, rozměry a materiály.
- Import standardních Minecraft NBT struktur.
- Barevný průhledný náhled jednotlivých změněných bloků.
- Rotace po 90°, posun po blocích a změna výšky.
- Kontrola kolizí, rozměrů, hranic světa a chráněných oblastí.
- Potvrzení před umístěním, Undo a Redo.
- Dávkové pokládání a záznam pro obnovu přerušené operace.
- České i anglické klientské rozhraní.

## Jak začít

`/dsb pos1` → `/dsb pos2` → `/dsb save muj_dum vesnice` → **B** → vybrat budovu → doladit náhled → potvrdit.

## Požadavky a stav ALPHA

Mod vyžaduje Fabric Loader, Fabric API a Creative s operátorskými právy. Na multiplayeru je potřeba serverová i klientská instalace. Limit struktury je 32 768 bloků v objemu a 128 bloků na osu. Náhled tvoří barevné průhledné krychle, nikoli texturované bloky. Import nepřenáší běžné entity a nepodporuje `.schem`. Materiály se v Creative neodebírají z inventáře.

Generátor má půdorys 9–32 bloků včetně chodníku; patra spojuje žebříkové jádro a garáž je otevřený vjezd. Dispoziční validace nenahrazuje doladění napojení budovy na okolní terén.

Před veřejným zveřejněním doplnit skutečné herní screenshoty a dokončit klientské kontrolní scénáře z TESTING.md. Tento soubor je návrh textu; na Planet Minecraft zatím nebylo nic publikováno.
