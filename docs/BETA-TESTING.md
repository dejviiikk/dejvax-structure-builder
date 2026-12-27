# Ověření 0.3.0 BETA — Visual Structure Editor

## Provedené kontroly

| Kontrola | Výsledek |
| --- | --- |
| `gradlew.bat build` | Úspěch; obě kompilace, JAR, JUnit a serverové GameTests |
| JUnit | 49 testů bez chyb a přeskočených testů |
| Fabric server GameTests | Všech 12 povinných testů prošlo; 11 projektových a kontrolní test Fabric |
| `gradlew.bat runClientGameTest` | Oba scénáře skutečného klienta dokončené bez chyby |
| Oficiální update API | HTTP 200, schemaVersion 1, ID `dejvax_structure_builder`, platný katalog |
| Klientský zdroj | Žádné odesílání game commandů z klientského workflow |
| CZ/EN | Shodné překladové klíče, názvy itemu i vlastní kreativní kategorie |

Herní klient běžel na Windows s Minecraftem 26.3, Fabric Loaderem 0.20.1, Fabric API 0.170.0+26.3 a Javou Temurin 25. Použil skutečné vykreslování OpenGL na Intel HD Graphics P630. Testovací mixin vytvoří okno skryté, přesune ho na zjištěný vedlejší monitor a pak ho zobrazí bez aktivace. Mixin je pouze v testovacím modu a není součástí distribučního JARu.

## Co ověřil skutečný klient

`VisualEditorClientTest` používá skutečný klient, GPU, nativní tlačítka a síťové zprávy mezi klientem a integrovaným serverem. Nepoužívá game commandy. Serverové API slouží k přípravě izolovaného světa, oprávnění a přesným kontrolním tvrzením.

- Výběr vlastní kreativní kategorie a přítomnost jediného registrovaného nástroje.
- Přítomnost nástroje v globálním vyhledávání a nepřítomnost ve vanilla kategoriích.
- Originální textura itemu v inventáři a v ruce; otevření menu pravým klikem.
- Přechod do generátoru přes tlačítko a vytvoření variant.
- Přesun náhledu kliknutím nástroje na skutečný blok a zadáním souřadnic v GUI.
- Skutečné odesílání a vykreslování texturované geometrie. Náhled před potvrzením nezměnil svět.
- Přepnutí varianty přes GUI a uložení vybrané budovy do katalogu.
- Zobrazení kolize v interiéru a její odstranění před potvrzením.
- Potvrzovací dialog, dávková stavba a shoda všech položených stavů s vybraným modelem.
- Skutečný pohyb hráče po schodišti do dalšího patra, nikoli pouze kontrola voxelového grafu.
- Undo a Redo přes panel historie.
- Načtení uložené šablony do náhledu, zrušení plánu a načtení katalogu po zavření a otevření světa.

První běhy odhalily a pomohly opravit kolizi pole `type` ve zprávě generátoru. Při testu znovu otevřeného světa bylo také nutné obnovit Creative/oprávnění testovacího hráče, protože testovací připojení mění výchozí herní režim. Oprávnění produkčního editoru zůstala zachována. Za úspěšný výsledek se počítá až dokončený opravený scénář.

## Updater ve skutečném klientu

`UpdaterClientTest` používá lokální HTTP fixture se stejným schématem jako oficiální API, aby šlo spolehlivě ověřit budoucí vydání i výpadek služby. Zobrazená verze `0.3.1-beta` v tomto testu je simulovaná odpověď, nikoli tvrzení, že takové vydání existuje.

- Verze je převzata ze skutečných Fabric mod metadata; HTTP probíhá mimo herní/vykreslovací vlákno.
- Kompatibilní nová BETA vyvolá jediné oznámení; další tick, vstup do světa ani ruční kontrola ho neopakují.
- Oba odkazy mají `ClickEvent.OpenUrl`. Kliknutí na download i changelog skutečně otevřelo Minecraft ConfirmLinkScreen; test zrušil otevření externího prohlížeče.
- Vypnutí se uloží do konfigurace a přežije nové načtení preference.
- Doporučený kanál odmítne novější ALPHA; nekompatibilní Minecraft vydání se odmítne podle Fabric predicates.
- HTTP 503 se zobrazí jako nedostupná kontrola; následná ruční kontrola se zotaví.

Fixture má pouze v testu nulový interval. Produkční interval je minimálně 15 minut s jitterem a po chybě 30 minut. Samostatný požadavek na skutečný oficiální endpoint ověřil HTTP 200 a katalog správného modu. Test nepublikuje fiktivní aktualizaci a nestahuje žádný JAR.

## JUnit a serverové kontroly

JUnit pokrývá geometrii a rotace, limity, bezpečné identifikátory, NBT včetně stavů a inventářových dat, neplatná data, ochrany oblastí, všechny procedurální typy a varianty, matice parametrů a 60 dalších deterministických kombinací. Updater testuje semver, kanály, Minecraft/loader predicates, schéma, jiné mod ID/repozitáře, neplatné odkazy, HTTP chyby, velikost odpovědi a stav oznámení/preferencí.

Serverové GameTests ověřují skutečné položení, tokeny, změny světa a ochran po náhledu, inventáře bez vysypání, dávky přes více ticků, Undo/Redo, uložení parametrů a obnovu přerušené operace. Nová překážka v požadovaném volném prostoru zastaví operaci a obnova zachová cizí změnu.

## Co tato kontrola nepokrývá

- Dlouhodobý zátěžový provoz na samostatném multiplayer serveru s více skutečnými klienty.
- Všechny cizí resource packy, shadery, renderery a blokové entity jiných modů.
- Úplné ruční průchody každou kombinací budov, jazyků a GUI měřítek. Herní scénář běžel v angličtině; české překlady byly ověřeny v prostředcích projektu.
- Globální dosažitelnost okolní krajiny a automatické zarovnání terénu.

## Reprodukce

Nastav JAVA_HOME na JDK 25 a spusť:

```powershell
.\gradlew.bat build
.\gradlew.bat runClientGameTest
```

Screenshoty vznikají v `build/run/clientGameTest/screenshots`. Některé přípravné Gradle tasky tuto testovací složku znovu vytvářejí; před dalším během si potřebné snímky zkopíruj. Uživatelské světy, konfigurace, inventáře a testovací mody se nezveřejňují jako distribuční artefakty.
