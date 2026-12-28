# Ověření 0.3.1 BETA — Easy Building Mode

## Výsledky

| Kontrola | Výsledek |
| --- | --- |
| Gradle `build` | Úspěch; kompilace, distribuční JAR, JUnit a serverové GameTests |
| JUnit | 51 testů, 0 chyb, 0 přeskočených |
| Fabric server GameTests | Všech 12 povinných testů prošlo |
| Úplný `runClientGameTest` | Všechny tři klientské scénáře úspěšné; Easy Building v CZ/EN při GUI scale 2/3 |
| Dodatečný klientský regresní běh | Úspěch po poslední opravě Zobrazit svět v pokročilém ovládání; znovu celý VisualEditorClientTest |
| Test layout validator | Úspěch, 0 varování |
| Oficiální updater API s produkčními hlavičkami | HTTP 200, schemaVersion 1, správné mod ID |
| Distribuční JAR | Verze 0.3.1-beta, Minecraft 26.3, Java 25+, textura, 172 shodných CZ/EN klíčů, bez testovacích tříd |

## Prostředí a způsob kontroly

Windows, Minecraft Java 26.3, Fabric Loader 0.20.1, Fabric API 0.170.0+26.3, Temurin Java 25. Skutečný klient používá OpenGL na Intel HD Graphics P630 a okno 1280 × 800. Testovací mixin přesouvá okno na vedlejší monitor bez převzetí focusu.

Klientské testy používají nativní tlačítka, simulované vstupy a skutečné síťové zprávy mezi klientem a integrovaným serverem. Serverové API připravuje izolovaný terén, Creative/oprávnění a přesná kontrolní tvrzení. Žádný scénář neposílá herní commandy. Jde o automatizované herní testy, nikoli o tvrzení, že byly ručně odehrány všechny kombinace.

## EasyBuildingClientTest

Stejný celý průchod běží v **en_us i cs_cz**, pokaždé s **GUI scale 2 a 3**:

1. Otevření vlastní kreativní kategorie a získání skutečného registrovaného itemu kliknutím do inventáře a hotbaru. Nástroj není hráči přidán serverovým příkazem ani přímo do ruky.
2. Pravý klik nástrojem otevře menu s přesně čtyřmi možnostmi.
3. Výběr vizuální karty rodinného domu, střední velikosti 15 × 17 a tradičního stylu. Rozbalení pokročilých voleb a změna střechy lokalizovaným tlačítkem.
4. Zpět vrací styl → velikost; další krok zachovává upravené nastavení.
5. Výběr pozice skutečným kliknutím nástroje ve světě. Zpět z panelu náhledu vrací výběr pozice a B vrací zachovaný formulář stylu se změněnou střechou.
6. Opětovný výběr pozice, texturovaný náhled, rotace a posuny klávesami, instrukce nad hotbarem. Před potvrzením se kontroluje, že náhled nezapsal blok.
7. Enter otevře samostatný potvrzovací dialog. Teprve souhlas spustí dávkovou stavbu. Po dokončení se porovnávají **všechny blokové stavy** s modelem generátoru.
8. Historie staveb a návrat o krok do hlavního menu.

Test kontroluje také umístění widgetů v hranicích obrazovky. Snímky všech kroků umožňují kontrolu čitelnosti při obou měřítkách.

## Zachované regresní scénáře

`VisualEditorClientTest` ověřuje vlastní kategorii, globální hledání a nepřítomnost itemu ve vanilla kategoriích, pokročilý generátor, texturovaný renderer, výběr pozice, varianty, kolize, archiv, potvrzenou stavbu, skutečnou chůzi po schodišti, Undo/Redo a načtení uložené šablony po opětovném otevření světa.

`UpdaterClientTest` ověřuje asynchronní HTTP, verzi z Fabric metadata, jediné oznámení za spuštění, oba skutečné OPEN_URL odkazy přes ConfirmLinkScreen, uložené vypnutí, release kanály, Fabric predicates, HTTP 503 a zotavení. Budoucí verze **0.3.2-beta** je pouze řízená HTTP fixture. Test nestahuje JAR a nepublikuje fiktivní aktualizaci.

Samostatný požadavek s hlavičkami produkčního updateru na oficiální endpoint vrátil HTTP 200, schemaVersion 1 a katalog `dejvax_structure_builder`. Obecný Python User-Agent byl endpointem odmítnut HTTP 403; mod používá vlastní User-Agent.

JUnit navíc ověřuje všech **18 kombinací typu a velikosti**, serializaci nastavení, validaci všech tří variant každého presetu a zachování stylu, barev, seedu a fasády při změně velikosti. Zachované serverové GameTests pokrývají oprávnění a bezpečné změny, tokeny, kolize, ochrany, dávky, Undo/Redo a obnovu přerušené operace.

## Reprodukce

S JAVA_HOME nastaveným na JDK 25:

```powershell
.\gradlew.bat runClientGameTest
.\gradlew.bat build
```

Screenshoty a log klienta vznikají v `build/run/clientGameTest`. Před dalším buildem je zkopíruj: přípravné tasky testovací složku obnovují. Testovací mod, světy a konfigurace nejsou součástí distribučního JARu.

## Rozsah a limity

- Jazyková a GUI matice pokrývá nový průvodce; regresní pokročilé panely a updater běží v angličtině.
- Žádný dlouhodobý test více skutečných klientů na samostatném multiplayer serveru.
- Nebyly odehrány všechny kombinace budov, nastavení, resource packů, shaderů a cizích modů.
- Presety a všechny jejich varianty jsou navíc kontrolovány automaticky v JUnit; celý klientský stavební průchod používá střední rodinný dům.
- Zachované limity generátoru, terénu, rendereru a historie jsou popsány v README.
