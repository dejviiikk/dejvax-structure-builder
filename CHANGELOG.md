# Changelog

## 0.3.0 BETA — Visual Structure Editor

- Registrovaný Structure Builder Tool s originální 32 × 32 pixelart texturou a vlastní kategorií Dejvax Structure Builder přes FabricCreativeModeTab. Item patří pouze do této kategorie a globálního vyhledávání.
- Hlavní menu pravým klikem; katalog, generátor, varianty, výběr pozice, oblast, šablony, historie a Undo/Redo jsou dostupné bez commandů. GUI používá vlastní serverem ověřované pakety.
- Texturované průhledné modely bloků v náhledu včetně stavů a orientace; kolize a mazání zůstávají barevně označené. Žádné falešné bloky se nezapisují do klientského světa.
- Výběr pozice a rohů kliknutím nástroje ve světě, přesné souřadnice, posun po blocích, výška a rotace. Stavba začne až po samostatném potvrzení konkrétního náhledu.
- Dvoublokové schodiště s podestami v půdorysech alespoň 11 × 12; menší dispozice zachovávají žebřík. Kontrola průchodnosti zohledňuje schody a výškové změny. Rozšířené základní interiéry a odstranění vybavení ze schodišťové šachty.
- Zachovaný offline generátor šesti typů budov, tři varianty, kompatibilita archivů, ochrany, limity, dávky, Undo/Redo a obnovovací záznamy.
- Oprava kolize pole `type` v přenosu nastavení generátoru, která bránila otevření jeho GUI.
- Asynchronní updater oficiálního API schemaVersion 1 se skutečnou verzí z Fabric metadata, version predicates, release kanály, omezením četnosti, vypnutím a ruční kontrolou. Jedno oznámení za spuštění a skutečné OPEN_URL odkazy. Bez stahování nebo přepisování JARů.
- Automatizované scénáře skutečného klienta pro inventář, GUI, render, umístění, stavbu, archiv, historii a updater; výsledky a limity ověření jsou v docs/TESTING.md.

## 0.2.0 ALPHA — Procedural Building Generator

Šest procedurálních typů budov, parametry, tři varianty, kontrola dispozice a uložení do katalogu.

## 0.1.0 ALPHA — Smart Structure Placement

Katalog, zachycení oblasti, import NBT, náhled změn, kolize, ochrany, potvrzení, dávky a Undo/Redo.
