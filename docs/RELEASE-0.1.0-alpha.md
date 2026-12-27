# Dejvax Structure Builder 0.1.0 ALPHA

První předběžná verze pro **Minecraft Java 26.3 / Fabric / Java 25**.

## Funkce

- Katalog vlastních struktur s kategoriemi, hledáním, rozměry a materiály.
- Výběr oblasti a ukládání budov; import standardních Minecraft NBT souborů.
- Průhledný barevný voxelový náhled jednotlivých změn, rotace o 90° a posun po blocích včetně výšky.
- Kontrola kolizí, stavební oblasti, výškových hranic, world borderu a načtených chunků.
- Vlastní chráněné oblasti a ochrana existujících inventářů/cenných bloků při umisťování.
- Potvrzení konkrétního náhledu, Undo/Redo, dávkové změny a obnovovací záznam.
- České a anglické klientské rozhraní; klávesa B pro katalog a ovládání.

## Instalace

Vyžaduje **Fabric Loader 0.20.1+**, **Fabric API 0.170.0+26.3** a **Java 25+**. JAR vlož do `mods`. Na multiplayeru je potřeba instalace na serveru i klientovi. ALPHA vyžaduje Creative a operátorské oprávnění úrovně 2.

Začátek: `/dsb pos1`, `/dsb pos2`, `/dsb save muj_dum vesnice`, potom **B**.

## Ověření a omezení

Úspěšně prošel Gradle build, **16 JUnit testů**, **8 Fabric server GameTests** (7 projektových a kontrolní test Fabric) a přísná kontrola testovací struktury projektu.

**Vizuální klientská kontrola ještě neproběhla.** Náhled používá barevné průhledné krychle, nikoli texturované modely bloků. Limit struktury je 32 768 bloků v objemu a 128 bloků na osu. Historie obsahuje až 4 operace na hráče a nepřetrvává restart. Import neobsahuje běžné entity a nepodporuje `.schem`. Materiály se v Creative neodebírají z inventáře. Není implementována integrace s cizími claim mody.

Podrobnosti a klientské kontrolní scénáře obsahují README a docs/TESTING.md. Vydání je určeno pro ověřování na kopiích světů.
