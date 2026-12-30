# Mahjong

Mahjong-pasianssi Androidille, kirjoitettu Javalla. Ei ulkoisia kirjastoja. Android 8.0 tai uudempi.

- `app/` on sovellus. Pelin säännöt ovat luokissa `Game`, `Layout` ja `Tiles`, vaikeustasot luokassa `Level`, laattojen piirto luokassa `TileArt` ja väriteemat luokassa `Theme`.
- `esikatselu/` kääntää samat Java-lähteet selaimessa toimivaksi puhelinnäkymäksi.

## Komennot

    gradlew assembleDebug             kehitysversio: app/build/outputs/apk/debug/app-debug.apk
    gradlew assembleRelease           julkaisuversio: app/build/outputs/apk/release/app-release.apk
    gradlew testDebugUnitTest         testit ja kuvat kansioon app/build/screens
    gradlew :esikatselu:esikatselu    esikatselu: esikatselu/build/Mahjong-esikatselu.html

## Uuden version julkaisu

1. Kasvata `versionCode` ja `versionName` tiedostossa `app/build.gradle`.
2. Kopioi julkaisuavain tiedostoksi `app/julkaisu.keystore` ja sen salasana tiedostoksi `app/julkaisu.salasana`, aja `gradlew assembleRelease` ja kopioi APK tiedostoksi `julkaisu/Mahjong.apk`. Avainta tai salasanaa ei saa lisätä projektiin. Kehitysversiota ei saa julkaista, koska Google Play Protect voi estää sen asennuksen.
3. Vie muutokset päähaaraan. `.github/workflows/julkaisu.yml` ajaa testit, tarkistaa APK:n version ja allekirjoituksen ja tekee julkaisun, jonka tagi on versio, esim. `v1.1`.

Sovellus hakee uusimman julkaisun projektista, joka on tiedostossa `app/src/main/res/values/update.xml`.
Projektin pitää olla julkinen.
