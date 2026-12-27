# Dejvax Structure Builder 0.3.0 BETA — Visual Structure Editor

Minecraft Java **26.3**, **Fabric**, **Java 25**.

## Novinky

- Skutečný Structure Builder Tool s originální pixelart texturou a vlastní kategorií Dejvax Structure Builder. Item se nevkládá do vanilla kategorií a zůstává dostupný v globálním vyhledávání.
- Pravý klik otevře editor. Katalog, generátor, varianty, pozice, oblast, šablony, historie a Undo/Redo fungují bez commandů přes serverem kontrolované pakety.
- Průhledné texturované modely bloků, přesné souřadnice, výběr pozice kliknutím nástroje, posuny po blocích, výška, rotace a barevné kolize. Zrušení náhledu nemění svět.
- Stavba začne až po výslovném potvrzení. Zachovány jsou ochrany, oprávnění, dávky, limity, Undo/Redo a obnova přerušených operací.
- Původní offline generátor šesti typů budov je rozšířený o vybavení a skutečné dvoublokové schodiště s podestami tam, kde to rozměry umožní.
- Updater oficiálního API: schemaVersion 1, přesné mod ID/verze, Fabric predicates, kanály, pozadí, vypnutí, ruční kontrola a nejvýše jedno oznámení za spuštění se dvěma OPEN_URL odkazy. Bez stahování nebo přepisování JARů.
- Opravené otevírání generátoru v GUI: pole typu budovy už nepřepisuje označení síťové zprávy.
- README, CHANGELOG a zpráva o skutečně provedených testech v docs/BETA-TESTING.md.

## Instalace

Fabric Loader **0.20.1+**, Fabric API **0.170.0+26.3** a Java **25+**. Nahraď starý JAR novým a ponech pouze jednu verzi. Na multiplayeru aktualizuj server i klienty na 0.3.0-beta. Editor vyžaduje Creative a operátorské oprávnění úrovně 2.

V kreativním inventáři otevři **Dejvax Structure Builder**, vezmi **Structure Builder Tool** a klikni pravým tlačítkem. Žádné commandy nejsou pro běžné ovládání potřeba.

## Ověření

- Úspěšný Gradle build, **49 JUnit testů** a **12 povinných serverových GameTests**.
- Dva úspěšné scénáře **skutečného Minecraft klienta s vykreslováním**: inventář, GUI, náhled, kliknutí nástrojem pro výběr pozice, kolize, potvrzení stavby, skutečný výstup hráče po schodech, šablony po opětovném otevření světa, Undo/Redo a updater.
- Updater ve hře testovaný s řízenými HTTP odpověďmi včetně budoucí BETA, nekompatibilní verze a HTTP 503. Oficiální endpoint samostatně ověřen s HTTP 200.

## Zbývající limity BETA

Generování zůstává offline a synchronní s omezeným objemem. Nejvýše 32 768 bloků v objemu struktury; generátor má půdorys 9–32 bloků na osu. Schodiště vyžaduje alespoň 11 × 12; menší dispozice ponechávají žebřík. Garáž je otevřený vjezd bez animovaných vrat. Náhled speciálních animovaných blokových entit a kapalin používá základní obrys, nikoli jejich vlastní renderer. Terén se automaticky nezarovnává. Historie uchovává až čtyři operace a nepřetrvává restart; obnovovací záznamy a katalog se ukládají do světa.

Nebyl proveden dlouhodobý test více skutečných klientů na samostatném serveru ani všech kombinací cizích modů a shaderů. Žádná AI integrace není součástí modu.
