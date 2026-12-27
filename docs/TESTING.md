# Ověření 0.2.0 ALPHA

## Automatizované kontroly

`gradlew build` spouští JUnit a Fabric GameTests v Minecraftu 26.3 na Javě 25.

JUnit ověřuje:

- všech šest typů generovaných budov, tři odlišné opakovatelné varianty a přetrvání parametrů v NBT;
- matice střech, všech čtyř stran vchodu, obou garáží, stylů, fasád a minimálních půdorysů;
- 60 dalších deterministických kombinací parametrů;
- odmítnutí poškozených základů, rozbitých dveří, zablokovaného patra a příliš velkých/neplatných parametrů;

- všechny rotace nesymetrických rozměrů, jedinečnost souřadnic a inverzi;
- hranice objemu, délku stran a přetečení souřadnic;
- bezpečné identifikátory a odmítnutí úniku z katalogové cesty;
- komprimovaný NBT round trip včetně směru schodů a dat truhly;
- starší názvy palety, neznámé bloky, chybné indexy, duplicitní pozice a entity;
- seznam materiálů bez vzduchu;
- snapshoty a přemístění dat blokové entity;
- serializaci/inverzi historie a přetrvání ochran včetně dimenzí.

Serverové GameTests ověřují:

- generování a přepnutí varianty, neplatnost starého potvrzovacího tokenu, uložení parametrů a skutečné položení celé vybrané varianty;
- Undo/Redo generované budovy;
- překážky v interiéru, nedostatečnou vybranou oblast a vchod zablokovaný po náhledu;
- zastavení dávky při pozdější překážce v požadovaném volném prostoru a obnovu bez smazání této cizí změny;

- obnovení inventáře truhly bez vysypání předmětů;
- potvrzení konkrétního tokenu, skutečné položení, Undo a Redo;
- zkopírování inventáře truhly přes položení, Undo a Redo bez vysypání předmětů;
- dokončení a vrácení 512blokové stavby přes více omezených dávek;
- odmítnutí změněného světa a ochrany přidané po náhledu;
- kolizi s cenným blokem;
- obnovu přerušené operace pomocí záznamu načteného novou instancí služby.

## Ruční kontrola klienta před veřejným vydáním

Tyto scénáře jsou kontrolní seznam, nikoliv tvrzení, že již proběhly:

- V katalogu otevřít generátor; projít obě stránky, nápovědy povolených hodnot a hlášení neplatných nastavení.
- Pro všech šest typů porovnat tři varianty, ponechat jednu v katalogu, restartovat svět a znovu ji načíst.
- Prohlédnout všechny střechy, styly, levý/pravý vjezd a všechny strany vchodu; ověřit praktický průchod dveřmi a lezení do všech pater.
- Ověřit napojení chodníku na konkrétní terén, malé GUI měřítko a dlouhé české názvy.

1. Čistý Fabric 26.3 profil s Fabric API 0.170.0+26.3, nový Creative svět s příkazy.
2. Uložit nesymetrický dům se schody, dveřmi, truhlou a inventářem; po restartu najít v katalogu.
3. Klávesou B otevřít katalog; vyzkoušet hledání, kategorie, prázdné výsledky, stránkování a seznam materiálů.
4. Prohlédnout náhled ze všech stran, všechny čtyři rotace a posuny včetně osy Y. Ověřit shodu cílových pozic se značkami.
5. Vyzkoušet `safe`, `replace` a `carve`; červené bloky musí zabránit potvrzení, azurové se objeví pouze při mazání.
6. Omezit oblast výběrem a ověřit, že přetečení rozměrů po rotaci blokuje stavbu.
7. Přidat ochranu budovy a zkusit ji přepsat. Vyzkoušet hranici světa, výškový limit a nenačtené chunky.
8. Nechat náhled vypršet, změnit cílový blok jiným hráčem a zkusit starý potvrzovací token.
9. Potvrdit stavbu, provést Undo/Redo a ověřit obsah truhly i směr schodů.
10. U velké struktury zastavit dávku, restartovat server a použít `/dsb recover`. Konflikt s pozdější ruční změnou se musí odmítnout.
11. Ověřit zamítnutí příkazů pro Survival a hráče bez oprávnění.
12. Opakovat na dedikovaném serveru se dvěma klienty, v českém i anglickém jazyce a při GUI scale 2–4.

Před testy se skutečnými stavbami pracovat na kopii světa. Uživatelské světy, katalogy a inventáře se do repozitáře nenahrávají.
