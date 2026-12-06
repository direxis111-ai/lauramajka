# Spotify Lyrics HUD 1.2.0 (Fabric 1.21.4) - kod źródłowy

## Budowanie
- Lokalnie: JDK 21 + Gradle 8.11 -> `gradle build` -> `build/libs/spotify-lyrics-hud-1.2.0.jar` (do `mods` + Fabric API)
- GitHub: wrzuć projekt na repo, workflow `.github/workflows/build.yml` zbuduje jar (Actions -> Artifacts)

## Klawisze
- K = ustawienia, J = piosenka od nowa (resync)

## Funkcje
- Wykrywanie Spotify jak w pierwszej wersji (okna spotify.exe przez JNA, zapas PowerShell). Gdy Spotify nie wykryty,
  HUD pokazuje status (np. "Nie wykryto aplikacji Spotify na komputerze").
- Motywy: Spotify, Niebieski, Neon cyan/różowy/zielony, Pomarańczowy, Czerwony, Fioletowy, Midnight, Szkło, Jasny + własne kolory
- Czcionki: DM Sans (najbliższa Spotify), Montserrat, Poppins, Roboto, Open Sans, Fira Sans, Carlito, Liberation Sans, Minecraft + pogrubienie
- Styl Minecraft (kwadratowy) lub zaokrąglony, ramka, przezroczystość wszystkich kolorów
- Animacje przejść linii, karaoke, napisy pływające na ekranie, napisy dookoła gracza w świecie
- HUD można przeciągać myszką w oknie ustawień
